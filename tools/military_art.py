"""Build original pixel atlases and held sprites at the exact game UV coordinates."""
from PIL import Image, ImageDraw
from pathlib import Path
import json
import random

root = Path(__file__).resolve().parents[1]/'src/main/modules/military/assets/rmodded'
for directory in ['textures/entity','textures/item','models/item']:
    (root/directory).mkdir(parents=True,exist_ok=True)

def panel(box,color):
    draw.rectangle(box,fill='#'+color)

def shade(color,amount):
    return ''.join(f'{max(0,min(255,int(color[i:i+2],16)+amount)):02x}' for i in (0,2,4))

def fabric(box,color):
    x,y,a,b=box
    for u in range(x,a+1):
        for v in range(y,b+1):
            panel((u,v,u,v),shade(color,rng.randint(-7,7)))

rng=random.Random(714)
im=Image.new('RGBA',(16,16))
draw=ImageDraw.Draw(im)
fabric((0,0,15,15),'fafafa')
im.save(root/'textures/entity/field_cloth.png')
for i,(coat,pants,boot,skin,hair) in enumerate([
    ('203951','3c5263','522f23','b77753','3f2925'),
    ('2b4258','4c5246','222431','87513b','271f23'),
    ('365069','594f43','724834','dfaa7e','a25936'),
    ('192e47','2b3645','392729','ad7054','686164')]):
    im=Image.new('RGBA',(64,64))
    draw=ImageDraw.Draw(im)
    fabric((0,0,31,15),hair)
    fabric((8,9,15,15),skin)
    panel((8,9,8,11),hair)
    panel((15,9,15,11),hair)
    for x in (9,13):
        panel((x,10,x+1,10),hair)
        panel((x,11,x+1,11),'e1dcc9')
        panel((x+(x==9),11,x+(x==9),11),'1c2630')
    panel((11,12,12,12),shade(skin,-26))
    panel((10,14,13,14),shade(skin,-43))
    if i in (1,3):
        panel((9,15,14,15),hair)
        panel((10,13,13,13),hair)
    fabric((0,16,15,31),pants)
    fabric((16,16,55,31),coat)
    for y in (21,24,27):
        panel((0,y,15,y),shade(pants,-12))
        panel((23,y,23,y),'e2b765')
        panel((24,y,24,y+1),shade(coat,-22))
    for x in (20,26):
        panel((x,20,x+1,21),'ba914d')
        panel((x,25,x+1,27),shade(coat,14))
    panel((22,20,25,20),'eee3c2')
    panel((23,21,24,21),'a32c37')
    fabric((0,28-i%2,15,31),boot)
    panel((0,31,15,31),'161820')
    panel((0,28,15,28),shade(boot,25))
    fabric((40,29,55,31),boot)
    panel((40,28,55,28),'bb914e')
    panel((40,22,55,22),shade(coat,19))
    if i==3: panel((40,24,55,24),'ceaf69')
    # The standard second head UV is transparent except for a tailored cap.
    fabric((32,0,63,10),coat)
    im.save(root/f'textures/entity/marine_{i}.png')

root = Path(__file__).resolve().parents[1]/'src/main/modules/guns/assets/rmodded'
for directory in ['textures/item','models/item','lang']:
    (root/directory).mkdir(parents=True,exist_ok=True)
names={'harrier':'Harrier Pistol','sentinel':'Sentinel Rifle','bowie':'Breakwater Bowie','brass_knuckles':'Dockside Brass Knuckles','flintlock':'Tollkeeper Flintlock',
       'musket':'Harbor Musket','blunderbuss':'Broadside Blunderbuss','longwatch':'Red Fleet Longwatch Sniper',
       'burst_grenade':'Burst Grenade','smoke_bomb':'Smoke Bomb','fleet_round':'Fleet Round'}
ink='111a29'; brass='e7ac45'; gold='fff19d'; metal='7592ab'; edge='e1f5ff'; wood='8e4930'
for name,title in names.items():
    im=Image.new('RGBA',(32,32))
    draw=ImageDraw.Draw(im)
    def line(a,b,color,width=1):
        draw.line([a,b],fill='#'+color,width=width)
    if name=='bowie':
        draw.polygon([(8,21),(19,10),(23,9),(30,1),(28,11),(12,25)],fill='#'+ink)
        draw.polygon([(10,21),(20,11),(23,10),(28,5),(26,11),(12,23)],fill='#'+metal)
        line((12,23),(26,10),edge,2)
        line((3,29),(10,22),ink,6)
        line((3,29),(10,22),wood,3)
        line((6,18),(15,27),ink,4)
        line((6,18),(15,27),brass,2)
        line((1,27),(5,31),brass,2)
    elif name=='brass_knuckles':
        draw.rounded_rectangle((2,7,29,21),4,fill='#'+brass,outline='#'+ink,width=2)
        for x in (6,12,18,24):
            draw.ellipse((x-2,11,x+2,17),fill=(0,0,0,0),outline='#'+ink)
            panel((x-1,6,x+1,9),gold)
        panel((9,20,22,23),'92572c')
        panel((6,23,25,26),ink)
        panel((7,23,24,24),brass)
    elif name in ('burst_grenade','smoke_bomb'):
        c='ae3940' if name=='burst_grenade' else '449ba8'
        draw.ellipse((16,2,24,10),outline='#'+brass,width=2)
        panel((11,5,18,11),ink)
        draw.rounded_rectangle((6,9,23,28),5,fill='#'+ink)
        for x in (8,13,18):
            for y in (12,17,22):
                panel((x,y,x+3,y+3),shade(c,20-(x-8)*4))
        line((10,5),(22,6),edge,2)
        line((22,6),(26,17),metal,2)
        if name=='smoke_bomb': panel((8,17,21,20),'e6e7dd')
    elif name=='fleet_round':
        for x,y in [(10,11),(18,6)]:
            panel((x,y,x+5,y+15),ink)
            panel((x+1,y+1,x+4,y+13),brass)
            panel((x+1,y+1,x+1,y+13),gold)
            panel((x+1,y-4,x+4,y+1),'b86b41')
            panel((x+2,y-6,x+3,y-3),edge)
    else:
        # Draw on a horizontal work surface, then rasterize to the handheld diagonal.
        im=Image.new('RGBA',(46,46)); draw=ImageDraw.Draw(im)
        short=name in ('flintlock','harrier')
        end=35 if short else 42
        x=12 if short else 3
        panel((x,22,26,26),ink)
        panel((x+1,23,24,25),wood)
        panel((x,22,x+1,27),brass)
        panel((17,20,end,24),ink)
        panel((18,21,end-1,22),metal)
        panel((20,21,end-2,21),edge)
        panel((18,24,27,24),brass)
        panel((19,23,21,25),gold)
        panel((21,26,23,27),brass)
        line((17,24),(14,30),ink,5)
        line((17,24),(14,30),wood,3)
        for a in (28,end-3):panel((a,20,a+1,24),brass)
        if name=='longwatch':
            panel((17,16,29,19),ink)
            panel((18,17,28,17),metal)
            panel((28,15,30,19),'bc3840')
            panel((30,16,30,18),'ff836a')
            panel((6,23,10,23),'dc4042')
        if name=='blunderbuss':
            draw.polygon([(32,20),(41,16),(41,27),(32,24)],fill='#'+brass,outline='#'+ink)
            panel((39,17,40,26),gold)
        if short: panel((17,17,18,20),brass)
        if name=='musket':panel((23,23,34,24),'2fa49d')
        if name=='sentinel':
            panel((5,21,17,25),'263846')
            panel((13,21,34,24),'425661')
            panel((23,25,27,30),ink)
            panel((24,25,25,29),'647682')
            panel((19,18,24,20),ink)
            panel((21,19,23,19),'53dfce')
            for x in range(28,35,2): panel((x,22,x,23),ink)
        if name=='harrier':
            panel((12,21,34,25),ink)
            panel((14,20,33,23),'627582')
            panel((15,20,31,20),'b8d9df')
            panel((14,24,18,30),'1e2a38')
            panel((15,26,16,29),'3b596d')
            panel((31,19,32,20),'ff8f4a')
            for x in range(15,22,2): panel((x,21,x,23),ink)
        im=im.rotate(45,resample=Image.Resampling.NEAREST).crop((7,7,39,39))
    im.save(root/f'textures/item/{name}.png')
    model={'parent':'minecraft:item/'+('generated' if name in ('burst_grenade','smoke_bomb','fleet_round') else 'handheld'),
           'textures':{'layer0':'rmodded:item/'+name}}
    (root/f'models/item/{name}.json').write_text(json.dumps(model,indent=2)+'\n')
p=root/'lang/en_us.json'
lang={"item.rmodded."+k:v for k,v in names.items()}
lang['guns.rmodded.empty']='You need a Fleet Round.'
lang['entity.rmodded.fleet_charge']='Thrown Charge'
p.write_text(json.dumps(lang,indent=2)+'\n')
