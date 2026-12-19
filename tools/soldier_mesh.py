"""Bake the four animated soldier meshes. Run from the repo root with Pillow."""
import gzip, math, struct
from pathlib import Path
from PIL import Image

root = Path('src/main/modules/military/assets/rmodded')
dest = root / 'textures/entity'
dest.mkdir(parents=True,exist_ok=True)
art = Image.open('tools/reference/us_soldier_hd_source.jpg')
assert art.size == (1536,1024)
# Panel coordinates in the approved concept, relative to each character's center.
materials = dict(
    face=(-50,96,50,164), lid=(-129,203,-87,264), fabric=(-128,195,-89,339),
    cloth=(-73,407,-28,566), vest=(-53,204,50,336), strap=(-56,180,-43,252),
    bag=(-33,778,31,830), belt=(-38,328,31,342), boot=(-83,581,-23,628),
    pad=(-78,467,-30,514), glove=(-134,355,-99,397), black=(-119,377,-105,393),
    pack=(-38,763,38,841), goggles=(-60,36,60,79), lens=(-49,45,-14,69),
    scarf=(-62,171,59,204), radio=(46,207,63,231), mag=(-26,285,1,340),
    medic=(-37,283,38,346), patch=(-108,318,-94,330))
centers=[209,584,958,1330]
backs=[211,583,958,1330]
# Head, body, right and left arms, right and left legs. Coordinates in model pixels.
def bake(kit):
    parts=[[] for _ in range(6)]
    def panel(key):
        if key in ('unit','standing','piping'):
            return (2,2,6,6)
        x,y,r,b=materials[key]
        center=backs[kit] if y>640 else centers[kit]
        return (center+x-kit*384,y,center+r-kit*384,b)
    def quad(points,key,brightness,span=(0,1)):
        u,v,r,b=panel(key)
        v,b=v+(b-v)*span[0],v+(b-v)*span[1]
        assert 0<=u<r<=384 and 0<=v<b<=1024
        brightness={'unit':1,'standing':2,'piping':246}.get(key,brightness)
        parts[bone].append((brightness,[(x,y,z,s/384,t/1024) for (x,y,z),(s,t)
            in zip(points,[(u,v),(u,b),(r,b),(r,v)])]))
    def shape(x,y,z,w,h,d,key,cut=.16,front=None,back=None,shade=1,profile=None,lean=0):
        # Octagonal horizontal sections with optional tapered crown, jaw or cuff.
        rings=[]
        for t,k in profile or [(0,1),(1,1)]:
            a=w*k/2
            c=d*k/2
            e=min(a,c)*cut*2
            rings.append([(x+i+lean*t,y+t*h,z+j) for i,j in
                [(-a+e,-c),(a-e,-c),(a,-c+e),(a,c-e),(a-e,c),(-a+e,c),(-a,c-e),(-a,-c+e)]])
        for index,(A,B) in enumerate(zip(rings,rings[1:])):
            for j in range(8):
                n=(j+1)%8
                mat=(front if j==0 and (front!="face" or A is rings[0]) else back if j==4 else None) or key
                quad([A[j],B[j],B[n],A[n]],mat,0 if mat=='patch' else round(224*shade), (0,1) if mat=="face" else (profile[index][0],profile[index+1][0]) if profile else (0,1))
        for ring,top in [(rings[0],True),(rings[-1],False)]:
            for a,b,c,d in [(0,1,2,7),(7,2,3,6),(6,3,4,5)]:
                q=[ring[i] for i in (a,b,c,d)]
                quad(q if top else q[::-1],key,round(205*shade))
    bone=0
    shape(0,-4.64,0,7.63,4.57,6.94,'black',.107,'face','lid',profile=[(0,1),(.91,1),(1,.83)])
    shape(0,-8.65,0,8.3,4.16,7.93,'lid',.27,profile=[(0,.48),(.10,.71),(.33,.9),(.73,1),(1,1)])
    shape(0,-5.32,0,8.51,.58,8.17,'strap',.26,shade=.84)
    shape(0,-4.89,-3.96,6.5,.21,1.17,'belt')
    for s in [-1,1]:
        shape(s*3.73,-4.92,.12,1.06,2.66,2.22,'black',.29)
        shape(s*4.06,-4.56,.12,.6,1.95,1.67,'strap',.25)
    if kit in (1,2):
        shape(0,-7.48,-3.95,6.66,2.31,.85,'black',.24,'goggles')
        for s in [-1,1]: shape(s*3.36,-7.16,-3.24,.65,1.64,1.72,'strap')
    else:
        shape(0,-7.62,-3.85,1.43,2.19,.92,'black')
        shape(0,-7.24,-4.34,.93,1.28,.2,'radio')
    bone=1
    shape(0,0,0,7.73,12,4,'fabric',.16,profile=[(0,.92),(.1,1),(.76,.93),(1,.98)])
    shape(0,.77,-1.94,6.92,8.2,1.32,'strap',.22,'vest')
    for s in [-1,1]:
        shape(s*2.53,.06,-2.28,.83,6.96,1.05,'strap',lean=-s*.4)
        shape(s*2.33,1.46,-2.86,.96,.63,.27,'belt')
        shape(s*2.55,.05,0,.9,.58,4.87,'strap')
    for y in (3.05,4.12,5.19):
        shape(0,y,-2.69,4.45,.38,.29,'belt',shade=.9)
    shape(0,9.25,0,7.77,1.22,4.69,'belt')
    shape(0,9.39,-2.44,1.36,.96,.46,'black')
    shape(1.15,1.77,-2.71,1.57,.79,.27,'strap',front='patch')
    def pouch(x,y,w,h,key):
        shape(x,y-.53,-2.43,w*.66,h,.83,'strap')
        shape(x,y,-2.99,w,h,1.25,'bag',.19,key,profile=[(0,1),(.94,1),(1,.89)])
        shape(x,y+.06,-3.68,w*.95,.48,.24,'strap')
        if key!='medic': shape(x,y+.41,-3.81,.42,.7,.18,'belt')
    for x in [[-2.18,-.72,.72,2.18],[-2.57,2.57],[-2.28,2.28],[-1.78,0,1.78]][kit]:
        pouch(x,6.26,1.29 if kit!=3 else 1.55,3.24 if kit!=2 else 2.63,'mag' if kit==0 else 'bag')
    if kit==1: pouch(0,5.95,3.47,3.45,'medic')
    if kit==2: shape(0,-.18,0,7.36,1.83,6.16,'scarf',.28)
    if kit==3: pouch(0,9.58,3.91,1.92,'bag')
    depth=[1.95,2.67,2.28,3.45][kit]
    shape(0,1.06,1.81+depth/2,6.19,8.77,depth,'fabric',.18,back='pack')
    shape(0,2.23,1.84+depth,5.83,1.36,.64,'strap')
    shape(0,6.13,1.91+depth,4.95,3.12,1.18,'bag',back='medic' if kit==1 else 'bag')
    for s in [-1,1]: shape(s*1.77,1.76,2.2+depth,.43,4.56,.28,'belt')
    shape(-2.15,2.26,-2.98,1.17,2.46,.84,'black',front='radio')
    for j in range(6):
        shape(-2.15+.115*j,2.31-.34*j,-2.99,.2,.42,.21,'black',lean=-.115)
    if kit==3:
        shape(3.05,1.51,4.38,1.12,3.31,1.01,'black')
        shape(3.42,-3.61,4.38,.24,6,.26,'black')
    for s in [-1,1]:
        bone=2 if s<0 else 3
        x=s*.97
        shape(x,-2,0,3.58,9.55,3.78,'fabric',.19,profile=[(0,.79),(.1,1),(.55,.98),(.97,.88),(1,.9)])
        shape(x+s*1.65,-.69,0,.64,2.95,2.83,'cloth')
        # Wrap below the sleeve pocket. White piping separates the unit from personal standing.
        shape(x,2.34,0,3.88,1.76,4.09,'unit' if s<0 else 'standing',.18)
        for y in (2.27,4.05):
            shape(x,y,0,3.95,.14,4.16,'piping' if s<0 else 'black',.18)
        shape(x,6.35,0,3.58,1.03,3.71,'strap')
        shape(x,7.31,0,3.39,2.71,3.52,'glove',.21,profile=[(0,1),(.8,.97),(1,.82)])
        bone+=2
        shape(0,0,0,3.68,10,3.83,'cloth',.17,profile=[(0,1),(.55,.96),(1,.84)])
        shape(0,5.04,0,3.66,.72,4,'belt')
        shape(0,4.36,-1.93,2.86,2.83,.91,'pad',.23)
        shape(0,9,-.25,3.62,2.98,4.42,'boot',.16,profile=[(0,.86),(.59,.9),(.73,1),(1,1)])
        shape(0,11.52,-.27,3.73,.47,4.55,'black')
    return parts

if __name__=='__main__':
    with gzip.GzipFile(root/'soldier.mesh.gz','wb',mtime=0) as f:
        for i in range(4):
            atlas=art.crop((384*i,0,384*i+384,1024))
            atlas.paste('white',(0,0,8,8))
            atlas.save(dest/f'field_{i}.png')
            for part in bake(i):
                f.write(struct.pack('>H',len(part)))
                for shade,vertices in part:
                    f.write(bytes([shade]))
                    for v in vertices: f.write(struct.pack('>5f',*v))
