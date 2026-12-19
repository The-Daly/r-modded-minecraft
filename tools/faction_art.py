"""Derive original uniform skins for the fictional REMMY factions.

The American skins (marine_0..3.png, made by tools/military_art.py) define
the UV layout. Every blue uniform pixel is re-dyed into the faction's
palette, then a seeded camouflage pattern and a faction armband are added.
Skin, hair, boots, buckles and insignia keep their original colours.

Writes textures/entity/marine_<faction>_<kit>.png. Run after military_art.py:
    python tools/faction_art.py
"""
import colorsys
import random
from pathlib import Path
from PIL import Image

ENTITY = Path(__file__).resolve().parents[1] / 'src/main/modules/military/assets/rmodded/textures/entity'

# faction path -> (base hue 0..1, saturation, value scale, camo colours, armband colour)
FACTIONS = {
    'russian_expeditionary': (0.21, 0.34, 1.10,
                              [(58, 66, 40), (92, 96, 62), (44, 40, 30)], (176, 40, 36)),
    'free_company': (0.09, 0.30, 1.35,
                     [(120, 98, 70), (78, 62, 44), (40, 36, 34)], (30, 30, 30)),
}

# Outer arm faces on a 64x64 skin (right arm 40..55, left arm 32..47 / 48..63 row 52..63).
ARMBAND_ROWS = [(40, 23, 55, 24), (32, 55, 47, 56)]


def is_uniform(r, g, b):
    return b > r + 10 and b >= g and max(r, g, b) < 140


def recolor(src, faction, kit):
    hue, sat, val, camo, band = FACTIONS[faction]
    rng = random.Random(f'{faction}:{kit}')
    out = src.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if not a or not is_uniform(r, g, b):
                continue
            _, _, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            v = min(1.0, v * val)
            if rng.random() < 0.22:  # blotchy camouflage, clustered by 2x2 cells
                cr, cg, cb = camo[((x // 2) * 7 + (y // 2) * 13 + kit) % len(camo)]
            else:
                fr, fg, fb = colorsys.hsv_to_rgb(hue, sat, v)
                cr, cg, cb = int(fr * 255), int(fg * 255), int(fb * 255)
            px[x, y] = (cr, cg, cb, a)
    for x0, y0, x1, y1 in ARMBAND_ROWS:
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if px[x, y][3]:
                    px[x, y] = band + (255,)
    return out


def main():
    count = 0
    for kit in range(4):
        src = Image.open(ENTITY / f'marine_{kit}.png').convert('RGBA')
        for faction in FACTIONS:
            recolor(src, faction, kit).save(ENTITY / f'marine_{faction}_{kit}.png')
            count += 1
    print(f'wrote {count} faction skins to {ENTITY}')


if __name__ == '__main__':
    main()
