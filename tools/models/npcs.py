"""Model spec: NPCs: pepper merchant, townsfolk.  Owned by the Peppers, Towns & Guides pair.
Edit here, then run  python3 tools/gen_models.py  from the repo root.
Coordinates: Minecraft model pixels, y down, y=24 is the ground, the front faces -Z.
Box sizes must be whole numbers.  See tools/gen_models.py for the available "deco" painters.
"""
from gen_models import B  # noqa: F401

JAVA_CLASS = "NpcLayers"
TEX_DIR = "src/main/modules/towns/assets/rmodded/textures/entity"

MODELS = {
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
}
