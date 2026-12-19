"""Original block textures, models and blockstates for Remy's Big Slot House stations.  Run: python tools/casino_art.py"""
import json
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / 'src/main/modules/casino/assets/rmodded'
TEX = ROOT / 'textures/block'


def noise(px, box, base, amt, rng):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = tuple(max(0, min(255, c + rng.randint(-amt, amt))) for c in base) + (255,)


def felt(color, accent, seed, pattern):
    rng = random.Random(seed)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    noise(px, (0, 0, 16, 16), color, 6, rng)
    for i in range(16):  # wooden rail around the felt
        for c in (0, 15):
            px[i, c] = px[c, i] = (96, 58, 30, 255)
    for (x, y) in pattern:
        px[x, y] = accent + (255,)
    return im


def wood_side(seed, trim):
    rng = random.Random(seed)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    noise(px, (0, 0, 16, 16), (110, 66, 34), 8, rng)
    for x in range(16):
        px[x, 0] = px[x, 1] = trim + (255,)
        px[x, 15] = (60, 36, 18, 255)
    return im


def slot_front(body, reel_syms, seed):
    rng = random.Random(seed)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    noise(px, (0, 0, 16, 16), body, 8, rng)
    for x in range(2, 14):  # reel window
        for y in range(5, 10):
            px[x, y] = (236, 236, 228, 255)
    for i, col in enumerate(reel_syms):
        for dx in range(2):
            for dy in range(2):
                px[3 + i * 4 + dx, 6 + dy] = col + (255,)
    for x in range(2, 14):
        px[x, 2] = (255, 214, 60, 255) if x % 2 else (255, 120, 40, 255)  # marquee lights
    px[14, 7] = px[14, 8] = (200, 30, 30, 255)  # lever knob
    for x in range(4, 12):
        px[x, 12] = (40, 40, 40, 255)  # coin tray
    return im


def wheel_face(seed):
    im = Image.new('RGBA', (16, 16)); px = im.load()
    cols = [(200, 40, 40), (240, 200, 50), (80, 190, 80), (80, 150, 230), (160, 80, 200), (240, 140, 40)]
    import math
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 7.5:
                a = (math.atan2(y - 7.5, x - 7.5) + math.pi) / (2 * math.pi)
                px[x, y] = cols[int(a * 12) % 6] + (255,)
                if d < 1.6:
                    px[x, y] = (255, 214, 60, 255)
            else:
                px[x, y] = (90, 52, 26, 255)
    px[7, 0] = px[8, 0] = (250, 250, 250, 255)
    return im


def cashier(seed):
    rng = random.Random(seed)
    im = Image.new('RGBA', (16, 16)); px = im.load()
    noise(px, (0, 0, 16, 16), (220, 214, 200), 5, rng)
    for x in range(2, 14):
        for y in range(3, 10):
            px[x, y] = (40, 60, 70, 255)
    for x in range(2, 14, 3):
        for y in range(3, 10):
            px[x, y] = (200, 170, 70, 255)  # brass bars
    for x in range(1, 15):
        px[x, 11] = (200, 170, 70, 255)
    return im


SPECS = {
    # id: (top, side) builders
    'redstone_slots': (lambda: slot_front((150, 30, 30), [(200, 30, 30), (60, 200, 60), (255, 214, 60)], 1), 'slot'),
    'dragon_luck_slots': (lambda: slot_front((70, 20, 90), [(120, 40, 160), (255, 214, 60), (120, 40, 160)], 2), 'slot'),
    'roulette_table': (lambda: felt((30, 110, 50), (200, 40, 40), 3, [(x, y) for x in range(5, 11) for y in range(5, 11) if (x + y) % 2]), 'table'),
    'high_limit_roulette_table': (lambda: felt((70, 20, 60), (255, 214, 60), 4, [(x, y) for x in range(5, 11) for y in range(5, 11) if (x + y) % 2]), 'table'),
    'blackjack_table': (lambda: felt((30, 110, 50), (240, 240, 230), 5, [(x, 4) for x in range(3, 13)] + [(4, 8), (7, 9), (10, 8)]), 'table'),
    'high_limit_blackjack_table': (lambda: felt((70, 20, 60), (255, 214, 60), 6, [(x, 4) for x in range(3, 13)] + [(4, 8), (7, 9), (10, 8)]), 'table'),
    'dice_table': (lambda: felt((20, 70, 120), (240, 240, 230), 7, [(5, 5), (6, 6), (7, 7), (9, 9), (10, 10), (9, 5), (10, 6)]), 'table'),
    'baccarat_table': (lambda: felt((30, 110, 50), (60, 120, 220), 8, [(x, 6) for x in range(3, 8)] + [(x, 9) for x in range(8, 13)]), 'table'),
    'high_limit_baccarat_table': (lambda: felt((70, 20, 60), (60, 120, 220), 9, [(x, 6) for x in range(3, 8)] + [(x, 9) for x in range(8, 13)]), 'table'),
    'fortune_wheel': (lambda: wheel_face(10), 'wheel'),
    'cashier_window': (lambda: cashier(11), 'cashier'),
}


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    (ROOT / 'models/block').mkdir(parents=True, exist_ok=True)
    (ROOT / 'models/item').mkdir(parents=True, exist_ok=True)
    (ROOT / 'blockstates').mkdir(parents=True, exist_ok=True)
    for i, (bid, (make, kind)) in enumerate(SPECS.items()):
        face = make()
        face.save(TEX / f'{bid}.png')
        if kind == 'table':
            wood_side(20 + i, (255, 214, 60) if 'high_limit' in bid else (200, 170, 70)).save(TEX / f'{bid}_side.png')
            model = {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"rmodded:block/{bid}", "side": f"rmodded:block/{bid}_side", "bottom": "minecraft:block/stripped_dark_oak_log"}}
        elif kind == 'slot':
            # Narrow plinth, recessed reel cabinet, raised display and thin metallic trim.
            # All four sides carry the artwork so machines remain readable in either row.
            faces = {side: {"texture": "#front"} for side in ('north', 'south', 'east', 'west')}
            def box(frm, to, texture):
                return {"from": frm, "to": to, "faces": {side: {"texture": texture} for side in ('north', 'south', 'east', 'west', 'up', 'down')}}
            model = {"textures": {"front": f"rmodded:block/{bid}", "trim": "minecraft:block/gold_block", "dark": "minecraft:block/black_concrete"},
                     "elements": [box([4, 0, 4], [12, 3, 12], "#dark"),
                                  box([3, 3, 3], [13, 5, 13], "#trim"),
                                  box([2, 5, 2], [14, 13, 14], "#front"),
                                  box([3, 13, 3], [13, 15, 13], "#trim"),
                                  box([4, 15, 4], [12, 16, 12], "#front"),
                                  box([4, 8, 1], [12, 11, 2], "#dark"),
                                  box([4, 8, 14], [12, 11, 15], "#dark")]}
        else:
            model = {"parent": "minecraft:block/cube_all", "textures": {"all": f"rmodded:block/{bid}"}}
        (ROOT / f'models/block/{bid}.json').write_text(json.dumps(model, indent=2) + '\n')
        (ROOT / f'models/item/{bid}.json').write_text(json.dumps({"parent": f"rmodded:block/{bid}"}, indent=2) + '\n')
        (ROOT / f'blockstates/{bid}.json').write_text(json.dumps({"variants": {"": {"model": f"rmodded:block/{bid}"}}}, indent=2) + '\n')
    print(f'wrote {len(SPECS)} casino stations')


if __name__ == '__main__':
    main()
