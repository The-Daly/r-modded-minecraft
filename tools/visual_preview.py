from PIL import Image,ImageDraw
import zipfile,json,io,random,sys
z=zipfile.ZipFile(sys.argv[1],'w',8)
z.writestr('pack.mcmeta',json.dumps(dict(pack=dict(pack_format=34,description='REMMY | Field equipment & harvest • Field Edition V4'))))
root='assets/rmodded/'
def png(path,im):
 b=io.BytesIO();im.save(b,'PNG');z.writestr(root+'textures/'+path+'.png',b.getvalue())
rng=random.Random(261)
for name,c in dict(steel='465361',dark='222934',edge='83909b',wood='994a2a',oak='673b2c',green='555937',rubber='16191c',park='34393d',silver='bec6c8',bronze='936229',gold='d6a348',red='bd482b',cream='d6d0b7',glass='407fa1').items():
 im=Image.new('RGB',(16,16),'#'+c)
 for y in range(16):
  for x in range(16):
   v=rng.randrange(-3,4)+(14 if y==0 else -15 if y==15 else 0)
   if name in ('wood','oak'):v+=((y*7+x//6)%13-6)*3
   if name=='green':v+=((x//4+3*(y//3))%5-2)*3
   if name=='glass':
    dist=((x-7.5)**2+(y-7.5)**2)**.5
    col=(10,19,28) if dist>6.7 else (18,38,49) if x+y>12 else (37,72,83)
    if 3<=x<=7 and x+y in (8,9):col=(106,155,158)
    im.putpixel((x,y),col);continue
   im.putpixel((x,y),tuple(k+v for k in im.getpixel((x,y))))
 if name=='glass':
  im=Image.new('RGB',(64,64))
  for y in range(64):
   for x in range(64):
    r=((x-31.5)**2+(y-31.5)**2)**.5
    k=max(0,1-r/32)
    glint=max(0,1-abs(x+y-39)/5)*min(1,k*5)
    im.putpixel((x,y),(int(10+14*k+72*glint),int(17+39*k+92*glint),int(23+47*k+86*glint)))
 png('item/remmy/'+name,im)
def box(x,y,a,w,h,l,c):
 assert min(w,h,l)>0 and min(8+x-w/2,y,a)>=-16 and max(8+x+w/2,y+h,a+l)<=32
 e.append({'from':[8+x-w/2,y,a],'to':[8+x+w/2,y+h,a+l],'faces':{k:{'texture':'#'+c,'uv':[0,0,16,16]} for k in 'up down east west north south'.split()}})
def tube(y,z0,length,width,mat):
 # Three stepped spans form a bevel around the optic or barrel.
 for side in (-1,1):
  box(0,y+side*width*.4-width*.1,z0,width*.62,width*.2,length,mat)
 box(0,y-width*.3,z0,width,width*.6,length,mat)
def roundbar(y,a,l,w,c,steps=7):
 for j in range(steps):
  box(0,y-w/2+j*w/steps,a,w*(1-((2*j+1)/steps-1)**2)**.5,w/steps,l,c)
def drum(y,h,r,c):
 for j in range(13):
  box(0,y,8-r+j*2*r/13,2*r*(1-((j-6)/6.5)**2)**.5,h,2*r/13,c)
def model(name,scale):
 colors={f['texture'][1:] for b in e for f in b['faces'].values()}
 def pose(r,t,s):return dict(rotation=r,translation=t,scale=[s]*3)
 d={'gui':pose([16,-68,0],[0,0,0],scale),'ground':pose([0,0,0],[0,3,0],.6),'fixed':pose([0,90,0],[0,0,0],scale)}
 for hand in ['left','right']:
  d['firstperson_'+hand+'hand']=pose([0,0,0],[-2.65,.65,-4.4],.98)
  if name in ('bowie','brass_knuckles','burst_grenade','smoke_bomb'):
   knife=name=='bowie'
   d['firstperson_'+hand+'hand']=pose([-45,-18,58] if knife else [8,-56,-9],[-2.3,1.7,-4] if knife else [-1,1,-3],.86 if knife else .59)
   d['thirdperson_'+hand+'hand']=pose([0,0,0],[0,2,0],.72)
   continue
  d['thirdperson_'+hand+'hand']=pose([75,0,0],[0,3,0],.85)
 z.writestr(root+'models/item/'+name+'.json',json.dumps(dict(textures={**{c:'rmodded:item/remmy/'+c for c in sorted(colors|{'dark'})},'particle':'#dark'},elements=e,display=d)))
for i,n in enumerate('glock desert_eagle harrier flintlock ak47 ak74u m14 m16 ump45 m249 m60 musket blunderbuss longwatch sentinel rpg'.split()):
 e=[];short=i<4;front=[3,2,2,1,-3,0,-5,-4,1,-5,-6,-6,-2,-6,-3,-6][i]
 trim=['dark','edge','green','wood','wood','oak','oak','dark','dark','green','green','wood','wood','green','steel','green'][i]
 end=12 if short else 18
 box(0,7,4,2.5,2.25,8,'edge' if i==1 else 'steel')
 box(0,9,4,2.6,.45,8,'dark')
 box(0,3,9,2,4,2.4,trim);box(0,2.7,9,2.2,.5,2.6,'dark')
 box(0,5.6,6.8,1,.4,2.4,'dark');box(0,6,6.8,1,1,.4,'dark')
 tube(8.3,front,5-front,1.18,'dark')
 tube(8.3,front-.1,1,1.46,'steel')
 if not short:
  box(0,7,12,2,2,6,trim);box(0,5.5,15,2.3,2,3,trim);box(0,5.4,18,2.4,3.7,.6,'dark')
  box(0,6.9,front+2,2.45,1.7,3-front,trim)
  if i not in (11,12,15):
   box(0,3.7,4,4 if i in (9,10) else 2,3.5,2.5,'green' if i in (9,10) else 'dark')
   if i in (4,5):box(0,2.5,3.4,2,1.4,2.5,'steel')
  for j in range(max(0,2-front)): box(0,8.5,front+2+j,2.6,.35,.32,'dark')
 if i in (6,13,14):
  width={6:1.94,13:2.18,14:1.78}[i]
  for k in (5.6,9.4):
   box(0,9.38,k,1.24,.72,.68,'dark')
   tube(10.62,k,.62,1.5,'steel')
  tube(10.62,3.4,7.5,1.16,'dark')
  tube(10.62,2.2,1.7,width,'steel')
  tube(10.62,2,.36,width+.15,'dark')
  tube(10.62,10.5,1.45,width,'steel')
  tube(10.62,11.6,.55,width+.12,'dark')
  box(0,10.62-width*.31,12.15,width*.62,width*.62,.025,'glass')
  box(0,11.1,7.1,.9,.54,.93,'steel')
  box(.7,10.25,7.1,.57,.75,.9,'dark')
  for k in [10.65,10.95,11.25]:tube(10.62,k,.11,width+.06,'dark')
 elif i==15:
  box(0,7,front,3.5,3.5,25,'green')
  for k in [-6,1,16]:box(0,6.75,k,4,4,1,'dark')
 elif i==12:box(0,6.7,front,3,3,2,'gold')
 else:
  for side in [-.74,.74]:box(side,9.4,10.8,.45,.7,.8,'dark')
  box(0,9,front+.4,.35,1,.4,'edge')
  box(0,9.95,front+.4,.36,.2,.4,'red')
 if i in (4,5,6,7,8,9,10,13,14):
  for side in [-1,1]:
   box(side*1.26,8.2,6,.11,.47,3.6,'dark')
   for k in (5,10.5):box(side*1.26,7.58,k,.13,.24,.24,'edge')
  box(.0,9.42,4.2,1.25,.1,6.5,'steel')
  if i in (4,5):
   tube(9.2,front+1,3-front,.64,'steel')
   for k in range(3):box(0,1.6+k*.46,2.5+k*.3,1.95,.55,2.55,'dark')
  if i==7:
   for k in (6,9.6):box(0,9.5,k,.7,1,.52,'dark')
   box(0,10.45,6,1,.32,4.12,'steel')
  if i in (9,10):
   box(-1.7,5.4,4.4,1.4,2.4,3,'green')
   for k in range(5):box(-1.65,7.75,4.6+k*.48,1.14,.38,.32,'gold')
   box(0,9.5,5,2,.45,4,'green')
  if i==8:
   box(0,2.2,4.1,1.7,1.7,2.1,'dark')
   box(0,5.4,12,1,.5,4,'steel')
 if i<3:
  for k in range(5):box(0,7.72,10+k*.38,2.56,1.28,.14,'dark')
  box(0,9.46,6,1.1,.06,2.2,'steel')
  if i==2:box(0,6.45,4,1.35,.6,2.3,'green')
 if i in (3,11,12):
  box(1.45,8,8,.6,1.8,1,'gold')
  for k in (5,10):box(0,6.95,k,2.55,2.4,.32,'gold')
 box(0,7.5,8,2.65,.5,.6,'gold' if i in (3,11,12) else 'edge')
 if i in (6,9):
  e=[]
  saw=i==9
  roundbar(8.45,-6,11,.68,'park')
  roundbar(8.45,-6.8,1.7,.9,'dark')
  for j in range(3):roundbar(8.45,-6.7+j*.36,.12,.96,'park',3)
  roundbar(7.72,-3.7,8,.54,'steel',5)
  box(0,7.37,-3.8,.84,1.6,.58,'park')
  for side in (-1,1):
   box(side*.37,8.94,-3.78,.13,.72,.4,'dark')
   for a in (5,7.8,10.4):box(side*1.04,8,a,.15,.19,.19,'edge')
  box(0,8.94,-3.65,.12,.56,.15,'edge')
  box(0,7.4,4,2.08,1.54,7.4,'park')
  box(0,6.15,8,.42,.18,2.35,'dark')
  for a in (8,10.17):box(0,6.32,a,.42,1.1,.18,'dark')
  box(0,6.57,9.43,.19,.88,.22,'steel')
  if not saw:
   # USMC pattern stock and raised comb
   box(0,6.95,-1.7,1.87,1.1,13.7,'green')
   roundbar(8.32,-1.72,6,1.49,'oak')
   for a in (-1.76,3.94):box(0,6.89,a,1.96,2.02,.2,'park')
   box(0,7.04,11.38,1.77,1.34,7.62,'green')
   box(0,5.45,14,1.8,1.6,5,'green')
   box(0,8.36,13,1.85,.68,5.5,'rubber')
   box(0,5.34,19,1.88,3.17,.55,'rubber')
   for j in range(6):box(0,6.36-j*.54,10.32+j*.18,1.42,.60 if not j else .54,1.63,'green')
   box(0,4.26,5.14,1.48,2.75,2.31,'park')
   for j in range(3):box(0,4.36,5.5+j*.59,1.53,2.47,.14,'dark')
   box(0,8.93,5,1.16,.34,6,'dark')
   for a in (5.4,9.45):
    box(0,9.26,a,1.1,.75,.56,'park')
    roundbar(10.42,a,.57,1.36,'steel')
   roundbar(10.42,3.25,7.9,1.08,'rubber')
   for a,l,w,c in [(1.2,2.1,2.04,'park'),(1,.32,2.14,'rubber'),(3.3,.48,1.65,'dark'),(10.56,1.9,1.79,'park'),(12.46,.31,1.9,'rubber')]:
    roundbar(10.42,a,l,w,c,15)
   for j in range(4):roundbar(10.42,10.72+j*.27,.11,1.86,'dark',11)
   box(0,9.68,12.771,1.48,1.48,.02,'glass')
   box(0,10.84,7.1,.91,.71,.92,'park')
   box(0,11.51,7,1.08,.14,1.13,'edge')
   box(.67,9.99,7,.65,.85,1,'steel')
  else:
   box(0,6.88,3,2.42,1.78,8,'park')
   box(0,8.91,3,1.99,.62,7.6,'dark')
   for j in range(14):box(0,9.52,4+j*.39,1.51,.14,.23,'steel')
   box(0,7,-1.5,2.09,1.44,4.5,'dark')
   for j in range(9):box(0,7.14,-1.45+j*.48,2.23,1.57,.19,'park')
   for side in (-1,1):
    box(side*.86,6.56,-3.49,.32,.38,6.8,'steel')
    box(side*.86,6.39,2.72,.61,.53,.78,'dark')
    box(side*.68,9.51,9.77,.23,.81,.76,'park')
   box(0,8.91,10.5,1.73,.66,.7,'park')
   box(0,9.54,10.12,.65,.44,.21,'edge')
   box(0,6.78,11.35,1.65,1.43,6.5,'rubber')
   box(0,5,15,1.83,2,3,'rubber')
   box(0,4.87,18,2,3.44,.41,'park')
   box(0,3.55,10.23,1.4,3.35,1.67,'rubber')
   box(-.72,3.12,4,4.35,3.8,3.79,'green')
   for y in (3.1,6.63):box(-.72,y,3.94,4.48,.23,3.93,'dark')
   for j in range(7):
    x=-1.43-j*.29
    y=8.29-.14*j-.025*j*j
    box(x,y,4.41,.27,.31,1.73,'gold')
    box(x,y+.02,4.04,.21,.26,.39,'bronze')
    box(x,y-.04,5.18,.31,.4,.37,'park')
   box(1.26,8.36,2,.32,1.87,.45,'steel')
   box(1.26,9.9,2.39,.49,.49,2.1,'rubber')
 elif i<3:
  for j in range(7):box(0,3+j*.49,9.22,2.08,.16,2.04,'park')
 elif i in (4,5,7,8,10):
  for j in range(6):box(0,7.04,front+2+j*(3-front)/6,2.52,1.33,.12,'park')
  for j in range(4):box(0,3.85,4.2+j*.54,2.08,2.98,.11,'park')
 elif i==15:
  e=[]
  roundbar(8,-5,23,2.26,'green',11)
  for j in range(6):roundbar(8,17+j*.47,.47,2.52+j*.33,'park')
  for j in range(8):roundbar(8,-5-j*.59,.6,3.65-j*.43,'green')
  box(0,3.4,7,1.45,3.7,1.62,'dark')
  box(0,8.95,6,.45,1.65,.52,'steel')
 if i==6:
  for j in range(5):box(-.47,10.58,7.16+j*.18,.09,.62,.055,'edge')
  for j in range(3):box(0,11.37,10.81+j*.27,.13,.025,.07,'edge')
 if i==9:
  for side in (-1,1):
   box(side*1.19,8.63,4,.12,.14,6.4,'steel')
   for a in (4.4,8.6,10):box(side*1.23,8.48,a,.13,.23,.22,'edge')
  for j in range(7):
   box(-1.43-j*.29,8.32-.14*j-.025*j*j,6.14,.23,.25,.08,'bronze')
 model(n,.62 if front<1 else .92)
for n in ['burst_grenade','smoke_bomb','bowie','brass_knuckles']:
 e=[]
 if n=='bowie':
  for j in range(10):box(0,.5+j*.48,7.1,1.31,.48,1.8,'oak' if j%2 else 'wood')
  box(0,.15,7,1.42,.4,2,'dark')
  box(0,5.3,5.74,1.38,.48,4.55,'bronze')
  for j in range(30):
   a=6.25+max(0,j-17)**2*.007
   b=9.45-max(0,j-14)*.118
   box(0,5.78+j*.34,a,.18,.34,.37,'silver')
   box(0,5.78+j*.34,a+.37,.36,.34,b-a-.37,'steel')
   if j<17:box(0,5.78+j*.34,b-.52,.39,.34,.38,'dark')
 elif n=='brass_knuckles':
  for j in range(4):
   a=1.8+3*j
   for y in (7,10):box(0,y,a,1.25,.69,3,'gold')
   for y in (7.68,9.63):box(0,y,a+.42,1.22,.37,2.18,'bronze')
  for j in range(5):box(0,7.69,1.55+3*j,1.26,2.31,.63,'gold')
  for a in (3,11.6):box(0,5,a,1,2,1,'bronze')
  box(0,4.3,3,1.4,.81,9.6,'gold')
  box(0,4.22,6,1.44,.14,3.6,'dark')
 else:
  if n=='smoke_bomb':
   drum(2,9,2.91,'cream')
   for y in (2,10.76):drum(y,.27,3.02,'steel')
   for y in (3,9.3):drum(y,.58,2.96,'red')
   for j in range(4):box(-2.83,5+j*.5,6.94,.31,.22,2.08-j*.22,'dark')
  else:
   for j in range(13):drum(3+j*.6,.6,3.81*(1-((j-6)/7)**2)**.5,'green')
   drum(6.8,.19,3.88,'park')
   drum(10.75,.3,2.07,'gold')
  box(0,12.83,7.12,1.53,.17,.51,'park')
  for side in (-1,1):box(side*.73,12.48,7.18,.18,.39,.38,'silver')
  drum(11,1.49,1.42,'park')
  box(0,12.48,6.57,1.36,.35,5.22,'edge')
  box(0,7,11.48,1.36,5.49,.34,'steel')
  box(-1.3,11.74,7.83,2,.36,.4,'bronze')
  for j in range(24):
   import math
   t=j*math.pi/12
   box(-2.2,11.58+1.31*math.sin(t),9.16+1.31*math.cos(t),.22,.36,.36,'silver')
 model(n,.93)
sheet=Image.new('RGB',(32*5,32*2),'#263143')
for i,n in enumerate('bell jalapeno frost ghost volcano lucky'.split()):
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 a,b,c=['8c1837 e44136 ff9870','13563b 46ab46 b7ef66','20568d 4ccbe9 daffff','80629f cbb9e9 fffaff','912237 f26121 ffe267','ac611a f6b822 fff797'][i].split()
 a,b,c=['#'+x for x in (a,b,c)]
 pts=[(15,8),(22,8),(26,12),(25,18),(21,24),(14,28),(4,29),(10,25),(13,19),(12,13)] if i else [(7,10),(14,8),(22,9),(26,14),(24,26),(19,29),(15,27),(10,29),(6,25),(4,15)]
 d.polygon(pts,a,outline='#281e31',width=2)
 if i:
  d.polygon([(15,10),(22,10),(24,14),(21,20),(16,24),(10,27),(15,20)],b)
  d.line([(17,15),(18,12),(21,12)],c,2)
  d.line([(14,23),(17,20)],c)
 else:
  for x in [7,13,19]:d.ellipse((x,11,x+5,25),b);d.line((x+1,14,x+2,12),c,2)
 d.line([(17,10),(16,5),(20,2)],'#183d2b',4);d.line([(17,8),(17,5),(20,3)],'#9fce49',2)
 d.polygon([(10,12),(15,7),(24,8),(20,11),(17,10)],'#55913a')
 if i in [2,3,5]:
  for x,y in [(6,9),(25,25),(28,5)]:d.line((x-2,y,x+2,y),c);d.line((x,y-2,x,y+2),c)
 if i==4:d.line([(21,11),(18,16),(21,16),(16,22)],c,2)
 png('item/'+n+'_pepper',im);sheet.paste(im,(i%5*32,i//5*32),im)
for i,n in enumerate(['block/cinderite_ore','item/cinderite_ingot','item/cinderite_pickaxe']):
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 if i==0:
  for x in range(0,32,2):
   for y in range(0,32,2):
    v=rng.randint(48,78);d.rectangle((x,y,x+1,y+1),(v,v-3,v+6))
  for x,y in [(6,7),(17,5),(24,14),(12,19),(5,27),(23,26)]:
   d.polygon([(x-5,y+2),(x,y-5),(x+5,y-3),(x+2,y+3)],'#211c2c')
   d.line([(x-3,y+1),(x,y-3),(x+3,y-2)],'#ee5423',3);d.line((x-2,y+1,x+1,y-2),'#ffd265',2)
 if i==1:
  d.polygon([(2,20),(6,13),(19,6),(27,9),(30,17),(14,26),(3,24)],'#301f30')
  d.polygon([(5,20),(8,14),(19,8),(26,10),(13,18)],'#ffb54d')
  d.polygon([(14,19),(26,11),(28,16),(14,24)],'#ae3630')
  d.line([(15,21),(20,17),(22,18),(27,14)],'#ff7732',2);d.line((10,14,19,9),'#fff09a',2)
 if i==2:
  d.line((3,29,24,8),'#241c29',5);d.line((3,28,24,7),'#975332',2)
  d.polygon([(5,5),(14,2),(21,4),(28,11),(30,18),(28,26),(24,16),(16,8)],'#211b2b')
  d.line([(9,5),(15,4),(21,6),(26,12),(28,20)],'#ed5726',3)
  d.line([(10,4),(16,4),(21,6),(26,11)],'#ffcb60',1)
  for x in [7,11,15,21]:d.line((x-1,30-x,x+2,33-x),'#ffa438',2)
 png(n,im);sheet.paste(im,(32*(i+1),32),im)
z.close()
sheet.resize((480,192),Image.Resampling.NEAREST).save('harvest-v4.png')

