"""Procedural 16x16 textures for FT's Geology: Deep Waters.

Every texture tiles: noise is taken on a wrapped lattice, shapes are drawn wrapped. Run from the project root:
    python3 tools/textures.py
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'textures')
N = 16
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def lattice(rng, cells):
    return [[rng.random() for _ in range(cells)] for _ in range(cells)]


def sample(lat, x, y):
    """Smooth value noise on a lattice that wraps across the tile."""
    cells = len(lat)
    fx, fy = x / N * cells, y / N * cells
    x0, y0 = int(math.floor(fx)) % cells, int(math.floor(fy)) % cells
    x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
    tx, ty = fx - math.floor(fx), fy - math.floor(fy)
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    a = lat[y0][x0] + (lat[y0][x1] - lat[y0][x0]) * tx
    b = lat[y1][x0] + (lat[y1][x1] - lat[y1][x0]) * tx
    return a + (b - a) * ty


def field(seed, waves=14, stretch=1.0, grain=0.18):
    """Organic noise that tiles: a sum of waves whose frequencies are whole numbers across the tile."""
    rng = random.Random(seed)
    parts = []
    for _ in range(waves):
        while True:
            fx, fy = rng.randint(-4, 4), rng.randint(-4, 4)
            if fx or fy:
                break
        f = math.hypot(fx, fy)
        parts.append((fx, fy, rng.random() * math.tau, 1.0 / f ** 1.2))
    out = [[0.0] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            v = sum(a * math.sin(math.tau * (fx * x + fy * y * stretch) / N + ph) for fx, fy, ph, a in parts)
            out[y][x] = v + grain * (rng.random() - 0.5) * 2 * sum(p[3] for p in parts) / len(parts) * 3
    lo = min(min(r) for r in out)
    hi = max(max(r) for r in out)
    return [[(v - lo) / (hi - lo + 1e-9) for v in r] for r in out]


def shade(palette, f, dither=0.12):
    img = Image.new('RGBA', (N, N))
    pal = [hexrgb(c) for c in palette]
    for y in range(N):
        for x in range(N):
            v = f[y][x] + (BAYER[y % 4][x % 4] / 16 - 0.5) * dither
            i = max(0, min(len(pal) - 1, int(v * len(pal))))
            img.putpixel((x, y), pal[i] + (255,))
    return img


def speckle(img, seed, colours, count):
    rng = random.Random(seed)
    for _ in range(count):
        img.putpixel((rng.randrange(N), rng.randrange(N)), hexrgb(rng.choice(colours)) + (255,))
    return img


NODULE = {
    1: [".xx.", "xxxx", "xxxx", ".xx."],
    0: ["xx", "xx"],
}


def blob(img, cx, cy, size, colour='#2a2420', rim='#15110f', light='#55493e'):
    """A nodule drawn wrapped: dark rim on the lower right, one bright pixel on the upper left."""
    mask = NODULE[size]
    h = (len(mask) - 1) // 2
    for j, row in enumerate(mask):
        for i, ch in enumerate(row):
            if ch != 'x':
                continue
            dx, dy = i - h, j - h
            edge = any(not (0 <= j + b < len(mask) and 0 <= i + a < len(row) and mask[j + b][i + a] == 'x')
                       for a, b in ((1, 0), (0, 1)))
            c = rim if edge else colour
            if (i, j) == ((1, 1) if size else (0, 0)):
                c = light
            img.putpixel(((cx + dx) % N, (cy + dy) % N), hexrgb(c) + (255,))


def sediment(name, palette, seed, specks=(), count=0, stretch=1.0):
    img = shade(palette, field(seed, stretch=stretch))
    if specks:
        speckle(img, seed + 1, specks, count)
    return img


def nodules(base_palette, seed, side=False):
    img = shade(base_palette, field(seed))
    rng = random.Random(seed + 7)
    spots = []
    tries = 0
    while len(spots) < (3 if side else 6) and tries < 400:
        tries += 1
        r = rng.choice((0, 0, 1))
        x = rng.randrange(N)
        y = rng.randrange(1, 3) if side else rng.randrange(N)
        if all(max(min(abs(x - a), N - abs(x - a)), min(abs(y - b), N - abs(y - b))) > r + rr + 2 for a, b, rr in spots):
            spots.append((x, y, r))
    for x, y, r in spots:
        blob(img, x, y, r)
    return img


def pillows(seed):
    img = Image.new('RGBA', (N, N), hexrgb('#141517') + (255,))
    rng = random.Random(seed)
    lumps = [(3, 3, 3), (11, 2, 3), (7, 8, 3), (0, 10, 3), (14, 9, 2), (4, 14, 3), (11, 14, 3)]
    body = field(seed + 3)
    for cx, cy, r in lumps:
        for dy in range(-r - 1, r + 2):
            for dx in range(-r - 1, r + 2):
                d = math.hypot(dx * 0.9, dy * 1.1)
                if d > r + 0.4:
                    continue
                x, y = (cx + dx) % N, (cy + dy) % N
                v = body[y][x] * 0.5 + 0.5 * (1 - d / (r + 0.5))
                if d > r - 0.6:
                    c = '#4c535c' if dy < 0 else '#1d1f22'
                elif dx <= 0 and dy <= 0 and d < r * 0.55:
                    c = '#3e4349'
                else:
                    c = ['#26282c', '#2d3034', '#33363a'][min(2, int(v * 3))]
                img.putpixel((x, y), hexrgb(c) + (255,))
    speckle(img, seed + 5, ['#5a6470', '#6b7684'], 5)
    return img


BLOCKS = {
    'terrigenous_mud': lambda: sediment('terrigenous_mud', ['#4d4839', '#5a5444', '#665f4d', '#726b57', '#7f7862'], 101,
                                        ['#8d8670', '#3f3a2e'], 10),
    'calcareous_ooze': lambda: sediment('calcareous_ooze', ['#b3aa92', '#c1b9a2', '#cec7b1', '#dad4c1', '#e5e0cf'], 202,
                                        ['#f1ede2', '#a69d85'], 12),
    'siliceous_ooze': lambda: sediment('siliceous_ooze', ['#878b78', '#959986', '#a2a693', '#aeb19f', '#bbbdac'], 303,
                                       ['#c9cbbd', '#7a7e6c', '#b9c4b6'], 12),
    'abyssal_clay': lambda: sediment('abyssal_clay', ['#5a3527', '#683f2f', '#754a37', '#81553f', '#8d6149'], 404,
                                     ['#9b6e55', '#4c2c20'], 8),
    'hadal_mud': lambda: sediment('hadal_mud', ['#2b2d27', '#33352e', '#3b3e35', '#43463c', '#4c4f44'], 505,
                                  ['#575a4e', '#24261f'], 8),
    'nodule_clay_top': lambda: nodules(['#5a3527', '#683f2f', '#754a37', '#81553f', '#8d6149'], 606),
    'nodule_clay_side': lambda: nodules(['#5a3527', '#683f2f', '#754a37', '#81553f', '#8d6149'], 606, side=True),
    'pillow_basalt': lambda: pillows(707),
}


def main():
    out = os.path.join(ROOT, 'block')
    os.makedirs(out, exist_ok=True)
    for name, make in BLOCKS.items():
        make().save(os.path.join(out, name + '.png'))
        print('block/' + name)


if __name__ == '__main__':
    main()
