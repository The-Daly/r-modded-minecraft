#!/usr/bin/env python3
"""Single source of truth for R Modded Extras entity models.

Generates:
  * src/main/java/com/rmodded/client/model/gen/<JAVA_CLASS>.java  (LayerDefinitions)
  * <TEX_DIR>/*.png  (textures painted to the same UV map)

Coordinates are standard Minecraft entity-model pixels: y points down, y=24 is the ground,
the front of a creature faces -Z.  Box sizes must be whole pixels so UVs line up.

Run from the repository root:  python3 tools/gen_models.py [spec ...]
Specs live in tools/models/<name>.py (MODELS, JAVA_CLASS, TEX_DIR).
"""
import os
import random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA_DIR = os.path.join(ROOT, "src/main/java/com/rmodded/client/model/gen")
SPEC_DIR = os.path.join(ROOT, "tools/models")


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


def generate(spec_name, spec):
    tex_dir = os.path.join(ROOT, spec.TEX_DIR)
    os.makedirs(tex_dir, exist_ok=True)
    os.makedirs(JAVA_DIR, exist_ok=True)
    methods = []
    for key, model in spec.MODELS.items():
        tw, th = pack(model)
        methods.append(java_layer(model["layer"], model, tw, th))
        for tex_name, pal in model["textures"].items():
            rng = random.Random(tex_name)
            img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
            for (_, _, _, _, boxes) in model["parts"]:
                for b in boxes:
                    paint_box(img, rng, b, pal)
            img.save(os.path.join(tex_dir, tex_name + ".png"))
            print(f"[{spec_name}] texture {tex_name}.png {tw}x{th}")
    cls = spec.JAVA_CLASS
    src = f"""// GENERATED by tools/gen_models.py from tools/models/{spec_name}.py - edit the spec, not this file.
package com.rmodded.client.model.gen;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

@SuppressWarnings("unused")
public final class {cls} {{
    private {cls}() {{}}

""" + "\n\n".join(methods) + "\n}\n"
    path = os.path.join(JAVA_DIR, cls + ".java")
    with open(path, "w") as fh:
        fh.write(src)
    print(f"[{spec_name}] wrote {os.path.relpath(path, ROOT)}")


def main():
    """Generate every spec in tools/models/, or only the ones named on the command line."""
    import importlib.util
    import sys
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    wanted = set(sys.argv[1:])
    for fname in sorted(os.listdir(SPEC_DIR)):
        if not fname.endswith(".py") or fname.startswith("_"):
            continue
        name = fname[:-3]
        if wanted and name not in wanted:
            continue
        mod_spec = importlib.util.spec_from_file_location("spec_" + name, os.path.join(SPEC_DIR, fname))
        spec = importlib.util.module_from_spec(mod_spec)
        mod_spec.loader.exec_module(spec)
        generate(name, spec)


if __name__ == "__main__":
    main()
