"""Spawn egg icon. Usage: python3 tools/gen_egg.py src/main/resources"""
import os, random, sys
from PIL import Image
OUT = sys.argv[1]
ITEM_DIR = os.path.join(OUT, "assets/mystery_cat/textures/item")
os.makedirs(ITEM_DIR, exist_ok=True)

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



make_egg()
