"""Model spec: ships (and later military).  Owned by the Ships, Weather & Military pair.
Edit here, then run  python3 tools/gen_models.py  from the repo root.
Coordinates: Minecraft model pixels, y down, y=24 is the ground, the front faces -Z.
Box sizes must be whole numbers.  See tools/gen_models.py for the available "deco" painters.
"""
from gen_models import B  # noqa: F401

JAVA_CLASS = "ShipLayers"
TEX_DIR = "src/main/modules/ships/assets/rmodded/textures/entity"

MODELS = {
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
