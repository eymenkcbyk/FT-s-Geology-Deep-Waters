"""The submarine cabin's texture: one 64x32 sheet, 16x16 tiles.

Row 0: riveted steel wall, brass frame, glass, lever grip.
Row 1: floor grating, console face, lever shaft, gauge.
"""
import random
from PIL import Image

random.seed(7)
W, H = 64, 32
img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
px = img.load()


def tile(tx, ty, f):
    for x in range(16):
        for y in range(16):
            px[tx * 16 + x, ty * 16 + y] = f(x, y)


def jitter(c, n=6):
    return tuple(max(0, min(255, v + random.randint(-n, n))) for v in c[:3]) + (c[3],)


def steel(x, y):
    base = (58, 66, 72, 255)
    if x in (0, 15) or y in (0, 15):
        base = (40, 46, 51, 255)
    if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        base = (110, 118, 124, 255)
    return jitter(base, 4)


def brass(x, y):
    base = (166, 124, 58, 255)
    if y in (0, 15) or x in (0, 15):
        base = (118, 84, 36, 255)
    elif y in (1, 2):
        base = (204, 164, 92, 255)
    return jitter(base, 5)


def glass(x, y):
    # Drawn cut out, not blended: only the edge bead is pixels, the rest is clear. A blended pane
    # writes depth and hides the water drawn after it.
    if x in (0, 15) or y in (0, 15):
        return (200, 232, 240, 255)
    return (0, 0, 0, 0)


def grip(x, y):
    if y < 3:
        return (196, 48, 40, 255)
    return jitter((28, 28, 30, 255), 3) if (x + y) % 3 else (40, 40, 44, 255)


def grating(x, y):
    if x % 4 == 0 or y % 4 == 0:
        return jitter((70, 74, 78, 255), 4)
    return (18, 20, 22, 255)


def console(x, y):
    if x in (0, 15) or y in (0, 15):
        return (34, 38, 42, 255)
    if 3 <= x <= 6 and 4 <= y <= 6:
        return (90, 210, 140, 255)
    if 9 <= x <= 12 and 4 <= y <= 6:
        return (240, 190, 70, 255)
    return jitter((48, 54, 60, 255), 3)


def shaft(x, y):
    return jitter((150, 154, 158, 255), 6) if 5 <= x <= 10 else jitter((100, 104, 108, 255), 4)


def gauge(x, y):
    dx, dy = x - 7.5, y - 7.5
    r = (dx * dx + dy * dy) ** 0.5
    if r > 7.5:
        return (0, 0, 0, 0)
    if r > 6.2:
        return (166, 124, 58, 255)
    if abs(dx + dy) < 0.8 and dx < 0:
        return (200, 40, 30, 255)
    return (226, 222, 204, 255)


for i, f in enumerate((steel, brass, glass, grip)):
    tile(i, 0, f)
for i, f in enumerate((grating, console, shaft, gauge)):
    tile(i, 1, f)
img.save("src/main/resources/assets/fts_deepwaters/textures/entity/cockpit.png")
