"""Original voxel character turntable with part rig and concept-projected material swatches.
This is a standalone visual mockup, not a Minecraft client or shipped texture pack.
"""
from PIL import Image, ImageDraw, ImageFont
import numpy as np, math
from pathlib import Path
src=Path('tools/reference/civilian_source.jpg')
if not src.exists(): src=Path(__file__).with_name('civilian_source.jpg')
art=np.asarray(Image.open(src).convert('RGB')).copy()
H,W=art.shape[:2]
names=['Farmer','Mechanic','Merchant','Medic','Scavenger','Townsperson']
# Rectangles sampled from the approved original art; front garment, hair and skin
# are separate from fabric side/back materials. Geometry is authored independently.
maps=[
 dict(face=(222,103,302,180),hair=(180,88,218,147),skin=(129,305,171,344),body=(202,189,301,332),cloth=(152,213,182,258),cuff=(136,269,183,292),pants=(192,352,223,451),boot=(180,472,226,503),belt=(218,318,294,336),detail=(229,229,257,261)),
 dict(face=(708,110,777,182),hair=(634,99,675,157),skin=(605,307,647,345),body=(685,189,777,305),cloth=(629,218,658,257),cuff=(617,261,657,286),pants=(640,410,687,460),boot=(647,475,698,503),belt=(673,299,694,317),detail=(704,309,772,399)),
 dict(face=(1154,105,1231,182),hair=(1107,93,1140,138),skin=(1052,327,1090,346),body=(1119,185,1255,352),cloth=(1083,210,1111,249),cuff=(1062,298,1104,321),pants=(1133,402,1166,460),boot=(1112,475,1161,503),belt=(1180,324,1223,336),detail=(1096,319,1157,390)),
 dict(face=(241,558,314,634),hair=(189,548,230,611),skin=(156,761,205,799),body=(226,646,318,803),cloth=(181,706,220,728),cuff=(161,733,207,751),pants=(214,835,246,925),boot=(184,952,227,984),belt=(254,756,292,777),detail=(181,663,209,699)),
 dict(face=(699,569,774,639),hair=(676,544,711,574),skin=(596,793,640,810),body=(651,653,789,810),cloth=(621,693,653,722),cuff=(600,772,642,787),pants=(644,836,693,933),boot=(636,950,682,989),belt=(708,783,749,798),detail=(702,640,776,676)),
 dict(face=(1175,558,1255,633),hair=(1132,544,1170,583),skin=(1082,789,1130,806),body=(1141,640,1263,795),cloth=(1105,680,1131,725),cuff=(1086,748,1133,776),pants=(1145,829,1177,930),boot=(1132,951,1184,991),belt=(1173,794,1249,810),detail=(1187,733,1251,780))
]
# Three palettes per profession. None preserves the approved fabric colors.
palettes=[
 [(None,None),( (55,57,57),None),((112,82,58),(65,79,91))],
 [(None,None),((80,81,82),(68,69,70)),((91,101,67),(67,76,61))],
 [(None,None),((70,89,106),(61,64,66)),((89,82,70),(79,78,65))],
 [(None,None),((83,110,111),(65,70,72)),((158,143,112),(83,91,76))],
 [(None,None),((66,69,70),(74,76,76)),((98,107,71),(71,67,59))],
 [(None,None),((54,87,130),(48,49,54)),((201,201,190),(69,106,143))]
]
labels=[
 ["Olive / denim","Black / denim","Brown / denim"],
 ["Navy / leather","Charcoal / leather","Olive / leather"],
 ["Khaki / charcoal","Blue / charcoal","Taupe / olive"],
 ["Stone / olive","Teal / charcoal","Sand / green"],
 ["Brown / gray","Charcoal / gray","Olive / brown"],
 ["Burgundy / tan","Blue / black","White tee / blue shorts"]
]
# New 128px face material: defined brow ridge, shadowed lids, shaded nose,
# skin variation and facial hair inspired by the original REMMY soldier family.
# The soldier image is a style reference, not a copied face or geometry.
F=128
face_atlas=Image.new('RGB',(6*F,F))
for i in range(6):
    tone=np.array([(183,136,99),(185,136,106),(170,120,87),(186,137,105),(160,107,74),(132,86,57)][i],float)
    hair=np.array([(66,43,28),(39,30,25),(58,44,34),(40,30,25),(48,34,26),(32,23,20)][i],float)
    rng=np.random.default_rng(1500+i)
    Y,X=np.mgrid[:F,:F]; x=X/F; y=Y/F
    def g(cx,cy,rx,ry): return np.exp(-((x-cx)/rx)**2-((y-cy)/ry)**2)
    # Subtle 3D lighting baked into the material; lit cheekbones and nose bridge.
    light=(1.00+.075*g(.5,.31,.38,.18)+.095*g(.5,.49,.11,.22)
       +.052*g(.21,.55,.19,.17)+.044*g(.78,.58,.18,.14)
       -.09*g(.5,.73,.26,.13)-.13*g(.23,.42,.13,.095)
       -.13*g(.76,.42,.13,.095)-.13*(np.abs(x-.5)*2)**2
       -.10*g(.50,.85,.5,.13)-.12*g(.5,.15,.5,.09))
    coarse=rng.normal(0,.028,(32,32)); grain=np.repeat(np.repeat(coarse,4,0),4,1)+rng.normal(0,.012,(F,F))
    skin=tone[None,None,:]*(light+grain)[:,:,None]
    flush=(g(.22,.60,.14,.12)+g(.78,.60,.14,.12))*0.7
    skin+=flush[:,:,None]*[9,-3,-4]
    face=Image.fromarray(np.uint8(np.clip(skin,0,255)))
    d=ImageDraw.Draw(face)
    # All features use fractional model units; deliberate flat voxel contours.
    def box(x0,y0,x1,y1,c):
      d.rectangle(tuple(round(t*F) for t in (x0,y0,x1,y1)),fill=tuple(np.uint8(np.clip(c,0,255))))
    def poly(pts,c):
      d.polygon([(round(a*F),round(b*F)) for a,b in pts],fill=tuple(np.uint8(np.clip(c,0,255))))
    # Eyebrows flatter and wider, varied angle by individual.
    for side in (0,1):
      x0=.14+side*.52; x1=x0+.22
      tilt=(.013 if i in (0,2,4) else -.008)*(1 if side==0 else -1)
      poly([(x0,.305),(x1,.305+tilt),(x1,.365+tilt),(x0,.358)],hair)
      for k in range(17):
        a=x0+float(rng.uniform(.008,.20));b=.317+float(rng.uniform(0,.032))
        box(a,b,a+.018,b+.009,hair+float(rng.uniform(-8,18)))
      # Inset eye shadow, warm sclera, dark lid, iris with ring and highlights.
      bx=x0-.006; ex=x1+.006
      box(bx-.008,.371,ex+.008,.505,tone*.72)
      box(bx,.386,ex,.491,[200,185,159])
      box(bx,.386,ex,.408,[139,124,109])
      box(bx,.483,ex,.491,[169,148,127])
      center=(bx+ex)/2+(i%3-1)*.008
      iris=np.array([(54,74,58),(88,63,39),(73,55,41),(73,85,57),(70,50,36),(49,35,27)][i])
      box(center-.051,.386,center+.051,.491,iris*.72)
      box(center-.037,.407,center+.036,.479,iris*1.18)
      box(center-.020,.407,center+.023,.477,[28,24,21])
      box(center-.031,.410,center-.016,.431,[214,210,192])
      box(center+.024,.458,center+.035,.470,iris*1.5)
    # Natural square nose and lower shadow. Less flat than an outline.
    poly([(.47,.43),(.54,.43),(.57,.59),(.55,.63),(.44,.63),(.43,.60)],tone*[1.05,1.06,1.04])
    poly([(.43,.50),(.46,.46),(.46,.59),(.51,.61),(.45,.63),(.42,.60)],tone*.85)
    box(.454,.617,.48,.639,tone*.68);box(.526,.616,.552,.637,tone*.70)
    box(.478,.602,.526,.618,tone*1.10)
    if i in (0,2,4):
      # Distinct moustache/jaw rather than a single solid black sticker.
      beard=[(.045,.61),(.14,.64),(.16,.72),(.29,.73),(.32,.68),(.68,.68),
             (.71,.73),(.84,.73),(.86,.64),(.955,.61),(.955,.98),(.045,.98)]
      poly(beard,hair*.93)
      poly([(.30,.75),(.38,.71),(.62,.71),(.70,.75),(.67,.79),(.33,.79)],hair*.75)
      box(.40,.79,.60,.81,tone*.71);box(.435,.825,.565,.85,tone*.90)
      # Fine beard hairs and warm gray tip highlights.
      for k in range(830):
        xx=int(rng.integers(6,122)); yy=int(rng.integers(79,126)); base=np.array(face.getpixel((xx,yy)),float)
        if base.mean()<hair.mean()*1.24:
          c=tuple(np.uint8(np.clip(base+rng.uniform(-13,22),0,255)))
          d.line((xx,yy,xx,yy+int(rng.integers(1,4))),fill=c)
    else:
      poly([(.35,.76),(.45,.751),(.55,.751),(.65,.76),(.55,.774),(.45,.774)],tone*.60)
      box(.43,.785,.57,.800,tone*[1.07,.97,.96])
      box(.44,.818,.56,.828,tone*.87)
    # Freckles and sun-worn skin, especially on cheekbones.
    for k in range(110 if i in (0,1,3) else 55):
      xx=float(rng.uniform(.12,.88)); yy=float(rng.uniform(.51,.70))
      if .39<xx<.61:continue
      c=np.array(face.getpixel((round(xx*F),round(yy*F))),float)
      if c.mean()>hair.mean()*1.8:box(xx,yy,xx+float(rng.uniform(.004,.012)),yy+.006,c*.84)
    face_atlas.paste(face,(F*i,0))
art=np.concatenate([art,np.pad(np.array(face_atlas),((0,0),(0,W-F*6),(0,0)),mode='edge')],axis=0)
for i in range(6):
 maps[i]['face']=(F*i,H,F*(i+1),H+F)
 maps[i]['headskin']=(F*i+48,H+18,F*i+79,H+38)
 # Interior hair swatches exclude highlights from the edge of the original character.
 maps[i]['hair']=[(184,95,207,123),(637,102,663,126),(1112,98,1135,123),(193,552,216,579),(676,544,711,574),(1136,549,1161,571)][i]

def recolor(pixels,target):
 if target is None:return pixels
 p=pixels.astype(float)
 lum=p@np.array([.299,.587,.114])
 # retain source shadows and fabric grain while remapping color; avoid near-black lines.
 target=np.asarray(target,float)
 val=np.clip(lum/100,.25,2.0)
 if target.mean()>165: val=np.clip(.70+lum/400,.75,1.08)
 return np.clip(target[None,:]*val[:,None],0,255)
def rot(x=0,y=0,z=0):
 a,b,c=np.radians([x,y,z]); A,B=np.cos(a),np.sin(a); C,D=np.cos(b),np.sin(b); E,F=np.cos(c),np.sin(c)
 return np.array([[E,-F,0],[F,E,0],[0,0,1]])@np.array([[C,0,D],[0,1,0],[-D,0,C]])@np.array([[1,0,0],[0,A,-B],[0,B,A]])
def bake(i,variant=0):
 parts=[[] for _ in range(6)]
 bone=0
 def quad(p,key,shade=1,span=(0,1)):
  u,v,r,b=maps[i][key]; v,b=v+(b-v)*span[0],v+(b-v)*span[1]
  parts[bone].append((shade,key,np.array([(*xyz,uv[0],uv[1]) for xyz,uv in zip(p,[(u,v),(u,b-1),(r-1,b-1),(r-1,v)])])))
 def shape(x,y,z,w,h,d,key,cut=.12,front=None,back=None,profile=None,lean=0,shade=1):
  profile=profile or [(0,1),(1,1)]
  rings=[]
  for t,k in profile:
   a,c=w*k/2,d*k/2;e=min(a,c)*cut*2
   rings.append([(x+u+lean*t,y+h*t,z+v) for u,v in [(-a+e,-c),(a-e,-c),(a,-c+e),(a,c-e),(a-e,c),(-a+e,c),(-a,c-e),(-a,-c+e)]])
  for k,(A,B) in enumerate(zip(rings,rings[1:])):
   for j in range(8):
    n=(j+1)%8; mat=(front if j==0 else back if j==4 else None) or key
    quad([A[j],B[j],B[n],A[n]],mat,shade,(profile[k][0],profile[k+1][0]))
  for ring,top in ((rings[0],True),(rings[-1],False)):
   for a,b,c,d in ((0,1,2,7),(7,2,3,6),(6,3,4,5)):
    p=[ring[t] for t in (a,b,c,d)];quad(p if top else p[::-1], 'hair' if top and bone==0 and key=='headskin' and i!=4 else key,shade*.92)
 # head slightly shaped, but Minecraft-compatible proportions.
 shape(0,-7.8,0,7.5,7.92,7.1,'headskin',.075,'face','hair',[(0,.96),(.13,1),(1,1)])
 if i==4:
  shape(0,-8.45,.4,8.4,1.8,8.2,'cloth',.25,profile=[(0,.67),(.55,1),(1,1)])
  for s in (-1,1): shape(s*3.7,-7.2,.05,1.35,6.1,7.1,'cloth',.22)
  shape(0,-6.9,3.3,7.5,6.2,1.8,'cloth',.19)
  shape(0,-7.54,-3.36,6.7,.66,1.1,'cloth',.12)
  
 else:
  shape(0,-8.15,.1,7.75,1.65,7.45,'hair',.16,profile=[(0,.87),(.55,1),(1,1)])
  shape(0,-7.1,2.6,7.65,5.4,2.2,'hair',.14)
  for s in (-1,1):
   shape(s*3.46,-7.0,.05,.88,3.8 if i in (1,3) else 2.8,5.1,'hair',.18)
  shape(0,-8.06,-3.47,7.15,1.10,.97,'hair',.10)
  for k in range(5):
   x=(k-2)*1.33
   shape(x,-7.7+(k%2)*.2,-3.2,1.46,1.12+(k%3)*.29,1.28,'hair',.09)
  # Three irregular raised hair sections, kept within narrow head silhouette.
  for k in range(3):
   shape((k-1)*2.1,-8.4-(.24 if (k+i)%3==0 else 0),.15,2.3,.65+.16*((k+i)%2),5.9,'hair',.12)
  for s in (-1,1):
   shape(s*3.67,-3.8,.15,.72,1.65,1.25,'headskin',.21)
  if i in (1,3):
   shape(-2.35,-6.1,3.65,2.8,5.6,2.25,'hair',.22,lean=-.7)
 # torso and accessories
 bone=1
 shape(0,0,0,7.5,10.7,4.6,'cloth',.10,'cloth' if i==5 and variant==2 else 'body',profile=[(0,1),(.76,.98),(1,.98)])
 if i==1:
  for s in (-1,1): shape(s*2.42,.25,-2.41,.65,3.2,.33,'belt')
  for s in (-1,1): shape(s*2.42,.25,2.35,.65,8.1,.35,'belt')
  shape(0,3.1,-2.52,6.15,7.95,.62,'detail',.1)
  shape(0,10.0,-2.25,6.35,2,.6,'detail',.12)
 elif i==2:
  # cross-body strap and raised satchel anchored to torso
  for k in range(9): shape(2.7-k*.63,.55+k*.76,-2.43,.9,.98,.31,'detail',.08)
  for k in range(9): shape(2.7-k*.63,.55+k*.76,2.43,.9,.98,.31,'detail',.08)
  shape(-2.5,7.4,-2.67,3.6,4.3,1.28,'detail',.13)
 elif i==4:
  shape(0,1.0,-2.27,5.7,1.64,.45,'detail',.08)
 elif i==5 and variant!=2:
  shape(0,.05,2,6.7,2.4,2.2,'cloth',.2)
  shape(0,6.75,-2.28,4.3,2.25,.48,'detail',.14)
 else:
  if i==0:
   for s in (-1,1): shape(s*2.0,2.65,-2.31,1.85,2.02,.26,'detail',.1)
  shape(0,9.65,0,7.55,.65,4.7,'belt',.1)
 for s in (-1,1):
  bone=2 if s<0 else 3
  sleeve=4.4 if i==5 and variant==2 else 7 if i in (0,1,2,3) else 8.6
  shape(s*.15,-.6,0,3.15,sleeve,3.58,'cloth',.15,profile=[(0,.86),(.12,1),(.8,.95),(1,.91)])
  shape(s*.15,sleeve-1.05,0,3.2,.84,3.65,'cuff',.14)
  shape(s*.15,sleeve-.15,0,2.84,10-sleeve,3.15,'skin',.15)
  if i==3 and s<0: shape(-.02,1.1,-1.87,1.76,1.94,.18,'detail',.05)
  bone+=2
  if i==5 and variant==2:
   shape(0,0,0,3.55,5.6,3.86,'pants',.12)
   shape(0,5.55,0,2.96,3.65,3.15,'skin',.12)
  else: shape(0,0,0,3.55,9.2,3.86,'pants',.12,profile=[(0,1),(.62,.96),(1,.88)])
  shape(0,8.7,-.34,3.5,2.9,4.65,'boot',.15,profile=[(0,.86),(.38,.9),(.62,1),(1,1)])
  shape(0,11.2,-.34,3.6,.43,4.72,'boot',.08,shade=.72)
 # Shorten the bare head slightly while keeping the jaw at the torso top.
 for _,_,verts in parts[0]: verts[:,:3]*=np.array([.82,.75,.85])
 return parts
rigs=[[bake(i,v) for v in range(3)] for i in range(6)]
FONT='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
def draw(i,angle,phase,w=330,h=360,walking=True,variant=0):
 out=np.full((h,w,3),[43,51,49],dtype=np.uint8)
 # simple floor with contact shadow; studio background rather than an actual Minecraft screenshot.
 yy,xx=np.ogrid[:h,:w]
 floor=(yy>=h*.82)
 gradient=np.clip(1-(yy/h)*.45,0,1)
 out[:]=np.broadcast_to(np.asarray([60,71,66])[None,None,:]*gradient[:,:,None],(h,w,3))
 shadow=np.exp(-((xx-w/2)/(w*.18))**2-((yy-h*.864)/(h*.025))**2)*.38
 out[:]=(out*(1-shadow[:,:,None])).astype(np.uint8)
 depth=np.full((h,w),999.)
 cam=rot(6,angle)
 swing=30*math.sin(phase) if walking else 0
 bob=-.28*abs(math.cos(phase)) if walking else 0
 scale=h/37
 for j,part in enumerate(rigs[i][variant]):
  offset=np.array([[0,bob,0],[0,bob,0],[-4.97,1+bob,0],[4.97,1+bob,0],[-1.88,10.5+bob,0],[1.88,10.5+bob,0]][j])
  R=[rot(0,9*math.sin(phase*.5)),rot(0,2*math.sin(phase)),rot(swing,0,-4),rot(-swing,0,4),rot(-swing),rot(swing)][j]
  xyz=np.array([v for _,_,v in part]); P=(xyz[:,:,:3]@R.T+offset-[0,7,0])@cam.T
  N=np.cross(P[:,1]-P[:,0],P[:,2]-P[:,0]); N/=np.linalg.norm(N,axis=1)[:,None]
  P=P*scale+[w/2,h*.46,0]
  for k in np.where(N[:,2]<0)[0]:
   light=(.78+.48*max(0,N[k]@[-.4,-.7,-.5]))*part[k][0]
   for ids in ((0,1,2),(0,2,3)):
    A,B,C=P[k,list(ids)];u,v,q=xyz[k,list(ids),3:]
    l,m=np.maximum(0,np.floor(np.minimum.reduce([A,B,C])[:2]).astype(int));r,b=np.minimum([w,h],np.ceil(np.maximum.reduce([A,B,C])[:2]).astype(int))
    if r<=l or b<=m: continue
    Y,X=np.ogrid[m:b,l:r];X=X+.5-A[0];Y=Y+.5-A[1];D=B-A;E=C-A;den=D[0]*E[1]-D[1]*E[0]
    if abs(den)<1e-7:continue
    a=(X*E[1]-Y*E[0])/den;c=(Y*D[0]-X*D[1])/den;z=A[2]+a*D[2]+c*E[2]
    Z=depth[m:b,l:r];mask=(a>=0)&(c>=0)&(a+c<=1)&(z<Z)
    Z[mask]=z[mask];uv=(u+a[mask,None]*(v-u)+c[mask,None]*(q-u)).astype(int)
    key=part[k][1]
    target=palettes[i][variant][1 if key=='pants' else 0] if key in ('pants','cloth','cuff','body') or (i in (0,5) and key=='detail') else None
    pixels=recolor(art[uv[:,1],uv[:,0]],target)
    out[m:b,l:r][mask]=(pixels*light).clip(0,255)
 return Image.fromarray(out)
def frame(angle,phase,variant=0):
 w,h=1008,790
 im=Image.new('RGB',(w,h),'#242a29');d=ImageDraw.Draw(im)
 d.text((20,12),'REMMY  /  CIVILIAN V3',font=ImageFont.truetype(FONT,22),fill='#e4e0cc')
 d.text((20,39),'Slimmer heads • detailed faces • outfit variants',font=ImageFont.truetype(FONT,13),fill='#aab8ab')
 for i,name in enumerate(names):
  x=8+(i%3)*334;y=65+(i//3)*359
  im.paste(draw(i,angle,phase+i*.57,330,330,variant=variant),(x,y))
  d.text((x+9,y+331),name+'  /  '+labels[i][variant],font=ImageFont.truetype(FONT,14),fill='#e4e0cc')
 return im
def lineup():
 im=Image.new('RGB',(1320,1080),'#242a29');d=ImageDraw.Draw(im)
 d.text((20,15),'REMMY  /  CIVILIAN WARDROBE V3',font=ImageFont.truetype(FONT,27),fill='#e4e0cc')
 d.text((20,48),'Three clothing options per profession, shared face style',font=ImageFont.truetype(FONT,16),fill='#aab8ab')
 for i,name in enumerate(names):
  x=10+(i%2)*655;y=81+(i//2)*332
  d.text((x+8,y),name.upper(),font=ImageFont.truetype(FONT,17),fill='#e4e0cc')
  for v in range(3):
   xx=x+v*217
   im.paste(draw(i,-12,0,213,270,False,v),(xx,y+29))
   d.text((xx+5,y+300),labels[i][v],font=ImageFont.truetype(FONT,13),fill='#e4e0cc')
 return im
if __name__=='__main__':
    import gzip,struct,sys
    # Atlas packer. Four tiles per row, one 96px tile per material and a 2px
    # gutter to keep bilinear sampling in bounds. Same atlas layout for all 18.
    keys=list(maps[0])
    T=100
    size=4*T
    dest=Path(sys.argv[1]) if len(sys.argv)>1 else Path('src/main/modules/towns/assets/rmodded')
    dest.mkdir(parents=True,exist_ok=True)
    tex=dest/'textures/entity/civilian'
    tex.mkdir(parents=True,exist_ok=True)
    with gzip.GzipFile(dest/'civilian.mesh.gz','wb',mtime=0) as f:
      for i in range(6):
       for variant in range(3):
        atlas=Image.new('RGB',(size,size))
        for k,key in enumerate(keys):
          x,y=(k%4)*T,(k//4)*T
          a,b,c,d=maps[i][key]
          tile=art[b:d,a:c].copy()
          target=palettes[i][variant][1 if key=='pants' else 0] if key in ('pants','cloth','cuff','body') or (i in (0,5) and key=='detail') else None
          tile=recolor(tile.reshape(-1,3),target).reshape(tile.shape).astype('uint8')
          tile=Image.fromarray(tile).resize((T-4,T-4),Image.Resampling.LANCZOS)
          tile=Image.fromarray(np.pad(np.array(tile),((2,2),(2,2),(0,0)),mode='edge'))
          atlas.paste(tile,(x,y))
        atlas.save(tex/f'{i*3+variant}.png',optimize=True)
        for part in rigs[i][variant]:
          f.write(struct.pack('>H',len(part)))
          for shade,key,vertices in part:
            f.write(bytes([max(0,min(255,round(shade*255)))]))
            k=keys.index(key)
            a,b,c,d=maps[i][key]
            for x,y,z,u,v in vertices:
              # Shift mesh local origin to exact vanilla leg/arm pivot locations.
              uu=((k%4)*T+2+(u-a)/(c-a)*(T-4))/size
              vv=((k//4)*T+2+(v-b)/(d-b)*(T-4))/size
              f.write(struct.pack('>5f',x,y,z,uu,vv))
    print('Baked 18 civilian meshes and texture atlases')
