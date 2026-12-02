"""A small software renderer for the mod's GeckoLib models: rest pose, box UV, z-buffer, Minecraft-like face shading.

    python3 tools/render.py <id> [<id> ...]      writes catalog/models/<id>.png (side and three-quarter views)
    python3 tools/render.py --all
It reads the same .geo.json and texture the game does, so a model can be checked without starting the game.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters')
OUT = os.path.join(HERE, '..', 'catalog', 'models')


def rot(rx, ry, rz):
    """Bedrock rotation as GeckoLib applies it: degrees, x and y turned the other way, applied z, y, x."""
    x, y, z = math.radians(-rx), math.radians(-ry), math.radians(rz)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def transform(m, p):
    """4x4 for rotating by m about pivot p."""
    t = np.eye(4)
    t[:3, :3] = m
    t[:3, 3] = np.array(p) - m @ np.array(p)
    return t


def load(ident):
    geo = json.load(open(os.path.join(ASSETS, 'geo', 'entity', ident + '.geo.json')))['minecraft:geometry'][0]
    tex = np.asarray(Image.open(os.path.join(ASSETS, 'textures', 'entity', ident + '.png')).convert('RGBA')).astype(np.float32) / 255
    glow_path = os.path.join(ASSETS, 'textures', 'entity', ident + '_glowmask.png')
    glow = np.asarray(Image.open(glow_path).convert('RGBA')).astype(np.float32) / 255 if os.path.exists(glow_path) else None
    return geo, tex, glow


def quads(geo):
    """Every textured face in model space: four corners, four UVs, and its normal."""
    bones = {b['name']: b for b in geo['bones']}
    world = {}

    def matrix(name):
        if name in world:
            return world[name]
        b = bones[name]
        m = transform(rot(*b.get('rotation', [0, 0, 0])), b['pivot'])
        if 'parent' in b:
            m = matrix(b['parent']) @ m
        world[name] = m
        return m

    out = []
    for b in geo['bones']:
        M = matrix(b['name'])
        for c in b.get('cubes', []):
            (ox, oy, oz), (w, h, d) = c['origin'], c['size']
            k = c.get('inflate', 0)
            x0, y0, z0, x1, y1, z1 = ox - k, oy - k, oz - k, ox + w + k, oy + h + k, oz + d + k
            C = M
            if 'rotation' in c:
                C = M @ transform(rot(*c['rotation']), c['pivot'])
            u, v = c['uv']
            # corners listed so that UV (left, top) is the first: as each face reads from outside.
            faces = [
                ('north', [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], (u + d, v + d, w, h), (0, 0, -1)),
                ('south', [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], (u + 2 * d + w, v + d, w, h), (0, 0, 1)),
                ('east', [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], (u, v + d, d, h), (-1, 0, 0)),
                ('west', [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], (u + d + w, v + d, d, h), (1, 0, 0)),
                ('up', [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (u + d, v, w, d), (0, 1, 0)),
                ('down', [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)], (u + d + w, v, w, d), (0, -1, 0)),
            ]
            for name, corners, (fu, fv, fw, fh), n in faces:
                if fw <= 0 or fh <= 0:
                    continue
                pts = np.array([(C @ np.array([*p, 1.0]))[:3] for p in corners])
                normal = C[:3, :3] @ np.array(n, dtype=float)
                uvs = np.array([(fu, fv), (fu + fw, fv), (fu + fw, fv + fh), (fu, fv + fh)], dtype=float)
                out.append((pts, uvs, normal))
    return out


def render(ident, yaw, pitch, size=512, margin=0.08):
    geo, tex, glow = load(ident)
    th, tw = tex.shape[:2]
    qs = quads(geo)
    # Camera: turn the model, then look down -z with x right and y up.
    R = rot(0, 0, 0)
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rx = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    R = Rx @ Ry
    allp = np.concatenate([q[0] for q in qs]) @ R.T
    lo, hi = allp.min(0), allp.max(0)
    span = max(hi[0] - lo[0], hi[1] - lo[1]) * (1 + 2 * margin)
    scale = size / span
    centre = (lo + hi) / 2
    img = np.zeros((size, size, 4), dtype=np.float32)
    zbuf = np.full((size, size), -1e9)
    light = np.array([0.3, 0.8, 0.5])
    light /= np.linalg.norm(light)
    translucent = []
    for pts, uvs, normal in qs:
        p = (pts @ R.T - centre) * scale
        sx, sy_ = p[:, 0] + size / 2, size / 2 - p[:, 1]
        n = R @ normal
        shade = 0.55 + 0.45 * max(0.0, float(n @ light)) + 0.1 * max(0.0, n[1])
        for tri in ((0, 1, 2), (0, 2, 3)):
            a, b, c = tri
            xs, ys, zs = sx[[a, b, c]], sy_[[a, b, c]], p[[a, b, c], 2]
            minx, maxx = int(max(0, math.floor(xs.min()))), int(min(size - 1, math.ceil(xs.max())))
            miny, maxy = int(max(0, math.floor(ys.min()))), int(min(size - 1, math.ceil(ys.max())))
            if minx > maxx or miny > maxy:
                continue
            gx, gy = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
            det = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
            if abs(det) < 1e-9:
                continue
            w0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / det
            w1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / det
            w2 = 1 - w0 - w1
            inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not inside.any():
                continue
            z = w0 * zs[0] + w1 * zs[1] + w2 * zs[2]
            u = w0 * uvs[a, 0] + w1 * uvs[b, 0] + w2 * uvs[c, 0]
            v = w0 * uvs[a, 1] + w1 * uvs[b, 1] + w2 * uvs[c, 1]
            ui = np.clip(np.floor(u).astype(int), 0, tw - 1)
            vi = np.clip(np.floor(v).astype(int), 0, th - 1)
            col = tex[vi, ui]
            g = glow[vi, ui, 3] if glow is not None else np.zeros_like(z)
            yy, xx = np.nonzero(inside)
            yy, xx = yy + miny, xx + minx
            zz, cc, gg = z[inside], col[inside], g[inside]
            ok = (cc[:, 3] > 0.02) & (zz > zbuf[yy, xx])
            yy, xx, zz, cc, gg = yy[ok], xx[ok], zz[ok], cc[ok], gg[ok]
            lit = cc[:, :3] * (shade * (1 - gg[:, None]) + gg[:, None])
            opaque = cc[:, 3] > 0.97
            zbuf[yy[opaque], xx[opaque]] = zz[opaque]
            img[yy[opaque], xx[opaque], :3] = lit[opaque]
            img[yy[opaque], xx[opaque], 3] = 1
            if (~opaque).any():
                translucent.append((yy[~opaque], xx[~opaque], zz[~opaque], lit[~opaque], cc[~opaque, 3]))
    for yy, xx, zz, lit, a in sorted(translucent, key=lambda t: t[2].mean() if len(t[2]) else 0):
        vis = zz > zbuf[yy, xx]
        yy, xx, lit, a = yy[vis], xx[vis], lit[vis], a[vis]
        img[yy, xx, :3] = img[yy, xx, :3] * (1 - a[:, None]) + lit * a[:, None]
        img[yy, xx, 3] = np.maximum(img[yy, xx, 3], a)
    return Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')


def portrait(ident, size=384):
    """Side on and three-quarter, on the dark blue of open water."""
    sheet = Image.new('RGBA', (size * 2, size), (14, 34, 52, 255))
    for i, (yaw, pitch) in enumerate(((90, 0), (135, 22))):
        sheet.alpha_composite(render(ident, yaw, pitch, size), (i * size, 0))
    return sheet


def main(args):
    ids = args
    if args == ['--all']:
        ids = sorted(f[:-9] for f in os.listdir(os.path.join(ASSETS, 'geo', 'entity')) if f.endswith('.geo.json'))
    os.makedirs(OUT, exist_ok=True)
    for ident in ids:
        portrait(ident).save(os.path.join(OUT, ident + '.png'))
        print(ident)


if __name__ == '__main__':
    main(sys.argv[1:])
