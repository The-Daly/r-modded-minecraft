"""Model spec: volcano and overworld creatures.  Owned by the Volcano & Creatures pair.
Edit here, then run  python3 tools/gen_models.py  from the repo root.
Coordinates: Minecraft model pixels, y down, y=24 is the ground, the front faces -Z.
Box sizes must be whole numbers.  See tools/gen_models.py for the available "deco" painters.
"""
from gen_models import B  # noqa: F401

JAVA_CLASS = "CreatureLayers"
TEX_DIR = "src/main/modules/creatures/assets/rmodded/textures/entity"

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
}
