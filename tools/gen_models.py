#!/usr/bin/env python3
"""Single source of truth for R Modded Extras entity models.

Generates:
  * src/main/java/com/rmodded/client/model/GeneratedLayers.java  (LayerDefinitions)
  * src/main/resources/assets/rmodded/textures/entity/*.png     (textures painted to the same UV map)

Coordinates are standard Minecraft entity-model pixels: y points down, y=24 is the ground,
the front of a creature faces -Z.  Box sizes must be whole pixels so UVs line up.

Run from the repository root:  python3 tools/gen_models.py
"""
import os
import random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/rmodded/client/model/GeneratedLayers.java")
TEX_DIR = os.path.join(ROOT, "src/main/resources/assets/rmodded/textures/entity")


def hexc(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def jitter(rng, c, amt):
    d = rng.randint(-amt, amt)
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (c[3],)


# --------------------------------------------------------------------------------------
# Model specs.  part = (name, parent, pivot(x,y,z), rotation(rx,ry,rz radians), [boxes])
# box = dict(o=(x,y,z), s=(w,h,d), c=colorKey, deco=[...], mirror=bool)
# --------------------------------------------------------------------------------------

def B(o, s, c, *deco, mirror=False):
    return dict(o=o, s=s, c=c, deco=list(deco), mirror=mirror)


def gnome_parts():
    return [
        ("body", "root", (0, 13, 0), (0, 0, 0), [B((-3, 0, -2), (6, 7, 4), "shirt", ("front", "belt", "belt"))]),
        ("head", "root", (0, 13, 0), (0, 0, 0), [
            B((-3, -6, -3), (6, 6, 6), "skin", ("front", "eyes", "eye", 2, 1), ("front", "nose", "nose")),
            B((-3, -2, -3.6), (6, 5, 1), "beard", ("front", "noise", "beard_dark")),
            B((-3.5, -8, -3.5), (7, 2, 7), "hat"),
            B((-2.5, -10, -2.5), (5, 2, 5), "hat"),
            B((-1.5, -12, -1.5), (3, 2, 3), "hat"),
            B((-0.5, -14, -0.5), (1, 2, 1), "hat_tip"),
        ]),
        ("right_arm", "root", (-4, 14, 0), (0, 0, 0), [B((-1, -1, -1), (2, 6, 2), "shirt", ("bottom", "fill", "skin"))]),
        ("left_arm", "root", (4, 14, 0), (0, 0, 0), [B((-1, -1, -1), (2, 6, 2), "shirt", ("bottom", "fill", "skin"))]),
        ("right_leg", "root", (-1.5, 20, 0), (0, 0, 0), [B((-1, 0, -1), (2, 4, 2), "boots")]),
        ("left_leg", "root", (1.5, 20, 0), (0, 0, 0), [B((-1, 0, -1), (2, 4, 2), "boots")]),
    ]


MODELS = {
    # ---------------- creatures ----------------
    "gremlin": dict(layer="gremlin", parts=[
        ("body", "root", (0, 13, 0), (0, 0, 0), [B((-3, 0, -2), (6, 6, 4), "rags", ("all", "noise", "rags_dark"))]),
        ("head", "root", (0, 13, 0), (0, 0, 0), [
            B((-3, -6, -3), (6, 6, 6), "skin", ("front", "eyes", "eye", 2, 1), ("front", "teeth", "tooth"), ("all", "noise", "skin_dark")),
            B((3, -5, -0.5), (3, 3, 1), "skin_dark"),
            B((-6, -5, -0.5), (3, 3, 1), "skin_dark"),
        ]),
        ("right_arm", "root", (-4, 14, 0), (0, 0, 0), [B((-1, -1, -1), (2, 8, 2), "skin")]),
        ("left_arm", "root", (4, 14, 0), (0, 0, 0), [B((-1, -1, -1), (2, 8, 2), "skin")]),
        ("right_leg", "root", (-1.5, 19, 0), (0, 0, 0), [B((-1, 0, -1), (2, 5, 2), "skin")]),
        ("left_leg", "root", (1.5, 19, 0), (0, 0, 0), [B((-1, 0, -1), (2, 5, 2), "skin")]),
    ], textures={
        "gremlin": dict(skin="#5d8f3b", skin_dark="#3f6627", rags="#6b4a2b", rags_dark="#4a3019", eye="#ffe14d", tooth="#f2f0e0"),
    }),
    "boomling": dict(layer="boomling", parts=[
        ("body", "root", (0, 12, 0), (0, 0, 0), [B((-4, 0, -3), (8, 7, 6), "belly", ("all", "spots", "spot"))]),
        ("head", "root", (0, 12, 0), (0, 0, 0), [
            B((-3, -5, -3), (6, 5, 6), "skin", ("front", "eyes", "eye", 1, 1), ("front", "teeth", "tooth")),
            B((-0.5, -8, -0.5), (1, 3, 1), "fuse"),
            B((-1, -10, -1), (2, 2, 2), "spark"),
        ]),
        ("right_arm", "root", (-5, 13, 0), (0, 0, 0), [B((-1, -1, -1), (2, 5, 2), "skin")]),
        ("left_arm", "root", (5, 13, 0), (0, 0, 0), [B((-1, -1, -1), (2, 5, 2), "skin")]),
        ("right_leg", "root", (-2, 19, 0), (0, 0, 0), [B((-1, 0, -1), (2, 5, 2), "skin")]),
        ("left_leg", "root", (2, 19, 0), (0, 0, 0), [B((-1, 0, -1), (2, 5, 2), "skin")]),
    ], textures={
        "boomling": dict(skin="#c4512b", belly="#e8a03a", spot="#b33a1f", fuse="#262626", spark="#ffe85c", eye="#ffffff", tooth="#fff6d0"),
    }),
    "gnome": dict(layer="gnome", parts=gnome_parts(), textures={
        "forest_gnome": dict(skin="#e9b58f", beard="#f2f2f2", beard_dark="#d9d9d9", hat="#c8262b", hat_tip="#e04048", shirt="#2f5fb3",
                             boots="#5a3a1e", belt="#3b2510", eye="#1a1a1a", nose="#d98f6c"),
        "magma_gnome": dict(skin="#3a2626", beard="#6e6e6e", beard_dark="#555555", hat="#ff7a1a", hat_tip="#ffd24a", shirt="#1e1a1a",
                            boots="#2b1b14", belt="#ff5a00", eye="#ffb000", nose="#5a3030"),
    }),
    "troll": dict(layer="troll", parts=[
        ("body", "root", (0, 12, 0), (0, 0, 0), [
            B((-8, -14, -5), (16, 14, 10), "skin", ("all", "spots", "moss")),
            B((-8.5, -3, -5.5), (17, 4, 11), "cloth", ("all", "noise", "cloth_dark")),
        ]),
        ("head", "root", (0, -2, -3), (0, 0, 0), [
            B((-5, -9, -5), (10, 9, 9), "skin", ("front", "eyes", "eye", 2, 3), ("front", "brow", "skin_dark"), ("all", "spots", "moss")),
            B((-1.5, -6, -6), (3, 3, 1), "skin_dark"),
            B((-4, -3, -6), (1, 3, 1), "tusk"),
            B((3, -3, -6), (1, 3, 1), "tusk"),
        ]),
        ("right_arm", "root", (-10, 0, 0), (0, 0, 0), [B((-3, -2, -3), (6, 20, 6), "skin", ("all", "spots", "moss"))]),
        ("left_arm", "root", (10, 0, 0), (0, 0, 0), [B((-3, -2, -3), (6, 20, 6), "skin", ("all", "spots", "moss"))]),
        ("right_leg", "root", (-4, 12, 0), (0, 0, 0), [B((-3, 0, -3), (6, 12, 6), "skin", ("all", "spots", "moss"))]),
        ("left_leg", "root", (4, 12, 0), (0, 0, 0), [B((-3, 0, -3), (6, 12, 6), "skin", ("all", "spots", "moss"))]),
    ], textures={
        "troll": dict(skin="#71805e", skin_dark="#535f44", moss="#4b6a35", cloth="#6a4a2a", cloth_dark="#4d3419", eye="#d63a2a", tusk="#ebe3c9"),
    }),
    "ember_wisp": dict(layer="ember_wisp", parts=[
        ("head", "root", (0, 14, 0), (0, 0, 0), [
            B((-4, -4, -4), (8, 8, 8), "ash", ("all", "cracks", "ember"), ("front", "eyes", "eye", 2, 2)),
        ]),
        ("right_wing", "root", (-4, 12, 0), (0, 0, 0), [B((-10, 0, -3), (10, 1, 6), "wing", ("all", "noise", "ember"))]),
        ("left_wing", "root", (4, 12, 0), (0, 0, 0), [B((0, 0, -3), (10, 1, 6), "wing", ("all", "noise", "ember"))]),
        ("tail", "root", (0, 18, 1), (0.4, 0, 0), [B((-1, 0, -1), (2, 5, 2), "ember"), ]),
    ], textures={
        "ember_wisp": dict(ash="#2b2323", ember="#ff7b1c", wing="#5a2a14", eye="#ffe14d"),
    }),
    "gargoyle": dict(layer="gargoyle", parts=[
        ("body", "root", (0, 8, 0), (0, 0, 0), [B((-4, 0, -2.5), (8, 10, 5), "stone", ("all", "cracks", "stone_dark"))]),
        ("head", "root", (0, 8, 0), (0, 0, 0), [
            B((-3.5, -7, -3.5), (7, 7, 7), "stone", ("front", "eyes", "eye", 2, 2), ("front", "teeth", "stone_dark"), ("all", "cracks", "stone_dark")),
            B((-4, -10, -1), (1, 4, 1), "stone_dark"),
            B((3, -10, -1), (1, 4, 1), "stone_dark"),
        ]),
        ("right_arm", "root", (-5.5, 9, 0), (0, 0, 0), [B((-1.5, -1, -1.5), (3, 10, 3), "stone", ("all", "cracks", "stone_dark"))]),
        ("left_arm", "root", (5.5, 9, 0), (0, 0, 0), [B((-1.5, -1, -1.5), (3, 10, 3), "stone", ("all", "cracks", "stone_dark"))]),
        ("right_leg", "root", (-2, 18, 0), (0, 0, 0), [B((-1.5, 0, -1.5), (3, 6, 3), "stone")]),
        ("left_leg", "root", (2, 18, 0), (0, 0, 0), [B((-1.5, 0, -1.5), (3, 6, 3), "stone")]),
        ("right_wing", "root", (-2, 10, 2.5), (0, 0.5, 0), [B((-14, -8, 0), (14, 14, 1), "wing", ("all", "veins", "stone_dark"))]),
        ("left_wing", "root", (2, 10, 2.5), (0, -0.5, 0), [B((0, -8, 0), (14, 14, 1), "wing", ("all", "veins", "stone_dark"))]),
    ], textures={
        "gargoyle": dict(stone="#7f7f84", stone_dark="#55555b", wing="#5f5f66", eye="#e0281e"),
    }),
    "merchant": dict(layer="pepper_merchant", parts=[
        ("body", "root", (0, 0, 0), (0, 0, 0), [B((-4, 0, -3), (8, 12, 6), "poncho", ("all", "stripes", "stripe_a", "stripe_b", "stripe_c"))]),
        ("head", "root", (0, 0, 0), (0, 0, 0), [
            B((-4, -10, -4), (8, 10, 8), "skin", ("front", "eyes", "eye", 2, 4)),
            B((-1, -4, -6), (2, 4, 2), "skin_dark"),
            B((-3, -2, -4.6), (6, 1, 1), "mustache"),
            B((-8, -9, -8), (16, 1, 16), "straw", ("top", "rings", "straw_dark")),
            B((-4, -13, -4), (8, 4, 8), "straw", ("all", "band", "band")),
        ]),
        ("right_arm", "root", (-5.5, 2, 0), (0, 0, 0), [B((-1.5, -1, -2), (3, 10, 4), "poncho", ("bottom", "fill", "skin"))]),
        ("left_arm", "root", (5.5, 2, 0), (0, 0, 0), [B((-1.5, -1, -2), (3, 10, 4), "poncho", ("bottom", "fill", "skin"))]),
        ("right_leg", "root", (-2, 12, 0), (0, 0, 0), [B((-2, 0, -2), (4, 12, 4), "pants")]),
        ("left_leg", "root", (2, 12, 0), (0, 0, 0), [B((-2, 0, -2), (4, 12, 4), "pants")]),
    ], textures={
        "pepper_merchant": dict(skin="#c68a5a", skin_dark="#a86d43", eye="#2a1a10", mustache="#2a1a10", straw="#e6c86e", straw_dark="#c9a84c",
                                band="#c8262b", poncho="#d83a2a", stripe_a="#f2c230", stripe_b="#2f8f3a", stripe_c="#f2f2f2", pants="#5a4630"),
    }),
    # ---------------- ships ----------------
    "sloop": dict(layer="sloop", parts=[
        ("hull", "root", (0, 0, 0), (0, 0, 0), [
            B((-12, 22, -22), (24, 2, 42), "plank", ("all", "planks", "plank_dark")),
            B((12, 12, -22), (2, 11, 44), "plank", ("all", "planks", "plank_dark")),
            B((-14, 12, -22), (2, 11, 44), "plank", ("all", "planks", "plank_dark")),
            B((-12, 12, 20), (24, 11, 2), "plank", ("all", "planks", "plank_dark")),
            B((-12, 13, -24), (24, 10, 2), "plank", ("all", "planks", "plank_dark")),
            B((-8, 14, -28), (16, 9, 4), "plank", ("all", "planks", "plank_dark")),
            B((-3, 15, -32), (6, 8, 4), "plank", ("all", "planks", "plank_dark")),
            B((-15, 11, -22), (1, 1, 44), "trim"),
            B((14, 11, -22), (1, 1, 44), "trim"),
            B((-1, -40, -9), (2, 62, 2), "mast"),
            B((-1, 6, -8), (2, 2, 26), "mast"),
            B((-0.5, -48, -9), (1, 6, 8), "flag"),
        ]),
        ("sail", "root", (0, -38, -7), (0, 0, 0), [B((-0.5, 0, 0), (1, 44, 24), "sail", ("all", "sail_stripes", "sail_stripe"))]),
        ("water_patch", "root", (0, 0, 0), (0, 0, 0), [B((-12, 16, -22), (24, 6, 42), "plank")]),
    ], textures={
        "sloop": dict(plank="#9c7446", plank_dark="#7a5631", trim="#4a3420", mast="#5c4128", sail="#efe8d6", sail_stripe="#c8262b", flag="#c8262b"),
    }),
    "galleon": dict(layer="galleon", parts=[
        ("hull", "root", (0, 0, 0), (0, 0, 0), [
            B((-18, 22, -36), (36, 2, 70), "plank", ("all", "planks", "plank_dark")),
            B((18, 9, -36), (2, 15, 72), "plank", ("all", "planks", "plank_dark"), ("all", "portholes", "trim")),
            B((-20, 9, -36), (2, 15, 72), "plank", ("all", "planks", "plank_dark"), ("all", "portholes", "trim")),
            B((-18, 0, 22), (36, 22, 14), "plank", ("all", "planks", "plank_dark"), ("all", "windows", "glass")),
            B((-19, -2, 21), (38, 2, 16), "trim"),
            B((-16, 10, -38), (32, 13, 2), "plank", ("all", "planks", "plank_dark")),
            B((-12, 11, -42), (24, 12, 4), "plank", ("all", "planks", "plank_dark")),
            B((-7, 12, -46), (14, 11, 4), "plank", ("all", "planks", "plank_dark")),
            B((-3, 13, -50), (6, 10, 4), "plank", ("all", "planks", "plank_dark")),
            B((-1, 8, -64), (2, 2, 16), "mast"),
            B((-1.5, -70, -7), (3, 92, 3), "mast"),
            B((-1.5, -54, -29), (3, 76, 3), "mast"),
            B((-24, -66, -8), (48, 2, 2), "mast"),
            B((-20, -51, -30), (40, 2, 2), "mast"),
            B((-0.5, -80, -8), (1, 10, 12), "flag"),
        ]),
        ("main_sail", "root", (0, -64, -6), (0, 0, 0), [B((-22, 0, -0.5), (44, 42, 1), "sail", ("all", "sail_stripes", "sail_stripe"))]),
        ("fore_sail", "root", (0, -49, -28), (0, 0, 0), [B((-18, 0, -0.5), (36, 34, 1), "sail", ("all", "sail_stripes", "sail_stripe"))]),
        ("water_patch", "root", (0, 0, 0), (0, 0, 0), [B((-18, 14, -36), (36, 8, 58), "plank")]),
    ], textures={
        "galleon": dict(plank="#6e4b2c", plank_dark="#523620", trim="#2e1f12", mast="#4a3320", glass="#f2d27a",
                        sail="#ece3cc", sail_stripe="#1f3f8a", flag="#1f3f8a"),
    }),
}


# --------------------------------------------------------------------------------------
# UV packing (simple shelf packer)
# --------------------------------------------------------------------------------------

def box_uv_size(s):
    w, h, d = s
    return 2 * (w + d), d + h


def pack(model):
    boxes = [b for (_, _, _, _, bs) in model["parts"] for b in bs]
    order = sorted(range(len(boxes)), key=lambda i: -box_uv_size(boxes[i]["s"])[1])
    widest = max(box_uv_size(b["s"])[0] for b in boxes)
    tex_w = 64
    while tex_w < widest:
        tex_w *= 2
    while True:
        x = y = shelf_h = 0
        ok = True
        for i in order:
            bw, bh = box_uv_size(boxes[i]["s"])
            if x + bw > tex_w:
                x, y = 0, y + shelf_h
                shelf_h = 0
            boxes[i]["uv"] = (x, y)
            x += bw
            shelf_h = max(shelf_h, bh)
        tex_h = y + shelf_h
        h = 64
        while h < tex_h:
            h *= 2
        if h <= tex_w * 2 or not ok:
            return tex_w, h
        tex_w *= 2


# --------------------------------------------------------------------------------------
# Painting
# --------------------------------------------------------------------------------------

def face_rects(b):
    u, v = b["uv"]
    w, h, d = b["s"]
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


SIDES = ("east", "front", "west", "back")


def paint_box(img, rng, b, pal):
    base = hexc(pal[b["c"]])
    rects = face_rects(b)
    light = {"top": 1.12, "bottom": 0.72, "front": 1.0, "back": 0.86, "east": 0.93, "west": 0.93}
    px = img.load()
    for fname, (x0, y0, fw, fh) in rects.items():
        c = shade(base, light[fname])
        for x in range(x0, x0 + fw):
            for y in range(y0, y0 + fh):
                px[x, y] = jitter(rng, c, 7)
    for deco in b["deco"]:
        face, kind, *args = deco
        faces = list(rects) if face == "all" else [face]
        for fname in faces:
            draw_deco(px, rng, rects[fname], fname, kind, args, pal, light[fname])


def put(px, x, y, c):
    px[x, y] = c


def draw_deco(px, rng, rect, fname, kind, args, pal, lf):
    x0, y0, w, h = rect
    if w <= 0 or h <= 0:
        return
    col = lambda k: shade(hexc(pal[k]), lf)
    if kind == "eyes":
        c, gap, top = col(args[0]), args[1], args[2]
        y = y0 + min(top, h - 1)
        cx = x0 + w // 2
        for ex in (cx - 1 - gap // 2, cx + gap // 2):
            if x0 <= ex < x0 + w:
                put(px, ex, y, c)
                if y + 1 < y0 + h:  # dark under-eye pixel gives the eye some depth
                    put(px, ex, y + 1, shade(px[ex, y + 1], 0.55))
    elif kind == "teeth":
        c = col(args[0])
        y = y0 + h - 2 if h >= 4 else y0 + h - 1
        for x in range(x0 + 1, x0 + w - 1):
            put(px, x, y, c if (x - x0) % 2 else shade(c, 0.6))
    elif kind == "nose":
        put(px, x0 + w // 2, y0 + h // 2 + 1, col(args[0]))
        put(px, x0 + w // 2 - 1, y0 + h // 2 + 1, col(args[0]))
    elif kind == "brow":
        c = col(args[0])
        for x in range(x0 + 1, x0 + w - 1):
            put(px, x, y0 + 2, c)
    elif kind == "belt":
        c = col(args[0])
        y = y0 + h * 2 // 3
        for x in range(x0, x0 + w):
            put(px, x, y, c)
    elif kind in ("noise", "spots", "cracks", "veins"):
        c = col(args[0])
        density = {"noise": 0.22, "spots": 0.12, "cracks": 0.10, "veins": 0.08}[kind]
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                if rng.random() < density:
                    put(px, x, y, jitter(rng, c, 10))
                    if kind in ("cracks", "veins") and rng.random() < 0.6:
                        nx, ny = x + rng.choice((-1, 0, 1)), y + 1
                        if x0 <= nx < x0 + w and y0 <= ny < y0 + h:
                            put(px, nx, ny, c)
    elif kind == "fill":
        c = col(args[0])
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                put(px, x, y, c)
    elif kind == "stripes":
        cols = [col(a) for a in args]
        for y in range(y0, y0 + h):
            band = (y - y0) // 2
            if band % 3 == 1:
                c = cols[(band // 3) % len(cols)]
                for x in range(x0, x0 + w):
                    put(px, x, y, jitter(rng, c, 5))
    elif kind == "sail_stripes":
        c = col(args[0])
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                if ((x - x0) // 4) % 3 == 0 and w >= 8:
                    put(px, x, y, jitter(rng, c, 5))
                elif (y - y0) % 8 == 0:
                    put(px, x, y, shade(px[x, y], 0.9))
    elif kind == "planks":
        c = col(args[0])
        horizontal = w >= h
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                if (horizontal and (y - y0) % 3 == 2) or (not horizontal and (x - x0) % 3 == 2):
                    put(px, x, y, c)
                elif rng.random() < 0.04:
                    put(px, x, y, c)
    elif kind == "portholes":
        if fname not in ("east", "west") or h < 6:
            return
        c = col(args[0])
        y = y0 + 3
        for x in range(x0 + 4, x0 + w - 4, 10):
            for dx in range(2):
                for dy in range(2):
                    put(px, x + dx, y + dy, c)
    elif kind == "windows":
        if fname not in ("back",):
            return
        c = col(args[0])
        for x in range(x0 + 4, x0 + w - 4, 8):
            for dx in range(4):
                for dy in range(5):
                    put(px, x + dx, y0 + 6 + dy, c)
    elif kind == "rings":
        c = col(args[0])
        cx, cy = x0 + w / 2, y0 + h / 2
        for x in range(x0, x0 + w):
            for y in range(y0, y0 + h):
                r = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
                if int(r) % 3 == 0:
                    put(px, x, y, c)
    elif kind == "band":
        if fname in SIDES:
            c = col(args[0])
            for x in range(x0, x0 + w):
                put(px, x, y0 + h - 1, c)
                put(px, x, y0 + h - 2, c)
    else:
        raise ValueError(kind)


# --------------------------------------------------------------------------------------
# Java emission
# --------------------------------------------------------------------------------------

def f(v):
    s = repr(float(v))
    return s + "F"


def java_layer(name, model, tw, th):
    lines = [f"    public static LayerDefinition {camel(name)}() {{",
             "        MeshDefinition mesh = new MeshDefinition();",
             "        PartDefinition root = mesh.getRoot();"]
    for pname, parent, pivot, rot, boxes in model["parts"]:
        cube = "CubeListBuilder.create()"
        for b in boxes:
            u, v = b["uv"]
            cube += f".texOffs({u}, {v})"
            if b["mirror"]:
                cube += ".mirror()"
            o, s = b["o"], b["s"]
            cube += f".addBox({f(o[0])}, {f(o[1])}, {f(o[2])}, {f(s[0])}, {f(s[1])}, {f(s[2])})"
        pv = f"PartPose.offsetAndRotation({f(pivot[0])}, {f(pivot[1])}, {f(pivot[2])}, {f(rot[0])}, {f(rot[1])}, {f(rot[2])})"
        parent_var = "root" if parent == "root" else f"p_{parent}"
        lines.append(f"        PartDefinition p_{pname} = {parent_var}.addOrReplaceChild(\"{pname}\", {cube}, {pv});")
    lines.append(f"        return LayerDefinition.create(mesh, {tw}, {th});")
    lines.append("    }")
    return "\n".join(lines)


def camel(s):
    parts = s.split("_")
    return parts[0] + "".join(p.capitalize() for p in parts[1:])


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    methods = []
    for key, model in MODELS.items():
        tw, th = pack(model)
        methods.append(java_layer(model["layer"], model, tw, th))
        for tex_name, pal in model["textures"].items():
            rng = random.Random(tex_name)
            img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
            for (_, _, _, _, boxes) in model["parts"]:
                for b in boxes:
                    paint_box(img, rng, b, pal)
            img.save(os.path.join(TEX_DIR, tex_name + ".png"))
            print(f"texture {tex_name}.png {tw}x{th}")
    src = """// GENERATED by tools/gen_models.py - edit the Python spec, not this file.
package com.rmodded.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

@SuppressWarnings("unused")
public final class GeneratedLayers {
    private GeneratedLayers() {}

""" + "\n\n".join(methods) + "\n}\n"
    with open(JAVA_OUT, "w") as fh:
        fh.write(src)
    print("wrote", JAVA_OUT)


if __name__ == "__main__":
    main()
