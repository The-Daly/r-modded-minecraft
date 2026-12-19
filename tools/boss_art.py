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


if __name__ == '__main__':
    hollow_guardian()
    heartwood()
    print('wrote boss textures')
