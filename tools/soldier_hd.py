"""Project generated concept art onto the 64x64 legacy humanoid UV layout at 4x resolution.

The output is an experimental 256x256 diffuse texture. Side and top UVs are
derived from nearby orthographic front/back material, so inspect in game.
"""
from PIL import Image
from pathlib import Path
import sys

SCALE=4
OFFSETS=(0,380,760,1145)

def make(source,variant,target):
    art=Image.open(source).convert('RGB')
    x=OFFSETS[variant]
    skin=Image.new('RGBA',(256,256),(0,0,0,0))
    def put(uv,rect,mirror=False):
        crop=art.crop((x+rect[0],rect[1],x+rect[2],rect[3]))
        if mirror: crop=crop.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        # Extend the first material pixel to the UV edge. The concept sheet's
        # charcoal stage must not become a black seam on the cube face.
        pix=crop.load()
        for row in range(crop.height):
            solid=[col for col in range(crop.width)
                   if not (max(pix[col,row])<73 and max(pix[col,row])-min(pix[col,row])<18)]
            if solid:
                left,right=solid[0],solid[-1]
                for col in range(left): pix[col,row]=pix[left,row]
                for col in range(right+1,crop.width): pix[col,row]=pix[right,row]
        dest=(uv[0]*SCALE,uv[1]*SCALE,uv[2]*SCALE,uv[3]*SCALE)
        crop=crop.resize((dest[2]-dest[0],dest[3]-dest[1]),Image.Resampling.LANCZOS)
        skin.paste(crop,dest)
    # Head/helmet. Use the entire front and back silhouette, then smaller edge
    # regions for the side/top UVs; leave the second-layer hat UV transparent.
    put((8,8,16,16),(100,14,255,182))
    put((24,8,32,16),(130,648,250,760))
    put((0,8,8,16),(92,35,126,180))
    put((16,8,24,16),(245,35,278,180))
    put((8,0,16,8),(112,10,245,75))
    put((16,0,24,8),(130,648,250,695))
    # Torso front/back and side panels.
    put((20,20,28,32),(80,184,289,422))
    put((32,20,40,32),(86,751,289,889))
    put((16,20,20,32),(65,188,106,421))
    put((28,20,32,32),(267,188,307,421))
    put((20,16,28,20),(100,180,270,215))
    put((28,16,36,20),(105,850,260,900))
    # Legacy arms: first right sleeve is mirrored for the other arm by the rig.
    put((44,20,48,32),(58,188,101,419))
    put((52,20,56,32),(58,760,103,909))
    put((40,20,44,32),(60,190,96,419))
    put((48,20,52,32),(284,190,324,419))
    put((44,16,48,20),(35,177,100,213))
    put((48,16,52,20),(51,404,99,445))
    # Pants, knees and boots.
    put((4,20,8,32),(106,414,183,638))
    put((12,20,16,32),(111,872,185,1019))
    put((0,20,4,32),(105,425,137,635))
    put((8,20,12,32),(166,425,193,635))
    put((4,16,8,20),(110,410,183,455))
    put((8,16,12,20),(114,590,182,635))
    skin.save(target)

if __name__=='__main__':
    source=Path(sys.argv[1]);target=Path(sys.argv[2]);target.mkdir(parents=True,exist_ok=True)
    for i in range(4): make(source,i,target/f'marine_{i}.png')
