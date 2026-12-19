"""Original textures for Legends & Dungeons bosses and trophies.  Run: python tools/boss_art.py"""
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / 'src/main/modules/bosses/assets/rmodded'


def hollow_guardian():
    rng = random.Random(1213)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    bark = [(74, 52, 34), (86, 62, 40), (62, 44, 29), (98, 72, 46)]
    moss = [(70, 104, 46), (88, 126, 54), (56, 86, 38)]
    for y in range(64):
        for x in range(64):
            c = bark[(x // 2 + y * 3 + rng.randint(0, 1)) % len(bark)]
            if (y % 7 == 0 and rng.random() < 0.6):
                c = (50, 35, 24)  # bark grain
            if rng.random() < 0.16 or (y < 8 and rng.random() < 0.5):
                c = moss[rng.randrange(len(moss))]
            px[x, y] = c + (255,)
    # Hollow face: dark cavity with glowing eyes (head front is x 8..15, y 8..15).
    for y in range(10, 16):
        for x in range(9, 15):
            px[x, y] = (26, 18, 12, 255)
    for x in (10, 13):
        px[x, 11] = (214, 255, 120, 255)
        px[x + 1, 11] = (170, 230, 90, 255)
    for x in range(10, 14):
        px[x, 14] = (40, 28, 18, 255)
    # Hat layer (x 32..63, y 0..15): leave transparent except a mossy crown.
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(40, 48):
        px[x, 7] = moss[x % 3] + (255,)
    # Glowing heart knot on the chest (body front x 20..27, y 20..31).
    for (x, y) in [(23, 23), (24, 23), (23, 24), (24, 24), (22, 24), (25, 24), (23, 25), (24, 25)]:
        px[x, y] = (196, 240, 104, 255)
    (ROOT / 'textures/entity').mkdir(parents=True, exist_ok=True)
    im.save(ROOT / 'textures/entity/hollow_guardian.png')


def heartwood():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.5:
                ring = int(d) % 2
                px[x, y] = ((112, 78, 46) if ring else (138, 98, 58)) + (255,)
            if d < 2.6:
                px[x, y] = (196, 240, 104, 255)
            if 6.5 <= d < 7.4:
                px[x, y] = (40, 28, 18, 255)
    (ROOT / 'textures/item').mkdir(parents=True, exist_ok=True)
    im.save(ROOT / 'textures/item/hollow_heartwood.png')


def goblin_king():
    rng = random.Random(4417)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    skin = [(92, 128, 60), (104, 140, 66), (84, 116, 54)]
    robe = [(112, 34, 40), (128, 42, 46), (98, 28, 34)]
    for y in range(64):
        for x in range(64):
            if y < 16:
                c = skin[rng.randrange(3)]
            elif y < 32 and 16 <= x < 40:
                c = robe[rng.randrange(3)]
            elif y < 32 and x < 16:
                c = (70, 52, 38) if rng.random() < 0.8 else (56, 40, 30)  # legs
            else:
                c = skin[rng.randrange(3)] if x >= 40 else robe[rng.randrange(3)]
            px[x, y] = c + (255,)
    for x in range(20, 28):
        px[x, 26] = (214, 170, 60, 255)  # gold belt
    for x in (10, 13):
        px[x, 11] = (250, 214, 60, 255)  # eyes
    for x in range(10, 14):
        px[x, 14] = (40, 30, 20, 255)
    px[9, 12] = px[14, 12] = (70, 100, 44, 255)
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(40, 48):  # crown band on the hat layer front
        px[x, 8] = (230, 186, 64, 255)
        if x % 2 == 0:
            px[x, 7] = (250, 214, 90, 255)
    (ROOT / 'textures/entity').mkdir(parents=True, exist_ok=True)
    im.save(ROOT / 'textures/entity/goblin_king.png')


def crown():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for x in range(2, 14):
        for y in range(9, 13):
            px[x, y] = (214, 170, 60, 255) if y != 12 else (170, 128, 40, 255)
    for x in (2, 5, 8, 11, 13):
        for y in range(5, 9):
            px[x, y] = (230, 186, 64, 255)
    px[7, 10] = (200, 40, 50, 255)
    px[4, 10] = px[10, 10] = (60, 120, 210, 255)
    im.save(ROOT / 'textures/item/goblin_crown.png')


def pharaoh():
    rng = random.Random(907)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    wrap = [(206, 192, 156), (190, 176, 140), (220, 208, 172), (176, 160, 124)]
    for y in range(64):
        for x in range(64):
            c = wrap[(y + rng.randint(0, 2)) % len(wrap)]
            if y % 3 == 0 and rng.random() < 0.5:
                c = (150, 134, 100)  # bandage seams
            px[x, y] = c + (255,)
    for x in range(9, 15):  # dark face slit
        for y in range(10, 13):
            px[x, y] = (30, 24, 18, 255)
    px[10, 11] = px[13, 11] = (90, 220, 230, 255)  # glowing eyes
    for x in range(20, 28):  # gold collar
        px[x, 20] = (214, 170, 60, 255)
        px[x, 21] = (40, 90, 170, 255) if x % 2 else (214, 170, 60, 255)
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(40, 48):  # striped headdress band on the hat layer
        for y in range(8, 10):
            px[x, y] = (214, 170, 60, 255) if (x + y) % 2 else (40, 90, 170, 255)
    im.save(ROOT / 'textures/entity/forgotten_pharaoh.png')


def scarab():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(3, 14):
        for x in range(4, 12):
            if ((x - 7.5) / 4) ** 2 + ((y - 8.5) / 5.5) ** 2 <= 1:
                px[x, y] = (214, 170, 60, 255) if x != 7 and x != 8 else (170, 128, 40, 255)
    for (x, y) in [(3, 6), (12, 6), (3, 10), (12, 10), (6, 2), (9, 2)]:
        px[x, y] = (140, 100, 30, 255)
    px[6, 5] = px[9, 5] = (40, 90, 170, 255)
    im.save(ROOT / 'textures/item/golden_scarab.png')


def knight():
    rng = random.Random(3307)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    steel = [(108, 112, 120), (92, 96, 104), (124, 128, 136), (80, 84, 92)]
    for y in range(64):
        for x in range(64):
            c = steel[(x + y + rng.randint(0, 1)) % len(steel)]
            if rng.random() < 0.08:
                c = (120, 72, 50)  # rust
            px[x, y] = c + (255,)
    for x in range(8, 16):  # visor slit
        px[x, 11] = (16, 16, 20, 255)
    px[10, 11] = px[13, 11] = (150, 200, 255, 255)  # spectral eyes
    for y in range(20, 32):  # tattered tabard
        for x in range(21, 27):
            px[x, y] = (70, 30, 36, 255) if rng.random() > 0.15 else (0, 0, 0, 0)
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(42, 46):  # plume
        px[x, 0] = px[x, 1] = (150, 30, 40, 255)
    im.save(ROOT / 'textures/entity/fallen_knight.png')


def sigil():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(2, 14):
        for x in range(3, 13):
            if y < 9 or abs(x - 7.5) < (14 - y) * 0.9:
                px[x, y] = (120, 124, 132, 255)
    for y in range(4, 12):
        px[7, y] = px[8, y] = (150, 30, 40, 255)
    for x in range(5, 11):
        px[x, 6] = (150, 30, 40, 255)
    im.save(ROOT / 'textures/item/fallen_sigil.png')


def matriarch():
    rng = random.Random(5521)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    robe = [(170, 210, 236), (150, 196, 228), (190, 224, 244), (130, 180, 220)]
    for y in range(64):
        for x in range(64):
            c = robe[(x // 3 + y + rng.randint(0, 1)) % len(robe)]
            if rng.random() < 0.06:
                c = (240, 250, 255)  # frost glints
            px[x, y] = c + (255,)
    for y in range(8, 16):  # pale face
        for x in range(8, 16):
            px[x, y] = (214, 230, 240, 255)
    px[10, 11] = px[13, 11] = (40, 120, 220, 255)
    for x in range(10, 14):
        px[x, 14] = (120, 150, 180, 255)
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(40, 48):  # ice crown points
        px[x, 8] = (200, 236, 255, 255)
        if x % 2:
            px[x, 7] = px[x, 6] = (230, 248, 255, 255)
    im.save(ROOT / 'textures/entity/frost_matriarch.png')


def diadem():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for x in range(2, 14):
        px[x, 11] = px[x, 12] = (170, 210, 236, 255)
    for x, h in [(3, 3), (5, 5), (8, 7), (10, 5), (12, 3)]:
        for y in range(11 - h, 11):
            px[x, y] = (210, 240, 255, 255)
    px[8, 9] = (40, 120, 220, 255)
    im.save(ROOT / 'textures/item/frost_diadem.png')


def broodmother():
    # Spider model UVs on a 64x32 sheet: chitin with a crimson hourglass and many eyes.
    rng = random.Random(6603)
    im = Image.new('RGBA', (64, 32))
    px = im.load()
    chitin = [(36, 30, 36), (46, 38, 44), (28, 24, 30), (54, 44, 50)]
    for y in range(32):
        for x in range(64):
            px[x, y] = chitin[(x + y * 2 + rng.randint(0, 1)) % 4] + (255,)
    for (x, y) in [(42, 16), (43, 16), (42, 17), (43, 17), (41, 18), (44, 18), (42, 19), (43, 19)]:
        px[x, y] = (170, 30, 40, 255)  # hourglass on the abdomen
    for (x, y) in [(33, 9), (35, 9), (37, 9), (39, 9), (34, 11), (38, 11)]:
        px[x, y] = (230, 60, 50, 255)  # eyes on the head front
    im.save(ROOT / 'textures/entity/broodmother.png')


def fang():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(2, 14):
        w = max(1, (14 - y) // 3)
        for x in range(7 - w, 8 + w):
            px[x, y] = (230, 224, 210, 255) if y < 11 else (120, 200, 90, 255)
    im.save(ROOT / 'textures/item/brood_fang.png')


def titan():
    rng = random.Random(7741)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    rock = [(46, 40, 42), (58, 50, 50), (36, 32, 34), (70, 60, 58)]
    for y in range(64):
        for x in range(64):
            c = rock[(x // 2 + y // 2 + rng.randint(0, 1)) % 4]
            if rng.random() < 0.13:
                c = (230, 110, 30) if rng.random() < 0.6 else (250, 190, 60)  # molten seams
            px[x, y] = c + (255,)
    for y in range(10, 14):
        for x in (10, 13):
            px[x, y] = (255, 210, 80, 255)  # burning eyes
    for x in range(9, 15):
        px[x, 14] = (240, 120, 30, 255)
    for (x, y) in [(23, 22), (24, 22), (23, 23), (24, 23), (22, 23), (25, 23), (23, 24), (24, 24)]:
        px[x, y] = (255, 160, 40, 255)  # core
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    im.save(ROOT / 'textures/entity/cinder_titan.png')


def core():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6:
                px[x, y] = (255, 200, 70, 255) if d < 2.5 else (230, 110, 30, 255) if d < 4.2 else (60, 50, 50, 255)
    im.save(ROOT / 'textures/item/titan_core.png')


def admiral():
    rng = random.Random(8812)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    coat = [(30, 44, 70), (36, 52, 80), (24, 36, 60)]
    flesh = [(70, 120, 110), (60, 104, 96), (82, 136, 120)]
    for y in range(64):
        for x in range(64):
            if y < 16 or x >= 40:
                c = flesh[rng.randrange(3)]
            else:
                c = coat[rng.randrange(3)]
            if rng.random() < 0.07:
                c = (52, 90, 50)  # kelp and barnacles
            px[x, y] = c + (255,)
    for x in range(20, 28):
        px[x, 21] = (214, 170, 60, 255)  # gold braid
    px[21, 24] = px[26, 24] = (214, 170, 60, 255)
    px[10, 11] = px[13, 11] = (120, 255, 230, 255)
    for x in range(10, 14):
        px[x, 14] = (30, 60, 50, 255)
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(38, 50):  # bicorne hat
        for y in range(6, 9):
            px[x, y] = (20, 24, 36, 255)
        px[x, 8] = (214, 170, 60, 255)
    im.save(ROOT / 'textures/entity/drowned_admiral.png')


def compass():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.5:
                px[x, y] = (60, 104, 96, 255) if d > 5.3 else (200, 214, 200, 255)
    for i in range(-4, 5):
        px[7 + (i > 0), 7 + i] = (40, 200, 180, 255)
    im.save(ROOT / 'textures/item/drowned_compass.png')


def commander():
    rng = random.Random(9934)
    im = Image.new('RGBA', (64, 64))
    px = im.load()
    fatigue = [(78, 82, 70), (66, 70, 60), (90, 94, 78), (58, 60, 52)]
    for y in range(64):
        for x in range(64):
            c = fatigue[(x // 2 + y // 3 + rng.randint(0, 1)) % 4]
            if y < 16 and 8 <= x < 16 and 8 <= y:
                c = (176, 134, 104)
            px[x, y] = c + (255,)
    for x in range(8, 16):
        px[x, 10] = (40, 40, 44, 255)  # visor band
    px[10, 11] = px[13, 11] = (30, 30, 30, 255)
    for x in range(20, 28):
        for y in range(20, 32):
            if y in (21, 26):
                px[x, y] = (40, 40, 40, 255)  # webbing straps
    px[22, 22] = px[23, 22] = (220, 190, 60, 255)  # rank pin
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(38, 50):  # helmet brim
        for y in range(6, 9):
            px[x, y] = (60, 64, 54, 255)
    px[43, 7] = px[44, 7] = (180, 60, 44, 255)
    im.save(ROOT / 'textures/entity/iron_commander.png')


def star():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    import math
    pts = []
    for i in range(10):
        r = 7 if i % 2 == 0 else 3
        a = -math.pi / 2 + i * math.pi / 5
        pts.append((7.5 + r * math.cos(a), 7.5 + r * math.sin(a)))
    for y in range(16):
        for x in range(16):
            inside = False
            j = len(pts) - 1
            for i in range(len(pts)):
                xi, yi = pts[i]; xj, yj = pts[j]
                if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi + 1e-9) + xi:
                    inside = not inside
                j = i
            if inside:
                px[x, y] = (220, 190, 60, 255)
    px[7, 7] = px[8, 8] = (180, 60, 44, 255)
    im.save(ROOT / 'textures/item/command_star.png')


if __name__ == '__main__':
    commander()
    star()
    admiral()
    compass()
    titan()
    core()
    broodmother()
    fang()
    matriarch()
    diadem()
    knight()
    sigil()
    pharaoh()
    scarab()
    hollow_guardian()
    heartwood()
    goblin_king()
    crown()
    print('wrote boss textures')
