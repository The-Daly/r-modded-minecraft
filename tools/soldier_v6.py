"""Generate four Project REMMY U.S. field uniform skin variants.

Uses the existing 64x64 marine skins as the UV source, preserving face/identity.
No generated texture is painted outside Minecraft's legacy 64x32 body UVs.
"""
from pathlib import Path
from PIL import Image
import random
import sys

PALETTES = [
    ((73, 76, 51), (105, 103, 66), (49, 59, 43), (126, 112, 75)),
    ((81, 78, 57), (112, 105, 72), (50, 62, 49), (138, 122, 84)),
    ((65, 75, 57), (98, 104, 72), (45, 59, 44), (118, 110, 78)),
    ((77, 81, 66), (109, 112, 84), (52, 64, 53), (129, 119, 88)),
]


def rgb(color, shade):
    return tuple(max(0, min(255, value + shade)) for value in color)


def skin(src, dst, variant):
    im = Image.open(src).convert('RGBA')
    if im.size != (64, 64):
        raise ValueError(f'{src}: expected 64x64 skin')
    px = im.load()
    palette = PALETTES[variant]
    rng = random.Random(7031 + variant * 67)
    patches = [[rng.randrange(4) for _ in range(16)] for _ in range(8)]
    # The source uses blue cloth and brown boots; cover only opaque lower-body
    # and torso UVs. The facial pixels and skin tone remain the original artist's.
    for y in range(16, 32):
        for x in range(64):
            if px[x, y][3] == 0:
                continue
            if y < 20 and x < 16:  # boot/leg top UV, still cloth
                pass
            ix = min(15, x // 4)
            iy = min(7, y // 4)
            value = (patches[iy][ix] + (1 if rng.random() < .16 else 0)) % 4
            shade = rng.choice((-8, -4, 0, 3, 7))
            px[x, y] = (*rgb(palette[value], shade), 255)
    # Dark webbing and a body armor plate on the four-facing torso UV.
    for x0 in (16, 28):
        for y in range(21, 30):
            for x in range(x0+2, x0+10):
                if px[x, y][3] and (x in (x0+2, x0+9) or y in (21, 29)):
                    px[x, y] = (35, 43, 39, 255)
    for y in range(22, 29):
        for x in range(20, 28):
            px[x, y] = (*rgb((58, 67, 52), ((x+y) % 3-1)*5), 255)
    for x in range(20, 28):
        px[x, 24] = (39, 47, 42, 255)
        px[x, 27] = (39, 47, 42, 255)
    # Pouches, radio and a subdued flag patch, readable at Minecraft scale.
    for x in (21, 24, 26):
        for y in (29, 30):
            px[x, y] = (39, 46, 39, 255)
    px[25, 22] = (33, 38, 37, 255)
    px[26, 22] = (33, 38, 37, 255)
    px[46, 23] = (124, 112, 83, 255)
    px[47, 23] = (53, 65, 60, 255)
    # Helmet as the head's outer layer. Legacy head base UV is untouched,
    # so the eyes and face remain visible underneath the brim.
    for y in range(0, 16):
        for x in range(32, 64):
            if y < 8 or (y in (8, 9) and 40 <= x < 56):
                v = patches[min(y//4, 7)][min(x//4, 15)]
                px[x, y] = (*palette[v], 255)
    # Band and brim only, with clear facial opening.
    for x in range(40, 48):
        px[x, 9] = (41, 49, 41, 255)
    for x in range(48, 56):
        px[x, 9] = (41, 49, 41, 255)
    im.save(dst)


if __name__ == '__main__':
    source = Path(sys.argv[1]); target = Path(sys.argv[2]); target.mkdir(parents=True, exist_ok=True)
    for i in range(4):
        skin(source / f'marine_{i}.png', target / f'marine_{i}.png', i)
