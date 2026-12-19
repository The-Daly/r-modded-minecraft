"""Orthographic clay previews of the generated attached-part geometry, not in-game screenshots."""
from boss_sculpt_v2 import DATA, PALETTES
from boss_sculpt import color
from PIL import Image, ImageDraw, ImageFont
import numpy as np, math, pathlib
FONTS='/usr/share/fonts/truetype/dejavu/'
font=lambda s,b=False:ImageFont.truetype(FONTS+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),s)
# Coordinates use model-space Y down and front -Z.
base=[('head',(0,-3.8,0),(6.5,7.6,6.6),4),('body',(0,6,0),(8,12,4),0),('right_arm',(-5,7,0),(4,12,4),0),('left_arm',(5,7,0),(4,12,4),0),('right_leg',(-1.9,18,0),(4,12,4),5),('left_leg',(1.9,18,0),(4,12,4),5)]
piv={'head':(0,0,0),'body':(0,0,0),'right_arm':(-5,2,0),'left_arm':(5,2,0),'right_leg':(-1.9,12,0),'left_leg':(1.9,12,0)}
faces=[(0,1,3,2),(4,6,7,5),(0,4,5,1),(2,3,7,6),(0,2,6,4),(1,5,7,3)]
vertices=np.array([(-1,-1,-1),(-1,-1,1),(-1,1,-1),(-1,1,1),(1,-1,-1),(1,-1,1),(1,1,-1),(1,1,1)],float)
def rot(a):
 x,y,z=np.radians(a);cx,sx=np.cos(x),np.sin(x);cy,sy=np.cos(y),np.sin(y);cz,sz=np.cos(z),np.sin(z);return np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
def build(n):
 boxes=[]; pp=dict(piv)
 if n=='broodmother':
  pp={'head':(0,15,-3),'body0':(0,15,0),'body1':(0,15,9)}
  for p,c,s,m in [('head',(0,15,-7),(8,8,8),0),('body0',(0,15,0),(6,6,6),0),('body1',(0,15,9),(10,8,12),0)]:boxes.append((p,np.array(c),s,(0,0,0),m))
  for side,sgn in [('right',-1),('left',1)]:
   for i,(seg,z) in enumerate(zip(('hind','middle_hind','middle_front','front'),(2,1,0,-1))):
    p=side+'_'+seg+'_leg';point=np.array((sgn*4,15,z));pp[p]=point;boxes.append((p,point+np.array((sgn*7,0,0)),(16,2,2),(0,0,0),5))
 else:
  for p,c,s,m in base:boxes.append((p,np.array(c),s,(0,0,0),m))
 for p,k,c,s,r,m in DATA[n]:boxes.append((p,np.array(pp[p])+np.array(c),s,r,m))
 # Distinct natural limb pose (bind-parent transform of the entire geometry), no skin/body changes.
 result=[]
 for part,c,s,r,m in boxes:
  v=(vertices*np.array(s)/2)@rot(r).T+c
  if n=='broodmother' and part.endswith('_leg'):
   sg=-1 if part.startswith('right') else 1; idx=['hind','middle_hind','middle_front','front'].index(part.split('_',1)[1][:-4]); a=(0,sg*(36-idx*24),sg*14)
   v=(v-pp[part])@rot(a).T+pp[part]
  result.append((v,m))
 return result

def view(n,angle,box_size):
 W,H=box_size; im=Image.new('RGB',(W,H),(26,31,31));d=ImageDraw.Draw(im); allp=[]; polys=[]; camera=rot((10,angle,0)); light=np.array((-.55,-.8,-.6));light/=np.linalg.norm(light)
 for v,m in build(n):
  vs=v@camera.T; allp.append(vs)
  for face in faces:
   pts=vs[list(face)];normal=np.cross(pts[1]-pts[0],pts[2]-pts[0]);normal/=np.linalg.norm(normal); # winding faces outward
   if normal[2]>=0: continue
   lum=.40+.60*max(0,float(normal@light));rgb=tuple(np.clip(np.array(color(PALETTES[n][m]))*lum+10,0,255).astype(int));polys.append((pts[:,2].mean(),pts,rgb,m))
 points=np.concatenate(allp);mn=points[:,:2].min(0);mx=points[:,:2].max(0);sc=min((W-28)/(mx[0]-mn[0]),(H-30)/(mx[1]-mn[1]));center=(mn+mx)/2
 for _,pts,c,m in sorted(polys,key=lambda x:x[0],reverse=True):
  xy=(pts[:,:2]-center)*sc+[W/2,H/2];poly=[tuple(i) for i in xy];d.polygon(poly,fill=c)
  # Fine edge contour helps distinguish intersecting physical panels.
  d.line(poly+[poly[0]],fill=tuple(int(i*.80) for i in c),width=1)
 return im
out=Image.new('RGB',(1800,1500),(18,23,23));d=ImageDraw.Draw(out);d.text((50,28),'REMMY  /  LEGENDS & DUNGEONS',font=font(38,True),fill=(229,234,223));d.text((52,80),'V2 • Actual model geometry / front and rear three-quarter / flat material preview',font=font(24),fill=(153,172,157))
for i,n in enumerate(DATA):
 x=40+(i%3)*580;y=135+(i//3)*450;d.rounded_rectangle((x,y,x+560,y+430),radius=18,fill=(26,31,31),outline=(63,76,65),width=2);d.text((x+18,y+15),n.replace('_',' ').title(),font=font(27,True),fill=(230,234,226));d.text((x+20,y+51),f'{len(DATA[n])} attached parts • flat material preview',font=font(16),fill=(150,170,155));out.paste(view(n,16,(280,340)),(x+4,y+82));out.paste(view(n,150,(270,340)),(x+285,y+82))
import argparse
parser=argparse.ArgumentParser();parser.add_argument('--out',type=pathlib.Path,required=True);args=parser.parse_args();args.out.parent.mkdir(parents=True,exist_ok=True);out.save(args.out,quality=85)
