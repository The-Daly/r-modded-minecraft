"""Generate original angular boss sculpt geometry + high-density UV atlases.
Run with --source and --out; input is the unchanged first-pass boss textures.
All dimensions are stylized model units, not gameplay hitboxes.
"""
import math, random, pathlib, argparse
from PIL import Image, ImageDraw, ImageFont
import numpy as np

# Per boss: six material palettes (base, edge, metal, accent, face, dark).
PALETTES={
'hollow_guardian': ['765239','7c9850','b78d59','b6e86e','57402b','293d26'],
'goblin_king': ['8b363d','bc994c','788f41','dfae47','648b43','4e3030'],
'forgotten_pharaoh': ['ccba8c','c9a14d','385b7e','63c8c4','ac9870','483b2a'],
'fallen_knight': ['62696e','8c959d','9e5546','b6dae8','474b50','3e3038'],
'frost_matriarch': ['8cafc4','d0e9ef','6085ac','a2f2ee','c3d3d8','495777'],
'broodmother': ['3d3038','77616a','a95743','d96b54','a99579','221d28'],
'cinder_titan': ['4d4140','7a6052','a64d2b','ffad43','574442','322b2c'],
'drowned_admiral': ['3b4c60','947c46','597a68','7ce9d0','71988a','292d40'],
'iron_commander': ['56614a','7d8063','514d42','bc844e','96816a','303833'],
}
# part, name, center origin, size, XYZ rotation degrees, material swatch.
DATA={n:[] for n in PALETTES}
def add(n,p,k,x,y,z,w,h,d,m=0,rx=0,ry=0,rz=0): DATA[n].append((p,k,(x,y,z),(w,h,d),(rx,ry,rz),m))
def pair(n,p,k,x,y,z,w,h,d,m=0,rz=0,rx=0):
 for sign in (-1,1): add(n,p,k+('L' if sign<0 else 'R'),x*sign,y,z,w,h,d,m,rx,0,rz*sign)
def limb(n,k,w,h,d,m,yy=4):
 for p in ('right_arm','left_arm'): add(n,p,k,0,yy,0,w,h,d,m)
def legs(n,k,w,h,d,m,yy=8):
 for p in ('right_leg','left_leg'): add(n,p,k,0,yy,0,w,h,d,m)
# Old growth guardian: bark mask, roots, layered branches, heart knot.
n='hollow_guardian'
pair(n,'head','brow',2.25,-5.4,-4.2,3.9,1.6,1.5,1,11)
pair(n,'head','jaw_root',3.1,-1.1,-3.6,2.2,3.1,2.0,0,-18)
pair(n,'head','antler',3.4,-8.0,0.4,2.0,5.4,2.4,0,27)
pair(n,'head','antler_tip',4.7,-11.3,0.4,1.0,3.3,1.4,2,-15)
pair(n,'head','branch_fork',5.3,-8.5,0.4,1.1,3.3,1.4,2,52)
add(n,'body','heart_frame',0,4.2,-2.4,5.2,5.4,1.8,5,0,0,45)
add(n,'body','heart',0,4.3,-3.5,2.8,2.8,1.3,3,0,0,45)
pair(n,'body','root_ribs',3.2,5.7,-2.9,2.1,6.5,1.3,0,-19)
limb(n,'bark_pauldron',6.0,4.8,6.0,1,0.6);limb(n,'bark_forearm',5.1,5.5,5.3,0,7.0);legs(n,'root_boot',4.7,4.0,6,0,9.8)
# Goblin King: hooked ears, pronounced jaw, crown prongs and patched royal armor.
n='goblin_king'
pair(n,'head','long_ear',5.1,-3.5,0,2.4,5.7,2.1,4,62)
pair(n,'head','ear_tip',7.1,-4.9,0,1.1,2.4,1.4,2,65)
add(n,'head','nose',0,-3.0,-4.65,1.8,2.6,2.0,4,15)
add(n,'head','jaw',0,-0.6,-3.5,5.5,2.0,3.2,4)
pair(n,'head','tusk',2.2,-1.4,-4.75,0.7,1.9,0.9,1,-12)
add(n,'head','crown_band',0,-7.7,0,8.9,1.0,8.9,1)
for x in (-3,0,3): add(n,'head','crown'+str(x+3),x,-9.2,-3.9,1.4,2.6 if x else 3.5,1.25,1,0,0,x*4)
add(n,'body','royal_bib',0,3.0,-2.5,6.2,5.6,1.0,0);add(n,'body','seal',0,3.1,-3.3,2.3,2.3,0.8,3,0,0,45)
add(n,'body','belt',0,9.0,0,8.5,1.9,5.0,5);add(n,'body','buckle',0,9.0,-2.8,2.6,1.8,0.8,1)
limb(n,'royal_shoulder',5.8,3.4,5.6,1,0);limb(n,'bracer',4.7,3.3,4.8,2,7.6);legs(n,'patched_boot',4.6,4.5,5.4,5,9.3)
# Pharaoh: raised sun disk, flared headdress, facial mask and layered collar.
n='forgotten_pharaoh'
add(n,'head','mask',0,-3.0,-4.0,6.6,5.7,1.0,1)
# eyes remain visible through reserved slit: mask lower panel rather than opaque upper.
DATA[n].pop();add(n,'head','chin_mask',0,-1.2,-4.35,5.8,2.4,1.2,1)
pair(n,'head','mask_cheek',3.3,-3.0,-4.2,1.2,4.6,1.4,1,15)
pair(n,'head','nemes',4.1,-2.1,-0.1,2.2,7.4,6.5,2,13)
add(n,'head','nemes_cap',0,-7.8,0,8.6,1.2,8.4,1)
add(n,'head','sun_disk',0,-9.3,-3.9,3.2,3.2,1.0,1,0,0,45)
add(n,'head','sun_gem',0,-9.3,-4.6,1.5,1.5,.6,3,0,0,45)
add(n,'body','collar',0,1.9,-2.6,9.0,3.6,1.35,1)
add(n,'body','inlay',0,2.5,-3.45,6.8,1.4,.8,2)
add(n,'body','scarab',0,5.7,-2.75,2.8,2.5,1.0,3,0,0,45)
add(n,'body','kilt',0,10.3,-2.3,6.3,4.4,1.2,2)
limb(n,'arm_gold',4.6,1.8,4.7,1,6.6);legs(n,'sandal',4.5,2.1,5.5,1,10.8)
# Fallen Knight: articulated armor and worn tabard.
n='fallen_knight'
add(n,'head','helmet_cap',0,-7.5,0,8.6,2.2,8.4,0);add(n,'head','visor_brow',0,-4.8,-4.25,8.4,1.3,1.2,1)
add(n,'head','breath_guard',0,-1.25,-4.35,6.5,2.4,1.7,0);pair(n,'head','cheek_plate',3.8,-2.4,-2.8,1.7,4.3,4.4,1,12)
add(n,'head','plume',0,-9.5,1.5,1.7,3.9,5.5,2,-14)
add(n,'body','breastplate',0,4.3,-2.45,8.7,7.5,1.6,0);add(n,'body','keel',0,4.0,-3.45,2.0,6.3,1.0,1)
add(n,'body','torn_tabard',0,9.8,-2.9,4.7,5.3,.65,5);limb(n,'pauldron',6.1,4.0,6.0,0,0.0);limb(n,'pauldron_rim',6.3,1.3,6.2,1,1.4);limb(n,'vambrace',4.9,4.9,4.9,0,7.2);legs(n,'greaves',4.8,7.5,5.1,0,7.4)
# Frost Matriarch: translucent-looking crystalline planes, collar and mantle.
n='frost_matriarch'
for i,x in enumerate((-3,-1.5,0,1.5,3)): add(n,'head','crystal'+str(i),x,-8.8-1.4*(1-abs(x)/3),0,1.45,3.5+1.6*(1-abs(x)/3),1.9,1,0,0,x*6)
pair(n,'head','temple_crystal',3.8,-2.2,0,1.1,5.0,3.4,2,15)
add(n,'body','crystal_corset',0,4.5,-2.2,6.7,7.2,1.0,2);add(n,'body','heart_crystal',0,3.1,-3.1,2.8,2.8,1.6,3,0,0,45)
pair(n,'body','mantle',4.0,1.3,0,3.2,2.0,5.0,1,25)
for side in ('right_arm','left_arm'): add(n,side,'ice_shard',0,1.0,0,5.5,4.1,5.2,1,0,0,12 if side=='right_arm' else -12)
limb(n,'ice_cuff',4.6,3.6,4.7,2,7.8);legs(n,'frost_boot',4.4,5.4,4.9,2,9.2)
# Cinder Titan: basalt crown, horns, overlapping rocky plates, molten core.
n='cinder_titan'
pair(n,'head','horn',3.4,-8.1,0,2.9,4.8,2.8,0,30)
pair(n,'head','horn_tip',4.8,-10.9,0,1.6,2.8,1.7,2,-12)
add(n,'head','brow',0,-5.6,-4.1,8.1,1.3,1.2,0);add(n,'head','basalt_jaw',0,-1.0,-4.3,6.0,2.3,1.7,0)
add(n,'body','core_housing',0,4.7,-2.75,6.0,6.0,1.7,5,0,0,45);add(n,'body','magma_core',0,4.7,-3.8,3.1,3.1,1.2,3,0,0,45)
pair(n,'body','rib_plate',3.8,4.7,-2.7,2.8,7,1.6,0,-17)
limb(n,'basalt_shoulder',6.4,4.8,6.0,0,0.5);limb(n,'heated_seam',5.5,1.2,5.7,3,3.4);limb(n,'basalt_fist',5.7,4.8,5.5,0,8.0);legs(n,'basalt_boot',5.4,6.1,5.8,0,8.5)
# Drowned Admiral: sea-worn hat, brass epaulettes, barnacles and greatcoat panels.
n='drowned_admiral'
add(n,'head','hat_brim',0,-7.6,0,12.4,1.2,6.4,5);add(n,'head','hat_crown',0,-9.0,0,8.3,3.1,5.4,0)
pair(n,'head','hat_wings',4.7,-8.9,0,3.5,2.5,5.1,0,25)
add(n,'head','hat_trim',0,-7.4,-3.4,11.4,.55,.7,1);add(n,'head','barnacle',3.5,-1.3,-3.0,1.9,2,1.6,2,0,0,18)
pair(n,'body','lapel',2.4,4.5,-2.8,1.35,8.1,.85,1,-22)
add(n,'body','sash',0,8.5,-2.8,7.9,1.7,.8,1,0,0,-20)
for p in ('right_arm','left_arm'): add(n,p,'epaulette',0,-.35,0,5.8,1.5,5.6,1);add(n,p,'cuff',0,8,0,4.5,2.7,4.8,1)
pair(n,'body','coat_tail',2.25,11.15,2.4,3.7,5.4,1.05,0,11);legs(n,'sea_boot',4.7,4.7,5.2,5,9.2)
# Iron Commander: compact helmet, armored vest, shoulder radio and pack.
n='iron_commander'
add(n,'head','helmet_base',0,-6.8,.1,8.65,3.6,8.6,0);add(n,'head','helmet_crown',0,-8.3,.2,6.9,1.3,6.9,1)
add(n,'head','visor_rim',0,-4.7,-4.25,7.7,1.4,1.0,5);pair(n,'head','headset',4.05,-3.05,.6,1.5,3.7,3.0,2)
add(n,'body','vest',0,4.5,-2.25,8.3,8.0,1.8,0);add(n,'body','collar',0,.6,0,8.8,1.4,5.8,1)
for i,x in enumerate((-2.6,0,2.6)): add(n,'body','pouch'+str(i),x,6,-3.5,2.1,3.9,1.7,2)
add(n,'body','radio',3.3,2.4,-3.25,1.8,3.5,1.1,5);add(n,'body','radio_antenna',3.3,-.5,-3.3,.35,3.8,.35,5)
add(n,'body','pack',0,4.2,3.15,6.8,7.1,3.0,0);add(n,'body','pack_strap',0,4.3,4.8,6.8,1.0,.7,1)
limb(n,'arm_pad',4.8,2.3,4.9,1,0.3);
for p in ('right_leg','left_leg'): add(n,p,'knee_pad',0,4.1,-2.2,4.1,2.6,1.1,2)
legs(n,'boots',4.6,4.4,5.0,5,9.8)
# Spider anatomy, its own native joint rig, not a humanoid reskin.
n='broodmother'
add(n,'head','carapace',0,-1.0,-4.0,8.9,7.6,7.7,0)
pair(n,'head','fang',2.5,3.1,-8.6,1.5,4.0,1.6,4,-15,-35)
pair(n,'head','mandible',4.2,1.5,-7.4,2.0,2.0,3.1,1,-22)
for i,x in enumerate((-2.4,-.85,.85,2.4)): add(n,'head','eye'+str(i),x,-1.8,-8.15,1.15,1.25,.8,3)
add(n,'body1','abdomen_cap',0,-4.0,0,9.6,4.3,11.7,0)
add(n,'body1','abdomen_ridge',0,-6.2,0,5.1,2.1,8.4,1)
pair(n,'body1','shell_rib',4.9,-2.4,0,2.0,4.2,8,1,22)
for side in ('right','left'):
 for segment in ('hind','middle_hind','middle_front','front'):
  p=side+'_'+segment+'_leg';sgn=-1 if side=='right' else 1
  add(n,p,'upper_shell',sgn*3.8,0,0,8,2.5,2.5,1)
  add(n,p,'joint',sgn*8.0,0,0,2.5,2.8,2.7,0)
  add(n,p,'taper',sgn*12.2,0,0,6.5,1.5,1.6,0)

UV=[(64,0),(64,32),(64,64),(64,96),(0,64),(0,96)]
def color(hex): return tuple(int(hex[i:i+2],16) for i in (0,2,4))
def java_float(x): return f'{x:.4f}F'
def generate_java():
 out=['package com.rmodded.bosses;','', 'import net.minecraft.client.model.HumanoidModel;', 'import net.minecraft.client.model.geom.ModelPart;', 'import net.minecraft.client.model.geom.PartPose;', 'import net.minecraft.client.model.geom.builders.*;', '', '/** Original client-only layered polygon sculpts; generated by tools/boss_sculpt.py. */', 'final class BossSculpt {','    private BossSculpt() {}', '    static ModelPart humanoid(String id) {','        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);','        dress(mesh.getRoot(),id);','        return LayerDefinition.create(mesh,128,128).bakeRoot();','    }','    static ModelPart spider() {','        MeshDefinition mesh=new MeshDefinition();','        PartDefinition root=mesh.getRoot();','        root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(32,4).addBox(-4,-4,-8,8,8,8),PartPose.offset(0,15,-3));','        root.addOrReplaceChild("body0",CubeListBuilder.create().texOffs(0,0).addBox(-3,-3,-3,6,6,6),PartPose.offset(0,15,0));','        root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(0,12).addBox(-5,-4,-6,10,8,12),PartPose.offset(0,15,9));']
 for side in ('right','left'):
  for seg,z in zip(('hind','middle_hind','middle_front','front'),(2,1,0,-1)):
   x=-4 if side=='right' else 4; xx=-15 if side=='right' else -1
   out.append(f'        root.addOrReplaceChild("{side}_{seg}_leg",CubeListBuilder.create().texOffs(18,0).addBox({xx},-1,-1,16,2,2),PartPose.offset({x},15,{z}));')
 out+=['        dress(root,"broodmother");','        return LayerDefinition.create(mesh,128,128).bakeRoot();','    }','    private static void box(PartDefinition root,String part,String name,float x,float y,float z,float w,float h,float d,float rx,float ry,float rz,int u,int v) {','        root.getChild(part).addOrReplaceChild(name,CubeListBuilder.create().texOffs(u,v).addBox(-w/2,-h/2,-d/2,w,h,d),PartPose.offsetAndRotation(x,y,z,rx,ry,rz));','    }','    private static void dress(PartDefinition root,String id) {','        switch(id) {']
 for n,rows in DATA.items():
  out.append(f'            case "{n}" -> {{')
  for part,name,xyz,whd,rot,m in rows:
   vals=(*xyz,*whd,*(math.radians(x) for x in rot)); u,v=UV[m];out.append(f'                box(root,"{part}","{name}",'+','.join(java_float(vv) for vv in vals)+f',{u},{v});')
  out.append('            }')
 out+=['            default -> throw new IllegalArgumentException(id);','        }','    }','}'];return '\n'.join(out)+'\n'
def atlas(name,source):
 # 128 logical UV, 256 physical. Base UV locations retained; material strips are hand-shaped procedural surface maps.
 old=Image.open(source).convert('RGBA'); im=Image.new('RGBA',(256,256)); base=old.resize((old.width*2,old.height*2),Image.Resampling.NEAREST); arr=np.array(base); rng=np.random.default_rng(sum(map(ord,name))); noise=rng.integers(-7,8,size=arr.shape[:2]);arr[:,:,:3]=np.clip(arr[:,:,:3].astype(int)+noise[:,:,None],0,255);im.paste(Image.fromarray(arr),(0,0))
 for i,(u,v) in enumerate(UV):
  c=np.array(color(PALETTES[name][i])); w=128; h=64; yy,xx=np.mgrid[:h,:w]; rng=np.random.default_rng(sum(map(ord,name))*17+i); grain=rng.normal(0,3.2,(h,w)); pattern=3.5*np.sin(xx*.18+yy*.31)+2*np.cos(yy*.7)
  if name in ('hollow_guardian','cinder_titan'):pattern+=7*np.sin(xx*.3+3*np.sin(yy*.09));pattern-=8*((xx+3*np.sin(yy*.15)).astype(int)%13==0)
  elif name in ('forgotten_pharaoh','goblin_king','drowned_admiral'):pattern+=5*((yy%9)<2)-4*((xx+yy)%13==0)
  elif name=='iron_commander':pattern+=5*np.sin(xx*.17+np.sin(yy*.2)*2); pattern-=6*(yy%12==0)
  elif name=='frost_matriarch':pattern+=10*np.sin((xx-yy)*.11)+5*(xx%16<2)
  elif name=='broodmother':pattern+=6*np.cos(xx*.27+yy*.13)-5*(yy%10==0)
  else:pattern+=5*np.cos(xx*.14)+4*(yy%12==0)
  if i==3:pattern*=.45
  rgba=np.zeros((h,w,4),np.uint8);rgba[:,:,:3]=np.clip(c[None,None,:]+(grain+pattern)[:,:,None],0,255);rgba[:,:,3]=255;im.paste(Image.fromarray(rgba),(u*2,v*2))
 return im

def validate():
 for n,rows in DATA.items():
  assert len(rows)>=12,n
  assert len({(r[0],r[1]) for r in rows})==len(rows),n
  for p,k,xyz,(w,h,d),rot,m in rows:
   assert min(w,h,d)>0 and 2*(int(w)+int(d))<=64 and int(h)+int(d)<=32,(n,k)
   assert m in range(6)

if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--source',type=pathlib.Path,required=True);p.add_argument('--out',type=pathlib.Path,required=True);a=p.parse_args();a.out.mkdir(parents=True,exist_ok=True);validate();(a.out/'BossSculpt.java').write_text(generate_java());
 for n in DATA: atlas(n,a.source/(n+'.png')).save(a.out/(n+'.png'))
 print('generated',sum(map(len,DATA.values())),'attached sculpt parts for',len(DATA),'bosses')
