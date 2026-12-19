"""Build REMMY V8 cosmetic game meshes for NeoForge 1.21.1. Input is V8 refinement candidate ZIP."""
import sys,zipfile,json,io,random
import numpy as np
from math import *
from PIL import Image
from collections import defaultdict
from scipy.interpolate import PchipInterpolator
src=zipfile.ZipFile(sys.argv[1])
out=zipfile.ZipFile(sys.argv[2],'w',8)
root='assets/rmodded/'
base=root+'models/item/'
palette=dict(iron='41454a',black='272a2c',rubber='1c201f',steel='6a6d6b',nickel='b5b7b4',wood='a36a38',walnut='704020',olive='596047',sand='9d8d6e',gold='aa8543',copper='a36842',red='cf4933',mint='a4d2b9',blue='182c31',rim='757a7b',ink='151819')
colors={k:np.array(list(bytes.fromhex(v))) for k,v in palette.items()}
rng=np.random.default_rng(808)
atlas=np.zeros((1024,1024,3))
Y,X=np.mgrid[:64,:64]
for i,(m,c) in enumerate(colors.items()):
 base=rng.normal(0,1.05,X.shape)
 if m in ['wood','walnut']:
  base+=5*np.sin(1.22*Y+1.8*np.sin(X*.065+Y*.12))+3*np.sin(Y*.31+X*.045)+2*np.sin(Y*2.5+np.sin(X*.17))
  base+=2*np.cos(X*.11+Y*.04)
 elif m=='olive':
  base+=1.5*np.cos(Y*2.1)*np.cos(X*2.1)+2*np.sin(X*.07+Y*.1)
 elif m=='rubber':
  base+=rng.normal(0,1.4,X.shape)+1*np.cos(Y*2.9)*np.cos(X*2.9)
 elif m in ['steel','iron','black','nickel','gold','copper','rim']:
  base+=rng.normal(0,1.5,(64,1))+3.0*np.sin(Y*.41+X*.05)+2.4*np.cos(Y*.85+X*.14)
  base+=np.where((Y%17==0)&(X>4)&(X<58),3.5,0)
  # Fine cosmetic surface marks only.
  base+=np.where((Y==17)&(X>8)&(X<38),2.5,0)+np.where((Y==47)&(X>42),3,0)
 elif m=='blue':
  base+=19*np.exp(-((X+Y*.72-51)/8)**2)+7*np.sin(Y/17)-10*((X/32-1)**2+(Y/32-1)**2)
 for level in range(16):
  atlas[64*i:64*i+64,64*level:64*level+64]=c*(.61+.059*level)+base[...,None]
buf=io.BytesIO()
Image.fromarray(atlas.clip(0,255).astype('uint8')).save(buf,'PNG')
out.writestr(root+'textures/item/remmy/field.png',buf.getvalue())
base=root+'models/item/'
out.writestr(base+'field.mtl','newmtl field\nKa 0 0 0\nKd 1 1 1\nmap_Kd rmodded:item/remmy/field\n')
F=[]
def face(points,m,shine=0):
 p=np.array(points,float)
 n=np.cross(p[1]-p[0],p[2]-p[0])
 assert np.linalg.norm(n)>1e-8
 n/=np.linalg.norm(n)
 level=max(0,min(15,round(7+2.7*n[1]+.85*abs(n[2])+shine)))
 F.append((p,m,level))
def sweep(stations,m,n=18,axis=0,offset=0,flat=False):
 # Stations are art-space axial position, height, vertical and transverse radii.
 # More segments on major visible surfaces, with rounded rectangular sections.
 if flat and n>=10: n=24
 elif not flat and n>=16: n=32
 rings=[]
 for a,h,r,w in stations:
  ring=[]
  for j in range(n):
   t=(j+.5)*2*pi/n
   y,z=cos(t),sin(t)
   if flat:y,z=[copysign(abs(k)**.63,k) for k in (y,z)]
   ring.append([(a,h+y*r,offset+z*w),(h+y*r,a,offset-z*w),(offset-z*w,h+y*r,a)][axis])
  rings.append(np.array(ring))
 span=max(1e-9,stations[-1][0]-stations[0][0])
 for i,(A,B) in enumerate(zip(rings,rings[1:])):
  sa=(stations[i][0]-stations[0][0])/span
  sb=(stations[i+1][0]-stations[0][0])/span
  for j in range(n):
   k=(j+1)%n
   face([A[j],A[k],B[k],B[j]],m,0)
   F[-1]=(*F[-1],[(sa,j/n),(sa,(j+1)/n),(sb,(j+1)/n),(sb,j/n)])
 for A,rev in [(rings[0],True),(rings[-1],False)]:
  for j in range(1,n-1):
   p=[A[0],A[j],A[j+1]]
   p=p[::-1] if rev else p
   face(p,m)
   frame=A[:,[[2,1],[0,2],[0,1]][axis]]
   uv=(np.array(p)[:,[[2,1],[0,2],[0,1]][axis]]-frame.min(0))/np.ptp(frame,axis=0)
   F[-1]=(*F[-1],uv)
def tube(a,b,h,r,m='iron',z=0,n=18,axis=0):
 sweep([(a,h,r,r),(b,h,r,r)],m,n,axis,z)
def block(a,b,y,h,w,m='black',z=0):
 # eight-sided chamfered section
 r,hwidth=h/2,w/2
 # Small inset end rings soften the long edge without changing the overall footprint.
 d=min((b-a)*.20,r*.22,hwidth*.22,.10)
 inset=min(r,hwidth)*.11
 if b-a>.18 and min(r,hwidth)>.12:
  sweep([(a,y,r-inset,hwidth-inset),(a+d,y,r,hwidth),(b-d,y,r,hwidth),(b,y,r-inset,hwidth-inset)],m,16,0,z,True)
 else:sweep([(a,y,r,hwidth),(b,y,r,hwidth)],m,12,0,z,True)
def stock(st,m='black',z=0):
 # Smooth only broad, nonfunctional outer silhouettes. Maintain the endpoints.
 a=np.array(st,float)
 if len(a)>=4 and np.all(np.diff(a[:,0])>0):
  xs=np.unique(np.concatenate([np.linspace(a[i,0],a[i+1,0],5) for i in range(len(a)-1)]))
  q=PchipInterpolator(a[:,0],a[:,1:],axis=0)(xs)
  st=[(x,*r) for x,r in zip(xs,q)]
 sweep(st,m,20,0,z,True)
def rod(x,y,u,v,r,m='iron',z=0):
 if abs(u-x)>=abs(v-y):sweep(sorted([(x,y,r,r),(u,v,r,r)]),m,8,0,z)
 else:sweep(sorted([(y,x,r,r),(v,u,r,r)]),m,8,1,z)
def pin(x,y,w,r=.13,m='steel'):
 tube(-w,w,y,r,m,x,8,2)
def groove(a,b,y,w,num,m='rubber',h=.26):
 for u in np.linspace(a,b,num):block(u,u+.095,y,h,w,m)
def grip(x,y,h,lean,m='rubber',w=1.35):
 sweep([(y-h,x-lean,.97,w*.51),(y-h+.25,x-lean,.99,w*.53),(y-.55,x,.79,w*.48),(y,x+.05,.91,w*.51)],m,12,1,0,True)
 for j in range(4):
  f=.26+.16*j
  block(x-lean*f-.6,x-lean*f+.55,y-h*f,.085,w*1.04,'iron' if m=='rubber' else 'walnut')
def trigger(x,y):
 rod(x,y-1.22,x+2.2,y-1.22,.115)
 rod(x+2.2,y-1.22,x+2.36,y,.12)
 rod(x+.96,y,x+.73,y-.8,.115,'steel')
def optic(a,b,y,r=1):
 start=len(F)
 for u in [a+2.5,b-3.4]:
  block(u-.36,u+.36,y-.97,1.26,1.13,'iron')
  tube(u-.32,u+.32,y,.68*r,'iron')
  pin(u,y-.73,.63,.14)
 sweep([(a,y,.88*r,.88*r),(a+1.25,y,.88*r,.88*r),(a+1.65,y,.80*r,.80*r),(a+2.02,y,.61*r,.61*r),(a+2.36,y,.49*r,.49*r),(b-3,y,.49*r,.49*r),(b-2.65,y,.58*r,.58*r),(b-2.25,y,.79*r,.79*r),(b-1.75,y,r,r),(b-.18,y,r,r),(b,y,.94*r,.94*r)],'black',20)
 for u in [a,a+.28,b-.36]:tube(u,u+.14,y,(.93 if u<b-1 else 1.06)*r,'rubber',n=20)
 tube(a-.035,a,y,.73*r,'blue',n=24)
 tube(b,b+.03,y,.87*r,'blue',n=20)
 q=(a+b)/2
 tube(y+.24,y+1.13,q,.48,'iron',axis=1)
 tube(y+.94,y+1.18,q,.51,'rubber',axis=1)
 pin(q,y,1,.42,'iron')
 for j in range(7):
  t=2*pi*j/7
  block(q+.47*cos(t)-.034,q+.47*cos(t)+.034,y+1.1,.16,.075,'steel',.47*sin(t))
 block(q-.05,q+.05,y+1.2,.05,.74,'nickel')
 # Slimmer visual silhouette around the existing rail attachment.
 pivot=np.array([(a+b)/2,1.55,0])
 for i in range(start,len(F)):
  pts,m,l,*uv=F[i];F[i]=(pivot+(pts-pivot)*np.array([.83,.75,.71]),m,l,*uv)
def muzzle(x,y=0,r=.46):
 tube(x-1.25,x,y,r,'iron')
 tube(x-.12,x+.02,y,r*1.04,'steel')
 tube(x+.02,x+.05,y,r*.68,'ink')
 for j in range(3):block(x-1.1+j*.27,x-.96+j*.27,y,.23,2*r+.02,'ink')
def bipod(x,y):
 start=len(F)
 for z in [-.76,.76]:
  rod(x,y,x-6,y-.9,.18,'iron',z)
  rod(x-6,y-.9,x-7,y-1.04,.22,'black',z)
  block(x-7.3,x-6.8,y-1.04,.68,.37,'rubber',z)
 pivot=np.array([x,y,0])
 for i in range(start,len(F)):
  pts,m,l,*uv=F[i];F[i]=(pivot+(pts-pivot)*np.array([.64,.70,.78]),m,l,*uv)
def detail(a,b,y,z):
 # recessed port, sliding bolt and bright witness edge
 block(a,b,y,.45,.08,'ink',z)
 block(a+.24,b-.38,y+.03,.28,.1,'steel',z)
 block(a+.15,b-.08,y+.25,.055,.11,'rim',z)
 for u in np.linspace(a+.30,b-.48,4):
  pin(u,y-.20,.11,.075,'steel')
def pistol(name):
 de=name=='desert_eagle'
 h=name=='harrier'
 c='nickel' if de else 'iron' if h else 'black'
 b=6.6 if de else 4.9 if h else 4.25
 grip(-2.4,-.48,4.95 if de else 4.3,1.22,'walnut' if h else 'rubber',1.83)
 trigger(-1.95,-.66)
 stock([(-4.7,-.39,.29,.81),(-3,-.55,.61,.93),(0,-.5,.48,.9),(b-.28,-.54,.36,.83)],'steel' if de else 'black')
 if de:
  stock([(-4.35,.51,.62,.80),(-3.9,.62,.82,.89),(-.7,.62,.82,.91),(.25,.74,.96,1.02),(1.65,.75,.96,1.01),(b-.7,.75,.90,.97),(b,.65,.69,.78)],c)
 elif h:
  stock([(-4.35,.55,.49,.63),(-3.9,.62,.64,.69),(-.1,.62,.66,.70),(.9,.61,.64,.68),(b-.30,.61,.60,.64),(b,.55,.51,.55)],c)
 else:
  stock([(-4.35,.54,.72,.84),(-4.15,.62,.81,.89),(.5,.62,.83,.91),(b-.22,.61,.79,.88),(b,.55,.71,.80)],c)
 if de:
  stock([(-.1,1.4,.21,.62),(b,1.38,.17,.5)],'steel')
  groove(1,b-.7,1.56,.99,8,'iron',.08)
 if h:
  # Follow the grip's sloped outline instead of adding a rectangular floating panel.
  for z in (-.79,.79):
   sweep([(-4.38,-3.48,.68,.12),(-3.89,-3.31,.72,.12),(-1.28,-2.64,.70,.12)],'walnut',12,1,z,True)
 tube(b,b+.09,.67,.51,'steel')
 tube(b+.09,b+.12,.67,.35,'ink')
 for side in [-1,1]:
  for j in range(7):rod(-4+j*.22,.07,-3.8+j*.22,1.21,.049,'iron' if not de else 'steel',side*.91)
  block(-4.21,-3.65,1.61,.4,.38,'black',side*.53)
  block(-4.22,-4.20,1.65,.14,.13,'mint',side*.53)
 block(b-.68,b-.26,1.59,.4,.2,'black')
 block(b-.7,b-.68,1.67,.14,.13,'red')
 block(-1.55,.34,1.44,.055,1.08,'steel')
 block(-1.55,.34,.98,.72,.06,'steel',.91)
 pin(-2.07,-.46,.987,.14)
 block(-2.87,-1.36,-.15,.18,1.96,'iron')
 pin(-3.81,.47,.935,.16,'steel')
 if de:
  for z in [-.93,.93]:
   rod(-3.7,.91,-2.88,.67,.115,'iron',z)
 if not de:groove(.77,b-.8,-.86,1.55,5,'rubber',.16)
def sight_arc(x,y,span,height,m='iron'):
 # Decorative open sight silhouette modelled as a curved outline, not a solid cube.
 # All values are arbitrary game-art space.
 for side in (-1,1):
  points=[(y-height*.40,span*.67),(y-height*.05,span*.72),
          (y+height*.25,span*.64),(y+height*.43,span*.46)]
  for (a,z),(b,q) in zip(points,points[1:]):
   rings=[]
   for yy,zz in [(a,z),(b,q)]:
    rings.append([(x+.11*cos(t),yy+.10*sin(t),side*zz) for t in np.linspace(0,2*pi,13)[:-1]])
   # sweep directly between outlines; orient cross section perpendicular to side silhouette
   A,B=[np.asarray(r) for r in rings]
   for j in range(12):
    k=(j+1)%12
    face([A[j],A[k],B[k],B[j]],m)
def kalash(short):
 b=9.6 if short else 14.6
 if short:
  for y in (-2.4,.22):rod(-12,y,-5,-.32,.22,'iron')
  rod(-12,-2.63,-12,.41,.32,'rubber')
 else:
  stock([(-13,-1.23,1.65,.86),(-12.7,-1.24,1.71,.91),(-11.6,-1.13,1.61,.93),(-10.1,-.90,1.29,.88),(-8.8,-.61,1.00,.78),(-7.5,-.41,.76,.70),(-6.5,-.32,.65,.71),(-5,-.32,.71,.81)],'wood')
  block(-13.4,-13,-1.1,3.7,1.96,'rubber')
 block(-5.3,3,-.39,1.82,1.74,'iron')
 tube(-5.14,3,.43,.76,'black')
 grip(-4,-1.23,3.56,.91,'walnut')
 trigger(-3.62,-1.27)
 sweep([(-6.35,4.00,1.19,.58),(-6.17,3.98,1.30,.63),(-5.65,3.53,1.32,.64),(-4.95,3.04,1.34,.65),(-4.2,2.60,1.36,.65),(-3.45,2.23,1.37,.66),(-2.65,2.02,1.39,.67),(-1.75,1.95,1.39,.67),(-1,1.92,1.38,.68)],'black',20,1,0,True)
 for z in [-.68,.68]:
  for k in [-.85,-.25,.35,.95]:
   for x,y,u,v in [(1.93,-1.7,2.02,-2.65),(2.02,-2.65,2.23,-3.45),(2.23,-3.45,2.60,-4.2),(2.60,-4.2,3.04,-4.95),(3.04,-4.95,3.53,-5.65),(3.53,-5.65,3.91,-6.15)]:rod(x+k,y,u+k,v,.06,'iron',z)
 tube(2,b,0,.32)
 end=b-2.3 if short else 8.9
 stock([(3,-.35,.57,.72),(3.38,-.37,.69,.88),(4.07,-.42,.81,.99),(5.05,-.42,.82,1.02),(end-.55,-.28,.66,.81),(end,-.18,.55,.72)],'walnut' if short else 'wood')
 stock([(3,.69,.38,.55),(3.4,.72,.49,.65),(4.5,.76,.52,.71),(end-.3,.75,.47,.62),(end+.35,.70,.33,.49)],'wood')
 for k in [3,end]:block(k,k+.25,.03,2,1.79,'black')
 tube(end,b-1.6,.65,.27,'iron')
 rod(b-1.7,.73,b-1.25,0,.29)
 rod(b-1.4,0,b-1.4,1.60,.14)
 sight_arc(b-1.4,1.44,.60,1.20,'black')
 muzzle(b)
 block(1.7,3.3,1.23,.39,.76)
 for i in (-4.7,-4.25,-1.5,2.47):pin(i,-.43,.915)
 rod(-3.58,.1,1.41,-.49,.104,'steel',.91)
 detail(-2.6,1.94,.17,-.87)
 for z in [-.39,.39]:rod(2.11,1.42,2.21,1.68,.1,'black',z)
 tube(.5,1.53,.58,.16,'steel',-.8)
def machine(saw):
 if saw:
  stock([(-13,-.91,1.51,.88),(-12.55,-.91,1.65,.93),(-11.3,-.83,1.55,.92),(-10,-.59,1.18,.83),(-8,-.12,.73,.71),(-6.35,-.02,.76,.78),(-5,0,.88,.88)],'rubber')
 else:
  stock([(-13,-1.04,1.76,.95),(-12.55,-.99,1.81,.99),(-11.2,-.89,1.66,.95),(-10.0,-.68,1.36,.89),(-8.8,-.40,1.08,.81),(-6.4,-.12,.90,.78),(-5,0,.89,.83)],'black')
 block(-13.47,-13,-.91,3.38,2.05,'black')
 if saw:
  stock([(-5.3,-.14,1.25,1.08),(-4.7,-.14,1.31,1.16),(1.5,-.12,1.32,1.15),(4.46,-.14,1.24,1.03)],'iron')
 else:
  stock([(-5.3,-.14,1.10,1.04),(-4.65,-.13,1.29,1.20),(1.0,-.15,1.26,1.17),(4.46,-.16,.92,.92)],'black')
 block(-5.25,4.25,1.31,.47,2.07)
 if saw:groove(-3.4,3.6,1.62,1.61,19,'steel',.16)
 else:tube(-4.5,4,1.22,.79,'black')
 grip(-4,-1.39,3.28,.69)
 trigger(-3.54,-1.37)
 stock([(-.72,-3.24,1.71,1.72),(-.40,-3.30,1.99,2.01),(1.5,-3.28,2.01,2.03),(3.45,-3.28,1.99,2.00),(3.87,-3.23,1.68,1.70)],'olive' if saw else 'sand',-.72)
 for h in [-5.32,-1.45]:block(-.84,3.97,h,.23,4.4,'black',-.72)
 for j in range(9):
  z=-1.04-.289*j
  h=1.11-j*j*.037
  tube(.24,2.43,h,.17,'gold',z,8)
  tube(.75,1.18,h,.187,'black',z,8)
  sweep([(2.43,h,.129,.129),(2.94,h,.025,.025)],'copper',8,0,z)
 tube(4,14,0,.39)
 tube(4,12,-.83,.32,'black')
 stock([(4.4,-.39,.73,.87),(4.8,-.39,.86,.99),(8.9,-.39,.83,.95),(9.61,-.39,.69,.80)],'black' if saw else 'iron')
 if saw:
  groove(4.6,9.38,.5,1.93,12,'iron',.31)
 else:
  for side in (-1,1):
   for u in np.linspace(5.0,8.8,7):block(u,u+.40,.08,.23,.075,'ink',side*.96)
  groove(4.8,9.1,.45,1.71,9,'black',.19)
 detail(-3.49,.22,.36,1.18)
 block(-4.65,-3.9,1.86,.15,1.12,'iron')
 for z in (-.86,.86):
  for k in range(3):block(-4.11+k*.27,-3.96+k*.27,1.52,.15,.12,'rim',z)
 rod(4,.72,4.52,2.92,.19,'steel',.86)
 tube(1.32,4.57,2.88,.31,'rubber',.86)
 sight_arc(-4.60,2.06,.62,.85,'black')
 for k in [-4,-2,0,2,4]:pin(k,-.43,1.23)
 rod(12,0,12,1.99,.17)
 bipod(11.83,-.87)
 muzzle(14,0,.56)
def modern(ump):
 end=9 if ump else 14
 if ump:
  for h,v in [(.54,.32),(-2.3,-.91)]:rod(-10.8,h,-4.7,v,.36,'black')
  block(-11.36,-10.6,-1,3.8,1.57,'rubber')
  pin(-4.83,0,1.03,.38)
  stock([(-5,.18,.91,.84),(-4.65,.18,.99,.93),(2.6,.18,.99,.93),(5.95,.18,.88,.80),(6.5,.18,.67,.71)],'black')
  block(-4.4,3.4,-.84,1.13,1.72,'iron')
  for z in (-.94,.94):
   for u in np.linspace(3.5,5.7,4):block(u,u+.35,.3,.22,.07,'ink',z)
  sweep([(-6.5,2.88,.91,.68),(-1,2.27,.91,.66)],'rubber',8,1,0,True)
  for h in (-6.33,-5.99):block(1.89,3.91,h,.2,1.5,'iron')
  groove(-3.3,4.96,1.28,1.26,18,'iron',.22)
  for k in (5.9,-4.08):
   block(k-.29,k+.29,1.53,.40,.67)
   for z in (-.29,.29):block(k-.28,k+.28,1.95,.48,.14,'iron',z)
  block(-1.7,1.33,.61,.4,.1,'rubber',-.93)
  tube(6.5,9,.34,.41)
  muzzle(9,.34,.53)
 else:
  stock([(-13,-.67,1.59,.82),(-12.7,-.61,1.67,.91),(-11.8,-.52,1.59,.89),(-9.75,-.22,1.31,.80),(-7.3,.14,.90,.69),(-6,.18,.84,.75),(-5,.18,.84,.75)],'rubber')
  block(-13.44,-13,-.67,3.55,1.9)
  block(-5.22,3,-.44,1.96,1.71,'iron')
  tube(-5.18,3,.42,.85,'black')
  tube(3,14,.39,.29)
  stock([(3,.36,1.12,1.08),(3.38,.36,1.16,1.12),(4.7,.36,1.10,1.06),(7.5,.38,.91,.91),(9.6,.38,.75,.78),(10,.38,.71,.75)],'rubber')
  for j in range(14):tube(3.24+j*.48,3.4+j*.48,.37,1.19-.03*j,'black')
  rod(10,.41,10.46,2.41,.16)
  rod(11.47,.37,10.46,2.41,.16)
  block(10.37,10.53,2.47,.37,.23)
  sight_arc(10.46,2.25,.61,1.18,'black')
  rod(-4.55,1,-4.64,2.47,.33)
  rod(.77,1,1.54,2.42,.29)
  block(-4.91,1.81,2.30,.26,.82)
  for z in (-.32,.32):block(-4.64,-3.89,2.77,.48,.18,'iron',z)
  sweep([(-5.89,2.88,1.33,.62),(-4.42,2.24,1.32,.64),(-2.1,1.81,1.34,.65),(-1,1.81,1.34,.65)],'steel',8,1,0,True)
  for z in [-.65,.65]:
   for u in (-.87,-.31,.31,.87):rod(1.83+u,-2.14,2.75+u,-5.43,.065,'iron',z)
  block(.33,3.17,-1.36,1.52,1.76)
  muzzle(14,.39)
 if not ump:
  detail(-3.18,.33,.26,.87)
  block(-5.76,-4.9,1.01,.21,2.14,'steel')
  pin(-4.08,2.56,.76,.29,'iron')
  
 grip(-3.07,-1.21,3.39,1.21)
 trigger(-2.91,-1.36)
 for k in [-4,-2.59,1.21,2.64]:pin(k,-.49,.94)
def marksman(name):
 m14=name=='m14'
 long=name=='longwatch'
 if m14:
  stock([(-14,-1.43,1.76,.88),(-10,-1.06,1.47,.9),(-8,-.55,.69,.71),(-5,-.59,.85,.86),(1,-.72,.83,1),(9,-.46,.55,.76)],'olive')
  block(-14.49,-14,-1.44,3.67,1.91,'rubber')
  stock([(-13.5,.30,.30,.70),(-13.2,.38,.44,.83),(-9.65,.38,.44,.83),(-9.15,.29,.30,.68)],'rubber')
  grip(-6.3,-.92,2.94,.63,'olive')
  stock([(.5,.1,.60,.62),(1,.15,.69,.73),(8.5,.1,.62,.64),(9,.08,.51,.52)],'walnut')
  tube(7,13,-.53,.26)
  block(12.57,13.18,.51,2.21,.54,'black')
  for x in (1,8.7):block(x,x+.32,-.16,1.96,1.63)
  trigger(-5.98,-1.23)
 elif long:
  block(-14,-13,-1.32,4.24,1.74,'rubber')
  for y in [.12,-2.34]:rod(-13,y,-7.01,y*.41,.45,'iron')
  block(-12.7,-8.1,.63,1.22,1.63,'black')
  stock([(-7.71,-.22,1.08,.95),(-7.2,-.22,1.145,1.055),(2.8,-.22,1.145,1.055),(6.35,-.13,.85,.86),(6.88,-.13,.73,.76)],'black')
  grip(-6.36,-1.33,3.55,.86)
  trigger(-6.31,-1.28)
  for z in [-1.08,1.08]:
   for j in range(6):
    block(1.3+j*.91,1.87+j*.91,-.12,.47,.055,'ink',z)
    block(1.30+j*.91,1.86+j*.91,-.40,.055,.058,'rim',z)
  bipod(6.8,-1.14)
  block(14.42,16.5,0,1.63,1.87,'iron')
  for j in range(3):block(14.68+j*.55,14.95+j*.55,0,.81,1.94,'ink')
 else:
  stock([(-13,-1.02,1.67,.94),(-12.6,-.95,1.72,.99),(-11,-.89,1.65,.99),(-9.7,-.55,1.23,.89),(-8.5,-.18,.84,.79),(-7.0,-.22,.76,.80),(-5.8,-.38,.96,.94),(-1,-.45,.97,1),(7.7,-.42,.66,.83),(8.8,-.41,.47,.67)],'olive')
  block(-13.52,-13,-1,3.62,2.03,'rubber')
  stock([(-12.2,.46,.35,.68),(-11.8,.58,.50,.85),(-8.9,.61,.50,.85),(-8.25,.44,.32,.62)],'olive')
  grip(-6.08,-.75,3.32,.41,'olive')
  trigger(-6.02,-1.25)
  stock([(-10.9,-2.20,.41,.60),(-10.15,-2.77,.48,.67),(-9.35,-3.21,.52,.69),(-8.6,-3.44,.54,.72),(-7.8,-3.48,.53,.73),(-7.0,-3.28,.49,.68),(-6.4,-3.03,.43,.62)],'olive')
  bipod(8,-.85)
  pin(-4.4,.52,1.61,.16)
  rod(-4.4,.48,-4.73,-.69,.18,'steel',1.55)
  pin(-4.73,-.68,1.87,.34,'black')
 detail(-4.86,-1.01,.16,1.05 if long else .84)
 if long:
  for j in range(5):pin(-6.71+j*1.21,-.72,1.1,.11,'steel')
  for side in (-1,1):block(-13,-7.62,-.23,.22,.23,'rim',.55*side)
 tube(-6.22,2,.37,.74,'black')
 tube(1.8,15,0,.42 if long else .32,'iron')
 if not long:muzzle(15)
 block(-3.18,-.23,-2.47,3.06 if long else 2.59,1.43)
 for k in (-2.86,-2.28,-1.7,-1.12):block(k,k+.14,-2.51,2.17,1.51,'iron')
 block(-6.46,2.76,1.22,.29,1.44,'iron')
 groove(-6.42,2.56,1.41,1.46,22,'black',.19)
 optic(-8.4 if not long else -8.05,3.47 if m14 else 3.6 if long else 5.3,2.89,1.03 if m14 else 1.12 if long else 1.27)
 for k in [-5.7,-3.5,1.31]:pin(k,-.47,1.13)
 for z in (-.89,.89):
  block(-3.9,-1.9,-.25,.15,.10,'steel',z)
  pin(-2.92,-.40,1.0,.10,'black')
def historic(name):
 small=name=='flintlock'
 horn=name=='blunderbuss'
 b=5 if small else 10 if horn else 15
 a=-4 if small else -13
 if small:
  sweep([(-4.9,-4.26,.99,.83),(-4.51,-4.43,1.12,.94),(-2.3,-3.85,.96,.91),(-1,-2.81,1.06,.97),(0,-2.01,1.16,.93)],'walnut')
  tube(-5.12,-4.72,-4.25,.99,'gold',axis=1)
 else:
  stock([(-13,-1.72,1.46,.96),(-12.2,-1.60,1.48,.98),(-11,-1.48,1.42,.94),(-9.8,-1.18,1.17,.86),(-8.1,-.78,.84,.77),(-6,-.54,.71,.71),(-4,-.44,.91,.86)],'walnut')
  block(-13.26,-13,-1.72,3.18,1.94,'gold')
 stock([(a if small else -5,-.52,.69,.86),(0,-.67,.87,.98),(b-2,-.39,.51,.74)],'walnut')
 tube(-3.64,b,.31,.61,'gold' if horn else 'iron')
 for x in np.linspace(0,b-2,3):tube(x,x+.24,.31,.68,'gold')
 if horn:sweep([(5,.31,.62,.62),(7,.31,.74,.74),(8,.31,.97,.97),(9,.31,1.32,1.32),(9.8,.31,1.73,1.73),(10,.31,1.84,1.84),(10.3,.31,1.89,1.89)],'gold',24)
 tube(b+(.3 if horn else 0),b+.34,.31,1.63 if horn else .48,'ink')
 trigger(-2.8,-1.16)
 pin(-2,.06,1.04,.47,'gold')
 rod(-2,.04,-2.45,1.52,.2,'iron',-.73)
 block(-2.86,-1.65,1.56,.34,.46,'gold',-.73)
 rod(-1,.06,-.87,1.47,.18,'steel',-.73)
def rocket():
 tube(-14,10,0,.83,'olive')
 sweep([(-16,0,1.65,1.65),(-15.6,0,1.69,1.69),(-12,0,.85,.85)],'iron')
 sweep([(-11,0,.91,.91),(-10.65,0,1,1),(-3.35,0,1,1),(-3,0,.91,.91)],'walnut',24)
 grip(-.78,-.74,3.91,.75)
 grip(4,-.67,3.51,.24)
 trigger(-.51,-.91)
 for x in [-11,-3,2,8]:tube(x,x+.36,0,1.09,'black')
 sweep([(8,0,.66,.66),(10,0,1.53,1.53),(11,0,1.58,1.58),(16,0,.21,.21)],'olive',16)
 rod(4,0,4,2.48,.13)
def ammo(i):
 r=[1.19,1,1.25,1.38][i]
 a=[-4,-4.9,-6,-5][i]
 b=[1.12,1.63,2.49,.35][i]
 def lathe(rows,m):sweep([(x,0,r*w,r*w) for x,w in rows],m,20)
 lathe([(a,1),(a+.26,1),(a+.34,.84),(a+.54,.84),(a+.64,1),(b-.5,.96),(b,.71 if i else .96)],'nickel' if i==3 else 'gold')
 lathe([(b,.71 if i else .96),(b+.59,.71 if i else .96)],'gold')
 lathe([(b+.59,.68 if i else .91),(b+1.6,.59 if i else .79),(b+(4 if i else 2.36),.17)],'copper' if i!=3 else 'iron')
 tube(a-.09,a,0,r*.43,'steel',n=16)
 tube(a+.66,a+.87,0,r*1.013,['black','olive','red','blue'][i],n=16)
def bowie():
 # Use the original handle anchor and side grip. Local axes are -Z, Y, X.
 sweep([(-8.05,0,.89,.64),(-7.65,0,1,.72),(-5.3,0,.85,.61),(-3.25,0,.93,.65),(-2.98,0,.89,.6)],'walnut',16,1)
 tube(-8.25,-7.98,0,.91,'iron',axis=1)
 for y in (-7.31,-5.48,-3.63):pin(0,y,.74,.13,'gold')
 block(-2.16,2.16,-2.87,.48,1.32,'gold')
 # Continuous bevel and concave clip. Each cross section contracts toward the point.
 rings=[]
 for y,edge,spine,w in [(-2.7,1.75,-1.45,.2),(1.9,1.75,-1.45,.2),(3.1,1.72,-1.45,.19),
        (4.1,1.66,-.98,.18),(5.2,1.51,-.60,.16),(6.1,1.29,-.36,.13),
        (6.95,.93,-.19,.096),(7.45,.59,-.12,.06),(7.92,.07,-.04,.012)]:
  mid=edge-.23*(edge-spine)
  top=spine+.13*(edge-spine)
  rings.append([(edge,y,0),(mid,y,-w),(top,y,-w),(spine,y,-w*.35),
                (spine,y,w*.35),(top,y,w),(mid,y,w)])
 for a,b in zip(rings,rings[1:]):
  for k,m in enumerate(['nickel','steel','rim','iron','rim','steel','nickel']):
   j=(k+1)%7
   face([a[k],a[j],b[j],b[k]],m)
 for k in range(1,6):face([rings[0][0],rings[0][k+1],rings[0][k]],'steel')
 for k in range(1,6):face([rings[-1][0],rings[-1][k],rings[-1][k+1]],'steel')

names='glock desert_eagle harrier flintlock ak47 ak74u m14 m16 ump45 m249 m60 musket blunderbuss longwatch sentinel rpg light_round medium_round heavy_round fleet_round bowie'.split()
def pose(r,t,s):return dict(rotation=r,translation=t,scale=[s]*3)
for i,name in enumerate(names):
 F.clear()
 if i<3:pistol(name)
 elif i in [3,11,12]:historic(name)
 elif i in [4,5]:kalash(i==5)
 elif i in [6,13,14]:marksman(name)
 elif i in [7,8]:modern(i==8)
 elif i in [9,10]:machine(i==9)
 elif i==15:rocket()
 elif name=='bowie':bowie()
 else:ammo(i-16)
 V={};T={};lines=[]
 scale=.77 if 4<=i<16 else .97
 for points,m,l,*tex in F:
  indices=[]
  for (u,y,w),(s,t) in zip(points,tex[0] if tex else [(0,0),(0,1),(1,1),(1,0)]):
   xyz=(.5+w*scale/16,.5+(y*scale+.4)/16,.5-u*scale/16)
   uv=((64*l+2+s*59)/1024,(64*list(colors).index(m)+2+t*59)/1024)
   indices.append('%d/%d'%(V.setdefault(xyz,len(V)+1),T.setdefault(uv,len(T)+1)))
  lines.append('f '+' '.join(indices))
 obj=['mtllib field.mtl']+['v %.6f %.6f %.6f'%p for p in V]+['vt %.6f %.6f'%p for p in T]+['g body','usemtl field']+lines
 out.writestr(base+name+'.obj','\n'.join(obj)+'\n')
 print(name,len(F))
 size=min(1.4, .93/(max(x[2] for x in V)-min(x[2] for x in V)))
 d=dict(gui=pose([11,-77,0] if i<16 else [0,-90,41],[0,1,0],size),ground=pose([0,0,0],[0,3,0],.55),fixed=pose([0,90,0],[0,0,0],size))
 for hand in ('right','left'):
  d['firstperson_'+hand+'hand']=pose([0,0,0],[-2.65,.65,-4.4],.98) if i<16 else pose([6,-77,56],[-1,1,-4],.57)
  d['thirdperson_'+hand+'hand']=pose([75,0,0],[0,3,0],.85 if i<16 else .45)
 if name=='bowie':d=json.loads(src.read(base+'bowie.json'))['display']
 data=dict(loader='neoforge:obj',model='rmodded:models/item/'+name+'.obj',automatic_culling=False,emissive_ambient=False,shade_quads=True,textures={'particle':'rmodded:item/remmy/field','field':'rmodded:item/remmy/field'},display=d)
 out.writestr(base+name+'.json',json.dumps(data))
for path in src.namelist():
 if path not in out.namelist() and path!='pack.mcmeta':out.writestr(path,src.read(path))
out.writestr('pack.mcmeta',json.dumps({'pack':{'pack_format':34,'description':'REMMY V8 sculpt pass  /  Field Armory  •  NeoForge 1.21.1'}}))
out.close()
