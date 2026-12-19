import numpy as np, zipfile, io, math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root='assets/rmodded/'
guns=['ak47','sentinel','longwatch','m14','m16','m249','m60','ak74u','ump45','glock','desert_eagle','harrier','flintlock','musket','blunderbuss','rpg']
labels=dict(zip(guns,['AK-47','Sentinel / AWP-inspired','Longwatch / AS50-inspired','M14 DMR','M16','M249','M60','AK-74U','UMP45','Glock','Desert Eagle','Harrier','Flintlock','Musket','Blunderbuss','RPG']))
font='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
bold='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def f(s,b=False):return ImageFont.truetype(bold if b else font,s)
def read(z,name):
    points=[];uv=[];polys=[]
    for l in z.read(root+'models/item/'+name+'.obj').decode().splitlines():
        a,*b=l.split()
        if a=='v':points.append(list(map(float,b)))
        elif a=='vt':uv.append(list(map(float,b)))
        elif a=='f':polys.append([tuple(int(k)-1 for k in j.split('/')[:2]) for j in b])
    return np.asarray(points)-.5,np.asarray(uv),polys
def tex(z):return np.array(Image.open(io.BytesIO(z.read(root+'textures/item/remmy/field.png'))).convert('RGB'))
def norm(v):return v/np.linalg.norm(v)
def raster(z,name,w,h,eye=(1,.3,.4),fp=False):
    V,UV,F=read(z,name);T=tex(z)
    Y,X=np.ogrid[:h,:w]
    if not fp:
      base=np.broadcast_to(np.array([35,43,45])+(1-Y[...,None]/h)*np.array([19,21,20]),(h,w,3)).copy()
      target=(V.min(0)+V.max(0))/2
      look=norm(-np.array(eye)); right=norm(np.cross(look,[0,1,0])); up=norm(np.cross(right,look))
      p=(V-target)@np.array([right,-up,look]).T
      scale=min(.89*w/max(np.ptp(p[:,0]),.01),.80*h/max(np.ptp(p[:,1]),.01))
      P=p*scale;P[:,:2]+=[w/2,h/2]
      Q=p
    else:
      # Reproduce candidate item's first-person transform using arbitrary virtual camera.
      # A neutral voxel-like scene is a mockup; no running Minecraft client is involved.
      horizon=h*.45
      sky=np.tile(np.array([144,179,216]),(h,w,1)).astype(float)
      ground=Y>=horizon
      depth=np.maximum(1,Y-horizon)
      sx=(X-w/2)/depth*8
      sz=h*8/depth
      rng=np.random.default_rng(12)
      cells=rng.integers(0,30,(256,256))
      noise=cells[np.floor(sz).astype(int)%256,np.floor(sx).astype(int)%256]
      land=np.stack([101+noise,110+noise,90+noise],axis=-1)
      base=np.where(ground[...,None],land,sky)
      Q=(V*.98+np.array([-2.65,.65,-4.4])/16+np.array([.56,-.52,-.72]))
      zdist=np.maximum(.05,-Q[:,2])
      focal=h/(2*np.tan(np.radians(70)/2))
      P=np.column_stack([w/2+Q[:,0]*focal/zdist,h/2-Q[:,1]*focal/zdist,zdist])
      # Camera-facing coordinates for lighting.
      Q=Q*np.array([1,-1,-1])
    img=base.clip(0,255).astype('uint8')
    D=np.full((h,w),1e9)
    for poly in F:
      ids=np.array(poly)[:,0]; tids=np.array(poly)[:,1]
      q=Q[ids]; pp=P[ids]; uvs=UV[tids]
      n=np.cross(q[1]-q[0],q[2]-q[0]); nn=np.linalg.norm(n)
      if nn<1e-10:continue
      n=n/nn
      # Both sides render (the candidate uses no automatic culling).
      if n[2]>0:n=-n
      light=.72+.36*max(0,n@norm(np.array([-.4,-.8,-.6])))+.13*max(0,n@norm(np.array([.7,-.2,-.6])))
      for k in range(1,len(ids)-1):
        ii=[0,k,k+1]
        a,b,c=pp[ii]; t=uvs[ii]*[T.shape[1]-1,T.shape[0]-1]
        x0,y0=np.maximum(0,np.floor(np.minimum.reduce([a,b,c])[:2]).astype(int))
        x1,y1=np.minimum([w,h],np.ceil(np.maximum.reduce([a,b,c])[:2]).astype(int)+1)
        if x1<=x0 or y1<=y0:continue
        yy,xx=np.ogrid[y0:y1,x0:x1]; dx=xx+.5-a[0];dy=yy+.5-a[1]
        B=b-a;C=c-a;den=B[0]*C[1]-B[1]*C[0]
        if abs(den)<1e-9:continue
        s=(dx*C[1]-dy*C[0])/den;v=(dy*B[0]-dx*B[1])/den
        m=(s>=0)&(v>=0)&(s+v<=1)
        if fp:
          inv=(1-s-v)/a[2]+s/b[2]+v/c[2]; zz=1/np.maximum(1e-9,inv)
          m &= zz<D[y0:y1,x0:x1]
          tx=((1-s[m]-v[m])*t[0,0]/a[2]+s[m]*t[1,0]/b[2]+v[m]*t[2,0]/c[2])*zz[m]
          ty=((1-s[m]-v[m])*t[0,1]/a[2]+s[m]*t[1,1]/b[2]+v[m]*t[2,1]/c[2])*zz[m]
        else:
          zz=a[2]+s*B[2]+v*C[2];m &= zz<D[y0:y1,x0:x1]
          tx=t[0,0]+s[m]*(t[1,0]-t[0,0])+v[m]*(t[2,0]-t[0,0])
          ty=t[0,1]+s[m]*(t[1,1]-t[0,1])+v[m]*(t[2,1]-t[0,1])
        if not m.any():continue
        D[y0:y1,x0:x1][m]=zz[m]
        pix=T[np.clip(ty.astype(int),0,T.shape[0]-1),np.clip(tx.astype(int),0,T.shape[1]-1)]
        img[y0:y1,x0:x1][m]=(pix*light).clip(0,255)
    return Image.fromarray(img)
def title(im,top,sub):
    d=ImageDraw.Draw(im);d.text((24,15),top,font=f(31,True),fill='#f2eee4');d.text((25,57),sub,font=f(16),fill='#aebfbb')
def lab(im,x,y,s):ImageDraw.Draw(im).text((x,y),s,font=f(18,True),fill='#e1e7df')

old=zipfile.ZipFile('v7/candidate.zip');new=zipfile.ZipFile('v8/candidate.zip')
for n in guns[:3]:
    im=Image.new('RGB',(1420,940),'#202627')
    title(im,labels[n]+'  /  V8 candidate','Actual game OBJ & UV assets rendered offline • simulated viewmodel')
    for i,(z,name) in enumerate([(old,'V7 • previous'),(new,'V8 • revised')]):
      lab(im,24+i*700,96,name);im.paste(raster(z,n,680,315,(1,.09,0)),(20+i*700,122))
    lab(im,24,451,'V8 • three-quarter');lab(im,724,451,'V8 • first-person framing (weapon only)')
    im.paste(raster(new,n,680,430,(1,.48,.50)),(20,479))
    im.paste(raster(new,n,680,430,fp=True),(720,479))
    im.save(f'v8/REMMY-V8-{n}.png')
for group,ns in [('Rifles',guns[:5]+['ak74u']),('Support', ['m249','m60','ump45','rpg']),('Sidearms-and-Classics',['glock','desert_eagle','harrier','flintlock','musket','blunderbuss'])]:
    im=Image.new('RGB',(1440,95+((len(ns)+1)//2)*325),'#202627')
    title(im,'REMMY V8  /  '+group.replace('-',' '),'Candidate meshes • weapon-only studio views • no gameplay changes')
    for i,n in enumerate(ns):
      x=15+(i%2)*720;y=95+(i//2)*325
      lab(im,x+7,y,labels[n]);im.paste(raster(new,n,690,280,(1,.24,.12)),(x,y+26))
    im.save(f'v8/REMMY-V8-{group}.png')
