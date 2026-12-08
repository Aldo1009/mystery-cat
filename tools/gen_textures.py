"""Generates the creepy cat textures (11 variants, 64x64) and the spawn egg icon (16x16).

Layout matches CreepyCatModel:
  head (0,0) 8x8x8      ears (32,0)/(40,0) 3x3x1    snout (48,0) 4x3x2
  right leg (0,16) 4x12x4   body (16,16) 8x12x4   right arm (40,16) 4x12x4
  tail (0,32) 2x2x12    left leg (16,48) 4x12x4   left arm (32,48) 4x12x4
"""
import os
import random
import sys

from PIL import Image

OUT = sys.argv[1]
TEX_DIR = os.path.join(OUT, "assets/mystery_cat/textures/entity/creepy_cat")
ITEM_DIR = os.path.join(OUT, "assets/mystery_cat/textures/item")
os.makedirs(TEX_DIR, exist_ok=True)
os.makedirs(ITEM_DIR, exist_ok=True)

# name: (base, dark, light, eye, mode)
PALETTES = {
    "tabby":             ((150, 118, 78), (78, 58, 38), (206, 184, 142), (205, 235, 60), "stripes"),
    "black":             ((38, 38, 42), (14, 14, 16), (74, 74, 80), (230, 40, 40), "solid"),
    "red":               ((206, 112, 48), (140, 68, 28), (240, 196, 146), (205, 235, 60), "stripes"),
    "siamese":           ((226, 206, 172), (66, 48, 40), (242, 228, 204), (80, 170, 255), "points"),
    "british_shorthair": ((118, 130, 148), (86, 98, 116), (152, 164, 178), (255, 170, 40), "solid"),
    "calico":            ((238, 236, 230), (36, 34, 36), (252, 250, 246), (205, 235, 60), "patches"),
    "persian":           ((234, 224, 204), (200, 188, 166), (250, 246, 236), (255, 170, 40), "solid"),
    "ragdoll":           ((232, 226, 220), (122, 96, 76), (250, 248, 245), (80, 170, 255), "points"),
    "white":             ((244, 244, 246), (196, 196, 204), (255, 255, 255), (80, 200, 255), "solid"),
    "jellie":            ((128, 128, 136), (82, 82, 92), (176, 176, 184), (205, 235, 60), "stripes"),
    "all_black":         ((18, 18, 20), (6, 6, 8), (36, 36, 40), (255, 40, 40), "solid"),
}


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


def faces(u, v, w, h, d):
    """Cuboid UV face rectangles (x, y, width, height), standard Minecraft layout."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


BOXES = {
    "head": (0, 0, 8, 8, 8),
    "ear_r": (32, 0, 3, 3, 1),
    "ear_l": (40, 0, 3, 3, 1),
    "snout": (48, 0, 4, 3, 2),
    "leg_r": (0, 16, 4, 12, 4),
    "body": (16, 16, 8, 12, 4),
    "arm_r": (40, 16, 4, 12, 4),
    "tail": (0, 32, 2, 2, 12),
    "leg_l": (16, 48, 4, 12, 4),
    "arm_l": (32, 48, 4, 12, 4),
}


def make_texture(name, base, dark, light, eye, mode, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()

    def put(x, y, c):
        if 0 <= x < 64 and 0 <= y < 64:
            px[x, y] = c if len(c) == 4 else (c[0], c[1], c[2], 255)

    def rect(r, c):
        x, y, w, h = r
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                put(xx, yy, c)

    # 1) fur base with noise
    for key, (u, v, w, h, d) in BOXES.items():
        for f in faces(u, v, w, h, d).values():
            x, y, fw, fh = f
            for yy in range(y, y + fh):
                for xx in range(x, x + fw):
                    put(xx, yy, shade(base, rng.randint(-9, 9)))

    # 2) coat pattern
    def stripes(key, rows=2, step=3, prob=0.9):
        u, v, w, h, d = BOXES[key]
        for fname, (x, y, fw, fh) in faces(u, v, w, h, d).items():
            if fname in ("top", "bottom"):
                continue
            for yy in range(y + 1, y + fh, step):
                if rng.random() < prob:
                    for xx in range(x, x + fw):
                        if rng.random() < 0.85:
                            put(xx, yy, shade(dark, rng.randint(-6, 6)))

    if mode == "stripes":
        for k in ("arm_r", "arm_l", "leg_r", "leg_l", "body"):
            stripes(k)
        # forehead "M" marks and cheeks
        for x in (10, 13):
            for y in (8, 9):
                put(x, y, dark)
        for y in (8, 9, 10):
            put(11, y, dark)
            put(12, y, dark)
        # top of head
        for x in range(8, 16):
            if x % 2 == 0:
                put(x, 7, dark)
                put(x, 5, dark)
        # tail rings
        u, v, w, h, d = BOXES["tail"]
        for fname in ("right", "left"):
            x, y, fw, fh = faces(u, v, w, h, d)[fname]
            for xx in range(x, x + fw):
                if (xx - x) % 4 < 2:
                    for yy in range(y, y + fh):
                        put(xx, yy, shade(dark, rng.randint(-5, 5)))
        for fname in ("top", "bottom"):
            x, y, fw, fh = faces(u, v, w, h, d)[fname]
            for yy in range(y, y + fh):
                if (yy - y) % 4 < 2:
                    for xx in range(x, x + fw):
                        put(xx, yy, shade(dark, rng.randint(-5, 5)))

    elif mode == "points":
        # dark mask, ears, paws, tail like siamese / ragdoll
        for k in ("ear_r", "ear_l", "snout", "tail"):
            u, v, w, h, d = BOXES[k]
            for f in faces(u, v, w, h, d).values():
                rect(f, shade(dark, rng.randint(-5, 5)))
        # face mask on head front (center)
        x, y, fw, fh = faces(*BOXES["head"])["front"]
        for yy in range(y + 2, y + fh):
            for xx in range(x + 2, x + fw - 2):
                put(xx, yy, shade(dark, rng.randint(-5, 5)))
        # paws (bottom 4 rows of arms and legs)
        for k in ("arm_r", "arm_l", "leg_r", "leg_l"):
            u, v, w, h, d = BOXES[k]
            for fname, (x, y, fw, fh) in faces(u, v, w, h, d).items():
                if fname in ("top",):
                    continue
                if fname == "bottom":
                    rect((x, y, fw, fh), dark)
                else:
                    rect((x, y + fh - 4, fw, 4), shade(dark, rng.randint(-5, 5)))

    elif mode == "patches":
        palette = [(214, 120, 48), (30, 28, 30), (214, 120, 48), (30, 28, 30)]
        for _ in range(26):
            cx, cy = rng.randint(0, 63), rng.randint(0, 63)
            rad = rng.choice([2, 3, 3, 4])
            col = rng.choice(palette)
            for yy in range(cy - rad, cy + rad + 1):
                for xx in range(cx - rad, cx + rad + 1):
                    if (xx - cx) ** 2 + (yy - cy) ** 2 <= rad * rad + rng.randint(-1, 2):
                        if 0 <= xx < 64 and 0 <= yy < 64 and px[xx, yy][3] != 0:
                            put(xx, yy, shade(col, rng.randint(-8, 8)))

    # 3) light belly + muzzle
    x, y, fw, fh = faces(*BOXES["body"])["front"]
    for yy in range(y + 1, y + fh - 1):
        for xx in range(x + 2, x + fw - 2):
            put(xx, yy, shade(light, rng.randint(-6, 6)))
    x, y, fw, fh = faces(*BOXES["snout"])["front"]
    rect((x, y, fw, fh), shade(light, 0))
    for k in ("snout",):
        u, v, w, h, d = BOXES[k]
        for fname in ("top", "bottom", "left", "right"):
            rect(faces(u, v, w, h, d)[fname], shade(light, -6))

    # 4) inner ears
    for k in ("ear_r", "ear_l"):
        x, y, fw, fh = faces(*BOXES[k])["front"]
        rect((x + 1, y + 1, 1, fh - 1), (210, 120, 140, 255))

    # 5) creepy face: huge glowing slit eyes + dark rings + stitched mouth
    fx, fy, fw, fh = faces(*BOXES["head"])["front"]  # (8,8,8,8)
    ring = shade(dark, -25)
    for ex in (fx, fx + 5):  # two eyes, 3px wide
        for yy in range(fy + 3, fy + 6):
            for xx in range(ex, ex + 3):
                put(xx, yy, eye)
        put(ex + 1, fy + 3, (0, 0, 0, 255))   # vertical slit pupil
        put(ex + 1, fy + 4, (0, 0, 0, 255))
        put(ex + 1, fy + 5, (0, 0, 0, 255))
        for xx in range(ex, ex + 3):
            put(xx, fy + 6, shade(ring, 0))  # dark bags under the eyes
        put(ex, fy + 2, ring)
        put(ex + 2, fy + 2, ring)
    # stitched mouth across the bottom of the head front
    for i, xx in enumerate(range(fx, fx + fw)):
        put(xx, fy + 7, (10, 10, 10, 255) if i % 2 == 0 else (225, 225, 215, 255))
    # snout: pink nose + stitches
    sx, sy, sw, sh = faces(*BOXES["snout"])["front"]
    put(sx + 1, sy, (200, 90, 120, 255))
    put(sx + 2, sy, (200, 90, 120, 255))
    for i, xx in enumerate(range(sx, sx + sw)):
        put(xx, sy + 2, (10, 10, 10, 255) if i % 2 == 0 else (225, 225, 215, 255))

    # 6) body stitches (vertical seam)
    bx, by, bw, bh = faces(*BOXES["body"])["front"]
    for i, yy in enumerate(range(by + 1, by + bh - 1)):
        put(bx + bw // 2 - 1, yy, (10, 10, 10, 255) if i % 2 == 0 else (225, 225, 215, 255))
    # back spine
    kx, ky, kw, kh = faces(*BOXES["body"])["back"]
    for yy in range(ky, ky + kh, 2):
        put(kx + kw // 2 - 1, yy, shade(dark, -10))
        put(kx + kw // 2, yy, shade(dark, -10))

    # 7) paws + claws on arms and legs
    for k in ("arm_r", "arm_l", "leg_r", "leg_l"):
        u, v, w, h, d = BOXES[k]
        for fname, (x, y, fw, fh) in faces(u, v, w, h, d).items():
            if fname in ("top", "bottom"):
                continue
            for yy in range(y + fh - 3, y + fh):
                for xx in range(x, x + fw):
                    cur = px[xx, yy]
                    put(xx, yy, shade(light, rng.randint(-10, 4)) if mode != "points" else cur)
            if fname == "front":
                for xx in range(x, x + fw):
                    put(xx, y + fh - 1, (232, 232, 224, 255) if (xx - x) % 2 == 0 else (30, 30, 30, 255))

    # 8) tail tip
    u, v, w, h, d = BOXES["tail"]
    x, y, fw, fh = faces(u, v, w, h, d)["right"]
    for yy in range(y, y + fh):
        for xx in range(x, x + 2):
            put(xx, yy, shade(dark, -8))

    img.save(os.path.join(TEX_DIR, name + ".png"))
    return img


def make_egg():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    shell = (40, 38, 46)
    spot = (205, 235, 60)
    rows = {
        1: (6, 9), 2: (5, 10), 3: (4, 11), 4: (3, 12), 5: (3, 12), 6: (2, 13), 7: (2, 13),
        8: (2, 13), 9: (2, 13), 10: (2, 13), 11: (3, 12), 12: (3, 12), 13: (4, 11), 14: (6, 9),
    }
    rng = random.Random(7)
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            s = rng.randint(-6, 6)
            px[x, y] = (shell[0] + s, shell[1] + s, shell[2] + s, 255)
    # outline
    for y, (a, b) in rows.items():
        px[a, y] = (14, 14, 18, 255)
        px[b, y] = (14, 14, 18, 255)
    for x in range(6, 10):
        px[x, 1] = (14, 14, 18, 255)
        px[x, 14] = (14, 14, 18, 255)
    # cat ears on top
    for (x, y) in [(4, 2), (4, 3), (5, 3), (11, 2), (11, 3), (10, 3)]:
        px[x, y] = (14, 14, 18, 255)
    # glowing slit eyes
    for (x, y) in [(5, 6), (6, 6), (5, 7), (6, 7), (9, 6), (10, 6), (9, 7), (10, 7)]:
        px[x, y] = spot + (255,)
    px[6, 6] = (0, 0, 0, 255)
    px[6, 7] = (0, 0, 0, 255)
    px[9, 6] = (0, 0, 0, 255)
    px[9, 7] = (0, 0, 0, 255)
    # stitched mouth
    for i, x in enumerate(range(5, 11)):
        px[x, 10] = (225, 225, 215, 255) if i % 2 == 0 else (10, 10, 10, 255)
    # orange speckles
    for (x, y) in [(4, 5), (11, 9), (7, 12), (10, 12), (3, 9)]:
        px[x, y] = (214, 120, 48, 255)
    img.save(os.path.join(ITEM_DIR, "mystery_cat_spawn_egg.png"))


for i, (name, (base, dark, light, eye, mode)) in enumerate(PALETTES.items()):
    make_texture(name, base, dark, light, eye, mode, seed=1000 + i)
make_egg()
print("done")
