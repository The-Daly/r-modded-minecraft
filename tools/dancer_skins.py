"""Draw five original 64x64 Minecraft skins for the adult casino dancers."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[1] / 'src/main/modules/casino/assets/rmodded/textures/entity'
STYLES = [
    ((145, 26, 58), (239, 191, 75), (55, 30, 24), (202, 144, 105)),
    ((25, 126, 125), (210, 235, 219), (35, 28, 22), (160, 102, 72)),
    ((92, 45, 144), (231, 171, 226), (209, 175, 103), (230, 177, 139)),
    ((35, 39, 47), (225, 179, 79), (104, 49, 27), (183, 122, 86)),
    ((38, 76, 164), (194, 218, 255), (27, 25, 40), (120, 78, 57)),
]

def draw_skin(index, outfit, trim, hair, skin):
    im = Image.new('RGBA', (64, 64))
    d = ImageDraw.Draw(im)
    def rect(box, color): d.rectangle(box, fill=(*color, 255))
    shade = tuple(max(0, c-35) for c in outfit)
    light = tuple(min(255, c+38) for c in outfit)
    skin_shadow = tuple(max(0, c-24) for c in skin)
    # Head UV. Front face, sides, back and cap all retain the normal skin layout.
    for box in ((8, 8, 15, 15), (0, 8, 7, 15), (16, 8, 23, 15), (24, 8, 31, 15),
                (8, 0, 15, 7), (16, 0, 23, 7)):
        rect(box, skin)
    rect((8, 8, 15, 10), hair)
    rect((8, 11, 8, 14), hair)
    rect((15, 11, 15, 14), hair)
    rect((10, 12, 11, 12), (40, 30, 45))
    rect((13, 12, 14, 12), (40, 30, 45))
    rect((11, 14, 13, 14), (155, 48, 69))
    rect((0, 8, 7, 11), hair)
    rect((16, 8, 23, 11), hair)
    rect((24, 8, 31, 12), hair)
    rect((8, 0, 15, 7), hair)
    # Torso: fitted nightclub outfit with highlighted bodice and gold/silver trim.
    for box in ((20, 20, 27, 31), (32, 20, 39, 31), (16, 20, 19, 31),
                (28, 20, 31, 31), (20, 16, 27, 19), (28, 16, 35, 19)):
        rect(box, outfit)
    rect((21, 20, 26, 20), skin)
    rect((22, 21, 25, 21), skin_shadow)
    rect((20, 22, 22, 24), light)
    rect((25, 22, 27, 24), light)
    rect((23, 22, 24, 24), shade)
    rect((21, 25, 26, 25), trim)
    rect((22, 28, 25, 31), shade)
    rect((20, 31, 27, 31), trim)
    if index % 2 == 0:
        rect((23, 21, 24, 21), trim)
    else:
        rect((20, 26, 20, 30), trim)
        rect((27, 26, 27, 30), trim)
    # Arms and legs. Separate left and right UV regions preserve vanilla animation.
    for box in ((44, 20, 47, 31), (40, 20, 43, 31), (48, 20, 51, 31), (52, 20, 55, 31),
                (36, 52, 39, 63), (32, 52, 35, 63), (40, 52, 43, 63), (44, 52, 47, 63)):
        rect(box, skin)
    for x, y in ((44, 20), (36, 52)):
        rect((x, y, x+3, y+3), outfit)
        rect((x, y+3, x+3, y+3), trim)
        rect((x, y+9, x+3, y+10), outfit)
    for box in ((4, 20, 7, 31), (0, 20, 3, 31), (8, 20, 11, 31), (12, 20, 15, 31),
                (20, 52, 23, 63), (16, 52, 19, 63), (24, 52, 27, 63), (28, 52, 31, 63)):
        rect(box, skin)
    for x, y in ((4, 20), (20, 52)):
        rect((x, y, x+3, y+4), outfit)
        rect((x, y+4, x+3, y+4), trim)
        rect((x, y+9, x+3, y+11), shade)
    im.save(OUT / f'casino_dancer_{index+1}.png')

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for i, style in enumerate(STYLES):
        draw_skin(i, *style)

if __name__ == '__main__': main()
