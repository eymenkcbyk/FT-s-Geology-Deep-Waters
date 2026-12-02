"""Creatures of FT's Geology: Deep Waters: models, animations, textures and behaviour, from one description each.

For every species this writes, under src/main/resources:
  assets/fts_deepwaters/geo/entity/<id>.geo.json            GeckoLib model (opens in Blockbench)
  assets/fts_deepwaters/animations/entity/<id>.animation.json   swim / idle / attack, as Molang
  assets/fts_deepwaters/textures/entity/<id>.png             texture, painted from the model's own 3D shape
  assets/fts_deepwaters/textures/entity/<id>_glowmask.png    light organs, drawn at full brightness
and fts_deepwaters/creatures.json, which the mod reads to register them.

    python3 tools/creatures.py
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from species import SPECIES, y_of  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'fts_deepwaters')


def rgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def hash3(x, y, z, seed):
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (seed * 2654435761)
    h &= 0xFFFFFFFF
    h ^= h >> 13
    h = (h * 1274126177) & 0xFFFFFFFF
    return (h ^ (h >> 16)) / 0xFFFFFFFF


def vnoise(x, y, z, scale, seed):
    """Smooth value noise in model space."""
    x, y, z = x / scale, y / scale, z / scale
    x0, y0, z0 = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - x0, y - y0, z - z0
    fx, fy, fz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
    v = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                v += w * hash3(x0 + dx, y0 + dy, z0 + dz, seed)
    return v


class Model:
    """A GeckoLib model being built: bones, and cubes in model pixels with the material each is painted in."""

    def __init__(self, ident):
        self.ident = ident
        self.bones = []
        self.cubes = []
        self.anim = {}

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        b = {'name': name, 'pivot': [round(p, 3) for p in pivot]}
        if parent:
            b['parent'] = parent
        if rotation:
            b['rotation'] = list(rotation)
        self.bones.append(b)
        return name

    def cube(self, bone, origin, size, mat, inflate=0.0, rotation=None, pivot=None):
        size = [max(0, int(round(s))) for s in size]
        c = {'bone': bone, 'origin': [round(o, 3) for o in origin], 'size': size, 'mat': mat}
        if inflate:
            c['inflate'] = inflate
        if rotation:
            c['rotation'] = list(rotation)
            c['pivot'] = list(pivot)
        self.cubes.append(c)
        return c

    def box(self, bone, cx, cy, cz, w, h, d, mat, **kw):
        """A cube by its centre. Sizes are whole pixels: rounded first, so neighbours meet without gaps."""
        w, h, d = (max(0, int(round(v))) for v in (w, h, d))
        return self.cube(bone, (cx - w / 2, cy - h / 2, cz - d / 2), (w, h, d), mat, **kw)

    def fin(self, bone, x, y0, z0, height, base, sweep=0.5, up=1, mat='fin', rows=None):
        """
        A triangular fin in the body's own plane, built as steps: rows one or more pixels tall, each shorter than
        the one under it and set further back by {@code sweep} of the base, so the fin leans back like a real one.
        """
        height, base = max(1, height), max(1, base)
        rows = rows or max(1, min(7, int(round(height))))
        rh = max(1, int(round(height / rows)))
        for i in range(rows):
            t = i / rows
            length = max(1, int(round(base * (1 - t * 0.85))))
            z = z0 + sweep * base * t
            y = y0 + i * rh if up > 0 else y0 - (i + 1) * rh
            self.cube(bone, (x, y, z), (0, rh, length), mat)

    def flat_fin(self, bone, x0, y, z0, reach, base, side=1, sweep=0.6, mat='fin'):
        """A fin lying flat, reaching out sideways: pectoral fins, flukes."""
        reach, base = max(1, reach), max(1, base)
        rows = max(1, min(6, int(round(reach))))
        rw = max(1, int(round(reach / rows)))
        for i in range(rows):
            t = i / rows
            length = max(1, int(round(base * (1 - t * 0.8))))
            x = x0 + i * rw if side > 0 else x0 - (i + 1) * rw
            self.cube(bone, (x, y, z0 + sweep * base * t), (rw, 0, length), mat)

    def loop(self, anim, bone, channel, expr):
        self.anim.setdefault(anim, {}).setdefault(bone, {})[channel] = expr

    def pack(self):
        """Lays every cube's box UV out on one sheet."""
        rects = []
        for c in self.cubes:
            w, h, d = c['size']
            rects.append((max(1, 2 * (w + d)), max(1, d + h), c))
        rects.sort(key=lambda r: -r[1])
        width = 64
        while True:
            x = y = row = 0
            fits = True
            for rw, rh, c in rects:
                if rw > width:
                    fits = False
                    break
                if x + rw > width:
                    x, y, row = 0, y + row, 0
                c['uv'] = [x, y]
                x += rw
                row = max(row, rh)
            height = y + row
            if fits and height <= width * 2:
                break
            width *= 2
        h2 = 16
        while h2 < height:
            h2 *= 2
        self.tw, self.th = width, h2

    def geo(self, bounds):
        bones = []
        for b in self.bones:
            bb = dict(b)
            cubes = []
            for c in self.cubes:
                if c['bone'] != b['name']:
                    continue
                cc = {'origin': c['origin'], 'size': c['size'], 'uv': c['uv']}
                if 'inflate' in c:
                    cc['inflate'] = c['inflate']
                if 'rotation' in c:
                    cc['rotation'] = c['rotation']
                    cc['pivot'] = c['pivot']
                cubes.append(cc)
            if cubes:
                bb['cubes'] = cubes
            bones.append(bb)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.ident, 'texture_width': self.tw, 'texture_height': self.th,
                            'visible_bounds_width': bounds[0], 'visible_bounds_height': bounds[1], 'visible_bounds_offset': [0, bounds[1] / 2, 0]},
            'bones': bones}]}

    def animations(self, swim_period, idle_period):
        out = {}
        for name, bones in self.anim.items():
            period = swim_period if name == 'swim' else idle_period
            if name == 'attack':
                out['animation.%s.attack' % self.ident] = {'animation_length': 0.5, 'bones': {
                    b: {ch: {'0.0': [0, 0, 0], '0.15': v, '0.5': [0, 0, 0]} for ch, v in chans.items()} for b, chans in bones.items()}}
                continue
            if name == 'retract':
                out['animation.%s.retract' % self.ident] = {'loop': 'hold_on_last_frame', 'animation_length': 0.4, 'bones': {
                    b: {ch: {'0.0': [1, 1, 1] if ch == 'scale' else [0, 0, 0], '0.4': v} for ch, v in chans.items()} for b, chans in bones.items()}}
                continue
            out['animation.%s.%s' % (self.ident, name)] = {
                'loop': True, 'animation_length': period,
                'bones': {b: {ch: [str(e).replace('PERIOD', str(period)) if not isinstance(e, (int, float)) else e for e in v]
                              for ch, v in chans.items()} for b, chans in bones.items()}}
        return {'format_version': '1.8.0', 'animations': out}


def whole(v):
    """A length in whole pixels, at least one: what positions are added up from, so cubes meet exactly."""
    return max(1, int(round(v)))


def wave(amplitude, phase=0.0, freq=1.0):
    """A sine over one loop of the animation, in degrees, as Molang."""
    return 'math.sin((query.anim_time / PERIOD * %g + %g) * 360) * %g' % (freq, phase, amplitude)


def pulse(base, amplitude, phase=0.0):
    return '%g + math.sin((query.anim_time / PERIOD + %g) * 360) * %g' % (base, phase, amplitude)


# ---------------------------------------------------------------- body plans

def fish(m, p):
    """A fish laid along z, head to -z: head, trunk, two tail sections, a caudal fin, fins and eyes."""
    L, H, W = p['L'], p['H'], p['W']
    cy = p.get('cy', H / 2 + 1)
    head_l = whole(L * p.get('head', 0.28))
    trunk_l = whole(L * 0.32)
    t1_l, t2_l = whole(L * 0.2), whole(L * 0.12)
    z0 = -round(L / 2)
    m.bone('root', pivot=(0, 0, 0))
    m.bone('body', 'root', (0, cy, 0))
    hh = H * p.get('head_h', 0.85)
    snout = whole(head_l * p.get('snout', 0.3))
    m.box('body', 0, cy - hh * p.get('snout_drop', 0.05), z0 + snout / 2, max(1, W * p.get('head_w', 0.85) * 0.7), max(1, hh * 0.65), snout, 'body')
    m.box('body', 0, cy, z0 + snout + (head_l - snout) / 2, W * p.get('head_w', 0.85), hh, head_l - snout, 'body')
    m.box('body', 0, cy, z0 + head_l + trunk_l / 2, W, H, trunk_l, 'body')
    zt = z0 + head_l + trunk_l
    m.bone('tail1', 'body', (0, cy, zt))
    m.box('tail1', 0, cy, zt + t1_l / 2, W * 0.7, H * 0.68, t1_l, 'body')
    m.bone('tail2', 'tail1', (0, cy, zt + t1_l))
    m.box('tail2', 0, cy, zt + t1_l + t2_l / 2, max(1, W * 0.45), max(1, H * 0.38), t2_l, 'body')
    zc = zt + t1_l + t2_l
    m.bone('caudal', 'tail2', (0, cy, zc))
    tail = p.get('tail', 'fork')
    fh, fl = H * p.get('caudal_h', 0.9), max(2, L * p.get('caudal_l', 0.16))
    if tail == 'lunate':
        m.fin('caudal', 0, cy, zc - 1, fh * 0.75, fl, sweep=1.4)
        m.fin('caudal', 0, cy, zc - 1, fh * 0.75, fl, sweep=1.4, up=-1)
    elif tail == 'shark':
        m.fin('caudal', 0, cy, zc - 1, fh * 1.05, fl * 1.3, sweep=1.2)
        m.fin('caudal', 0, cy, zc - 1, fh * 0.5, fl * 0.8, sweep=0.9, up=-1)
    elif tail == 'round':
        m.cube('caudal', (0, cy - fh / 2, zc), (0, max(1, round(fh)), max(1, round(fl))), 'fin')
    elif tail == 'rat':
        m.box('caudal', 0, cy, zc + fl, 1, 1, fl * 2, 'body')
    else:
        m.fin('caudal', 0, cy, zc - 1, fh * 0.55, fl, sweep=0.9)
        m.fin('caudal', 0, cy, zc - 1, fh * 0.55, fl, sweep=0.9, up=-1)
    if p.get('dorsal', True):
        dh, dl = H * p.get('dorsal_h', 0.45), trunk_l * p.get('dorsal_l', 0.8)
        zd = z0 + head_l + trunk_l * 0.1
        m.fin('body', 0, cy + H / 2, zd, dh, dl, sweep=p.get('dorsal_sweep', 0.45))
    if p.get('anal', True):
        m.fin('tail1', 0, cy - H * 0.34, zt, H * 0.3, t1_l * 0.7, sweep=0.4, up=-1)
    pl = max(2, L * p.get('pectoral', 0.14))
    for side, sx in (('l', 1), ('r', -1)):
        px = sx * W / 2
        m.bone('pectoral_' + side, 'body', (px, cy - H * 0.15, z0 + head_l))
        m.flat_fin('pectoral_' + side, px, cy - H * 0.15, z0 + head_l, pl * 0.8, pl * 0.7, side=sx)
    es = p.get('eye', max(1, round(H * 0.18)))
    ez = z0 + head_l * 0.3
    for sx in (1, -1):
        m.box('body', sx * (W * p.get('head_w', 0.85) / 2), cy + hh * 0.12, ez, 1, es, es, 'eye')
    # Lower jaw, for the bite.
    m.bone('jaw', 'body', (0, cy - hh * 0.2, z0 + head_l * 0.55))
    m.box('jaw', 0, cy - hh * 0.38, z0 + head_l * 0.3, W * 0.7, max(1, hh * 0.22), head_l * 0.6, 'belly')
    a = p.get('sway', 14)
    m.loop('swim', 'body', 'rotation', [0, wave(a * 0.25, 0.5), 0])
    m.loop('swim', 'tail1', 'rotation', [0, wave(a * 0.8, 0.1), 0])
    m.loop('swim', 'tail2', 'rotation', [0, wave(a * 1.1, 0.25), 0])
    m.loop('swim', 'caudal', 'rotation', [0, wave(a * 1.3, 0.4), 0])
    m.loop('swim', 'pectoral_l', 'rotation', [0, 0, wave(12, 0.0, 2)])
    m.loop('swim', 'pectoral_r', 'rotation', [0, 0, wave(-12, 0.0, 2)])
    m.loop('idle', 'tail1', 'rotation', [0, wave(a * 0.25), 0])
    m.loop('idle', 'caudal', 'rotation', [0, wave(a * 0.4, 0.2), 0])
    m.loop('idle', 'pectoral_l', 'rotation', [0, 0, wave(14, 0, 1)])
    m.loop('idle', 'pectoral_r', 'rotation', [0, 0, wave(-14, 0, 1)])
    m.loop('idle', 'jaw', 'rotation', [pulse(4, 4), 0, 0])
    m.loop('attack', 'jaw', 'rotation', [35, 0, 0])
    m.loop('attack', 'body', 'rotation', [-8, 0, 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': z0, 'head_l': head_l}


def shark(m, p):
    p = dict(p)
    p.setdefault('tail', 'shark')
    p.setdefault('dorsal_h', 0.7)
    p.setdefault('dorsal_l', 0.55)
    p.setdefault('dorsal_sweep', 0.6)
    p.setdefault('snout', 0.35)
    p.setdefault('snout_drop', 0.12)
    p.setdefault('pectoral', 0.22)
    p.setdefault('anal', False)
    p.setdefault('head', 0.3)
    p.setdefault('sway', 10)
    g = fish(m, p)
    # Gill slits are painted; the snout is lower than the eye line.
    return g


def whale(m, p):
    """A whale: the fluke beats up and down; long pectoral flippers; the throat pleats are painted."""
    L, H, W = p['L'], p['H'], p['W']
    cy = H / 2 + 1
    z0 = -L / 2
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    head_l, trunk_l = whole(L * 0.3), whole(L * 0.3)
    m.box('body', 0, cy - H * 0.12, z0 + head_l * 0.15, W * 0.6, H * 0.55, head_l * 0.3, 'body')
    m.box('body', 0, cy - H * 0.06, z0 + head_l * 0.3 + head_l * 0.35, W * 0.9, H * 0.82, head_l * 0.7, 'body')
    m.box('body', 0, cy, z0 + head_l + trunk_l / 2, W, H, trunk_l, 'body')
    zt = z0 + head_l + trunk_l
    segs = [(0.22, 0.75, 0.8), (0.12, 0.5, 0.55), (0.06, 0.3, 0.32)]
    parent, z = 'body', zt
    for i, (fl, fh, fw) in enumerate(segs):
        name = 'tail%d' % (i + 1)
        m.bone(name, parent, (0, cy, z))
        seg = whole(L * fl)
        m.box(name, 0, cy, z + seg / 2, W * fw, H * fh, seg, 'body')
        parent, z = name, z + seg
    m.bone('fluke', parent, (0, cy, z))
    m.cube('fluke', (-W * 1.1, cy, z), (W * 2.2, 0, L * 0.09), 'fin')
    m.cube('body', (0, cy + H / 2, zt + L * 0.05), (0, H * 0.18, L * 0.06), 'fin')
    for side, sx in (('l', 1), ('r', -1)):
        px = sx * W / 2
        m.bone('pectoral_' + side, 'body', (px, cy - H * 0.25, z0 + head_l * 0.95))
        m.cube('pectoral_' + side, (min(px, px + sx * L * 0.3), cy - H * 0.25, z0 + head_l * 0.95), (L * 0.3, 1, L * 0.06), 'fin',
               rotation=(0, sx * 25, -sx * 30), pivot=(px, cy - H * 0.25, z0 + head_l * 0.95))
        m.box('body', sx * W * 0.45, cy - H * 0.05, z0 + head_l * 0.85, 1, 1, 1, 'eye')
    m.loop('swim', 'tail1', 'rotation', [wave(8), 0, 0])
    m.loop('swim', 'tail2', 'rotation', [wave(12, 0.15), 0, 0])
    m.loop('swim', 'tail3', 'rotation', [wave(15, 0.3), 0, 0])
    m.loop('swim', 'fluke', 'rotation', [wave(18, 0.45), 0, 0])
    m.loop('swim', 'body', 'rotation', [wave(2, 0.6), 0, 0])
    m.loop('swim', 'pectoral_l', 'rotation', [wave(10, 0.2), 0, 0])
    m.loop('swim', 'pectoral_r', 'rotation', [wave(10, 0.2), 0, 0])
    m.loop('idle', 'tail3', 'rotation', [wave(4), 0, 0])
    m.loop('idle', 'fluke', 'rotation', [wave(6, 0.2), 0, 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': z0}


def eel(m, p):
    """An eel: a head and a chain of segments that a wave runs down."""
    L, H, W, n = p['L'], p['H'], p['W'], p.get('segments', 6)
    cy = H / 2 + 1
    z0 = -L / 2
    head_l = whole(L * p.get('head', 0.16))
    z0 = -round(L / 2)
    m.bone('root')
    m.bone('body', 'root', (0, cy, z0 + head_l))
    if p.get('monster'):
        # A skull wider than the neck, a snout in front of it, brows over glowing eyes.
        m.box('body', 0, cy + H * 0.05, z0 + head_l * 0.55, W * 1.35, H * 1.2, head_l * 0.9, 'body')
        m.box('body', 0, cy - H * 0.08, z0 + head_l * 0.0, W * 0.85, H * 0.7, head_l * 0.6, 'body')
        for sx in (1, -1):
            m.box('body', sx * W * 0.66, cy + H * 0.3, z0 + head_l * 0.3, 2, max(2, H * 0.15), max(2, H * 0.2), 'glow')
            m.box('body', sx * W * 0.5, cy + H * 0.55, z0 + head_l * 0.35, W * 0.4, max(2, H * 0.15), head_l * 0.5, 'shell')
    else:
        m.box('body', 0, cy, z0 + head_l / 2, W * 1.05, H * 1.05, head_l, 'body')
        for sx in (1, -1):
            m.box('body', sx * W * 0.5, cy + H * 0.2, z0 + head_l * 0.3, 1, 1, 1, 'eye')
    m.bone('jaw', 'body', (0, cy - H * 0.25, z0 + head_l * 0.9))
    m.box('jaw', 0, cy - H * 0.4, z0 + head_l * 0.45, W * 0.8, max(1, H * 0.25), head_l * 0.85, 'belly')
    seg_l = whole((L - head_l) / n)
    parent, z = 'body', z0 + head_l
    for i in range(n):
        name = 'seg%d' % i
        k = 1.0 - p.get('taper', 0.55) * (i / max(1, n - 1)) ** 1.5
        m.bone(name, parent, (0, cy, z))
        m.box(name, 0, cy, z + seg_l / 2, max(1, W * k), max(1, H * k), seg_l, 'body')
        if p.get('monster') and p.get('fin_ridge', True):
            m.fin(name, 0, cy + H * k / 2, z, H * 0.45 * k, seg_l * 0.8, sweep=0.5)
        elif p.get('fin_ridge', True):
            m.cube(name, (0, cy + H * k / 2, z), (0, max(1, H * 0.25), seg_l), 'fin')
        if p.get('monster'):
            m.box(name, 0, cy - H * k * 0.42, z + seg_l / 2, W * k * 0.8, max(1, H * 0.18), seg_l * 0.9, 'belly')
        m.loop('swim', name, 'rotation', [0, wave(10 + i * 3, i * 0.12), 0])
        m.loop('idle', name, 'rotation', [0, wave(3 + i, i * 0.12), 0])
        parent, z = name, z + seg_l
    m.loop('idle', 'jaw', 'rotation', [pulse(10, 8), 0, 0])
    m.loop('attack', 'jaw', 'rotation', [40, 0, 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': z0}


def ray(m, p):
    """A ray: a flat disc whose wing edges ripple, and a long tail with a spine."""
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 1
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, W * 0.4, H, L, 'body')
    for side, sx in (('l', 1), ('r', -1)):
        m.bone('wing_' + side, 'body', (sx * W * 0.2, cy, 0))
        x0 = W * 0.2 if sx > 0 else -W * 0.2 - W * 0.17
        m.cube('wing_' + side, (x0, cy - H * 0.35, -L * 0.42), (W * 0.17, max(1, H * 0.7), L * 0.84), 'body')
        m.bone('wingtip_' + side, 'wing_' + side, (sx * W * 0.37, cy, 0))
        x1 = W * 0.37 if sx > 0 else -W * 0.37 - W * 0.13
        m.cube('wingtip_' + side, (x1, cy - H * 0.2, -L * 0.3), (W * 0.13, max(1, H * 0.4), L * 0.6), 'body')
        m.loop('swim', 'wing_' + side, 'rotation', [0, 0, wave(sx * -12)])
        m.loop('swim', 'wingtip_' + side, 'rotation', [0, 0, wave(sx * -20, 0.15)])
        m.loop('idle', 'wingtip_' + side, 'rotation', [0, 0, wave(sx * -5, 0.15)])
        m.box('body', sx * W * 0.12, cy + H * 0.5, -L * 0.28, 1, 1, 1, 'eye')
    m.bone('tail', 'body', (0, cy, L / 2))
    m.box('tail', 0, cy, L / 2 + L * 0.45, 1, 1, L * 0.9, 'body')
    m.cube('tail', (0, cy + 0.5, L / 2 + L * 0.3), (0, 2, L * 0.15), 'spine')
    m.loop('swim', 'tail', 'rotation', [0, wave(8, 0.3), 0])
    m.loop('idle', 'tail', 'rotation', [0, wave(3, 0.3), 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': -L / 2}


def turtle(m, p):
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 1
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy + H * 0.1, 0, W, H * 0.6, L, 'shell')
    m.box('body', 0, cy + H * 0.45, 0, W * 0.7, H * 0.25, L * 0.75, 'shell')
    m.box('body', 0, cy - H * 0.3, 0, W * 0.85, H * 0.25, L * 0.85, 'belly')
    m.bone('head', 'body', (0, cy, -L / 2))
    m.box('head', 0, cy, -L / 2 - L * 0.12, W * 0.32, H * 0.42, L * 0.26, 'skin')
    for sx in (1, -1):
        m.box('head', sx * W * 0.16, cy + H * 0.08, -L / 2 - L * 0.17, 1, 1, 1, 'eye')
    for side, sx in (('l', 1), ('r', -1)):
        px = sx * W / 2
        m.bone('front_' + side, 'body', (px, cy, -L * 0.25))
        m.cube('front_' + side, (min(px, px + sx * W * 0.75), cy - 0.5, -L * 0.3), (W * 0.75, 1, L * 0.18), 'skin',
               rotation=(0, sx * 30, 0), pivot=(px, cy, -L * 0.25))
        m.bone('back_' + side, 'body', (px * 0.8, cy, L * 0.38))
        m.cube('back_' + side, (min(px * 0.8, px * 0.8 + sx * W * 0.3), cy - 0.5, L * 0.35), (W * 0.3, 1, L * 0.15), 'skin',
               rotation=(0, -sx * 30, 0), pivot=(px * 0.8, cy, L * 0.38))
        m.loop('swim', 'front_' + side, 'rotation', [wave(25), wave(sx * 18, 0.25), wave(sx * -25)])
        m.loop('swim', 'back_' + side, 'rotation', [0, wave(sx * 12, 0.5), 0])
        m.loop('idle', 'front_' + side, 'rotation', [0, 0, wave(sx * -8)])
    m.loop('swim', 'head', 'rotation', [wave(4, 0.5, 2), 0, 0])
    m.loop('idle', 'head', 'rotation', [0, wave(6), 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': -L / 2}


def octopus(m, p):
    """An octopus: a mantle over the head, eight arms of three segments hanging round the mouth."""
    S = p['S']
    arm_l = p.get('arm', 1.6) * S
    cy = arm_l * 0.55 + S * 0.4
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, S * 0.8, S * 0.6, S * 0.8, 'body')
    m.bone('mantle', 'body', (0, cy + S * 0.3, 0))
    m.box('mantle', 0, cy + S * 0.3 + S * 0.45, S * 0.25, S * 0.85, S * 0.9, S * 0.95, 'body')
    m.box('mantle', 0, cy + S * 0.3 + S * 0.95, S * 0.35, S * 0.6, S * 0.3, S * 0.65, 'body')
    for sx in (1, -1):
        m.box('body', sx * S * 0.38, cy + S * 0.15, -S * 0.25, 1, max(1, S * 0.2), max(1, S * 0.2), 'eye')
    if p.get('web'):
        m.box('body', 0, cy - S * 0.45, 0, S * 1.3, max(1, S * 0.15), S * 1.3, 'web')
    for i in range(8):
        a = (i + 0.5) / 8 * math.tau
        bx, bz = math.cos(a) * S * 0.3, math.sin(a) * S * 0.3
        parent, y = 'body', cy - S * 0.3
        seg = arm_l / 3
        for j in range(3):
            name = 'arm%d_%d' % (i, j)
            m.bone(name, parent, (bx, y, bz), rotation=(math.degrees(math.sin(a)) * 0.25 if j == 0 else 0, 0,
                                                       -math.degrees(math.cos(a)) * 0.25 if j == 0 else 0))
            t = max(1, S * 0.22 * (1 - j * 0.28))
            m.box(name, bx, y - seg / 2, bz, t, seg, t, 'arm_tip' if j == 2 and p.get('glow_tips') else 'body')
            ph = i / 8 + j * 0.12
            m.loop('swim', name, 'rotation', [wave(18 + j * 10, ph) if j else wave(10, ph), 0, wave(10 + j * 6, ph + 0.25)])
            m.loop('idle', name, 'rotation', [wave(6 + j * 6, ph), 0, wave(5 + j * 4, ph + 0.25)])
            parent, y = name, y - seg
    m.loop('swim', 'mantle', 'scale', [pulse(1, 0.12), pulse(1, 0.08), pulse(1, 0.12)])
    m.loop('idle', 'mantle', 'scale', [pulse(1, 0.04), 1, pulse(1, 0.04)])
    if p.get('ear_fins'):
        for side, sx in (('l', 1), ('r', -1)):
            m.bone('ear_' + side, 'mantle', (sx * S * 0.42, cy + S * 0.95, S * 0.25))
            m.cube('ear_' + side, (min(sx * S * 0.42, sx * S * 0.42 + sx * S * 0.5), cy + S * 0.95, S * 0.05), (S * 0.5, 0, S * 0.4), 'fin')
            m.loop('swim', 'ear_' + side, 'rotation', [0, 0, wave(sx * 30)])
            m.loop('idle', 'ear_' + side, 'rotation', [0, 0, wave(sx * 15)])
    return {'cy': cy, 'S': S}


def squid(m, p):
    """A squid or cuttlefish lying along z: arms forward, the mantle behind, fins at the back or all round."""
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 1
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    head_l = whole(L * 0.18)
    m.box('body', 0, cy, -L * 0.1 - head_l / 2, W * 0.75, H * 0.8, head_l, 'body')
    for sx in (1, -1):
        m.box('body', sx * W * 0.38, cy + H * 0.1, -L * 0.1 - head_l * 0.5, 1, max(1, H * 0.3), max(1, H * 0.3), 'eye')
    m.bone('mantle', 'body', (0, cy, -L * 0.1))
    mantle_l = whole(L * 0.55)
    front = whole(mantle_l * 0.7)
    m.box('mantle', 0, cy, -L * 0.1 + front / 2, W, H, front, 'body')
    m.box('mantle', 0, cy + (H * 0.1 if p.get('skirt') else 0), -L * 0.1 + front + (mantle_l - front) / 2, W * 0.7, H * 0.75, mantle_l - front, 'body')
    if p.get('skirt'):
        m.box('mantle', 0, cy + H * 0.5, -L * 0.1 + front * 0.45, W * 0.8, max(1, H * 0.2), front * 0.7, 'body')
        for sx in (1, -1):
            x = W / 2 if sx > 0 else -W / 2
            m.cube('mantle', (x if sx > 0 else x - 2, cy - H * 0.2, -L * 0.1), (2, 0, mantle_l), 'fin',
                   rotation=(0, 0, sx * -25), pivot=(x, cy - H * 0.2, -L * 0.1))
    else:
        for side, sx in (('l', 1), ('r', -1)):
            m.bone('fin_' + side, 'mantle', (sx * W / 2, cy, -L * 0.1 + mantle_l * 0.8))
            m.cube('fin_' + side, (min(sx * W / 2, sx * W / 2 + sx * W * 0.7), cy, -L * 0.1 + mantle_l * 0.6), (W * 0.7, 0, mantle_l * 0.4), 'fin')
            m.loop('swim', 'fin_' + side, 'rotation', [0, 0, wave(sx * 25, 0, 2)])
            m.loop('idle', 'fin_' + side, 'rotation', [0, 0, wave(sx * 12)])
    arms = p.get('arms', 8)
    arm_l = L * p.get('arm', 0.3)
    for i in range(arms):
        a = (i + 0.5) / arms * math.tau
        bx, by = math.cos(a) * W * 0.25, math.sin(a) * H * 0.25
        name = 'arm%d' % i
        m.bone(name, 'body', (bx, cy + by, -L * 0.1 - head_l))
        m.box(name, bx, cy + by, -L * 0.1 - head_l - arm_l / 2, 1, 1, arm_l, 'body')
        m.loop('swim', name, 'rotation', [wave(4, i / arms), wave(4, i / arms + 0.25), 0])
        m.loop('idle', name, 'rotation', [wave(8, i / arms), wave(8, i / arms + 0.25), 0])
    if p.get('tentacles'):
        for i, sx in enumerate((1, -1)):
            name = 'tentacle%d' % i
            m.bone(name, 'body', (sx * W * 0.1, cy, -L * 0.1 - head_l))
            m.box(name, sx * W * 0.1, cy, -L * 0.1 - head_l - arm_l * 0.8, 1, 1, arm_l * 1.6, 'body')
            m.loop('swim', name, 'rotation', [wave(6, i * 0.5), 0, 0])
            m.loop('attack', name, 'rotation', [-30, 0, 0])
    m.loop('swim', 'mantle', 'scale', [pulse(1, 0.1), pulse(1, 0.1), 1])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': -L / 2}


def jelly(m, p):
    """A jellyfish: a pulsing bell, oral arms under it and a fringe of tentacles."""
    D, Hb = p['D'], p['Hb']
    tent = p.get('tentacle', D * 0.4)
    cy = tent + Hb
    m.bone('root')
    m.bone('bell', 'root', (0, cy, 0))
    m.box('bell', 0, cy + Hb * 0.25, 0, D, Hb * 0.5, D, 'bell')
    m.box('bell', 0, cy + Hb * 0.7, 0, D * 0.7, Hb * 0.45, D * 0.7, 'bell')
    if p.get('gonads'):
        for i in range(4):
            a = i / 4 * math.tau
            m.box('bell', math.cos(a) * D * 0.18, cy + Hb * 0.55, math.sin(a) * D * 0.18, max(1, D * 0.15), 1, max(1, D * 0.15), 'accent')
    for i in range(4):
        name = 'oral%d' % i
        a = (i + 0.5) / 4 * math.tau
        m.bone(name, 'bell', (math.cos(a) * 1, cy, math.sin(a) * 1))
        m.box(name, math.cos(a) * 1, cy - D * 0.3, math.sin(a) * 1, 1, D * 0.6, max(1, D * 0.12), 'bell')
        m.loop('swim', name, 'rotation', [wave(8, i / 4), 0, wave(8, i / 4 + 0.25)])
    n = p.get('fringe', 8)
    for i in range(n):
        name = 'tent%d' % i
        a = i / n * math.tau
        x, z = math.cos(a) * D * 0.48, math.sin(a) * D * 0.48
        m.bone(name, 'bell', (x, cy, z))
        m.box(name, x, cy - tent / 2, z, 0 if i % 2 else 1, tent, 1 if i % 2 else 0, 'tentacle')
        m.loop('swim', name, 'rotation', [wave(12, i / n), 0, wave(12, i / n + 0.25)])
        m.loop('idle', name, 'rotation', [wave(6, i / n), 0, wave(6, i / n + 0.25)])
    m.loop('swim', 'bell', 'scale', [pulse(1, 0.12), pulse(1, -0.12), pulse(1, 0.12)])
    m.loop('idle', 'bell', 'scale', [pulse(1, 0.06), pulse(1, -0.06), pulse(1, 0.06)])
    return {'cy': cy}


def man_o_war(m, p):
    """A float at the surface with a crest, and long fishing tentacles hanging under it."""
    L = p['L']
    tent = p['tentacle']
    cy = tent + 3
    m.bone('root')
    m.bone('float', 'root', (0, cy, 0))
    m.box('float', 0, cy + 2, 0, L * 0.4, 4, L, 'bell')
    m.box('float', 0, cy + 2.5, -L * 0.42, L * 0.3, 3, 2, 'bell')
    m.fin('float', 0, cy + 4, -L * 0.35, 5, L * 0.7, sweep=0.2, mat='accent')
    for i in range(5):
        name = 'tent%d' % i
        x, z = (i - 2) * 1.0, (i % 3 - 1) * 2.0
        parent, y = 'float', cy
        seg = tent / 4
        for j in range(4):
            bname = '%s_%d' % (name, j)
            m.bone(bname, parent, (x, y, z))
            m.box(bname, x, y - seg / 2, z, 1, seg, 0, 'tentacle')
            m.loop('idle', bname, 'rotation', [wave(5 + j * 3, i * 0.2 + j * 0.1), 0, wave(4 + j * 2, i * 0.2 + 0.3)])
            m.loop('swim', bname, 'rotation', [wave(8 + j * 4, i * 0.2 + j * 0.1), 0, wave(6 + j * 3, i * 0.2 + 0.3)])
            parent, y = bname, y - seg
    m.loop('idle', 'float', 'rotation', [wave(4), 0, wave(5, 0.3)])
    m.loop('swim', 'float', 'rotation', [wave(6), 0, wave(8, 0.3)])
    return {'cy': cy}


def siphonophore(m, p):
    """A colony strung on one stem: swimming bells in front, then a long line of feeding polyps and threads."""
    n, seg = p['segments'], p['seg']
    cy = 6
    m.bone('root')
    m.bone('stem0', 'root', (0, cy, -n * seg / 2))
    parent, z = 'stem0', -n * seg / 2
    for i in range(n):
        name = 'stem%d' % i
        if i:
            m.bone(name, parent, (0, cy, z))
        m.box(name, 0, cy, z + seg / 2, 1, 1, seg, 'tentacle')
        if i < 3:
            m.box(name, 0, cy, z + seg / 2, 4, 4, max(2, seg - 1), 'bell')
        else:
            m.box(name, 0, cy - 1.5, z + seg / 2, 2, 2, 2, 'glow')
            m.box(name, 0, cy - 4, z + seg / 2, 0, 4, 1, 'tentacle')
        m.loop('swim', name, 'rotation', [wave(3, i * 0.06), wave(6, i * 0.08), 0])
        m.loop('idle', name, 'rotation', [wave(2, i * 0.06), wave(3, i * 0.08), 0])
        parent, z = name, z + seg
    return {'cy': cy}


def sea_pig(m, p):
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 2
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, W, H, L, 'body')
    m.box('body', 0, cy + H * 0.45, 0, W * 0.8, H * 0.2, L * 0.85, 'body')
    for i in range(3):
        name = 'papilla%d' % i
        m.bone(name, 'body', ((i - 1) * W * 0.25, cy + H / 2, -L * 0.3))
        m.box(name, (i - 1) * W * 0.25, cy + H / 2 + 2, -L * 0.3, 1, 4, 1, 'body')
        m.loop('idle', name, 'rotation', [wave(15, i * 0.3), 0, 0])
        m.loop('swim', name, 'rotation', [wave(20, i * 0.3), 0, 0])
    for k in range(5):
        for side, sx in (('l', 1), ('r', -1)):
            name = 'leg%d%s' % (k, side)
            z = -L * 0.35 + k * L * 0.175
            m.bone(name, 'body', (sx * W * 0.35, cy - H / 2, z))
            m.box(name, sx * W * 0.35, cy - H / 2 - 1, z, 1, 2, 1, 'body')
            m.loop('swim', name, 'rotation', [wave(30, k * 0.2 + (0.5 if sx < 0 else 0)), 0, 0])
    m.loop('swim', 'body', 'rotation', [wave(2, 0, 2), 0, 0])
    return {'cy': cy}


def isopod(m, p):
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 1.5
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    plates = 7
    for i in range(plates):
        z = -L / 2 + (i + 0.5) * L / plates
        k = 1 - abs(i - 3) * 0.06
        m.box('body', 0, cy, z, W * k, H, L / plates + 0.5, 'shell')
    m.box('body', 0, cy - H * 0.35, 0, W * 0.8, H * 0.3, L * 0.9, 'belly')
    m.bone('tail', 'body', (0, cy, L / 2))
    m.box('tail', 0, cy, L / 2 + L * 0.07, W * 0.6, H * 0.6, L * 0.14, 'shell')
    for sx in (1, -1):
        m.box('body', sx * W * 0.4, cy + H * 0.2, -L / 2 + 1, 1, 1, 1, 'eye')
        name = 'antenna_' + ('l' if sx > 0 else 'r')
        m.bone(name, 'body', (sx * W * 0.25, cy, -L / 2))
        m.cube(name, (sx * W * 0.25, cy, -L / 2 - L * 0.35), (0, 1, L * 0.35), 'body')
        m.loop('idle', name, 'rotation', [0, wave(sx * 15), 0])
        m.loop('swim', name, 'rotation', [0, wave(sx * 10, 0, 2), 0])
    for k in range(7):
        for side, sx in (('l', 1), ('r', -1)):
            name = 'leg%d%s' % (k, side)
            z = -L * 0.4 + k * L * 0.13
            m.bone(name, 'body', (sx * W * 0.4, cy - H * 0.4, z))
            m.box(name, sx * W * 0.4 + sx * 1, cy - H * 0.4 - 1, z, 2, 2, 1, 'belly')
            m.loop('swim', name, 'rotation', [wave(25, k * 0.14 + (0.5 if sx < 0 else 0)), 0, 0])
    m.loop('retract', 'body', 'rotation', [-30, 0, 0])
    return {'cy': cy}


def tube_worms(m, p):
    """A cluster of white chitin tubes, each with a red plume that pulls in when touched."""
    rng = random.Random(7)
    m.bone('root')
    tubes = p.get('tubes', 6)
    for i in range(tubes):
        a = i / tubes * math.tau + rng.random() * 0.5
        r = 0 if i == 0 else 3 + rng.random() * 3
        x, z = math.cos(a) * r, math.sin(a) * r
        h = p['H'] * (0.6 + rng.random() * 0.4)
        name = 'tube%d' % i
        m.bone(name, 'root', (x, 0, z), rotation=(rng.uniform(-6, 6), 0, rng.uniform(-6, 6)))
        m.box(name, x, h / 2, z, 2, h, 2, 'shell')
        plume = 'plume%d' % i
        m.bone(plume, name, (x, h, z))
        m.box(plume, x, h + 2, z, 3, 4, 3, 'plume')
        m.box(plume, x, h + 1, z, 2, 2, 2, 'plume', inflate=0.3)
        m.loop('idle', plume, 'rotation', [wave(8, i * 0.17), 0, wave(8, i * 0.17 + 0.25)])
        m.loop('swim', plume, 'rotation', [wave(8, i * 0.17), 0, wave(8, i * 0.17 + 0.25)])
        m.loop('retract', plume, 'scale', [0.2, 0.2, 0.2])
        m.loop('retract', plume, 'position', [0, -3, 0])
    return {'cy': p['H'] / 2}


def dumbo(m, p):
    """A dumbo octopus: a soft round mantle with two ear-like fins, and its eight arms joined by a web into an umbrella."""
    S = p['S']
    cy = S * 0.9
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, S * 0.9, S * 0.55, S * 0.85, 'body')
    m.bone('mantle', 'body', (0, cy + S * 0.25, 0))
    m.box('mantle', 0, cy + S * 0.45, S * 0.05, S * 1.15, S * 0.45, S * 1.0, 'body')
    m.box('mantle', 0, cy + S * 0.75, S * 0.08, S * 0.85, S * 0.2, S * 0.75, 'body')
    for side, sx in (('l', 1), ('r', -1)):
        x = sx * S * 0.52
        m.bone('ear_' + side, 'mantle', (x, cy + S * 0.7, S * 0.05))
        m.cube('ear_' + side, (x, cy + S * 0.4, -S * 0.25), (0, max(2, round(S * 0.7)), max(2, round(S * 0.65))), 'fin',
               rotation=(0, 0, sx * -35), pivot=(x, cy + S * 0.7, S * 0.05))
        m.loop('swim', 'ear_' + side, 'rotation', [0, 0, wave(sx * 35)])
        m.loop('idle', 'ear_' + side, 'rotation', [0, 0, wave(sx * 18)])
        m.box('body', sx * S * 0.45, cy + S * 0.08, -S * 0.3, 1, max(1, S * 0.18), max(1, S * 0.18), 'eye')
    m.bone('web', 'body', (0, cy - S * 0.3, 0))
    m.box('web', 0, cy - S * 0.35, 0, S * 1.5, 1, S * 1.5, 'web')
    m.box('web', 0, cy - S * 0.55, 0, S * 1.15, max(1, S * 0.3), S * 1.15, 'web')
    for i in range(8):
        a = (i + 0.5) / 8 * math.tau
        x, z = math.cos(a) * S * 0.7, math.sin(a) * S * 0.7
        m.box('web', x, cy - S * 0.55, z, 1, max(2, S * 0.45), 1, 'body')
    m.loop('swim', 'web', 'scale', [pulse(1, 0.15), pulse(1, -0.1), pulse(1, 0.15)])
    m.loop('idle', 'web', 'scale', [pulse(1, 0.05), 1, pulse(1, 0.05)])
    m.loop('swim', 'body', 'position', [0, pulse(0, 0.6), 0])
    return {'cy': cy, 'S': S}


def charybdis(m, p):
    """Charybdis: a throat in the sea floor ringed with teeth, opening upward, and the arms round its rim."""
    R, T = p['R'], p['T']
    cy = 12
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, 6, 0, R * 2.2, 12, R * 2.2, 'body')
    m.box('body', 0, 2, 0, R * 2.6, 4, R * 2.6, 'shell')
    m.box('body', 0, 11, 0, R * 1.2, 2, R * 1.2, 'eye')
    m.bone('maw', 'body', (0, cy, 0))
    for k in range(14):
        a = k / 14 * math.tau
        x, z = math.cos(a) * R * 0.85, math.sin(a) * R * 0.85
        m.cube('maw', (x - 1.5, cy, z - 1.5), (3, 9, 3), 'spine_banded', rotation=(math.degrees(math.sin(a)) * -0.35, 0, math.degrees(math.cos(a)) * 0.35),
               pivot=(x, cy, z))
        m.box('maw', math.cos(a) * R * 1.05, cy + 1, math.sin(a) * R * 1.05, 6, 6, 6, 'body')
    m.loop('swim', 'maw', 'scale', [pulse(1, 0.12), 1, pulse(1, 0.12)])
    m.loop('idle', 'maw', 'scale', [pulse(1, 0.05), 1, pulse(1, 0.05)])
    m.loop('attack', 'maw', 'scale', [1.3, 1, 1.3])
    for i in range(8):
        a = (i + 0.5) / 8 * math.tau
        x, z = math.cos(a) * R * 1.1, math.sin(a) * R * 1.1
        parent, y = 'body', cy + 4
        seg = T / 4
        for j in range(4):
            name = 'arm%d_%d' % (i, j)
            m.bone(name, parent, (x, y, z))
            t = max(2, 7 - j * 1.5)
            m.box(name, x, y + seg / 2, z, t, seg, t, 'body')
            ph = i / 8 + j * 0.15
            m.loop('swim', name, 'rotation', [wave(14 + j * 6, ph), 0, wave(14 + j * 6, ph + 0.25)])
            m.loop('idle', name, 'rotation', [wave(6 + j * 4, ph), 0, wave(6 + j * 4, ph + 0.25)])
            parent, y = name, y + seg
    return {'cy': cy}


def siren(m, p):
    """A siren of the deep: a pale, long-armed body with a crest of fin, a fish's tail, and eyes that glow."""
    cy = 26
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy + 7, 0, 9, 14, 5, 'body')
    m.bone('head', 'body', (0, cy + 14, 0))
    m.box('head', 0, cy + 18, -0.5, 7, 8, 7, 'body')
    m.box('head', 2, cy + 19, -4, 2, 1, 1, 'glow')
    m.box('head', -2, cy + 19, -4, 2, 1, 1, 'glow')
    m.fin('head', 0, cy + 22, -3, 8, 10, sweep=0.9)
    for side, sx in (('l', 1), ('r', -1)):
        m.fin('head', sx * 3.5, cy + 15, -1, 6, 6, sweep=1.0, up=1)
        name = 'arm_' + side
        m.bone(name, 'body', (sx * 5.5, cy + 12, 0))
        m.box(name, sx * 5.5, cy + 4, 0, 2, 16, 2, 'body')
        m.cube(name, (sx * 5.5, cy - 7, -2), (0, 5, 4), 'fin')
        m.loop('swim', name, 'rotation', [wave(30, 0.5 if sx > 0 else 0), 0, wave(sx * 10)])
        m.loop('idle', name, 'rotation', [wave(8, 0.5 if sx > 0 else 0), 0, sx * -8])
        m.loop('attack', name, 'rotation', [-70, 0, 0])
    parent, y = 'body', cy
    for i in range(6):
        name = 'tail%d' % i
        k = 1 - i * 0.12
        m.bone(name, parent, (0, y, 0))
        m.box(name, 0, y - 3, 0, 8 * k, 6, 5 * k, 'body')
        m.cube(name, (0, y - 6, 2.5 * k), (0, 6, 3), 'fin')
        m.loop('swim', name, 'rotation', [wave(10 + i * 4, i * 0.12), 0, 0])
        m.loop('idle', name, 'rotation', [wave(4 + i * 2, i * 0.12), 0, 0])
        parent, y = name, y - 6
    m.fin(parent, 0, y, 0, 6, 8, sweep=0.2, up=-1)
    m.loop('idle', 'head', 'rotation', [0, wave(10), wave(5, 0.3)])
    return {'cy': cy}


def crawler_extras(m, info):
    """Legs along every segment of the trench crawler, and mandibles at its mouth."""
    for b in list(m.bones):
        name = b['name']
        if not name.startswith('seg'):
            continue
        piv = b['pivot']
        for sx in (1, -1):
            leg = name + ('_l' if sx > 0 else '_r')
            m.bone(leg, name, (sx * info['W'] / 2, piv[1] - 2, piv[2] + 4))
            m.box(leg, sx * (info['W'] / 2 + 5), piv[1] - 6, piv[2] + 4, 10, 3, 3, 'shell')
            m.loop('swim', leg, 'rotation', [wave(25, int(name[3:]) * 0.2 + (0.5 if sx < 0 else 0)), 0, 0])
    for sx in (1, -1):
        m.cube('jaw', (sx * 4 - 1, info['cy'] - 3, info['z0'] - 6), (2, 2, 7), 'spine', rotation=(0, sx * -25, 0), pivot=(sx * 4, info['cy'] - 3, info['z0']))


def serpent_extras(m, info):
    """Horns swept back from the sea dragon's head, and a frill behind them."""
    cy, z0 = info['cy'], info['z0']
    for sx in (1, -1):
        m.cube('body', (sx * 6 - 1, cy + 8, z0 + 6), (2, 2, 14), 'spine', rotation=(25, sx * 12, 0), pivot=(sx * 6, cy + 8, z0 + 6))
        m.cube('body', (sx * info['W'] / 2, cy - 4, z0 + 18), (0, 14, 10), 'fin', rotation=(0, 0, sx * -20), pivot=(sx * info['W'] / 2, cy, z0 + 18))


def kraken_extras(m, info):
    """The kraken's great eyes and beak."""
    S, cy = info['S'], info['cy']
    for sx in (1, -1):
        m.box('body', sx * S * 0.42, cy + S * 0.15, -S * 0.25, 2, S * 0.3, S * 0.3, 'glow')
    m.box('body', 0, cy - S * 0.35, 0, S * 0.25, S * 0.2, S * 0.25, 'spine')


def leviathan_extras(m, info):
    """Rows of fangs along the leviathan's jaws."""
    cy, z0, W = info['cy'], info['z0'], info['W']
    for k in range(6):
        for sx in (1, -1):
            m.cube('jaw', (sx * (W * 0.35) - 0.5, cy - info['H'] * 0.25, z0 + 3 + k * 5), (1, 5, 1), 'spine')


PLANS = {'charybdis': charybdis, 'siren': siren, 'dumbo': dumbo, 'fish': fish, 'shark': shark, 'whale': whale, 'eel': eel, 'ray': ray, 'turtle': turtle, 'octopus': octopus,
         'squid': squid, 'jelly': jelly, 'man_o_war': man_o_war, 'siphonophore': siphonophore, 'sea_pig': sea_pig,
         'isopod': isopod, 'tube_worms': tube_worms}


# ---------------------------------------------------------------- the first batch
#
# plan, its sizes in model pixels (16 to a block); colours: back, side, belly, fin, accent; pattern; the box the game
# collides with, in blocks; then behaviour: health, speed, damage, aggression (0 shy, 1 defends, 2 hunts fish,
# 3 hunts divers too), group, abilities, prey (what hunts it), and the climate it lives in.

FIRST = {
    'anchovy': dict(plan='fish', p=dict(L=10, H=3, W=2, tail='fork', eye=1, dorsal_h=0.6, sway=18),
                    colors=('#2d5f7a', '#9fb6c2', '#e8eef0', '#a9bcc6', '#4fa8c9'), pattern='lateral_line', box=(0.3, 0.2),
                    health=2, speed=1.4, damage=0, aggression=0, group=(10, 24), abilities=[], prey=True, climate='any', anim=0.5),
    'bluefin_tuna': dict(plan='fish', p=dict(L=34, H=9, W=6, tail='lunate', caudal_h=1.3, caudal_l=0.12, head=0.26, dorsal_h=0.4, sway=9),
                         colors=('#16233d', '#5a6f86', '#e1e6ea', '#2a3a55', '#e6c34a'), pattern='finlets', box=(1.0, 0.6),
                         health=30, speed=1.6, damage=4, aggression=2, group=(3, 6), abilities=['bite'], prey=False, climate='any', anim=0.7),
    'great_white': dict(plan='shark', p=dict(L=78, H=17, W=14),
                        colors=('#4c5560', '#6f7a85', '#ecedee', '#56606b', '#2b3036'), pattern='shark', box=(2.2, 1.1),
                        health=80, speed=1.2, damage=12, aggression=3, group=(1, 1), abilities=['bite', 'smell_blood'], prey=False, climate='any', anim=1.6),
    'humpback_whale': dict(plan='whale', p=dict(L=160, H=32, W=30),
                           colors=('#2f363f', '#3e4650', '#d9dde0', '#e9ecef', '#c9ccd0'), pattern='pleats', box=(4.0, 2.2),
                           health=200, speed=0.8, damage=0, aggression=0, group=(1, 2), abilities=['breathes_air', 'song'], prey=False, climate='any', anim=4.0),
    'loggerhead': dict(plan='turtle', p=dict(L=16, W=13, H=6),
                       colors=('#7a4a28', '#a8743f', '#e6c98d', '#8a6a4a', '#5a3a1e'), pattern='scutes', box=(0.9, 0.45),
                       health=24, speed=0.9, damage=0, aggression=0, group=(1, 1), abilities=['breathes_air'], prey=False, climate='warm', anim=2.0),
    'dusky_grouper': dict(plan='fish', p=dict(L=24, H=9, W=6, tail='round', head=0.32, head_h=0.95, dorsal_h=0.35, dorsal_l=1.1, eye=2, sway=10),
                          colors=('#3a2f28', '#6a5340', '#d8c3a5', '#4a3a2e', '#e8e2c8'), pattern='blotch', box=(0.9, 0.6),
                          health=26, speed=0.8, damage=4, aggression=1, group=(1, 1), abilities=['bite', 'home'], prey=False, climate='warm', anim=1.0),
    'moray': dict(plan='eel', p=dict(L=26, H=4, W=3, segments=6, head=0.18),
                  colors=('#4a3d1e', '#7a6630', '#c9b36e', '#5a4a22', '#e8d78a'), pattern='speckle', box=(0.5, 0.35),
                  health=18, speed=0.7, damage=5, aggression=1, group=(1, 1), abilities=['bite', 'home', 'ambush'], prey=False, climate='warm', anim=1.4),
    'octopus': dict(plan='octopus', p=dict(S=7, arm=1.8),
                    colors=('#8a4a3a', '#a85c45', '#d9a28a', '#8a4a3a', '#f2d2c0'), pattern='mottle', box=(0.6, 0.6),
                    health=14, speed=1.0, damage=2, aggression=1, group=(1, 1), abilities=['ink', 'thief', 'camouflage'], prey=True, climate='any', anim=1.6),
    'cuttlefish': dict(plan='squid', p=dict(L=12, W=6, H=4, skirt=True, arms=8, arm=0.18, tentacles=True),
                       colors=('#5a4636', '#9a8166', '#e9dccb', '#c9b8a0', '#f2ead8'), pattern='zebra', box=(0.45, 0.3),
                       health=10, speed=1.0, damage=1, aggression=0, group=(1, 2), abilities=['ink', 'flash'], prey=True, climate='any', anim=1.0),
    'parrotfish': dict(plan='fish', p=dict(L=14, H=6, W=4, tail='lunate', head=0.3, eye=1, sway=12),
                       colors=('#1f8a6a', '#2fb38c', '#f08aa8', '#2a9ed0', '#f2d24a'), pattern='scales', box=(0.55, 0.4),
                       health=10, speed=1.0, damage=0, aggression=0, group=(2, 5), abilities=['sand'], prey=True, climate='warm', anim=0.8),
    'lionfish': dict(plan='fish', p=dict(L=12, H=5, W=3, tail='round', head=0.33, eye=1, pectoral=0.5, dorsal=False, sway=8),
                     colors=('#7a2a20', '#d9583c', '#f2dcc8', '#e8c0a8', '#fff2e6'), pattern='bars', box=(0.5, 0.45),
                     health=8, speed=0.6, damage=2, aggression=1, group=(1, 2), abilities=['venom_touch'], prey=False, climate='warm', anim=1.2),
    'stingray': dict(plan='ray', p=dict(L=14, W=18, H=2),
                     colors=('#5a5040', '#7a6d55', '#e6e0d0', '#5a5040', '#2a2620'), pattern='mottle', box=(1.0, 0.2),
                     health=16, speed=0.7, damage=3, aggression=1, group=(1, 1), abilities=['sting', 'bury'], prey=False, climate='any', anim=1.6),
    'moon_jelly': dict(plan='jelly', p=dict(D=8, Hb=3, tentacle=3, fringe=12, gonads=True),
                       colors=('#cfe2ea', '#bcd6e2', '#e6f2f6', '#cfe2ea', '#c48ac8'), pattern='jelly', box=(0.5, 0.4),
                       health=4, speed=0.15, damage=1, aggression=0, group=(4, 12), abilities=['sting_touch', 'drift'], prey=True, climate='any', anim=2.4, translucent=True),
    'man_o_war': dict(plan='man_o_war', p=dict(L=14, tentacle=32),
                      colors=('#6a8fe0', '#8aa8f0', '#c8d8ff', '#6a8fe0', '#d27ad8'), pattern='jelly', box=(0.5, 0.3),
                      health=4, speed=0.1, damage=4, aggression=0, group=(2, 6), abilities=['sting_touch', 'drift', 'surface'], prey=False, climate='warm', anim=3.0, translucent=True),
    'lanternfish': dict(plan='fish', p=dict(L=9, H=3, W=2, tail='fork', eye=1, head=0.32, sway=16),
                        colors=('#1d2430', '#4a5566', '#9aa4b2', '#3a4250', '#7ef0ff'), pattern='photophores', box=(0.3, 0.2),
                        health=2, speed=1.2, damage=0, aggression=0, group=(12, 30), abilities=['migrate', 'glow'], prey=True, climate='any', anim=0.5),
    'hatchetfish': dict(plan='fish', p=dict(L=5, H=5, W=1, tail='fork', head=0.4, head_h=1.0, eye=2, dorsal_h=0.3, sway=12),
                        colors=('#4a5560', '#b8c6d2', '#e8f0f6', '#a8b8c6', '#8ef4ff'), pattern='photophores_belly', box=(0.25, 0.3),
                        health=2, speed=0.9, damage=0, aggression=0, group=(8, 20), abilities=['migrate', 'glow'], prey=True, climate='any', anim=0.6),
    'vampire_squid': dict(plan='octopus', p=dict(S=6, arm=1.2, web=True, ear_fins=True, glow_tips=True),
                          colors=('#3a0e18', '#5a1624', '#7a2a36', '#5a1624', '#7ef0ff'), pattern='none', box=(0.5, 0.5),
                          health=10, speed=0.6, damage=0, aggression=0, group=(1, 1), abilities=['glow', 'glow_cloud'], prey=True, climate='any', anim=2.0),
    'humboldt_squid': dict(plan='squid', p=dict(L=24, W=7, H=6, arms=8, arm=0.3, tentacles=True),
                           colors=('#7a1e1e', '#b8322a', '#f0c8b8', '#b8322a', '#ffffff'), pattern='flash', box=(0.6, 0.4),
                           health=20, speed=1.3, damage=4, aggression=3, group=(4, 8), abilities=['bite', 'ink', 'flash', 'migrate'], prey=True, climate='any', anim=0.8),
    'siphonophore': dict(plan='siphonophore', p=dict(segments=24, seg=10),
                         colors=('#d8e8f0', '#c8e0ec', '#eef6fa', '#d8e8f0', '#8ef4e0'), pattern='jelly', box=(0.5, 0.5),
                         health=8, speed=0.15, damage=3, aggression=0, group=(1, 1), abilities=['sting_touch', 'drift', 'glow'], prey=False, climate='any', anim=4.0, translucent=True),
    'anglerfish': dict(plan='fish', p=dict(L=9, H=6, W=5, tail='round', head=0.5, head_h=1.1, head_w=1.1, eye=1, dorsal=False, sway=8),
                       colors=('#141414', '#24201e', '#3a3430', '#1e1a18', '#8ef4ff'), pattern='angler', box=(0.45, 0.4),
                       health=8, speed=0.5, damage=4, aggression=2, group=(1, 1), abilities=['bite', 'ambush', 'lure', 'glow'], prey=False, climate='any', anim=1.4),
    'dumbo_octopus': dict(plan='dumbo', p=dict(S=8),
                          colors=('#e8a8a0', '#f2c0b8', '#fadad4', '#f2c0b8', '#ffffff'), pattern='none', box=(0.5, 0.45),
                          health=8, speed=0.5, damage=0, aggression=0, group=(1, 2), abilities=['curious'], prey=True, climate='any', anim=2.2, translucent=False),
    'giant_isopod': dict(plan='isopod', p=dict(L=10, W=6, H=3),
                         colors=('#b8a8a0', '#d8c8c0', '#e8dcd4', '#c8b8b0', '#f0e8e0'), pattern='plates', box=(0.5, 0.25),
                         health=14, speed=0.5, damage=2, aggression=0, group=(1, 3), abilities=['walker', 'scavenger', 'curl'], prey=False, climate='any', anim=1.0),
    'hagfish': dict(plan='eel', p=dict(L=14, H=2, W=2, segments=5, head=0.14, fin_ridge=False),
                    colors=('#a87a78', '#c8908c', '#e8c0bc', '#b88480', '#f0d0cc'), pattern='none', box=(0.35, 0.2),
                    health=6, speed=0.6, damage=1, aggression=0, group=(2, 6), abilities=['scavenger', 'slime'], prey=False, climate='any', anim=1.0),
    'grenadier': dict(plan='fish', p=dict(L=16, H=4, W=3, tail='rat', head=0.33, head_h=1.15, eye=2, dorsal_h=0.6, dorsal_l=0.4, sway=10),
                      colors=('#5a5a5c', '#7a7a7e', '#a8a8ac', '#6a6a6e', '#d8d8dc'), pattern='scales', box=(0.5, 0.3),
                      health=8, speed=0.7, damage=0, aggression=0, group=(2, 6), abilities=['scavenger'], prey=True, climate='any', anim=1.0),
    'sea_pig': dict(plan='sea_pig', p=dict(L=10, W=5, H=4),
                    colors=('#d8a8b0', '#e8bcc4', '#f2d2d8', '#e8bcc4', '#ffffff'), pattern='none', box=(0.4, 0.3),
                    health=6, speed=0.25, damage=0, aggression=0, group=(4, 10), abilities=['walker', 'translucent_skin'], prey=True, climate='any', anim=1.6, translucent=True),
    'snailfish': dict(plan='fish', p=dict(L=10, H=4, W=3, tail='round', head=0.38, head_h=1.05, head_w=1.0, eye=1, dorsal_h=0.3, dorsal_l=1.4, sway=12),
                      colors=('#e8c8c8', '#f2d8d8', '#fae8e8', '#f2d8d8', '#ffffff'), pattern='none', box=(0.4, 0.3),
                      health=4, speed=0.4, damage=0, aggression=0, group=(2, 5), abilities=['pressure_fragile'], prey=True, climate='any', anim=1.4, translucent=True),
    'tube_worm': dict(plan='tube_worms', p=dict(H=24, tubes=6),
                      colors=('#f0ece4', '#e8e2d6', '#f6f2ea', '#c8202a', '#e83a3a'), pattern='tube', box=(0.7, 1.4),
                      health=8, speed=0.0, damage=0, aggression=0, group=(2, 5), abilities=['sessile', 'retract', 'vent'], prey=False, climate='any', anim=2.0),
}


# The mythic creatures and the trench crawler: bosses, with a bar of health and a fight of their own.
BOSS_SPECS = {
    'kraken': dict(plan='octopus', p=dict(S=36, arm=2.6), colors=('#4a0e14', '#7a1820', '#c86a5a', '#7a1820', '#ffd860'), pattern='mottle', box=(4.0, 4.0),
                   health=420, speed=0.9, damage=14, anim=3.0, glow_eyes=True),
    'megalodon': dict(plan='shark', p=dict(L=256, H=56, W=46), colors=('#2c3238', '#4a535c', '#d8dadc', '#3a4148', '#1a1d20'), pattern='shark', box=(5.0, 3.0),
                      health=320, speed=1.4, damage=18, anim=2.2),
    'leviathan': dict(plan='eel', p=dict(L=380, H=60, W=52, segments=12, head=0.12, taper=0.4, monster=True), colors=('#0a1218', '#16222c', '#3a4a58', '#10202a', '#3ef0ff'),
                      pattern='bands_glow', box=(4.0, 3.0), health=650, speed=1.1, damage=20, anim=3.4),
    'charybdis': dict(plan='charybdis', p=dict(R=40, T=72), colors=('#3a2a24', '#5a4034', '#8a6a5a', '#5a4034', '#f2ead8'), pattern='blotch', box=(6.0, 3.0),
                      health=380, speed=0.0, damage=12, anim=3.0),
    'sea_serpent': dict(plan='eel', p=dict(L=300, H=42, W=34, segments=11, head=0.13, taper=0.45, monster=True), colors=('#0e3a34', '#1f6a5a', '#d8c86a', '#2aa88a', '#f2e05a'),
                        pattern='scales', box=(3.0, 2.0), health=360, speed=1.3, damage=13, anim=2.6),
    'siren': dict(plan='siren', p=dict(), colors=('#5a7280', '#8aa0ac', '#d8e2e8', '#6a8a9a', '#8ef4ff'), pattern='speckle', box=(1.0, 2.6),
                  health=240, speed=0.9, damage=8, anim=2.4, translucent=False),
    'trench_crawler': dict(plan='eel', p=dict(L=140, H=22, W=30, segments=9, head=0.14, fin_ridge=False, taper=0.3, monster=True), colors=('#8a8478', '#b8b0a0', '#d8d0c0', '#9a9488', '#f0e8d8'),
                           pattern='plates', box=(2.0, 1.2), health=160, speed=0.9, damage=10, anim=1.6),
}
BOSS_EN = {'kraken': 'Kraken', 'megalodon': 'Megalodon', 'leviathan': 'Trench Leviathan', 'charybdis': 'Charybdis', 'sea_serpent': 'Sea Dragon',
           'siren': 'Siren of the Deep', 'trench_crawler': 'Trench Crawler'}
BOSS_TR = {'kraken': 'Kraken', 'megalodon': 'Megalodon', 'leviathan': 'Hendek Leviathanı', 'charybdis': 'Karybdis', 'sea_serpent': 'Deniz Ejderi',
           'siren': 'Derin Sireni', 'trench_crawler': 'Hendek Sürüngeni'}
BOSS_ZONE = {'kraken': ('epi', 0, 2500), 'megalodon': ('meso', 0, 1500), 'leviathan': ('hadal', 6000, 11000), 'charybdis': ('epi', 0, 300),
             'sea_serpent': ('epi', 0, 200), 'siren': ('cave', 50, 800), 'trench_crawler': ('hadal', 5500, 11000)}


# ---------------------------------------------------------------- painting

def painter(spec, m, info):
    back, side, belly, fin, accent = (rgb(c) for c in spec['colors'])
    pattern = spec['pattern']
    seed = sum(map(ord, m.ident))
    ys = [c['origin'][1] for c in m.cubes if c['mat'] == 'body'] + [c['origin'][1] + c['size'][1] for c in m.cubes if c['mat'] == 'body']
    lo, hi = (min(ys), max(ys)) if ys else (0, 16)
    zs = [c['origin'][2] for c in m.cubes] + [c['origin'][2] + c['size'][2] for c in m.cubes]
    zlo, zhi = min(zs), max(zs)
    translucent = spec.get('translucent')

    def body(x, y, z, face):
        t = (y - lo) / max(1e-6, hi - lo)
        c = mix(belly, side, min(1, t * 1.6)) if t < 0.55 else mix(side, back, (t - 0.55) / 0.45)
        if face == 'up':
            c = back
        if face == 'down':
            c = belly
        n = vnoise(x, y, z, 2.0, seed) - 0.5
        c = mix(c, (0, 0, 0) if n < 0 else (255, 255, 255), abs(n) * 0.18)
        u = (z - zlo) / max(1e-6, zhi - zlo)
        if pattern == 'bars' and int(z * 0.5) % 2 == 0 and t > 0.15:
            c = mix(c, accent, 0.75)
        elif pattern == 'zebra' and math.sin(x * 1.3 + z * 0.9) > 0.55 and t > 0.4:
            c = mix(c, accent, 0.6)
        elif pattern in ('blotch', 'mottle'):
            b = vnoise(x, y, z, 3.0 if pattern == 'blotch' else 1.6, seed + 9)
            if b > 0.62:
                c = mix(c, accent if pattern == 'blotch' else mix(back, (0, 0, 0), 0.3), 0.5)
        elif pattern == 'speckle' and hash3(int(x * 2), int(y * 2), int(z * 2), seed) > 0.8:
            c = mix(c, accent, 0.7)
        elif pattern == 'scales' and (int(x + z) + int(y)) % 3 == 0:
            c = mix(c, (0, 0, 0), 0.12)
        elif pattern == 'lateral_line' and abs(t - 0.55) < 0.08:
            c = mix(c, accent, 0.6)
        elif pattern == 'shark' and face not in ('up', 'down') and u < 0.35 and abs((z * 2) % 3) < 0.6 and abs(t - 0.6) < 0.2:
            c = mix(c, (20, 22, 26), 0.6)
        elif pattern == 'pleats' and t < 0.4 and u < 0.45 and int(x) % 2 == 0:
            c = mix(c, (150, 150, 155), 0.6)
        elif pattern == 'finlets' and t > 0.45 and abs(t - 0.6) < 0.05:
            c = mix(c, (200, 205, 215), 0.5)
        elif pattern == 'scutes' and face == 'up' and (int(x / 3) + int(z / 3)) % 2:
            c = mix(c, accent, 0.4)
        elif pattern == 'plates' and int(z) % 2 == 0:
            c = mix(c, (0, 0, 0), 0.1)
        elif pattern == 'flash' and vnoise(x, y, z, 1.5, seed) > 0.6:
            c = mix(c, accent, 0.4)
        return c

    def color(mat, x, y, z, face, i, j, fw, fh):
        alpha = 255
        if mat in ('body', 'shell', 'skin', 'web'):
            c = body(x, y, z, face)
            if mat == 'shell':
                c = mix(c, back, 0.3)
            if mat == 'web':
                c = mix(c, (0, 0, 0), 0.2)
                alpha = 220 if translucent else 255
            if translucent and mat == 'body':
                alpha = 205
        elif mat == 'belly':
            c = belly
        elif mat == 'fin':
            c = mix(fin, back, 0.2)
            if (i + j) % 3 == 0:
                c = mix(c, (0, 0, 0), 0.15)
            alpha = 225 if translucent else 255
        elif mat == 'spine':
            c = (40, 36, 30)
        elif mat == 'spine_banded':
            c = accent if int(y) % 2 else back
        elif mat == 'eye':
            c = (12, 12, 14)
            if i == 0 and j == 0:
                c = (230, 235, 240)
        elif mat == 'bell':
            v = vnoise(x, y, z, 1.8, seed)
            c = mix(side, (255, 255, 255), v * 0.4)
            alpha = 120 + int(v * 60)
        elif mat == 'tentacle':
            c = mix(side, accent, 0.3)
            alpha = 170
        elif mat == 'accent':
            c = accent
            alpha = 220 if translucent else 255
        elif mat == 'glow' or mat == 'arm_tip':
            c = accent
        elif mat == 'plume':
            c = mix(fin, accent, vnoise(x, y, z, 1.0, seed))
        else:
            c = side
        return c, alpha

    def glows(mat, x, y, z, face, i, j):
        if mat in ('glow', 'arm_tip'):
            return True
        t = (y - lo) / max(1e-6, hi - lo)
        if pattern == 'photophores' and mat == 'body' and face not in ('up',) and t < 0.45 and int(z) % 2 == 0 and int(t * 10) in (1, 3):
            return True
        if pattern == 'photophores_belly' and mat in ('body', 'belly') and (face == 'down' or t < 0.15) and int(z) % 2 == 0:
            return True
        if pattern == 'angler' and mat == 'lure':
            return True
        if pattern == 'bands_glow' and mat == 'body' and face not in ('up', 'down') and int(z) % 24 < 2:
            return True
        if spec.get('glow_eyes') and mat == 'eye':
            return True
        return False

    return color, glows


def faces(c):
    """Each face of a cube: its name, its rectangle on the sheet, and the model point of each texel."""
    (u, v), (w, h, d) = c['uv'], c['size']
    ox, oy, oz = c['origin']
    out = []

    def add(name, x0, y0, fw, fh, point):
        if fw > 0 and fh > 0:
            out.append((name, x0, y0, fw, fh, point))

    add('up', u + d, v, w, d, lambda i, j: (ox + i + 0.5, oy + h, oz + j + 0.5))
    add('down', u + d + w, v, w, d, lambda i, j: (ox + i + 0.5, oy, oz + j + 0.5))
    add('east', u, v + d, d, h, lambda i, j: (ox, oy + h - j - 0.5, oz + i + 0.5))
    add('north', u + d, v + d, w, h, lambda i, j: (ox + w - i - 0.5, oy + h - j - 0.5, oz))
    add('west', u + d + w, v + d, d, h, lambda i, j: (ox + w, oy + h - j - 0.5, oz + d - i - 0.5))
    add('south', u + 2 * d + w, v + d, w, h, lambda i, j: (ox + i + 0.5, oy + h - j - 0.5, oz + d))
    return out


def paint(spec, m, info):
    img = Image.new('RGBA', (m.tw, m.th), (0, 0, 0, 0))
    glow = Image.new('RGBA', (m.tw, m.th), (0, 0, 0, 0))
    color, glows = painter(spec, m, info)
    any_glow = False
    for c in m.cubes:
        for name, x0, y0, fw, fh, point in faces(c):
            for j in range(fh):
                for i in range(fw):
                    x, y, z = point(i, j)
                    col, a = color(c['mat'], x, y, z, name, i, j, fw, fh)
                    img.putpixel((x0 + i, y0 + j), col + (a,))
                    if glows(c['mat'], x, y, z, name, i, j):
                        glow.putpixel((x0 + i, y0 + j), rgb(spec['colors'][4]) + (255,))
                        img.putpixel((x0 + i, y0 + j), rgb(spec['colors'][4]) + (255,))
                        any_glow = True
    return img, (glow if any_glow else None)


def anglerfish_extras(m, info):
    """The angler's fishing rod: a stalk from the brow with a glowing bulb."""
    cy, z0 = info['cy'], info['z0']
    m.bone('lure', 'body', (0, cy + info['H'] * 0.55, z0 + 2))
    m.cube('lure', (0, cy + info['H'] * 0.55, z0 - 3), (0, 1, 5), 'spine', rotation=(-35, 0, 0), pivot=(0, cy + info['H'] * 0.55, z0 + 2))
    m.box('lure', 0, cy + info['H'] * 0.55 + 3, z0 - 3, 1, 1, 1, 'glow', inflate=0.2)
    m.loop('swim', 'lure', 'rotation', [wave(10), wave(6, 0.3), 0])
    m.loop('idle', 'lure', 'rotation', [wave(14), wave(10, 0.3), 0])
    # Needle teeth over the jaw.
    for k in range(3):
        m.cube('jaw', (-1 + k, cy - info['H'] * 0.3, z0 + 0.5), (0, 2, 0), 'eye')


def lionfish_extras(m, info):
    """The venomous dorsal spines, separate and tall, banded red and white, and a low soft fin behind them."""
    cy, z0, H = info['cy'], info['z0'], info['H']
    for k in range(7):
        z = z0 + info['head_l'] * 0.7 + k * 1.0
        m.cube('body', (0, cy + H / 2, z), (0, int(round(H * (1.3 - k * 0.08))), 1), 'spine_banded', rotation=(-18, 0, 0), pivot=(0, cy + H / 2, z))
    m.fin('body', 0, cy + H / 2, z0 + info['head_l'] + 4, H * 0.5, 4, sweep=0.3)


def parrotfish_extras(m, info):
    cy, z0 = info['cy'], info['z0']
    m.box('body', 0, cy - 0.3, z0 - 0.5, 2, 2, 1, 'shell')


EXTRAS = {'trench_crawler': crawler_extras, 'sea_serpent': serpent_extras, 'kraken': kraken_extras, 'leviathan': leviathan_extras,
          'anglerfish': anglerfish_extras, 'lionfish': lionfish_extras, 'parrotfish': parrotfish_extras}


def egg_colors(spec):
    a, b = rgb(spec['colors'][1]), rgb(spec['colors'][4])
    return (a[0] << 16) | (a[1] << 8) | a[2], (b[0] << 16) | (b[1] << 8) | b[2]


def main():
    by_id = {s[0]: s for s in SPECIES}
    registry = []
    entries = [(i, sp, False) for i, sp in FIRST.items()] + [(i, sp, True) for i, sp in BOSS_SPECS.items()]
    for ident, spec, boss in entries:
        if boss:
            z, m0, m1 = BOSS_ZONE[ident]
            s = (ident, BOSS_TR[ident], '', z, m0, m1, 'boss', True, 'XL', False, '')
            spec = dict(spec, aggression=3, group=(1, 1), abilities=['boss', ident], prey=False, climate='any')
        else:
            s = by_id[ident]
        m = Model(ident)
        info = PLANS[spec['plan']](m, dict(spec['p']))
        if ident in EXTRAS:
            EXTRAS[ident](m, info)
        m.pack()
        xs = [c['origin'][0] for c in m.cubes] + [c['origin'][0] + c['size'][0] for c in m.cubes]
        ys = [c['origin'][1] for c in m.cubes] + [c['origin'][1] + c['size'][1] for c in m.cubes]
        zs = [c['origin'][2] for c in m.cubes] + [c['origin'][2] + c['size'][2] for c in m.cubes]
        bounds = (round(max(max(xs) - min(xs), max(zs) - min(zs)) / 16 + 1, 1), round((max(ys) - min(ys)) / 16 + 1, 1))
        for sub in ('geo/entity', 'animations/entity', 'textures/entity'):
            os.makedirs(os.path.join(ASSETS, sub), exist_ok=True)
        with open(os.path.join(ASSETS, 'geo', 'entity', ident + '.geo.json'), 'w') as f:
            json.dump(m.geo(bounds), f, indent=1)
        with open(os.path.join(ASSETS, 'animations', 'entity', ident + '.animation.json'), 'w') as f:
            json.dump(m.animations(spec['anim'], spec['anim'] * 2.2), f, indent=1)
        img, glow = paint(spec, m, info)
        img.save(os.path.join(ASSETS, 'textures', 'entity', ident + '.png'))
        gpath = os.path.join(ASSETS, 'textures', 'entity', ident + '_glowmask.png')
        if glow:
            glow.save(gpath)
        elif os.path.exists(gpath):
            os.remove(gpath)
        bg, fg = egg_colors(spec)
        registry.append(dict(
            id=ident, name=s[1], plan=spec['plan'], archetype=s[6], zone=s[3], y=[y_of(s[4]), y_of(s[5])], metres=[s[4], s[5]],
            width=spec['box'][0], height=spec['box'][1], health=spec['health'], speed=spec['speed'], damage=spec['damage'],
            aggression=spec['aggression'], group=list(spec['group']), abilities=spec['abilities'], prey=spec['prey'], climate=spec['climate'],
            size=s[8], glow=bool(glow), translucent=bool(spec.get('translucent')), egg=[bg, fg], cubes=len(m.cubes),
            texture=[m.tw, m.th], animations=sorted(m.anim),
            length=round((max(zs) - min(zs)) / 16, 2), model_height=round((max(ys) - min(ys)) / 16, 2), model_width=round((max(xs) - min(xs)) / 16, 2),
            boss=boss))
        print('%-16s %-12s %3d cubes  texture %dx%d  %s' % (ident, spec['plan'], len(m.cubes), m.tw, m.th, 'glow' if glow else ''))
    out = os.path.join(RES, 'fts_deepwaters')
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, 'creatures.json'), 'w', encoding='utf-8') as f:
        json.dump(registry, f, ensure_ascii=False, indent=1)
    print(len(registry), 'creatures')




# ---------------------------------------------------------------- data that goes with them

EN = {
    'anchovy': 'Anchovy', 'bluefin_tuna': 'Atlantic Bluefin Tuna', 'great_white': 'Great White Shark', 'humpback_whale': 'Humpback Whale',
    'loggerhead': 'Loggerhead Sea Turtle', 'dusky_grouper': 'Dusky Grouper', 'moray': 'Mediterranean Moray', 'octopus': 'Common Octopus',
    'cuttlefish': 'Common Cuttlefish', 'parrotfish': 'Stoplight Parrotfish', 'lionfish': 'Lionfish', 'stingray': 'Common Stingray',
    'moon_jelly': 'Moon Jellyfish', 'man_o_war': "Portuguese Man o' War", 'lanternfish': 'Lanternfish', 'hatchetfish': 'Hatchetfish',
    'vampire_squid': 'Vampire Squid', 'humboldt_squid': 'Humboldt Squid', 'siphonophore': 'Giant Siphonophore', 'anglerfish': 'Humpback Anglerfish',
    'dumbo_octopus': 'Dumbo Octopus', 'giant_isopod': 'Giant Isopod', 'hagfish': 'Hagfish', 'grenadier': 'Abyssal Grenadier',
    'sea_pig': 'Sea Pig', 'snailfish': 'Mariana Snailfish', 'tube_worm': 'Giant Tube Worms',
}

# What each leaves: (item, min, max).
LOOT = {
    'small_fish': [('fts_deepwaters:fish_fillet', 1, 1)],
    'fish': [('fts_deepwaters:fish_fillet', 1, 3)],
    'big_fish': [('fts_deepwaters:fish_steak', 2, 5)],
    'shark': [('fts_deepwaters:fish_steak', 3, 6), ('minecraft:prismarine_shard', 0, 2)],
    'cephalopod': [('fts_deepwaters:calamari', 1, 2), ('minecraft:ink_sac', 1, 2)],
    'glow_cephalopod': [('fts_deepwaters:calamari', 1, 1), ('minecraft:glow_ink_sac', 1, 2)],
    'jelly': [('minecraft:slime_ball', 0, 1)],
    'none': [],
}
LOOT_OF = {
    'anchovy': 'small_fish', 'lanternfish': 'small_fish', 'hatchetfish': 'small_fish', 'snailfish': 'small_fish',
    'parrotfish': 'fish', 'lionfish': 'fish', 'grenadier': 'fish', 'anglerfish': 'fish', 'moray': 'fish', 'hagfish': 'none',
    'bluefin_tuna': 'big_fish', 'dusky_grouper': 'big_fish', 'stingray': 'fish', 'great_white': 'shark',
    'octopus': 'cephalopod', 'cuttlefish': 'cephalopod', 'humboldt_squid': 'cephalopod', 'vampire_squid': 'glow_cephalopod',
    'dumbo_octopus': 'cephalopod', 'moon_jelly': 'jelly', 'man_o_war': 'jelly', 'siphonophore': 'jelly',
    'humpback_whale': 'none', 'loggerhead': 'none', 'giant_isopod': 'none', 'sea_pig': 'none', 'tube_worm': 'none',
}
CLIMATE = {
    'any': ['#minecraft:is_ocean', 'fts_geology:oceanic_ridge'],
    'warm': ['minecraft:warm_ocean', 'minecraft:lukewarm_ocean', 'minecraft:deep_lukewarm_ocean'],
}
# Spawn weights by how common each is meant to be.
WEIGHT = {'anchovy': 30, 'lanternfish': 30, 'hatchetfish': 20, 'moon_jelly': 14, 'grenadier': 14, 'parrotfish': 14, 'hagfish': 10,
          'sea_pig': 12, 'giant_isopod': 8, 'octopus': 8, 'cuttlefish': 8, 'lionfish': 6, 'moray': 6, 'dusky_grouper': 5, 'stingray': 6,
          'bluefin_tuna': 6, 'humboldt_squid': 6, 'snailfish': 10, 'anglerfish': 5, 'dumbo_octopus': 5, 'vampire_squid': 5, 'man_o_war': 6,
          'loggerhead': 3, 'great_white': 2, 'humpback_whale': 1, 'siphonophore': 2, 'tube_worm': 12}


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def data_files(registry):
    data = os.path.join(RES, 'data', 'fts_deepwaters')
    for d in registry:
        if d.get('boss'):
            write_json(os.path.join(ASSETS, 'models', 'item', d['id'] + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
            continue
        pools = []
        for item, lo, hi in LOOT[LOOT_OF[d['id']]]:
            entry = {'type': 'minecraft:item', 'name': item, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
            if item.endswith(('fillet', 'steak', 'calamari')):
                entry['functions'].append({'function': 'minecraft:furnace_smelt', 'conditions': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'flags': {'is_on_fire': True}}}]})
            pools.append({'rolls': 1, 'entries': [entry]})
        write_json(os.path.join(data, 'loot_tables', 'entities', d['id'] + '.json'), {'type': 'minecraft:entity', 'pools': pools})
        # A tag and a plain biome cannot share one list; Forge's "or" holds both.
        biomes = {'type': 'forge:or', 'values': ['#minecraft:is_ocean', ['fts_geology:oceanic_ridge']]} if d['climate'] == 'any' else CLIMATE[d['climate']]
        write_json(os.path.join(data, 'forge', 'biome_modifier', 'spawn_' + d['id'] + '.json'), {
            'type': 'forge:add_spawns', 'biomes': biomes,
            'spawners': {'type': 'fts_deepwaters:' + d['id'], 'weight': WEIGHT.get(d['id'], 5), 'minCount': d['group'][0], 'maxCount': d['group'][1]}})
        write_json(os.path.join(ASSETS, 'models', 'item', d['id'] + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    for lang, names in (('en_us', {d['id']: EN.get(d['id']) or BOSS_EN[d['id']] for d in registry}), ('tr_tr', {d['id']: d['name'] for d in registry})):
        p = os.path.join(ASSETS, 'lang', lang + '.json')
        with open(p, encoding='utf-8') as f:
            table = json.load(f)
        for ident, name in names.items():
            table['entity.fts_deepwaters.' + ident] = name
            table['item.fts_deepwaters.%s_spawn_egg' % ident] = ('%s Spawn Egg' if lang == 'en_us' else '%s Çağırma Yumurtası') % name
        write_json(p, table)


_main = main


def main():  # noqa: F811
    _main()
    with open(os.path.join(RES, 'fts_deepwaters', 'creatures.json'), encoding='utf-8') as f:
        data_files(json.load(f))


# The rest of the species (Faz 7) live in their own file.
sys.path.insert(0, HERE)
import more_species  # noqa: E402
more_species.install(sys.modules[__name__])

if __name__ == '__main__':
    main()
