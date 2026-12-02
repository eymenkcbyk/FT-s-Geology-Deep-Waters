"""Item icons, gear model textures, the compressor and the mask overlay for FT's Geology: Deep Waters.

Icons are drawn from character maps; the gear textures paint the UV boxes of client/GearModel.java.
    python3 tools/gear_textures.py
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

from textures import field, hexrgb

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'textures')

ICONS = {
    'fish_finder': ({'k': '#141414', 'd': '#2b2f35', 'D': '#3d434b', 'l': '#0a1f33', 'y': '#f0e040', 'o': '#e0a040', 'b': '#7a4a22', 's': '#8a929b'}, [
        "................", "..kkkkkkkkkkkk..", ".kDDDDDDDDDDDDk.", ".kDllllllllllDk.", ".kDllyllllyllDk.", ".kDlllllyllllDk.",
        ".kDllllllllllDk.", ".kDooolllooooDk.", ".kDbbbooooobbDk.", ".kDbbbbbbbbbbDk.", ".kDDDDDDDDDDDDk.", ".kDDsDDsDDsDDDk.",
        "..kkkkkkkkkkkk..", "......kssk......", ".....kkkkkk.....", "................"]),
    'side_scan_sonar': ({'k': '#141414', 'y': '#e8c14f', 'Y': '#b8902a', 's': '#a7aeb6', 'S': '#6e757e', 'c': '#d06a2a', 'w': '#f2f2ea'}, [
        "................", "................", "......kkkk......", ".....kyyyyk.....", "....kyYYYYyk....", "kkkkyyyyyyyykkkk",
        "kssSyyyyyyyySssk", "kssSyYwYYwYySssk", "kkkkyyyyyyyykkkk", "....kyYYYYyk....", ".....kyyyyk.....", "......kcck......",
        ".......kk.......", ".......ss.......", ".......ss.......", "................"]),
    'metal_detector': ({'k': '#141414', 's': '#a7aeb6', 'S': '#6e757e', 'r': '#c83a2a', 'y': '#f0c24b', 'd': '#2b2f35'}, [
        "...........kk...", "..........kddk..", "..........kdyk..", ".........kddk...", "........kssk....", ".......kssk.....",
        "......kssk......", ".....kssk.......", "....kssk........", "...kssk.........", "..kssk..........", ".kkkkk..........",
        "krrrrrk.........", "krSSSrk.........", ".krrrk..........", "..kkk..........."]),
    'fish_fillet': ({'p': '#f2a89a', 'P': '#e88a7a', 'w': '#fbd6cc', 'k': '#c86a5a'}, [
        "................", "................", "................", "..........kk....", "......kkkkppk...", "....kkppPpppwk..",
        "...kpppwpPppppk.", "..kppPpppwpPppk.", "..kpwppPpppppk..", "...kppppwPppk...", "....kkPpppkk....", "......kkkk......",
        "................", "................", "................", "................"]),
    'cooked_fish_fillet': ({'p': '#d8a060', 'P': '#b87a40', 'w': '#f2d098', 'k': '#8a5228'}, [
        "................", "................", "................", "..........kk....", "......kkkkppk...", "....kkppPpppwk..",
        "...kpppwpPppppk.", "..kppPpppwpPppk.", "..kpwppPpppppk..", "...kppppwPppk...", "....kkPpppkk....", "......kkkk......",
        "................", "................", "................", "................"]),
    'fish_steak': ({'p': '#e8806a', 'P': '#d0604a', 'w': '#f6e6dc', 'k': '#a84a3a', 'b': '#c8c8c8'}, [
        "................", "................", ".....kkkkkk.....", "...kkppPpppkk...", "..kpppwppPpppk..", "..kpPpppwppPpk..",
        ".kpppPppbbpppppk", ".kppwppbbbbpwppk", ".kpppPppbbpPpppk", "..kpPpppwppppk..", "..kpppPpppPppk..", "...kkppppppkk...",
        ".....kkkkkk.....", "................", "................", "................"]),
    'cooked_fish_steak': ({'p': '#c88a50', 'P': '#a86a34', 'w': '#ead0a0', 'k': '#7a4a22', 'b': '#d8d0c0'}, [
        "................", "................", ".....kkkkkk.....", "...kkppPpppkk...", "..kpppwppPpppk..", "..kpPpppwppPpk..",
        ".kpppPppbbpppppk", ".kppwppbbbbpwppk", ".kpppPppbbpPpppk", "..kpPpppwppppk..", "..kpppPpppPppk..", "...kkppppppkk...",
        ".....kkkkkk.....", "................", "................", "................"]),
    'calamari': ({'p': '#f0ded8', 'P': '#e0c4bc', 'k': '#b89a92', 'r': '#d88a8a'}, [
        "................", "................", "....kkkk........", "...kppppk.......", "..kpPkkPpk......", "..kpk..kpk......",
        "..kpPkkPpk..kk..", "...kppppk..kppk.", "....kkkk..kpkkpk", "..........kpk.kp", ".........kpPkkPk", ".........kpppk..",
        "..........kkk...", "................", "................", "................"]),
    'cooked_calamari': ({'p': '#e8c078', 'P': '#c89a50', 'k': '#94682e', 'r': '#d88a8a'}, [
        "................", "................", "....kkkk........", "...kppppk.......", "..kpPkkPpk......", "..kpk..kpk......",
        "..kpPkkPpk..kk..", "...kppppk..kppk.", "....kkkk..kpkkpk", "..........kpk.kp", ".........kpPkkPk", ".........kpppk..",
        "..........kkk...", "................", "................", "................"]),
    'mask_and_snorkel': ({'k': '#141414', 'd': '#2a2d31', 'g': '#9fd8f0', 'G': '#d8f3ff', 'b': '#3a7fb0', 'y': '#f2c230', 'Y': '#c8961a'}, [
        "...........yy...",
        "...........Yy...",
        "...........yy...",
        "...........Yy...",
        "..kkkkkkkk.yy...",
        ".kddddddddkYy...",
        "kdgGgg.ggGgdky..",
        "kdgGgg.gggdkyy..",
        "kdgggg.gggdkY...",
        "kdgggg.gggdky...",
        ".kddkkkkddkyy...",
        "..kk....kkyY....",
        "........yyy.....",
        ".......ykk......",
        "................",
        "................"]),
    'fins': ({'k': '#141414', 'd': '#26292e', 'b': '#1f6aa8', 'B': '#3d8fd1', 'c': '#7cc4f0'}, [
        "................",
        "..bb......bb....",
        ".bBBb....bBBb...",
        ".bcBb....bcBb...",
        ".bcBb....bcBb...",
        ".bBBb....bBBb...",
        ".bcBb....bcBb...",
        ".bBBb....bBBb...",
        ".bcBb....bcBb...",
        ".bBBb....bBBb...",
        "..kdk.....kdk...",
        "..kdk.....kdk...",
        "..kkk.....kkk...",
        "..kdk.....kdk...",
        "...k.......k....",
        "................"]),
    'wetsuit': ({'k': '#121315', 'd': '#23262b', 'b': '#2a7ab8', 'B': '#4aa0de', 'z': '#8a8f96'}, [
        "................",
        "....kk...kk.....",
        "...kddkkkddk....",
        "..kbddddzdddbk..",
        "..kbdddzddddbk..",
        "..kddddzddddk...",
        "...kdddzdddk....",
        "...kdddzdddk....",
        "...kddddddddk...",
        "...kdddkkdddk...",
        "...kddk..kddk...",
        "...kbBk..kBbk...",
        "...kddk..kddk...",
        "...kddk..kddk...",
        "...kbbk..kbbk...",
        "................"]),
    'scuba_set': ({'k': '#141414', 'y': '#f2c230', 'Y': '#c8961a', 'w': '#fff2b0', 's': '#c9ced4', 'S': '#8a929b', 'd': '#2a2d31'}, [
        ".......ss.......",
        "......sSSs......",
        ".....kkssk.d....",
        "......yyyy..d...",
        ".....yywyyY..d..",
        ".....yywyyY..k..",
        ".....yyyyyY.ss..",
        ".....kkkkkk.sS..",
        ".....yywyyY.ss..",
        ".....yyyyyY.....",
        ".....yyyyyY.....",
        ".....yyyyyY.....",
        ".....kkkkkk.....",
        ".....yyyyyY.....",
        "......YYYY......",
        "................"]),
    'twin_scuba_set': ({'k': '#141414', 'g': '#a7adb5', 'G': '#7b828b', 'w': '#dfe3e8', 's': '#c9ced4', 'S': '#8a929b'}, [
        "...ss......ss...",
        "..sSSssssssSSs..",
        "...kk......kk...",
        "..gggg....gggg..",
        ".ggwggG..ggwggG.",
        ".ggwggG..ggwggG.",
        ".ggggggkkggggggG",
        ".kkkkkkkkkkkkkkk",
        ".ggwggG..ggwggG.",
        ".ggggggG.ggggggG",
        ".ggggggG.ggggggG",
        ".ggggggG.ggggggG",
        ".kkkkkk..kkkkkk.",
        ".ggggggG.ggggggG",
        "..GGGG....GGGG..",
        "................"]),
    'depth_gauge': ({'k': '#141414', 'd': '#2b2f35', 'w': '#f2f2ea', 'r': '#e04a3f', 'b': '#1f6aa8', 'g': '#9aa1a8'}, [
        "................",
        ".....kkkkkk.....",
        "...kkddddddkk...",
        "..kdwwwwwwwwdk..",
        "..kdwwbwwwwwdk..",
        ".kdwwwbwwwwwwdk.",
        ".kdwwwwbwwwwwdk.",
        ".kdwwwwwrwwwwdk.",
        ".kdwwwwwwrwwwdk.",
        ".kdwwwwwwwwwwdk.",
        "..kdwwwwwwwwdk..",
        "..kdwgwgwgwwdk..",
        "...kkddddddkk...",
        ".....kkkkkk.....",
        "......gggg......",
        "................"]),
    'dive_computer': ({'k': '#141414', 'd': '#2b2f35', 'D': '#3d434b', 'l': '#0d2a33', 'c': '#5ce1ff', 'C': '#b8f4ff', 'o': '#f08a24', 's': '#8a929b'}, [
        "................",
        "......kkkk......",
        "......kssk......",
        "....kkkkkkkk....",
        "...kDDDDDDDDk...",
        "..kDllllllllDk..",
        "..kDlCCclcclDk..",
        "..kDlCclcclldk..",
        "..kDllllllllDko.",
        "..kDlcclCClldko.",
        "..kDllllllllDk..",
        "...kDDDDDDDDk...",
        "....kkkkkkkk....",
        "......kssk......",
        "......kkkk......",
        "................"]),
}


def icon(palette, rows):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), hexrgb(palette[ch]) + (255,))
    return img


def paint(img, box, colours, seed, grain=0.25):
    """Fills a rectangle with a material: a few shades over soft noise."""
    x0, y0, x1, y1 = box
    f = field(seed)
    pal = [hexrgb(c) for c in colours]
    for y in range(y0, y1):
        for x in range(x0, x1):
            v = f[y % 16][x % 16] * (1 - grain) + random.Random(seed * 131 + x * 17 + y).random() * grain
            img.putpixel((x, y), pal[min(len(pal) - 1, int(v * len(pal)))] + (255,))


def rect(img, box, colour):
    ImageDraw.Draw(img).rectangle((box[0], box[1], box[2] - 1, box[3] - 1), fill=hexrgb(colour) + (255,))


def uv_faces(u, v, w, h, d):
    """The faces of a box laid out the way Minecraft lays them: name -> (x0, y0, x1, y1)."""
    return {
        'top': (u + d, v, u + d + w, v + d), 'bottom': (u + d + w, v, u + d + 2 * w, v + d),
        'right': (u, v + d, u + d, v + d + h), 'front': (u + d, v + d, u + d + w, v + d + h),
        'left': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


NEOPRENE = ['#141518', '#191b1f', '#1e2025', '#24272c']
STEEL_YELLOW = ['#b98a16', '#d6a722', '#eebd2c', '#f5ce4c']
STEEL_GREY = ['#6e757e', '#868d96', '#9ca3ab', '#b2b8bf']
CHROME = ['#7d858e', '#a7aeb6', '#cdd2d8', '#eef1f4']
RUBBER = ['#0e0f11', '#16181b', '#1e2024']
BLUE = ['#18517f', '#1f6aa8', '#2b80c4', '#3d95d6']


def mask():
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    f = uv_faces(0, 32, 9, 4, 2)
    for face in f.values():
        paint(img, face, RUBBER, 11)
    x0, y0, x1, y1 = f['front']
    for x in range(x0 + 1, x1 - 1):
        for y in range(y0 + 1, y1 - 1):
            if x == x0 + 4:
                continue
            c = '#8fd0ec' if (x + y) % 5 else '#c8eefc'
            if (x - x0, y - y0) in ((1, 1), (2, 1), (5, 1), (6, 1)):
                c = '#e6f8ff'
            img.putpixel((x, y), hexrgb(c) + (255,))
    for face in uv_faces(0, 38, 9, 1, 9).values():
        paint(img, face, ['#20242a', '#2a3038', '#323944'], 12)
    for face in uv_faces(40, 32, 1, 9, 1).values():
        paint(img, face, ['#d9a81f', '#f2c230', '#f7d45e'], 13)
    for face in uv_faces(44, 32, 3, 1, 1).values():
        paint(img, face, RUBBER, 14)
    for face in uv_faces(44, 34, 1, 1, 1).values():
        paint(img, face, ['#e2552d', '#f06a3a'], 15)
    return img


def tank(twin):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    w = 4 if twin else 5
    body = STEEL_GREY if twin else STEEL_YELLOW
    faces = uv_faces(0, 48, w, 11, w)
    for name, face in faces.items():
        paint(img, face, body, 21)
        x0, y0, x1, y1 = face
        if name in ('front', 'back', 'left', 'right'):
            rect(img, (x0, y0 + 3, x1, y0 + 4), '#1a1c20')
            for y in range(y0, y1):
                img.putpixel((x0, y), hexrgb('#fff2b0' if not twin else '#e3e7ec') + (255,)) if name == 'front' else None
    if twin:
        for face in uv_faces(20, 48, 7, 2, 2).values():
            paint(img, face, CHROME, 22)
    else:
        for face in uv_faces(20, 48, 2, 2, 2).values():
            paint(img, face, CHROME, 22)
        for face in uv_faces(28, 48, 2, 1, 1).values():
            paint(img, face, RUBBER, 23)
    # The harness: shoulder straps and the waist belt, painted on the body cube; the rest of it is clear.
    body_faces = uv_faces(16, 16, 8, 12, 4)
    for name in ('front', 'back'):
        x0, y0, x1, y1 = body_faces[name]
        for strap in (x0 + 1, x1 - 3):
            rect(img, (strap, y0, strap + 2, y1 - 3), '#1d2127')
        rect(img, (x0, y1 - 4, x1, y1 - 2), '#1d2127')
        img.putpixel((x0 + 3 if name == 'front' else x0 + 1, y1 - 3), hexrgb('#c9ced4') + (255,))
    for name in ('left', 'right'):
        x0, y0, x1, y1 = body_faces[name]
        rect(img, (x0, y1 - 4, x1, y1 - 2), '#1d2127')
    x0, y0, x1, y1 = body_faces['top']
    rect(img, (x0 + 1, y0, x0 + 3, y1), '#1d2127')
    rect(img, (x1 - 3, y0, x1 - 1, y1), '#1d2127')
    return img


def wetsuit():
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    parts = {'body': (16, 16, 8, 12, 4), 'arm': (40, 16, 4, 12, 4), 'leg': (0, 16, 4, 12, 4)}
    for name, (u, v, w, h, d) in parts.items():
        faces = uv_faces(u, v, w, h, d)
        for fname, face in faces.items():
            paint(img, face, NEOPRENE, 31, grain=0.15)
        if name == 'body':
            x0, y0, x1, y1 = faces['front']
            for y in range(y0 + 1, y1 - 1):
                img.putpixel((x0 + 4, y), hexrgb('#5b6168') + (255,))
            for fname in ('left', 'right'):
                x0, y0, x1, y1 = faces[fname]
                paint(img, (x0, y0, x1, y1 - 4), BLUE, 32)
            x0, y0, x1, y1 = faces['back']
            rect(img, (x0 + 2, y0 + 2, x1 - 2, y0 + 3), '#2b80c4')
        if name == 'leg':
            for fname in ('left', 'right'):
                x0, y0, x1, y1 = faces[fname]
                paint(img, (x0, y0, x1, y0 + 6), BLUE, 33)
            x0, y0, x1, y1 = faces['front']
            rect(img, (x0, y0 + 5, x1, y0 + 7), '#3a3e45')
        if name == 'arm':
            for fname in ('left', 'right', 'front', 'back'):
                x0, y0, x1, y1 = faces[fname]
                paint(img, (x0, y0, x1, y0 + 4), BLUE, 34)
    return img


def fins():
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    for face in uv_faces(32, 52, 5, 3, 5).values():
        paint(img, face, RUBBER, 41)
    faces = uv_faces(32, 42, 5, 1, 9)
    for name, face in faces.items():
        x0, y0, x1, y1 = face
        for y in range(y0, y1):
            for x in range(x0, x1):
                t = (y - y0) / max(1, y1 - y0 - 1) if name in ('top', 'bottom') else 0.5
                c = BLUE[min(3, int(t * 4))]
                if name in ('top', 'bottom') and (x - x0) in (0, x1 - x0 - 1):
                    c = '#0e0f11'
                if name in ('top', 'bottom') and (x - x0) == (x1 - x0) // 2:
                    c = '#7cc4f0'
                img.putpixel((x, y), hexrgb(c) + (255,))
    return img


def overlay():
    """The mask's frame round the view: two lenses joined over the nose, rubber beyond them."""
    W, H = 512, 256
    a = Image.new('L', (W, H), 255)
    d = ImageDraw.Draw(a)
    d.rounded_rectangle((26, 22, W // 2 - 4, H - 30), radius=58, fill=0)
    d.rounded_rectangle((W // 2 + 4, 22, W - 26, H - 30), radius=58, fill=0)
    d.rectangle((W // 2 - 30, 22, W // 2 + 30, H - 100), fill=0)
    a = a.filter(ImageFilter.GaussianBlur(9))
    img = Image.new('RGBA', (W, H), (8, 10, 12, 0))
    px = img.load()
    ap = a.load()
    for y in range(H):
        for x in range(W):
            v = ap[x, y]
            px[x, y] = (8, 11, 14, min(255, int(v * 1.05)))
    return img


def compressor():
    out = {}
    out['compressor_body'] = Image.new('RGBA', (16, 16))
    paint(out['compressor_body'], (0, 0, 16, 16), ['#8c2420', '#a82d27', '#bf3a31', '#cf4b3f'], 51, 0.2)
    d = out['compressor_body']
    for x in range(16):
        d.putpixel((x, 0), hexrgb('#5e1714') + (255,))
        d.putpixel((x, 15), hexrgb('#5e1714') + (255,))
    for y in (3, 6, 9, 12):
        for x in range(2, 14):
            d.putpixel((x, y), hexrgb('#6e1a17') + (255,))
    out['compressor_tank'] = Image.new('RGBA', (16, 16))
    paint(out['compressor_tank'], (0, 0, 16, 16), STEEL_GREY, 52, 0.15)
    t = out['compressor_tank']
    for x in range(16):
        t.putpixel((x, 2), hexrgb('#c9ced4') + (255,))
        t.putpixel((x, 13), hexrgb('#4e555d') + (255,))
    out['compressor_gauge'] = icon({'k': '#141414', 'w': '#f2f2ea', 'r': '#e04a3f', 's': '#a7aeb6', 'b': '#1f6aa8'}, [
        "sssssssssssssss.", "s.....kkkk.....s", "s...kkwwwwkk...s", "s..kwwbwwwwwk..s", "s..kwwwbwwwwk..s",
        "s.kwwwwwbwwwwk.s", "s.kwwwwwwrwwwk.s", "s.kwwwwwwwrwwk.s", "s.kwwwwwwwwwwk.s", "s..kwwwwwwwwk..s",
        "s..kwwwwwwwwk..s", "s...kkwwwwkk...s", "s.....kkkk.....s", "s..............s", "s..............s",
        "ssssssssssssssss"])
    paint(out['compressor_gauge'], (0, 0, 16, 1), CHROME, 53)
    for y in range(1, 16):
        for x in range(16):
            if out['compressor_gauge'].getpixel((x, y))[3] == 0:
                out['compressor_gauge'].putpixel((x, y), hexrgb(['#2b2f35', '#33383f'][(x + y) % 2]) + (255,))
    out['compressor_base'] = Image.new('RGBA', (16, 16))
    paint(out['compressor_base'], (0, 0, 16, 16), ['#2b2f35', '#33383f', '#3d434b'], 54, 0.2)
    out['compressor_motor'] = Image.new('RGBA', (16, 16))
    paint(out['compressor_motor'], (0, 0, 16, 16), ['#2f4a5c', '#3a5a70', '#476c84'], 55, 0.2)
    m = out['compressor_motor']
    for x in range(1, 15, 2):
        for y in range(2, 14):
            m.putpixel((x, y), hexrgb('#24394a') + (255,))
    return out


def main():
    items = os.path.join(ROOT, 'item')
    gear = os.path.join(ROOT, 'models', 'gear')
    misc = os.path.join(ROOT, 'misc')
    blocks = os.path.join(ROOT, 'block')
    for p in (items, gear, misc, blocks):
        os.makedirs(p, exist_ok=True)
    for name, (palette, rows) in ICONS.items():
        icon(palette, rows).save(os.path.join(items, name + '.png'))
    mask().save(os.path.join(gear, 'mask.png'))
    tank(False).save(os.path.join(gear, 'scuba_set.png'))
    tank(True).save(os.path.join(gear, 'twin_scuba_set.png'))
    wetsuit().save(os.path.join(gear, 'wetsuit.png'))
    fins().save(os.path.join(gear, 'fins.png'))
    overlay().save(os.path.join(misc, 'mask_overlay.png'))
    for name, img in compressor().items():
        img.save(os.path.join(blocks, name + '.png'))
    print('ok')


if __name__ == '__main__':
    main()
