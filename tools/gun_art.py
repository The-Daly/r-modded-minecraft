"""Generate original 32x32 item sprites for the modern arsenal.

Each weapon is described as a side profile (muzzle to the right) made of
rectangles on a small grid. The profile is rotated 45 degrees so the muzzle
points to the upper right, like vanilla handheld items, then sampled down to
32x32 with a dark outline. Ammunition is drawn directly upright.

Run:  python tools/gun_art.py
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/modules/guns/assets/rmodded'
TEX = ROOT / 'textures/item'
MODELS = ROOT / 'models/item'

# Palette
STEEL = (58, 62, 70)
STEEL_HI = (96, 102, 112)
BLACK = (34, 35, 40)
POLY = (44, 46, 42)
OD = (86, 92, 60)
WOOD = (122, 74, 40)
WOOD_HI = (156, 100, 56)
TAN = (176, 150, 104)
CHROME = (168, 172, 180)
CHROME_HI = (214, 218, 224)
BRASS = (196, 152, 62)
BRASS_HI = (232, 196, 104)
COPPER = (170, 96, 58)
RED = (150, 44, 40)
OUTLINE = (20, 20, 24)

# Profiles: (u0, v0, u1, v1, colour), inclusive cells. u grows towards the
# muzzle, v grows downwards. Grid is 46 x 18.
GUNS = {
    'rpg': [  # shoulder tube, grip and sight, loaded warhead
        (4, 6, 30, 10, OD), (4, 6, 30, 6, TAN), (4, 10, 30, 10, (64, 70, 44)),
        (0, 5, 3, 11, BLACK), (31, 4, 34, 12, STEEL), (35, 5, 41, 11, STEEL_HI), (42, 6, 44, 10, STEEL),
        (13, 11, 15, 15, BLACK), (19, 11, 21, 14, BLACK), (16, 3, 18, 5, BLACK),
    ],
    'ak47': [  # wooden furniture, curved magazine, gas tube
        (0, 6, 9, 10, WOOD), (2, 9, 8, 12, WOOD), (0, 6, 9, 6, WOOD_HI),
        (10, 5, 24, 9, STEEL), (10, 5, 24, 5, STEEL_HI),
        (13, 10, 15, 14, WOOD), (17, 10, 20, 12, STEEL), (18, 13, 21, 15, STEEL), (19, 16, 22, 17, STEEL),
        (25, 6, 33, 9, WOOD), (25, 6, 33, 6, WOOD_HI),
        (25, 4, 38, 4, STEEL), (34, 6, 44, 7, STEEL), (40, 4, 40, 5, STEEL), (43, 5, 43, 5, STEEL),
    ],
    'ak74u': [  # short carbine, folding stock frame, plum magazine
        (4, 6, 5, 9, STEEL), (4, 6, 11, 6, STEEL), (4, 9, 11, 9, STEEL),
        (12, 5, 24, 9, STEEL), (12, 5, 24, 5, STEEL_HI),
        (14, 10, 16, 14, BLACK), (18, 10, 21, 12, COPPER), (19, 13, 22, 15, COPPER),
        (25, 6, 30, 9, COPPER), (25, 4, 31, 4, STEEL),
        (31, 6, 36, 7, STEEL), (36, 5, 38, 8, STEEL_HI),
    ],
    'm16': [  # carry handle, triangle handguard, straight magazine
        (0, 6, 9, 10, BLACK), (1, 10, 6, 11, BLACK),
        (10, 5, 24, 9, POLY), (10, 5, 24, 5, STEEL_HI),
        (13, 3, 21, 3, BLACK), (13, 3, 13, 4, BLACK), (21, 3, 21, 4, BLACK),
        (12, 10, 14, 14, BLACK), (17, 10, 20, 16, STEEL),
        (25, 6, 33, 9, BLACK), (25, 7, 33, 7, POLY),
        (34, 7, 44, 7, STEEL), (37, 4, 37, 6, BLACK),
    ],
    'm14': [  # long wooden stock, battle rifle
        (0, 6, 14, 10, WOOD), (0, 6, 14, 6, WOOD_HI), (3, 10, 11, 12, WOOD),
        (15, 6, 26, 9, STEEL), (15, 5, 26, 5, STEEL_HI),
        (17, 10, 19, 12, STEEL), (21, 10, 24, 14, STEEL),
        (27, 7, 36, 9, WOOD), (27, 7, 36, 7, WOOD_HI),
        (27, 6, 44, 6, STEEL), (42, 4, 42, 5, STEEL), (44, 5, 45, 7, STEEL),
    ],
    'm249': [  # light machine gun, box drum, bipod
        (0, 5, 8, 10, POLY), (0, 5, 8, 5, STEEL_HI),
        (9, 4, 25, 9, BLACK), (9, 4, 25, 4, STEEL_HI),
        (12, 10, 14, 13, BLACK), (16, 10, 23, 15, OD), (16, 10, 23, 10, TAN),
        (26, 5, 31, 9, POLY), (32, 6, 44, 7, STEEL), (28, 3, 30, 3, BLACK),
        (38, 8, 38, 13, STEEL), (36, 13, 40, 13, STEEL),
    ],
    'm60': [  # general purpose MG, ammo belt, long barrel
        (0, 6, 9, 10, POLY), (1, 10, 7, 11, POLY),
        (10, 5, 24, 9, OD), (10, 5, 24, 5, TAN),
        (13, 10, 15, 13, POLY),
        (18, 10, 18, 11, BRASS), (19, 11, 19, 12, BRASS_HI), (20, 12, 20, 13, BRASS), (21, 13, 21, 14, BRASS_HI), (22, 14, 22, 15, BRASS),
        (25, 6, 29, 9, OD), (30, 6, 45, 7, STEEL), (34, 4, 35, 5, STEEL_HI),
        (40, 8, 40, 12, STEEL), (38, 12, 42, 12, STEEL),
    ],
    'ump45': [  # boxy SMG, straight mag, folding stock
        (6, 6, 7, 10, BLACK), (6, 6, 12, 6, BLACK), (6, 10, 12, 10, BLACK),
        (13, 4, 30, 9, POLY), (13, 4, 30, 4, STEEL_HI),
        (16, 10, 18, 14, POLY), (21, 10, 24, 17, BLACK),
        (31, 6, 35, 7, STEEL), (26, 10, 29, 11, POLY),
    ],
    'glock': [  # compact polymer pistol
        (14, 6, 33, 9, POLY), (14, 6, 33, 6, STEEL_HI), (15, 7, 32, 7, BLACK),
        (14, 10, 19, 16, BLACK), (15, 10, 18, 10, POLY),
        (21, 10, 23, 12, BLACK), (31, 5, 31, 5, STEEL_HI),
    ],
    'desert_eagle': [  # large chrome pistol
        (12, 5, 35, 9, CHROME), (12, 5, 35, 5, CHROME_HI), (12, 9, 35, 9, STEEL),
        (14, 10, 20, 17, BLACK), (15, 10, 19, 10, STEEL),
        (22, 10, 24, 12, CHROME), (33, 4, 33, 4, CHROME_HI), (13, 4, 14, 4, STEEL),
    ],
}

AMMO = {  # body colour, tip colour, casing count, height
    'he_rocket': (OD, STEEL_HI, 1, 22),
    'incendiary_rocket': (RED, BRASS_HI, 1, 22),
    'light_round': (BRASS, COPPER, 3, 9),
    'medium_round': (BRASS, COPPER, 2, 14),
    'heavy_round': (BRASS, RED, 1, 22),
}


def profile_image(cells, scale=8):
    w, h = 46, 18
    im = Image.new('RGBA', (w * scale, h * scale))
    d = ImageDraw.Draw(im)
    for u0, v0, u1, v1, c in cells:
        d.rectangle((u0 * scale, v0 * scale, (u1 + 1) * scale - 1, (v1 + 1) * scale - 1), fill=c + (255,))
    return im


def outline(im):
    out = im.copy()
    px, src = out.load(), im.load()
    n = im.size[0]
    for y in range(n):
        for x in range(n):
            if src[x, y][3]:
                continue
            if any(0 <= x + dx < n and 0 <= y + dy < n and src[x + dx, y + dy][3]
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = OUTLINE + (255,)
    return out


def gun_sprite(cells):
    big = profile_image(cells).rotate(45, resample=Image.NEAREST, expand=True)
    big = big.crop(big.getbbox())
    side = max(big.size)
    square = Image.new('RGBA', (side, side))
    square.paste(big, ((side - big.size[0]) // 2, (side - big.size[1]) // 2))
    small = square.resize((30, 30), Image.NEAREST)
    canvas = Image.new('RGBA', (32, 32))
    canvas.paste(small, (1, 1))
    px = canvas.load()
    for y in range(32):  # hard alpha, no half-transparent pixels
        for x in range(32):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, 255) if a >= 128 else (0, 0, 0, 0)
    return outline(canvas)


def shade(c, k):
    return tuple(max(0, min(255, v + k)) for v in c)


def ammo_sprite(body, tip, count, height):
    im = Image.new('RGBA', (32, 32))
    d = ImageDraw.Draw(im)
    width = 6 if count > 1 else 8
    gap = 2
    total = count * width + (count - 1) * gap
    x0 = (32 - total) // 2
    base = 27
    for i in range(count):
        x = x0 + i * (width + gap)
        top = base - height + (i % 2) * 3
        tip_h = max(3, height // 3)
        d.rectangle((x, top + tip_h, x + width - 1, base), fill=body + (255,))
        d.rectangle((x, top + tip_h, x + 1, base), fill=shade(body, 36) + (255,))
        d.rectangle((x + 1, top + 1, x + width - 2, top + tip_h), fill=tip + (255,))
        d.rectangle((x + 2, top, x + width - 3, top), fill=tip + (255,))
        d.rectangle((x + 1, top + 1, x + 1, top + tip_h - 1), fill=shade(tip, 40) + (255,))
        d.rectangle((x, base - 1, x + width - 1, base - 1), fill=shade(body, -50) + (255,))
    return outline(im)


def write_model(name):
    parent = 'minecraft:item/generated' if name in AMMO else 'minecraft:item/handheld'
    (MODELS / f'{name}.json').write_text(
        '{\n  "parent": "%s",\n  "textures": {\n    "layer0": "rmodded:item/%s"\n  }\n}\n' % (parent, name))


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    for name, cells in GUNS.items():
        gun_sprite(cells).save(TEX / f'{name}.png')
        write_model(name)
    for name, spec in AMMO.items():
        ammo_sprite(*spec).save(TEX / f'{name}.png')
        write_model(name)
    print(f'wrote {len(GUNS) + len(AMMO)} sprites to {TEX}')


if __name__ == '__main__':
    main()
