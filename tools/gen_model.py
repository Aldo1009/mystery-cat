"""Generates the scary Creepy Cat model (Java) and its 11 textures from ONE spec,
so the UV layout in the model and the painted textures can never drift apart.

Usage: python3 tools/gen_model.py <repo root>
Writes:
  src/client/java/dev/aldo/mysterycat/client/CreepyCatParts.java
  src/main/resources/assets/mystery_cat/textures/entity/creepy_cat/<variant>.png
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = sys.argv[1]
JAVA_OUT = os.path.join(ROOT, "src/client/java/dev/aldo/mysterycat/client/CreepyCatParts.java")
TEX_DIR = os.path.join(ROOT, "src/main/resources/assets/mystery_cat/textures/entity/creepy_cat")
os.makedirs(TEX_DIR, exist_ok=True)

# --------------------------------------------------------------------------------------
# Part spec: name, parent, pivot, rotation, origin, size, kind
# y is down, feet are at y = 24, forward is -z.
# --------------------------------------------------------------------------------------
PARTS = []


def P(name, parent, pivot, rot, origin, size, kind):
    PARTS.append(dict(name=name, parent=parent, pivot=pivot, rot=rot, origin=origin, size=size, kind=kind))


Z3 = (0, 0, 0)

for side, sx, sn in (("R", -1, "r"), ("L", 1, "l")):
    # ---- legs: thick thigh, shin, big foot with claws
    P("leg" + side, None, (5 * sx, 8, 1), Z3, (-3, 0, -3), (6, 7, 6), "fur")
    P("shin" + side, "leg" + side, (0, 7, 0), Z3, (-2.5, 0, -2.5), (5, 7, 5), "fur")
    P("foot" + side, "shin" + side, (0, 7, 0), Z3, (-3, 0, -7), (6, 2, 9), "foot")
    for i, x in enumerate((-2.5, -0.5, 1.5)):
        P("toe%s%d" % (side, i), "foot" + side, Z3, Z3, (x, 0.5, -9), (1, 1, 2), "claw")

P("body", None, (0, 8, 0), (0.28, 0, 0), (-4.5, -8, -3.5), (9, 8, 7), "abdomen")
P("abBack", "body", Z3, Z3, (-1, -4, 3.5), (2, 2, 3), "spike")
P("tail1", "body", (0, -2, 3.5), (0.4, 0, 0), (-1.5, -1.5, 0), (3, 3, 6), "tail")
P("tail2", "tail1", (0, 0, 6), (0.2, 0, 0), (-1, -1, 0), (2, 2, 6), "tail")
P("tail3", "tail2", (0, 0, 6), (0.3, 0, 0), (-1, -1, 0), (2, 2, 5), "tailtip")
P("chest", "body", (0, -8, 0), (0.1, 0, 0), (-7, -9, -4.5), (14, 9, 9), "chest")
P("spike1", "chest", Z3, Z3, (-1, -7, 4.5), (2, 2, 3), "spike")
P("spike2", "chest", Z3, Z3, (-1, -3, 4.5), (2, 2, 3), "spike")
P("spike3", "chest", Z3, Z3, (-1, -12, 0.5), (2, 3, 2), "spike")

# ---- head: weird face, three eyes (two different sizes), wide jaw, teeth, whiskers, tall ears
P("head", "chest", (0, -8, -2), (0.2, 0, 0), (-4.5, -8, -5), (9, 8, 9), "head")
P("snout", "head", Z3, Z3, (-2.5, -4, -9), (5, 4, 4), "snout")
P("jaw", "head", (0, 0, -1), Z3, (-2.5, 0, -8), (5, 2, 8), "jaw")
P("tu1", "head", Z3, Z3, (-2.5, 0, -8.5), (1, 2, 1), "tooth")
P("tu2", "head", Z3, Z3, (1.5, 0, -8.5), (1, 2, 1), "tooth")
P("tu3", "head", Z3, Z3, (-2.5, 0, -6.5), (1, 3, 1), "tooth")
P("tu4", "head", Z3, Z3, (1.5, 0, -6.5), (1, 3, 1), "tooth")
P("tl1", "jaw", Z3, Z3, (-2, -2, -7.5), (1, 2, 1), "tooth")
P("tl2", "jaw", Z3, Z3, (1, -2, -7.5), (1, 2, 1), "tooth")
P("tl3", "jaw", Z3, Z3, (-2, -3, -5.5), (1, 3, 1), "tooth")
P("tl4", "jaw", Z3, Z3, (1, -3, -5.5), (1, 3, 1), "tooth")
P("earL", "head", (3.5, -8, 0), (0, 0, 0.35), (-1.5, -6, -1), (3, 6, 2), "ear")
P("earR", "head", (-3.5, -8, 0), (0, 0, -0.35), (-1.5, -6, -1), (3, 6, 2), "ear")
P("eyeBig", "head", Z3, Z3, (0.5, -6, -6), (3, 3, 2), "eye")
P("eyeSmall", "head", Z3, Z3, (-3.5, -5, -6), (2, 2, 2), "eye")
P("eyeThird", "head", Z3, Z3, (-1, -8.5, -5.5), (2, 2, 1), "eye")
P("whR1", "head", Z3, Z3, (-8, -2.5, -6.5), (4, 1, 1), "whisker")
P("whL1", "head", Z3, Z3, (4, -2.5, -6.5), (4, 1, 1), "whisker")
P("whR2", "head", Z3, Z3, (-8, -1, -6.5), (4, 1, 1), "whisker")
P("whL2", "head", Z3, Z3, (4, -1, -6.5), (4, 1, 1), "whisker")

# ---- huge arms: upper arm, forearm, hand, 3 long claws
for side, sx in (("R", -1), ("L", 1)):
    P("arm" + side, "chest", (9 * sx, -6.5, 0), Z3, (-3, -1, -3), (6, 9, 6), "arm")
    P("fore" + side, "arm" + side, (0, 8, 0), Z3, (-3.5, 0, -3.5), (7, 9, 7), "arm")
    P("hand" + side, "fore" + side, (0, 9, 0), Z3, (-3.5, 0, -3.5), (7, 4, 7), "hand")
    for i, x in enumerate((-3, -0.5, 2)):
        P("claw%s%d" % (side, i), "hand" + side, Z3, Z3, (x, 4, -3), (1, 4, 1), "claw")

# --------------------------------------------------------------------------------------
# UV packing (shelf packer)
# --------------------------------------------------------------------------------------
for p in PARTS:
    w, h, d = p["size"]
    p["bw"] = 2 * (w + d)
    p["bh"] = h + d


def pack(tex):
    items = sorted(PARTS, key=lambda p: (-p["bh"], -p["bw"]))
    x = y = shelf = 0
    for p in items:
        if x + p["bw"] > tex:
            x = 0
            y += shelf
            shelf = 0
        if y + p["bh"] > tex:
            return False
        p["u"], p["v"] = x, y
        x += p["bw"]
        shelf = max(shelf, p["bh"])
    return True


TEX = next(t for t in (64, 96, 128, 192, 256) if pack(t))
print("texture size", TEX, "parts", len(PARTS))


def faces(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


# --------------------------------------------------------------------------------------
# Java output
# --------------------------------------------------------------------------------------
def f(x):
    return ("%.3f" % x).rstrip("0").rstrip(".") + "f" if x != int(x) else "%df" % int(x)


lines = []
lines.append("package dev.aldo.mysterycat.client;")
lines.append("")
lines.append("import net.minecraft.client.model.ModelData;")
lines.append("import net.minecraft.client.model.ModelPartBuilder;")
lines.append("import net.minecraft.client.model.ModelPartData;")
lines.append("import net.minecraft.client.model.ModelTransform;")
lines.append("import net.minecraft.client.model.TexturedModelData;")
lines.append("")
lines.append("/** GENERATED by tools/gen_model.py - do not edit by hand. */")
lines.append("final class CreepyCatParts {")
lines.append("    static final int TEX = %d;" % TEX)
lines.append("")
lines.append("    private CreepyCatParts() {}")
lines.append("")
lines.append("    static TexturedModelData create() {")
lines.append("        ModelData data = new ModelData();")
lines.append("        ModelPartData root = data.getRoot();")
for p in PARTS:
    parent = "root" if p["parent"] is None else p["parent"]
    ox, oy, oz = p["origin"]
    w, h, d = p["size"]
    px, py, pz = p["pivot"]
    rx, ry, rz = p["rot"]
    lines.append(
        "        ModelPartData %s = %s.addChild(\"%s\", ModelPartBuilder.create().uv(%d, %d).cuboid(%s, %s, %s, %s, %s, %s), "
        "ModelTransform.of(%s, %s, %s, %s, %s, %s));"
        % (p["name"], parent, p["name"], p["u"], p["v"], f(ox), f(oy), f(oz), f(w), f(h), f(d),
           f(px), f(py), f(pz), f(rx), f(ry), f(rz)))
lines.append("        return TexturedModelData.of(data, TEX, TEX);")
lines.append("    }")
lines.append("}")
open(JAVA_OUT, "w").write("\n".join(lines) + "\n")

# --------------------------------------------------------------------------------------
# Textures
# --------------------------------------------------------------------------------------
# name: (base, dark, light, eye, mode)
PALETTES = {
    "tabby": ((150, 118, 78), (78, 58, 38), (206, 184, 142), (205, 235, 60), "stripes"),
    "black": ((38, 38, 42), (14, 14, 16), (74, 74, 80), (230, 40, 40), "solid"),
    "red": ((206, 112, 48), (140, 68, 28), (240, 196, 146), (205, 235, 60), "stripes"),
    "siamese": ((226, 206, 172), (66, 48, 40), (242, 228, 204), (80, 170, 255), "points"),
    "british_shorthair": ((118, 130, 148), (86, 98, 116), (152, 164, 178), (255, 170, 40), "solid"),
    "calico": ((238, 236, 230), (36, 34, 36), (252, 250, 246), (205, 235, 60), "patches"),
    "persian": ((234, 224, 204), (200, 188, 166), (250, 246, 236), (255, 170, 40), "solid"),
    "ragdoll": ((232, 226, 220), (122, 96, 76), (250, 248, 245), (80, 170, 255), "points"),
    "white": ((244, 244, 246), (196, 196, 204), (255, 255, 255), (80, 200, 255), "solid"),
    "jellie": ((128, 128, 136), (82, 82, 92), (176, 176, 184), (205, 235, 60), "stripes"),
    "all_black": ((18, 18, 20), (6, 6, 8), (36, 36, 40), (255, 40, 40), "solid"),
}

BLOOD = (120, 14, 20)
BONE = (226, 220, 196)
BLACK = (8, 8, 10)
THREAD = (222, 222, 210)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


def make_texture(name, base, dark, light, eye, mode, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def put(x, y, c):
        if 0 <= x < TEX and 0 <= y < TEX:
            px[x, y] = c if len(c) == 4 else (c[0], c[1], c[2], 255)

    def rect(r, c, noise=0):
        x, y, w, h = r
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                put(xx, yy, shade(c, rng.randint(-noise, noise)) if noise else c)

    for p in PARTS:
        u, v = p["u"], p["v"]
        w, h, d = p["size"]
        F = faces(u, v, w, h, d)
        kind = p["kind"]
        nm = p["name"]
        sides = [F[k] for k in ("right", "front", "left", "back")]
        allf = list(F.values())

        # ---- base coat per kind
        if kind in ("tooth",):
            for r in allf:
                rect(r, BONE, 8)
            for r in sides:  # darker towards the root
                rect((r[0], r[1], r[2], 1), (170, 160, 130))
            continue
        if kind == "claw":
            for r in allf:
                rect(r, BONE, 6)
            for r in sides:  # dark claw tip
                rect((r[0], r[1] + r[3] - 1, r[2], 1), (60, 56, 52))
            continue
        if kind == "whisker":
            for r in allf:
                rect(r, (236, 236, 232), 5)
            continue
        if kind == "spike":
            for r in allf:
                rect(r, (52, 50, 56), 8)
            for r in sides:
                rect((r[0], r[1], r[2], 1), (150, 146, 138))
            rect(F["top"], (150, 146, 138))
            continue
        if kind == "eye":
            for r in allf:
                rect(r, (24, 10, 10))
            fx, fy, fw, fh = F["front"]
            rect((fx, fy, fw, fh), eye)
            if fw >= 3:
                for yy in range(fy, fy + fh):  # slit pupil
                    put(fx + fw // 2, yy, BLACK)
                put(fx, fy, (255, 255, 255, 255))  # glint
            elif fw == 2 and fh == 2:
                put(fx + 1, fy + 1, BLACK)
                put(fx + 1, fy, BLACK)
            else:
                rect((fx, fy, fw, fh), (255, 60, 40))
            continue

        # fur-like parts: noisy coat with streaks
        coat = base
        if kind == "tailtip":
            coat = dark
        if kind in ("snout", "jaw"):
            coat = light
        for r in allf:
            x, y, fw, fh = r
            for yy in range(y, y + fh):
                for xx in range(x, x + fw):
                    s = rng.randint(-9, 9)
                    if rng.random() < 0.12:
                        s -= 14
                    put(xx, yy, shade(coat, s))

        def band(rr, col, step=4, thick=2, prob=0.9):
            x, y, fw, fh = rr
            for yy in range(y, y + fh):
                if (yy - y) % step < thick and rng.random() < prob:
                    for xx in range(x, x + fw):
                        if rng.random() < 0.9:
                            put(xx, yy, shade(col, rng.randint(-6, 6)))

        # coat patterns
        if mode == "stripes" and kind in ("fur", "arm", "tail", "abdomen", "chest", "hand"):
            for r in sides:
                band(r, dark)
        if mode == "points":
            if kind in ("hand", "foot", "ear", "snout", "tailtip", "tail"):
                for r in allf:
                    rect(r, dark, 5)
            if nm.startswith("shin") or nm.startswith("fore"):
                for r in sides:  # dark lower half
                    rect((r[0], r[1] + r[3] // 2, r[2], r[3] - r[3] // 2), dark, 5)

        # ---- feature painting
        if kind == "abdomen":
            fr = F["front"]
            rect((fr[0] + 2, fr[1] + 1, fr[2] - 4, fr[3] - 2), light, 6)
        if kind == "chest":
            fx, fy, fw, fh = F["front"]
            rect((fx + 3, fy + 1, fw - 6, fh - 1), light, 6)
            for i, yy in enumerate(range(fy + 1, fy + fh)):  # stitched seam
                put(fx + fw // 2, yy, BLACK if i % 2 == 0 else THREAD)
            for yy in range(fy + 2, fy + fh - 1, 3):          # cross stitches
                put(fx + fw // 2 - 1, yy, THREAD)
                put(fx + fw // 2 + 1, yy, THREAD)
            for k in range(3):                                  # claw gouges
                for i in range(5):
                    put(fx + 1 + k * 2 + i // 2, fy + 1 + i, BLOOD)
        if kind == "head":
            fx, fy, fw, fh = F["front"]
            rect((fx, fy + 1, fw, 2), shade(dark, -10))         # heavy brow ridge
            for xx in range(fx + 1, fx + fw - 1, 2):             # forehead wrinkles
                put(xx, fy + 3, shade(dark, 0))
            for i in range(5):                                   # scar across the cheek
                put(fx + fw - 3 + (i % 2), fy + 3 + i, BLOOD)
                put(fx + fw - 3 + (i % 2), fy + 3 + i, BLOOD)
            for xx in range(fx, fx + fw):                        # sunken eye sockets
                put(xx, fy + 3, shade(dark, -20))
            t = F["top"]
            for yy in range(t[1], t[1] + t[3]):
                put(t[0] + t[2] // 2, yy, shade(dark, -8))
        if kind == "snout":
            fx, fy, fw, fh = F["front"]
            put(fx + 1, fy, (200, 90, 120, 255))
            put(fx + 3, fy, (200, 90, 120, 255))
            put(fx + 2, fy, (150, 60, 90, 255))
            put(fx + 1, fy + 1, BLACK)
            put(fx + 3, fy + 1, BLACK)                           # nostril slits
            for xx in range(fx, fx + fw):
                put(xx, fy + fh - 1, shade(BLOOD, -30))          # lip line
        if kind == "jaw":
            t = F["top"]
            rect(t, (96, 12, 24), 6)                              # mouth interior
            fx, fy, fw, fh = F["front"]
            for xx in range(fx, fx + fw):
                put(xx, fy, shade(BLOOD, -20))
        if kind == "ear":
            fx, fy, fw, fh = F["front"]
            rect((fx + 1, fy + 1, max(1, fw - 2), fh - 2), (200, 110, 130), 6)  # inner ear
            for xx in range(fx, fx + fw):
                put(xx, fy, shade(dark, -10))                     # ragged tip
            put(fx, fy + 1, (0, 0, 0, 0))                         # torn notch
        if kind == "foot":
            b = F["bottom"]
            rect(b, (50, 40, 44), 5)                              # dark pad
        if kind == "hand":
            for r in sides:
                rect((r[0], r[1], r[2], 1), shade(dark, -12))     # knuckle ridge
            rect(F["bottom"], (50, 40, 44), 5)
        if kind == "arm":
            fx, fy, fw, fh = F["front"]
            if nm.startswith("fore"):
                for i in range(min(fw, fh)):
                    put(fx + i, fy + 2 + i, BLOOD)                # diagonal scar
            for yy in range(fy, fy + fh, 3):                      # sinew lines
                put(fx + fw // 2, yy, shade(dark, 0))
        if kind == "tail" and mode != "stripes":
            for r in sides:
                band(r, dark, 5, 1, 0.7)
        if kind == "tailtip":
            for r in sides:
                rect((r[0], r[1] + r[3] - 2, r[2], 2), shade(dark, -20))

    # calico patches go over everything that was painted
    if mode == "patches":
        palette = [(214, 120, 48), (30, 28, 30), (214, 120, 48), (30, 28, 30)]
        for _ in range(70):
            cx, cy = rng.randint(0, TEX - 1), rng.randint(0, TEX - 1)
            rad = rng.choice([2, 3, 3, 4])
            col = rng.choice(palette)
            for yy in range(cy - rad, cy + rad + 1):
                for xx in range(cx - rad, cx + rad + 1):
                    if (xx - cx) ** 2 + (yy - cy) ** 2 <= rad * rad + rng.randint(-1, 2):
                        if 0 <= xx < TEX and 0 <= yy < TEX and px[xx, yy][3] != 0:
                            r, g, b, a = px[xx, yy]
                            # keep eyes, teeth and claws untouched
                            if (r, g, b) in ((226, 220, 196),) or abs(r - eye[0]) + abs(g - eye[1]) + abs(b - eye[2]) < 30:
                                continue
                            put(xx, yy, shade(col, rng.randint(-8, 8)))

    img.save(os.path.join(TEX_DIR, name + ".png"))
    return img


for i, (name, (base, dark, light, eye, mode)) in enumerate(PALETTES.items()):
    make_texture(name, base, dark, light, eye, mode, seed=2000 + i)
print("textures done")
