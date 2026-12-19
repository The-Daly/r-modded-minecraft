"""Assemble a new test profile from a previous working profile and exact validated revision.
Default: check only; --output explicitly writes a distributable zip.
"""
import argparse, hashlib, io, json, pathlib, zipfile

def check(condition,message):
    if not condition: raise ValueError(message)

def stage(prior, ci, art, revision, output=None):
    check(len(revision)==40 and all(c in '0123456789abcdef' for c in revision), 'expected exact 40-character revision')
    pack_name='REMMY-Armory-V8.zip'
    pack=pathlib.Path(art).read_bytes()
    with zipfile.ZipFile(prior) as old, zipfile.ZipFile(ci) as build, zipfile.ZipFile(io.BytesIO(pack)) as rp:
        check(old.testzip() is None and build.testzip() is None and rp.testzip() is None,'corrupt archive')
        check(build.read('revision.txt').decode().strip()==revision,'CI revision mismatch')
        jar=build.read('rmodded-0.1.0.jar')
        with zipfile.ZipFile(io.BytesIO(jar)) as mod:
            check(mod.testzip() is None,'corrupt mod JAR')
            required=['com/rmodded/Gallery.class','com/rmodded/guns/GunsClient.class','com/rmodded/guns/ViewmodelMotion.class',
                'com/rmodded/guns/ViewmodelGrip.class','com/rmodded/guide/LabSite.class','com/rmodded/towns/Peddler.class',
                'com/rmodded/towns/Requests.class','com/rmodded/mutations/MutationsModule.class']
            for name in required: check(name in mod.namelist(),'missing integrated class '+name)
        check(json.loads(rp.read('pack.mcmeta'))['pack']['pack_format']==34,'unexpected art format')
        check('assets/rmodded/textures/item/remmy/field.png' in rp.namelist(),'missing art atlas')
        for name in ['ak47','m16','m14','longwatch','sentinel','m249','m60','glock','bowie']:
            check('assets/rmodded/models/item/'+name+'.obj' in rp.namelist(),'missing model '+name)
        manifest=json.loads(old.read('manifest.json'))
        check(manifest['minecraft']['version']=='1.21.1','Minecraft version mismatch')
        check(any(x['id']=='neoforge-21.1.268' for x in manifest['minecraft']['modLoaders']),'NeoForge version mismatch')
        check(len(manifest['files'])==10,'review dependencies before changing pinned list')
        manifest['name']='REMMY V8 Integration Playtest'; manifest['version']='0.1.0-'+revision[:12]
        opts=old.read('overrides/options.txt').decode().splitlines()
        index=next(i for i,s in enumerate(opts) if s.startswith('resourcePacks:'))
        active=json.loads(opts[index].split(':',1)[1])
        previous=[x for x in active if x.startswith('file/REMMY-Armory-')]
        check(len(previous)==1,'expected exactly one active previous armory pack')
        opts[index]='resourcePacks:'+json.dumps([('file/'+pack_name if x==previous[0] else x) for x in active],separators=(',',':'))
        check(len([x for x in json.loads(opts[index].split(':',1)[1]) if 'REMMY-Armory-' in x])==1,'multiple active armory packs')
        previous_path='overrides/resourcepacks/'+previous[0].removeprefix('file/')
        check(previous_path in old.namelist(),'old resource pack missing')
        replacements={'manifest.json':json.dumps(manifest,indent=2)+'\n','overrides/mods/rmodded-0.1.0.jar':jar,
            'overrides/resourcepacks/'+pack_name:pack,'overrides/options.txt':'\n'.join(opts)+'\n'}
        checklist=pathlib.Path(__file__).parent.parent/'docs/V8_PLAYTEST_CHECKLIST.md'
        if not checklist.exists(): checklist=pathlib.Path(__file__).with_name('V8_PLAYTEST_CHECKLIST.md')
        replacements['README.txt']=f'Project REMMY — V8 integration playtest\nRevision: {revision}\nReview the bundled checklist before starting. Use a NEW CurseForge profile and two new worlds.\n'
        replacements['V8_PLAYTEST_CHECKLIST.md']=checklist.read_text()
        if output:
            with zipfile.ZipFile(output,'x',zipfile.ZIP_DEFLATED,compresslevel=8) as new:
                for name in old.namelist():
                    if name not in replacements and name!=previous_path: new.writestr(name,old.read(name))
                for name,data in replacements.items():new.writestr(name,data)
            with zipfile.ZipFile(output) as new:
                check(new.testzip() is None,'output archive failed CRC')
                check(new.read('overrides/mods/rmodded-0.1.0.jar')==jar,'output JAR mismatch')
                check(new.read('overrides/resourcepacks/'+pack_name)==pack,'output art mismatch')
        print('PASS: exact revision, integrated classes, art and pinned manifest; output '+(str(output) if output else 'not written'))
        print('V8 art SHA256:',hashlib.sha256(pack).hexdigest())

if __name__=='__main__':
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--prior',required=True);ap.add_argument('--ci',required=True);ap.add_argument('--art',required=True)
    ap.add_argument('--revision',required=True);ap.add_argument('--output',type=pathlib.Path)
    args=ap.parse_args();stage(args.prior,args.ci,args.art,args.revision,args.output)
