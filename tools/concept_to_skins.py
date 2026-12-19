"""Fit approved character art onto standard 64x64 Minecraft humanoid UV islands.

The high resolution illustrations are source art. This conversion retains the
existing side/top UVs and replaces the visible front faces with sampled art.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
TEX = ROOT / 'src/main/modules/casino/assets/rmodded/textures/entity'
HOST_ART = ROOT / 'docs/casino_hostess_art_direction.png'
DANCER_ART = ROOT / 'docs/casino_dancers_art_direction.png'

def face(dst, src, src_box, dst_box):
    w, h = dst_box[2]-dst_box[0], dst_box[3]-dst_box[1]
    crop = src.crop(src_box).convert('RGBA').resize((w, h), Image.Resampling.LANCZOS)
    dst.paste(crop, dst_box[:2], crop)

def convert_hostess():
    art = Image.open(HOST_ART)
    out = Image.open(TEX / 'casino_hostess.png').convert('RGBA')
    face(out, art, (160, 155, 385, 353), (8, 8, 16, 16))
    face(out, art, (325, 355, 580, 749), (20, 20, 28, 32))
    face(out, art, (840, 355, 1035, 749), (32, 20, 40, 32))
    face(out, art, (125, 355, 330, 749), (44, 20, 48, 32))
    face(out, art, (590, 355, 855, 749), (36, 52, 40, 64))
    face(out, art, (330, 862, 575, 1234), (4, 20, 8, 32))
    face(out, art, (575, 862, 885, 1234), (20, 52, 24, 64))
    out.save(TEX / 'casino_hostess.png')

def convert_dancers():
    art = Image.open(DANCER_ART)
    width = art.width / 5
    for i in range(5):
        cx = int((i + .5) * width)
        out = Image.open(TEX / f'casino_dancer_{i+1}.png').convert('RGBA')
        face(out, art, (cx-55, 65, cx+55, 217), (8, 8, 16, 16))
        face(out, art, (cx-85, 220, cx+85, 550), (20, 20, 28, 32))
        face(out, art, (cx-125, 240, cx-75, 565), (44, 20, 48, 32))
        face(out, art, (cx+75, 240, cx+125, 565), (36, 52, 40, 64))
        face(out, art, (cx-65, 545, cx, 870), (4, 20, 8, 32))
        face(out, art, (cx, 545, cx+65, 870), (20, 52, 24, 64))
        out.save(TEX / f'casino_dancer_{i+1}.png')

if __name__ == '__main__':
    convert_hostess()
    convert_dancers()
