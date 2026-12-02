"""The FT's Geology: Deep Waters logo: FT's Geology's own F/T mark, its lower half under the sea. The letters, the
crimson slash and the banded ground are the original's; below the waterline the bands become waves and the letters
take a little of the water's blue. Fonts are Noto (SIL Open Font License).

    python3 tools/logo.py

Writes the in-game logo into the mod's resources and the brand files into docs/brand/.
"""
import os

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..')
BRAND = os.path.join(ROOT, 'docs', 'brand')
FONTS = '/usr/share/fonts/noto'

BG = (11, 11, 12)
BONE = (236, 231, 220)
RED = (255, 1, 61)
SEA_TOP = (110, 201, 214)
SEA_DEEP = (14, 52, 92)
NIGHT = (6, 18, 30)
SS = 4  # supersampling


def font(name, size):
    return ImageFont.truetype(os.path.join(FONTS, name), size * SS)


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def mark(size, water=0.5, width=None, left=0.0):
    """The F/T mark as FT's Geology draws it, in a square `size` pixels tall: bone letters, the crimson slash with its
    shadow, a ground of dark bands. Below `water` of the way down the bands become the sea's waves. With `width`, the
    canvas is that wide, the square stands `left` of the way in, and the bands and waves run the whole width."""
    W = size * SS
    CW = (width or size) * SS
    ox = left * CW
    u = W / 256.0
    wl = W * water
    img = Image.new('RGB', (CW, W), (16, 16, 16))
    d = ImageDraw.Draw(img)
    # The ground: two-tone bands above the water, as in the original mark.
    band = 20 * u
    y = 4 * u
    while y < wl:
        d.rectangle([0, y, CW, min(wl, y + band)], fill=(29, 28, 26))
        y += band * 2
    # Below it, the bands are waves: the same rhythm, bent into swells, in the colours of deep water.
    import math
    for yy in range(int(wl), W):
        d.line([(0, yy), (CW, yy)], fill=(9, 20, 31))
    amp, length = 5 * u, 64 * u
    k = 0
    y = wl + 6 * u
    while y < W + band:
        top = [(x, y + amp * math.sin(2 * math.pi * x / length + k * 0.9)) for x in range(0, int(CW) + 8, 4)]
        bottom = [(x, y + band * 0.55 + amp * math.sin(2 * math.pi * x / length + k * 0.9)) for x in range(int(CW) + 8, -8, -4)]
        t = (y - wl) / (W - wl)
        d.polygon(top + bottom, fill=lerp((20, 52, 74), (12, 30, 46), t))
        y += band * 1.1
        k += 1
    # The waterline: a thin bright crest across the whole width.
    d.line([(0, wl), (CW, wl)], fill=(120, 190, 205), width=max(1, int(1.2 * u)))

    letters = Image.new('L', (CW, W), 0)
    ld = ImageDraw.Draw(letters)

    def rect(x0, y0, x1, y1):
        ld.rectangle([ox + x0 * u, y0 * u, ox + x1 * u, y1 * u], fill=255)

    # F: stem, top arm, middle arm. T: bar and stem, set a little lower, as in the mark.
    rect(20, 40, 53, 206)
    rect(20, 40, 108, 71)
    rect(20, 108, 92, 141)
    rect(136, 72, 236, 101)
    rect(169, 72, 203, 229)
    colour = Image.new('RGB', (CW, W), BONE)
    cd = ImageDraw.Draw(colour)
    # Under the water the letters take a little of the sea's blue, more the deeper.
    for yy in range(int(wl), W):
        t = min(1.0, (yy - wl) / (W - wl) * 1.6)
        cd.line([(0, yy), (CW, yy)], fill=lerp((214, 222, 222), (150, 182, 196), t))
    img.paste(colour, (0, 0), letters)

    def slash(dx, dy):
        return [(ox + (120 + dx) * u, (14 + dy) * u), (ox + (131 + dx) * u, (14 + dy) * u),
                (ox + (100 + dx) * u, (246 + dy) * u), (ox + (89 + dx) * u, (246 + dy) * u)]
    # The slash's shadow, then the slash.
    ImageDraw.Draw(img).polygon(slash(-3, 2), fill=(32, 12, 14))
    ImageDraw.Draw(img).polygon(slash(3, 2), fill=(32, 12, 14))
    ImageDraw.Draw(img).polygon(slash(0, 0), fill=RED)
    return img, water


def words(img, text, y, size, fill, spacing, face='NotoSansMono-Medium.ttf', centre=None, fit=None):
    d = ImageDraw.Draw(img)
    f = font(face, size)
    # Smaller, if it would not fit in `fit` pixels.
    while fit and sum(d.textlength(ch, font=f) for ch in text) + spacing * SS * (len(text) - 1) > fit * SS and size > 6:
        size -= 2
        spacing *= 0.97
        f = font(face, size)
    widths = [d.textlength(ch, font=f) for ch in text]
    total = sum(widths) + spacing * SS * (len(text) - 1)
    x = (centre if centre is not None else img.width / 2) - total / 2
    for ch, w in zip(text, widths):
        d.text((x, y), ch, font=f, fill=fill)
        x += w + spacing * SS


def down(img, size):
    return img.resize(size, Image.LANCZOS)


def square(size, title=False):
    img, _ = mark(size)
    if title:
        W = img.width
        words(img, 'DEEP WATERS', W * 0.835, int(size * 0.075), BONE, size * 0.012, 'NotoSansMono-Bold.ttf')
    return down(img, (size, size))


def landscape(w, h, subtitle=None):
    """The mark at the left, the name at the right above the water, the sea the whole width: for the mod list and the
    title cards."""
    canvas, water = mark(h, width=w, left=0.03)
    cx = w * SS * (0.03 + h / w) + (w * SS - w * SS * (0.03 + h / w)) / 2
    room = w - w * (0.03 + h / w) - w * 0.04
    words(canvas, "FT'S GEOLOGY", h * SS * 0.20, int(h * 0.07), (150, 156, 160), h * 0.016, 'NotoSansMono-Medium.ttf', cx, room)
    words(canvas, 'DEEP WATERS', h * SS * 0.29, int(h * 0.15), BONE, h * 0.01, 'NotoSansMono-Bold.ttf', cx, room)
    if subtitle:
        words(canvas, subtitle, h * SS * (water + 0.08), int(h * 0.05), (170, 228, 236), h * 0.006, 'NotoSansMono-Medium.ttf', cx, room)
    return down(canvas, (w, h))


if __name__ == '__main__':
    os.makedirs(BRAND, exist_ok=True)
    square(1024).save(os.path.join(BRAND, 'logo-1024.png'))
    square(400).save(os.path.join(BRAND, 'icon-400.png'))
    down(mark(1024)[0], (1024, 1024)).save(os.path.join(BRAND, 'mark-1024.png'))
    landscape(1920, 1080, 'An addon for FT\'s Geology').save(os.path.join(BRAND, 'title-1920.png'))
    landscape(1200, 400).save(os.path.join(BRAND, 'banner-1200x400.png'))
    landscape(512, 192).save(os.path.join(ROOT, 'src', 'main', 'resources', 'fts_deepwaters_logo.png'))
    print('written')
