"""Particle sprites for FT's Geology: Deep Waters. White, so the game tints them. python3 tools/particles.py"""
import json
import math
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters')


def blank(n):
    return Image.new('RGBA', (n, n), (0, 0, 0, 0))


def flake(seed):
    """An irregular clump filling most of a 4x4 sprite, so the quad is the flake."""
    rng = random.Random(seed)
    img = blank(4)
    cells = {(1, 1), (2, 2)}
    for _ in range(rng.randint(1, 4)):
        x, y = rng.choice(sorted(cells))
        cells.add((max(0, min(3, x + rng.choice((-1, 0, 1)))), max(0, min(3, y + rng.choice((-1, 0, 1))))))
    for x, y in cells:
        img.putpixel((x, y), (255, 255, 255, 255 if (x, y) in ((1, 1), (2, 2)) else 170))
    return img


def bubble(r):
    n = 16
    img = blank(n)
    c = (n - 1) / 2
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - c, y - c)
            if d > r + 0.5:
                continue
            a = 70
            if d > r - 1.0:
                a = 230
            if (x - c) < -r * 0.2 and (y - c) < -r * 0.2 and abs(d - r * 0.55) < 1.0:
                a = 255
            img.putpixel((x, y), (255, 255, 255, a))
    return img


def cloud(seed):
    n = 16
    rng = random.Random(seed)
    img = blank(n)
    lumps = [(rng.uniform(5, 11), rng.uniform(5, 11), rng.uniform(3, 6)) for _ in range(4)]
    for y in range(n):
        for x in range(n):
            v = 0.0
            for cx, cy, r in lumps:
                v = max(v, 1.0 - math.hypot(x - cx, y - cy) / r)
            v *= 0.8 + 0.2 * rng.random()
            if v > 0:
                img.putpixel((x, y), (255, 255, 255, int(min(1.0, v) * 200)))
    return img


def glow(core):
    n = 8
    img = blank(n)
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - 3.5, y - 3.5)
            a = max(0.0, 1.0 - d / (2.0 + core))
            if a > 0:
                img.putpixel((x, y), (255, 255, 255, int(255 * a ** 1.5)))
    return img


SETS = {
    'marine_snow': [flake(i) for i in range(4)],
    'regulator_bubble': [bubble(r) for r in (3, 4.5, 6)],
    'silt': [cloud(i) for i in range(4)],
    'plankton_glow': [glow(c) for c in (0.5, 1.5)],
}


def main():
    tex = os.path.join(RES, 'textures', 'particle')
    defs = os.path.join(RES, 'particles')
    os.makedirs(tex, exist_ok=True)
    os.makedirs(defs, exist_ok=True)
    for name, frames in SETS.items():
        names = []
        for i, f in enumerate(frames):
            f.save(os.path.join(tex, f'{name}_{i}.png'))
            names.append(f'fts_deepwaters:{name}_{i}')
        with open(os.path.join(defs, name + '.json'), 'w') as out:
            json.dump({'textures': names}, out, indent=2)
    print('ok')


main()
