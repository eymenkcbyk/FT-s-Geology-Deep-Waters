"""The rest of the sea's species (Faz 7): new body plans for crabs, shrimp, sea stars and snails, the small additions
a few species need (bills, snouts, fangs, a tripod's fins), and every species' data.

Installed into creatures.py, which builds them with the first batch:
    python3 tools/creatures.py
"""
import math
import random

wave = pulse = whole = None  # set by install()


# ---------------------------------------------------------------- body plans

def crab(m, p):
    """A crab: a broad carapace, four walking legs a side, two claws, eyes on stalks. Walks sideways in life; here forward."""
    L, W, H = p['L'], p['W'], p['H']
    leg, claw = p.get('leg', L), p.get('claw', L * 0.5)
    cy = H / 2 + leg * 0.35
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, W, H, L, 'shell')
    m.box('body', 0, cy + H * 0.55, -L * 0.05, W * 0.8, max(1, H * 0.25), L * 0.8, 'shell')
    m.box('body', 0, cy - H * 0.45, 0, W * 0.7, max(1, H * 0.2), L * 0.7, 'belly')
    if p.get('crystals'):
        rng = random.Random(3)
        for i in range(6):
            x, z = rng.uniform(-W * 0.35, W * 0.35), rng.uniform(-L * 0.3, L * 0.3)
            m.box('body', x, cy + H * 0.7 + 1.5, z, 2, 3 + rng.randint(0, 2), 2, 'glow')
    if p.get('shell_on_back'):
        m.box('body', 0, cy + H * 0.6 + 2, L * 0.1, W * 0.9, H * 0.9, L * 0.9, 'accent')
        m.box('body', 0, cy + H * 1.0 + 3, L * 0.25, W * 0.6, H * 0.6, L * 0.5, 'accent')
    for sx in (1, -1):
        side = 'l' if sx > 0 else 'r'
        m.bone('eye_' + side, 'body', (sx * W * 0.2, cy + H / 2, -L / 2))
        m.box('eye_' + side, sx * W * 0.2, cy + H / 2 + 1.5, -L / 2, 1, 3, 1, 'shell')
        m.box('eye_' + side, sx * W * 0.2, cy + H / 2 + 3, -L / 2, 1, 1, 1, 'eye')
        for k in range(4):
            name = 'leg%d%s' % (k, side)
            z = -L * 0.3 + k * L * 0.2
            px = sx * W / 2
            m.bone(name, 'body', (px, cy, z))
            m.cube(name, (px if sx > 0 else px - leg * 0.6, cy - 1, z - 0.5), (leg * 0.6, 1, 1), 'shell', rotation=(0, 0, sx * -35), pivot=(px, cy, z))
            m.loop('swim', name, 'rotation', [wave(18, k * 0.2 + (0.5 if sx < 0 else 0)), 0, 0])
            m.loop('idle', name, 'rotation', [0, 0, wave(sx * 4, k * 0.2)])
            if p.get('hairy'):
                m.box(name, px + sx * leg * 0.3, cy - 2, z, 2, 2, 2, 'accent', inflate=0.2)
        arm = 'claw_' + side
        m.bone(arm, 'body', (sx * W * 0.4, cy, -L / 2))
        m.box(arm, sx * W * 0.45, cy, -L / 2 - claw * 0.3, 2, 2, claw * 0.6, 'shell')
        m.box(arm, sx * W * 0.45, cy, -L / 2 - claw * 0.8, max(2, claw * 0.45), max(2, claw * 0.35), claw * 0.45, 'shell')
        m.bone('pincer_' + side, arm, (sx * W * 0.45, cy - claw * 0.1, -L / 2 - claw * 0.6))
        m.box('pincer_' + side, sx * W * 0.45, cy - claw * 0.22, -L / 2 - claw * 0.85, 1, 1, claw * 0.4, 'shell')
        m.loop('idle', 'pincer_' + side, 'rotation', [pulse(10, 10), 0, 0])
        m.loop('attack', arm, 'rotation', [-30, 0, 0])
        m.loop('swim', arm, 'rotation', [wave(6), 0, 0])
    m.loop('retract', 'body', 'position', [0, -2, 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': -L / 2}


def shrimp(m, p):
    """A shrimp or amphipod: a curved, segmented body ending in a tail fan, long antennae, small legs beneath."""
    L, W, H = p['L'], p['W'], p['H']
    cy = H / 2 + 1
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    head = max(2, L * 0.32)
    m.box('body', 0, cy, -L / 2 + head / 2, W, H, head, 'shell')
    parent, z = 'body', -L / 2 + head
    segs = max(3, p.get('segments', 4))
    seg = (L - head) / segs
    for i in range(segs):
        name = 'seg%d' % i
        m.bone(name, parent, (0, cy, z))
        k = 1 - i / (segs + 2)
        m.box(name, 0, cy - i * 0.15, z + seg / 2, max(1, W * k), max(1, H * k), max(1, seg + 0.4), 'shell')
        m.loop('swim', name, 'rotation', [wave(8, i * 0.15), 0, 0])
        m.loop('idle', name, 'rotation', [wave(3, i * 0.15), 0, 0])
        parent, z = name, z + seg
    m.bone('fan', parent, (0, cy, z))
    m.cube('fan', (-W * 0.7, cy - 0.5, z), (W * 1.4, 0, max(2, L * 0.15)), 'fin')
    m.loop('swim', 'fan', 'rotation', [wave(20, 0.6), 0, 0])
    for sx in (1, -1):
        side = 'l' if sx > 0 else 'r'
        m.box('body', sx * W * 0.4, cy + H * 0.3, -L / 2 + 1, 1, 1, 1, 'eye')
        m.bone('antenna_' + side, 'body', (sx * W * 0.2, cy + H * 0.2, -L / 2))
        m.cube('antenna_' + side, (sx * W * 0.2, cy + H * 0.2, -L / 2 - L * p.get('antenna', 0.8)), (0, 1, L * p.get('antenna', 0.8)), 'accent',
               rotation=(-15, sx * 12, 0), pivot=(sx * W * 0.2, cy + H * 0.2, -L / 2))
        m.loop('idle', 'antenna_' + side, 'rotation', [wave(6), wave(sx * 8, 0.3), 0])
        for k in range(3):
            name = 'leg%d%s' % (k, side)
            z = -L / 2 + head * (0.3 + 0.25 * k)
            m.bone(name, 'body', (sx * W * 0.3, cy - H / 2, z))
            m.box(name, sx * W * 0.3, cy - H / 2 - 1, z, 1, 2, 1, 'shell')
            m.loop('swim', name, 'rotation', [wave(25, k * 0.2), 0, 0])
    return {'cy': cy, 'L': L, 'H': H, 'W': W, 'z0': -L / 2}


def starfish(m, p):
    """A sea star or brittle star: a central disc and arms radiating from it; some raise their arms into the current."""
    R, n, aw = p['R'], p['arms'], p.get('arm_w', 2)
    raised = p.get('raised', False)
    cy = 1.5
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    disc = p.get('disc', max(3, R * 0.35))
    m.box('body', 0, cy, 0, disc, 2, disc, 'body')
    for i in range(n):
        a = 360.0 * i / n
        name = 'arm%d' % i
        m.bone(name, 'body', (0, cy, 0), rotation=(0, a, 0))
        lift = 35 if raised else 0
        m.cube(name, (-aw / 2, cy - 0.5, -R), (aw, 1 if p.get('thin') else 2, R - disc / 2 + 0.5), 'body', rotation=(-lift, 0, 0), pivot=(0, cy, -disc / 2))
        if p.get('spines'):
            for k in range(3):
                m.box(name, 0, cy + 1.5, -disc / 2 - (k + 1) * R / 4, 1, 1, 1, 'accent')
        if p.get('thin'):
            m.loop('swim', name, 'rotation', [0, wave(14, i / n), 0])
        m.loop('idle', name, 'rotation', [wave(3 + (8 if raised else 0), i / n), 0, 0])
        m.loop('retract', name, 'rotation', [30 if raised else 10, 0, 0])
    return {'cy': cy, 'L': R * 2, 'H': 2, 'W': R * 2, 'z0': -R}


def snail(m, p):
    """A snail: a broad foot and a coiled shell; the scaly-foot's foot is armoured in iron sulphide."""
    L, H = p['L'], p['H']
    cy = 1.5
    m.bone('root')
    m.bone('body', 'root', (0, cy, 0))
    m.box('body', 0, cy, 0, max(2, L * 0.55), 2, L, 'body')
    m.box('body', 0, cy + 0.5, -L * 0.45, max(2, L * 0.35), 2, max(2, L * 0.2), 'body')
    for sx in (1, -1):
        m.box('body', sx * L * 0.12, cy + 2, -L * 0.5, 1, 2, 1, 'eye')
    m.bone('shell', 'body', (0, cy + 1, L * 0.1))
    s = H
    y, z = cy + 1 + s / 2, L * 0.1
    for k in range(3):
        m.box('shell', 0, y, z, max(2, s), max(2, s), max(2, s), 'shell')
        y += s * 0.55
        z += s * 0.25
        s *= 0.62
    m.loop('swim', 'body', 'scale', [1, 1, pulse(1, 0.06)])
    m.loop('idle', 'shell', 'rotation', [wave(2), 0, 0])
    m.loop('retract', 'body', 'scale', [0.6, 0.6, 0.6])
    return {'cy': cy, 'L': L, 'H': H, 'W': L * 0.55, 'z0': -L / 2}


# ---------------------------------------------------------------- small additions

def bill(length):
    def add(m, info):
        z0, cy = info['z0'], info['cy']
        m.box('body', 0, cy + 0.5, z0 - length / 2, 1, 1, length, 'accent')
    return add


def goblin_snout(m, info):
    z0, cy, H = info['z0'], info['cy'], info['H']
    m.box('body', 0, cy + H * 0.15, z0 - 6, 4, 2, 12, 'body')
    m.box('jaw', 0, cy - H * 0.35, z0 + 1, 5, 2, 6, 'belly')


def dome(m, info):
    z0, cy, H = info['z0'], info['cy'], info['H']
    m.box('body', 0, cy + H * 0.55, z0 + info['head_l'] * 0.5, 3, 3, info['head_l'] * 0.8, 'glow', inflate=0.1)


def fangs(m, info):
    z0, cy, H = info['z0'], info['cy'], info['H']
    for sx in (1, -1):
        m.box('jaw', sx * 1, cy - H * 0.1, z0 + 1, 1, max(2, H * 0.5), 1, 'accent')


def pelican_jaw(m, info):
    cy, z0 = info.get('cy', 3), info.get('z0', -10)
    names = {b['name'] for b in m.bones}
    m.bone('gape', 'head' if 'head' in names else 'body' if 'body' in names else 'root', (0, cy, z0 + 2))
    m.box('gape', 0, cy - 3, z0 + 3, 7, 6, 8, 'belly')
    m.loop('attack', 'gape', 'rotation', [30, 0, 0])
    m.loop('idle', 'gape', 'rotation', [pulse(5, 5), 0, 0])


def big_belly(m, info):
    cy, z0, H, L = info['cy'], info['z0'], info['H'], info['L']
    m.box('body', 0, cy - H * 0.55, z0 + L * 0.5, 4, 4, 6, 'belly')


def tripod(m, info):
    cy, z0, L = info['cy'], info['z0'], info['L']
    for x, z in ((1, z0 + L * 0.35), (-1, z0 + L * 0.35), (0, z0 + L * 0.85)):
        m.box('body', x, cy - 6, z, 1, 12, 1, 'fin')


def barbel(m, info):
    cy, z0 = info.get('cy', 2), info.get('z0', -10)
    m.box('root', 0, cy - 4, z0 + 1, 1, 6, 1, 'glow')


ADDITIONS = {'swordfish': bill(18), 'sailfish': bill(12), 'goblin_shark': goblin_snout, 'barreleye': dome, 'viperfish': fangs,
             'fangtooth': fangs, 'pelican_eel': pelican_jaw, 'black_swallower': big_belly, 'tripod_fish': tripod, 'dragonfish': barbel}


# ---------------------------------------------------------------- the species

def S(plan, p, colors, pattern, box, health, speed, damage, aggression, group, abilities, prey, climate='any', anim=1.0, translucent=False, **extra):
    d = dict(plan=plan, p=p, colors=colors, pattern=pattern, box=box, health=health, speed=speed, damage=damage, aggression=aggression,
             group=group, abilities=abilities, prey=prey, climate=climate, anim=anim)
    if translucent:
        d['translucent'] = True
    d.update(extra)
    return d


REST = {
    'bluefish': S('fish', dict(L=16, H=5, W=3, tail='fork', sway=14), ('#2a4f6a', '#6f93a8', '#e6ecef', '#5a7f96', '#9fd0e8'), 'lateral_line', (0.5, 0.35),
                  8, 1.4, 3, 2, (4, 10), ['bite'], False, anim=0.6),
    'swordfish': S('fish', dict(L=60, H=12, W=9, tail='lunate', caudal_h=1.3, head=0.3, dorsal_h=0.9, sway=8), ('#1e2c44', '#4b5f7c', '#d8dde4', '#2c3c58', '#c9d2dc'),
                   'none', (1.6, 0.8), 40, 1.7, 8, 1, (1, 1), ['bite'], False, anim=0.7),
    'sailfish': S('fish', dict(L=54, H=10, W=7, tail='lunate', caudal_h=1.3, dorsal_h=2.2, dorsal_l=1.7, sway=8), ('#14305a', '#2f5f9a', '#dfe6ee', '#2a4a8a', '#5ab0f0'),
                  'bars', (1.4, 0.8), 30, 1.8, 5, 1, (1, 3), ['bite'], False, anim=0.7),
    'sunfish': S('fish', dict(L=36, H=40, W=7, tail='round', head=0.42, head_h=1.0, dorsal_h=1.2, dorsal_l=0.4, caudal_h=0.8, sway=3), ('#5a6670', '#8a96a0', '#d8dde0', '#7a8690', '#c8d0d6'),
                 'mottle', (2.0, 2.4), 40, 0.4, 0, 0, (1, 1), ['drift', 'curious'], False, anim=2.5),
    'manta_ray': S('ray', dict(L=60, W=110, H=8), ('#1e2228', '#2e343c', '#eef0f2', '#2a2e34', '#ffffff'), 'none', (4.0, 0.6), 60, 0.7, 0, 0, (1, 2), ['curious'], False, 'warm', 3.0),
    'whale_shark': S('shark', dict(L=200, H=36, W=32), ('#2a3a4e', '#3e5670', '#e8ecef', '#344a62', '#f2f4f6'), 'speckle', (4.0, 2.0), 160, 0.6, 0, 0, (1, 1), [], False, 'warm', 3.0),
    'tiger_shark': S('shark', dict(L=70, H=15, W=12), ('#4a4e46', '#6e7466', '#e8e8e0', '#585e50', '#2a2c26'), 'bars', (2.0, 1.0), 60, 1.2, 10, 3, (1, 1), ['bite', 'smell_blood'], False, 'warm', 1.4),
    'blue_whale': S('whale', dict(L=300, H=40, W=38), ('#3a4a5a', '#56687a', '#c8d0d8', '#4a5a6a', '#9aa8b4'), 'pleats', (5.0, 2.6), 300, 0.7, 0, 0, (1, 1), ['breathes_air', 'song'], False, anim=5.0),
    'dugong': S('whale', dict(L=48, H=12, W=14), ('#8a7e74', '#a89c90', '#d8d0c8', '#968a80', '#c8beb4'), 'none', (1.4, 0.8), 30, 0.5, 0, 0, (1, 2), ['breathes_air', 'curious'], False, 'warm', 3.0),
    'leatherback': S('turtle', dict(L=32, W=24, H=10), ('#2a2e30', '#3e4448', '#c8ccd0', '#363a3e', '#e8ecef'), 'speckle', (1.6, 0.6), 40, 0.9, 0, 0, (1, 1), ['breathes_air'], False, anim=2.2),
    'barracuda': S('fish', dict(L=30, H=5, W=4, tail='fork', head=0.3, snout=0.45, dorsal_h=0.4, sway=10), ('#3a4a56', '#9aa8b2', '#eef0f2', '#5a6a76', '#2a3036'),
                   'bars', (0.9, 0.4), 14, 1.6, 5, 2, (1, 3), ['bite', 'ambush'], False, 'warm', 0.8),
    'stonefish': S('fish', dict(L=12, H=6, W=6, tail='round', head=0.45, head_w=1.1, dorsal_h=0.5, sway=4), ('#5a4a3a', '#7a6a52', '#9a8a70', '#6a5a44', '#c89a6a'),
                   'mottle', (0.5, 0.35), 8, 0.3, 6, 1, (1, 1), ['venom_touch', 'ambush', 'camouflage'], False, 'warm', 1.6),
    'electric_ray': S('ray', dict(L=18, W=18, H=3), ('#6a5038', '#8a6a48', '#e8dcc8', '#6a5038', '#3a2a1e'), 'mottle', (1.0, 0.25), 14, 0.6, 4, 1, (1, 1), ['shock', 'bury'], False, anim=1.6),
    'box_jelly': S('jelly', dict(D=6, Hb=6, tentacle=14, fringe=4), ('#d8eef4', '#c8e6ee', '#eef8fa', '#d8eef4', '#9ad8e8'), 'jelly', (0.4, 0.5),
                   4, 0.3, 6, 0, (1, 3), ['sting_touch', 'drift'], False, 'warm', 1.6, True),
    'lions_mane': S('jelly', dict(D=20, Hb=7, tentacle=40, fringe=16), ('#c86a2a', '#e08a3a', '#f2c08a', '#c86a2a', '#f2d8a8'), 'jelly', (1.2, 1.2),
                    10, 0.1, 4, 0, (1, 2), ['sting_touch', 'drift'], False, anim=3.0, translucent=True),
    'sea_snake': S('eel', dict(L=22, H=2, W=2, segments=6, head=0.14, fin_ridge=False), ('#1a1a1a', '#e8c84a', '#f2d86a', '#1a1a1a', '#e8c84a'), 'bars', (0.3, 0.2),
                   8, 0.9, 5, 1, (1, 2), ['venom_touch', 'breathes_air'], False, 'warm', 1.2),
    'king_crab': S('crab', dict(L=14, W=16, H=6, leg=14, claw=7), ('#8a2a1e', '#b8402a', '#e8b89a', '#a8382a', '#f2d0b8'), 'speckle', (1.0, 0.5),
                   16, 0.5, 3, 1, (1, 3), ['walker', 'scavenger'], False, anim=1.2),
    'crown_of_thorns': S('starfish', dict(R=12, arms=14, arm_w=2, spines=True), ('#5a2a6a', '#8a3a8a', '#c87ac8', '#6a2a7a', '#e85a3a'), 'speckle', (0.8, 0.2),
                         8, 0.1, 2, 0, (1, 3), ['walker', 'venom_touch'], False, 'warm', 3.0),
    'cleaner_shrimp': S('shrimp', dict(L=10, W=3, H=3, antenna=1.2), ('#d82a2a', '#f2e8e0', '#ffffff', '#d82a2a', '#ffffff'), 'bars', (0.3, 0.2),
                        2, 0.8, 0, 0, (2, 4), ['walker', 'curious'], True, 'warm', 0.8),
    'turbot': S('ray', dict(L=22, W=18, H=3), ('#6a5e48', '#8a7c60', '#e8e2d0', '#6a5e48', '#3a3226'), 'mottle', (1.0, 0.2), 12, 0.6, 2, 1, (1, 1),
                ['ambush', 'bury', 'camouflage'], True, anim=1.4),
    'red_mullet': S('fish', dict(L=12, H=4, W=3, head=0.32, sway=12), ('#c84a3a', '#e87a5a', '#f2d8c8', '#d86a4a', '#f2c84a'), 'scales', (0.4, 0.3),
                    4, 1.0, 0, 0, (3, 8), ['sand'], True, anim=0.6),
    'krill': S('shrimp', dict(L=4, W=1, H=1, segments=3, antenna=0.6), ('#e8826a', '#f2a88a', '#f8d0c0', '#e8826a', '#8ef4ff'), 'none', (0.15, 0.15),
               1, 1.0, 0, 0, (20, 40), ['glow'], True, anim=0.4, translucent=True),
    'bristlemouth': S('fish', dict(L=6, H=2, W=1, head=0.35, sway=16), ('#2a2a30', '#3e3e46', '#6a6a72', '#3a3a42', '#7ef0ff'), 'photophores', (0.2, 0.15),
                      1, 1.0, 0, 0, (12, 30), ['migrate', 'glow'], True, anim=0.5),
    'barreleye': S('fish', dict(L=12, H=4, W=3, head=0.4, head_h=1.1, eye=1, sway=8), ('#3a3a42', '#5a5a66', '#8a8a96', '#4a4a54', '#4af08a'), 'none', (0.4, 0.3),
                   4, 0.5, 0, 0, (1, 1), ['curious'], True, anim=1.2),
    'opah': S('fish', dict(L=40, H=28, W=6, tail='lunate', head=0.3, dorsal_h=0.8, sway=6), ('#3a5a8a', '#c84a4a', '#e8a8a0', '#d83a3a', '#f2f2f2'), 'speckle', (1.4, 1.2),
              26, 1.0, 0, 0, (1, 1), [], False, anim=1.0),
    'oarfish': S('eel', dict(L=200, H=14, W=3, segments=12, head=0.06, fin_ridge=True, taper=0.5), ('#c8ccd2', '#e0e4e8', '#f2f4f6', '#d83a3a', '#e85a5a'), 'speckle', (2.0, 1.0),
                 40, 0.3, 0, 0, (1, 1), ['drift'], False, anim=3.0),
    'sixgill_shark': S('shark', dict(L=80, H=16, W=14), ('#3e3a36', '#56504a', '#9a9088', '#4a4440', '#4af0a0'), 'none', (2.0, 1.0),
                       70, 0.8, 10, 2, (1, 1), ['bite', 'scavenger', 'smell_blood'], False, anim=1.8),
    'goblin_shark': S('shark', dict(L=64, H=11, W=9), ('#d8a8a8', '#e8bcbc', '#f2d8d8', '#d8a0a0', '#c87a7a'), 'none', (1.8, 0.8),
                      40, 0.7, 9, 2, (1, 1), ['bite', 'ambush'], False, anim=1.6),
    'cookiecutter': S('shark', dict(L=10, H=3, W=3), ('#5a4a3a', '#7a6a52', '#b8a890', '#6a5a44', '#7ef0ff'), 'photophores_belly', (0.3, 0.2),
                      4, 1.1, 3, 3, (2, 6), ['bite', 'glow', 'migrate'], False, anim=0.8),
    'megamouth': S('shark', dict(L=110, H=24, W=22), ('#3a3e44', '#585e66', '#d8dce0', '#4a4e56', '#e8ecef'), 'none', (3.0, 1.4),
                   90, 0.5, 0, 0, (1, 1), ['migrate'], False, anim=3.0),
    'atolla': S('jelly', dict(D=10, Hb=4, tentacle=6, fringe=20), ('#7a1424', '#a82a3a', '#d85a6a', '#7a1424', '#5af0ff'), 'jelly', (0.6, 0.4),
                4, 0.2, 2, 0, (1, 3), ['sting_touch', 'drift', 'glow'], False, anim=2.4, translucent=True),
    'viperfish': S('fish', dict(L=14, H=4, W=2, head=0.3, sway=10), ('#1a2a30', '#2e4650', '#6a8a96', '#24363e', '#7ef0ff'), 'photophores', (0.4, 0.3),
                   6, 0.9, 4, 2, (1, 1), ['bite', 'ambush', 'glow'], False, anim=1.0),
    'chimaera': S('fish', dict(L=30, H=8, W=6, tail='rat', head=0.3, pectoral=0.35, sway=8), ('#6a6e74', '#9aa0a8', '#d8dce0', '#7a8088', '#e8ecf0'), 'lateral_line', (0.9, 0.5),
                  14, 0.6, 2, 0, (1, 2), ['venom_touch'], False, anim=1.4),
    'vomit_shrimp': S('shrimp', dict(L=8, W=2, H=3), ('#a81e2a', '#c83a3a', '#e86a6a', '#a81e2a', '#7ef0ff'), 'none', (0.25, 0.2),
                      2, 0.9, 0, 0, (3, 8), ['glow_cloud', 'glow'], True, anim=0.6),
    'pelican_eel': S('eel', dict(L=40, H=3, W=3, segments=8, head=0.2, fin_ridge=False), ('#141414', '#24201e', '#3a3430', '#1e1a18', '#ff6a8a'), 'none', (0.6, 0.4),
                     8, 0.6, 3, 1, (1, 1), ['bite', 'ambush', 'glow'], False, anim=1.6),
    'black_swallower': S('fish', dict(L=10, H=5, W=3, head=0.3, sway=10), ('#1a1614', '#2a2420', '#4a3e38', '#221c18', '#3a3430'), 'none', (0.3, 0.25),
                         4, 0.7, 3, 2, (1, 1), ['bite', 'ambush'], False, anim=1.0),
    'fangtooth': S('fish', dict(L=10, H=6, W=4, head=0.45, head_h=1.1, sway=8), ('#2a1e1a', '#3e2e28', '#5a463e', '#322620', '#c8b8a8'), 'none', (0.35, 0.3),
                   6, 0.6, 4, 2, (1, 2), ['bite', 'ambush'], False, anim=1.0),
    'dragonfish': S('eel', dict(L=22, H=3, W=2, segments=6, head=0.18, fin_ridge=True), ('#0e0e12', '#1a1a22', '#2a2a36', '#14141c', '#ff4a6a'), 'none', (0.4, 0.2),
                    6, 0.8, 4, 2, (1, 1), ['bite', 'ambush', 'glow', 'lure'], False, anim=1.2),
    'colossal_squid': S('squid', dict(L=120, W=40, H=32, arms=8, arm=0.5, tentacles=True), ('#7a1e1e', '#a83030', '#e8b8a8', '#a83030', '#5af0ff'), 'flash', (3.0, 2.0),
                        120, 0.8, 10, 2, (1, 1), ['bite', 'ink'], False, anim=2.0),
    'greenland_shark': S('shark', dict(L=110, H=22, W=20), ('#4a4a46', '#5e5e5a', '#8a8a84', '#545450', '#c8e8f0'), 'speckle', (3.0, 1.2),
                         100, 0.3, 8, 1, (1, 1), ['bite', 'scavenger'], False, anim=4.0),
    'headless_chicken': S('sea_pig', dict(L=10, W=5, H=6), ('#d84a5a', '#e86a7a', '#f29aa8', '#d84a5a', '#ffffff'), 'none', (0.4, 0.4),
                          4, 0.3, 0, 0, (1, 3), ['drift', 'translucent_skin', 'glow'], True, anim=1.6, translucent=True),
    'glowing_octopus': S('dumbo', dict(S=7), ('#d8a8b8', '#e8c0cc', '#f2d8e0', '#e8c0cc', '#7ef0ff'), 'none', (0.4, 0.4),
                         6, 0.5, 0, 0, (1, 1), ['glow', 'curious'], True, anim=2.0, translucent=True),
    'bigfin_squid': S('squid', dict(L=20, W=8, H=6, arms=10, arm=2.0, tentacles=False), ('#e8c8b8', '#f2d8cc', '#faeae2', '#e8c8b8', '#ffffff'), 'none', (0.6, 0.6),
                      14, 0.3, 2, 0, (1, 1), ['drift', 'sting_touch'], False, anim=3.0, translucent=True),
    'tripod_fish': S('fish', dict(L=14, H=3, W=3, head=0.3, sway=6), ('#6a6e74', '#8a8e96', '#c8ccd2', '#7a7e86', '#e8ecf0'), 'none', (0.4, 0.6),
                     6, 0.5, 0, 0, (1, 2), ['ambush', 'home'], True, anim=1.6),
    'brisingid': S('starfish', dict(R=12, arms=12, arm_w=1, raised=True, thin=True, disc=4), ('#e86a3a', '#f28a5a', '#fac8a8', '#e86a3a', '#ffd8b8'), 'none', (0.8, 0.4),
                   4, 0.0, 0, 0, (1, 3), ['sessile', 'retract'], False, anim=3.0),
    'brittle_star': S('starfish', dict(R=10, arms=5, arm_w=1, thin=True, disc=3), ('#8a6a5a', '#a8887a', '#d8c8b8', '#8a6a5a', '#e8d8c8'), 'none', (0.6, 0.15),
                      3, 0.4, 0, 0, (3, 8), ['walker', 'scavenger'], True, anim=1.0),
    'lizardfish': S('fish', dict(L=28, H=5, W=4, head=0.32, head_w=0.9, sway=8), ('#4a4640', '#6a6458', '#a8a090', '#5a5448', '#d8d0c0'), 'scales', (0.8, 0.35),
                    12, 0.8, 5, 2, (1, 1), ['bite', 'ambush'], False, anim=1.0),
    'supergiant_amphipod': S('shrimp', dict(L=12, W=4, H=4, antenna=0.4), ('#e8e0d8', '#f2ece6', '#faf6f2', '#e8e0d8', '#ffffff'), 'none', (0.35, 0.3),
                             4, 0.6, 0, 0, (2, 6), ['scavenger', 'walker'], True, anim=0.8, translucent=True),
    'cusk_eel': S('eel', dict(L=28, H=5, W=4, segments=6, head=0.2, fin_ridge=True), ('#e8d8d0', '#f2e6e0', '#faf2ee', '#e8d8d0', '#ffffff'), 'none', (0.6, 0.3),
                  10, 0.5, 0, 0, (1, 2), ['scavenger', 'pressure_fragile'], True, anim=1.4, translucent=True),
    'hadal_amphipod': S('shrimp', dict(L=6, W=2, H=2, antenna=0.4), ('#f2e8dc', '#faf2ea', '#ffffff', '#f2e8dc', '#ffffff'), 'none', (0.2, 0.2),
                        2, 0.7, 0, 0, (6, 16), ['scavenger', 'walker'], True, anim=0.6),
    'scaly_foot_snail': S('snail', dict(L=6, H=5), ('#2a2a2e', '#3e3e44', '#5a5a62', '#1a1a1e', '#c8a84a'), 'scales', (0.3, 0.3),
                          6, 0.1, 0, 0, (3, 8), ['walker', 'vent', 'curl'], True, anim=3.0),
    'vent_shrimp': S('shrimp', dict(L=7, W=2, H=2), ('#e8e0d0', '#f2ece0', '#faf6ee', '#e8e0d0', '#f2c84a'), 'none', (0.25, 0.2),
                     2, 0.8, 0, 0, (8, 20), ['vent', 'walker'], True, anim=0.6),
    'pompeii_worm': S('tube_worms', dict(H=10, tubes=5), ('#a8a098', '#c8c0b8', '#e8e2dc', '#d8b8a8', '#e8a8a8'), 'tube', (0.5, 0.8),
                      4, 0.0, 0, 0, (2, 4), ['sessile', 'retract', 'vent'], False, anim=2.0),
    'yeti_crab': S('crab', dict(L=10, W=8, H=5, leg=9, claw=5, hairy=True), ('#f2ece4', '#faf6f0', '#ffffff', '#f2ece4', '#e8d8c0'), 'none', (0.6, 0.4),
                   8, 0.4, 0, 0, (2, 6), ['walker', 'vent', 'scavenger'], False, anim=1.4),
    'ice_worm': S('eel', dict(L=8, H=2, W=2, segments=4, head=0.2, fin_ridge=False), ('#e8a8b8', '#f2c0cc', '#fad8e0', '#e8a8b8', '#ffffff'), 'none', (0.2, 0.15),
                  2, 0.2, 0, 0, (2, 6), ['walker', 'vent'], True, anim=1.6),
    'zombie_worm': S('tube_worms', dict(H=6, tubes=8), ('#d84a4a', '#e86a6a', '#f29a9a', '#c83a3a', '#ff8a8a'), 'tube', (0.4, 0.4),
                     2, 0.0, 0, 0, (3, 8), ['sessile', 'retract'], False, anim=2.0),
    'coelacanth': S('fish', dict(L=60, H=14, W=10, tail='round', head=0.26, pectoral=0.3, sway=6), ('#2a3a5a', '#3e5476', '#8a9ab0', '#34486a', '#e8ecef'), 'speckle', (1.6, 0.8),
                    30, 0.5, 0, 0, (1, 1), ['home'], False, anim=1.8),
    'remipede': S('shrimp', dict(L=8, W=2, H=1, segments=6, antenna=0.5), ('#f2ece4', '#faf6f0', '#ffffff', '#f2ece4', '#ffffff'), 'none', (0.25, 0.15),
                  2, 0.7, 1, 0, (1, 3), ['venom_touch'], False, anim=0.8, translucent=True),
    'lumivore': S('fish', dict(L=48, H=14, W=8, tail='round', head=0.4, head_h=1.2, sway=6), ('#0a0a10', '#14141e', '#22222e', '#101018', '#ff8a2a'), 'none', (1.4, 0.8),
                  40, 0.7, 8, 2, (1, 1), ['bite', 'ambush', 'curious'], False, anim=1.6),
    'barojelly': S('jelly', dict(D=16, Hb=10, tentacle=20, fringe=10, gonads=True), ('#4a2a8a', '#6a4ab0', '#a88ae8', '#4a2a8a', '#8ef4ff'), 'jelly', (0.9, 0.9),
                   10, 0.2, 4, 0, (1, 2), ['sting_touch', 'drift', 'glow'], False, anim=2.6, translucent=True),
    'echo_shoal': S('fish', dict(L=8, H=3, W=2, tail='fork', sway=16), ('#2a4a6a', '#5a8ab0', '#c8e0f0', '#3a6a90', '#7ef0ff'), 'photophores', (0.25, 0.2),
                    2, 1.3, 0, 0, (15, 30), ['glow', 'migrate'], True, anim=0.5),
    'ferric_eel': S('eel', dict(L=40, H=5, W=5, segments=8, head=0.16), ('#5a3a2a', '#8a5a3a', '#b87a4a', '#6a4430', '#e8a84a'), 'speckle', (0.8, 0.4),
                    22, 0.9, 6, 2, (1, 2), ['bite'], False, anim=1.2),
    'crystal_crab': S('crab', dict(L=12, W=14, H=6, leg=12, claw=6, crystals=True), ('#6a4a8a', '#9a6ac8', '#d8b8f2', '#8a5ab8', '#e8d8ff'), 'none', (0.8, 0.5),
                      20, 0.4, 4, 1, (1, 2), ['walker', 'vent', 'glow'], False, anim=1.4),
    'umbra_ray': S('ray', dict(L=80, W=140, H=8), ('#08080c', '#101016', '#1e1e26', '#0c0c12', '#5a4af0'), 'none', (4.0, 0.6), 80, 0.6, 8, 2, (1, 1),
                   ['ambush', 'bury', 'bite'], False, anim=3.4),
    'watcher': S('fish', dict(L=10, H=8, W=8, tail='round', head=0.5, eye=3, sway=4), ('#2a1e2a', '#3e2e3e', '#5a465a', '#342634', '#f2e84a'), 'none', (0.4, 0.4),
                 6, 0.3, 0, 0, (1, 1), ['glow', 'curious', 'home'], False, anim=2.0, glow_eyes=True),
    'boneweaver': S('crab', dict(L=14, W=12, H=6, leg=14, claw=5), ('#d8d0c0', '#e8e2d6', '#f2eee6', '#c8bea8', '#ffffff'), 'plates', (0.8, 0.5),
                    18, 0.5, 3, 1, (1, 2), ['walker', 'scavenger'], False, anim=1.2),
    'thermocline_wraith': S('jelly', dict(D=40, Hb=12, tentacle=60, fringe=24), ('#c8d8e8', '#d8e6f2', '#eef6fa', '#c8d8e8', '#8ef4ff'), 'jelly', (2.0, 2.0),
                            30, 0.15, 3, 0, (1, 1), ['drift', 'glow', 'sting_touch'], False, anim=4.0, translucent=True),
    'methane_beetle': S('isopod', dict(L=8, W=5, H=3), ('#4a3a2a', '#6a5440', '#8a7258', '#5a4632', '#f2c84a'), 'plates', (0.4, 0.25),
                        6, 0.5, 0, 0, (2, 5), ['walker', 'scavenger', 'curl', 'vent'], False, anim=1.0),
    'amberlight_cuttle': S('squid', dict(L=12, W=6, H=4, skirt=True, arms=8, arm=0.18, tentacles=True), ('#8a5a1e', '#c8862a', '#f2c86a', '#c8862a', '#ffb84a'), 'flash', (0.45, 0.3),
                           10, 1.0, 1, 0, (1, 3), ['ink', 'flash', 'glow'], True, anim=1.0),
    'reef_warden': S('fish', dict(L=50, H=16, W=10, tail='round', head=0.3, sway=8), ('#1e5a5a', '#2a8a7a', '#d8f2e8', '#2a7a6a', '#f2d24a'), 'scales', (1.4, 0.9),
                     40, 0.9, 7, 1, (1, 1), ['bite', 'home'], False, 'warm', 1.4),
    'wreckling': S('crab', dict(L=8, W=7, H=5, leg=7, claw=4, shell_on_back=True), ('#a86a3a', '#c8864a', '#e8c8a0', '#b8763e', '#6a5a4a'), 'none', (0.4, 0.4),
                   6, 0.5, 0, 0, (1, 3), ['walker', 'thief', 'curl'], False, anim=1.2),
    'storm_eel': S('eel', dict(L=36, H=4, W=4, segments=8, head=0.16), ('#1a2a4a', '#2a4a7a', '#8ab0e8', '#2a4a7a', '#8ef4ff'), 'bands_glow', (0.6, 0.3),
                   16, 1.1, 5, 2, (1, 2), ['shock', 'glow'], False, anim=1.0),
}

EN = {
    'bluefish': 'Bluefish', 'swordfish': 'Swordfish', 'sailfish': 'Sailfish', 'sunfish': 'Ocean Sunfish', 'manta_ray': 'Giant Manta Ray',
    'whale_shark': 'Whale Shark', 'tiger_shark': 'Tiger Shark', 'blue_whale': 'Blue Whale', 'dugong': 'Dugong', 'leatherback': 'Leatherback Sea Turtle',
    'barracuda': 'Great Barracuda', 'stonefish': 'Stonefish', 'electric_ray': 'Marbled Electric Ray', 'box_jelly': 'Box Jellyfish',
    'lions_mane': "Lion's Mane Jellyfish", 'sea_snake': 'Yellow-bellied Sea Snake', 'king_crab': 'Red King Crab', 'crown_of_thorns': 'Crown-of-thorns Starfish',
    'cleaner_shrimp': 'Cleaner Shrimp', 'turbot': 'Turbot', 'red_mullet': 'Red Mullet', 'krill': 'Antarctic Krill', 'bristlemouth': 'Bristlemouth',
    'barreleye': 'Barreleye', 'opah': 'Opah', 'oarfish': 'Giant Oarfish', 'sixgill_shark': 'Bluntnose Sixgill Shark', 'goblin_shark': 'Goblin Shark',
    'cookiecutter': 'Cookiecutter Shark', 'megamouth': 'Megamouth Shark', 'atolla': 'Atolla Jellyfish', 'viperfish': 'Viperfish',
    'chimaera': 'Rabbit Fish (Chimaera)', 'vomit_shrimp': 'Light-vomiting Shrimp', 'pelican_eel': 'Pelican Eel', 'black_swallower': 'Black Swallower',
    'fangtooth': 'Fangtooth', 'dragonfish': 'Black Dragonfish', 'colossal_squid': 'Colossal Squid', 'greenland_shark': 'Greenland Shark',
    'headless_chicken': 'Headless Chicken Monster', 'glowing_octopus': 'Glowing Sucker Octopus', 'bigfin_squid': 'Bigfin Squid',
    'tripod_fish': 'Tripod Fish', 'brisingid': 'Brisingid Sea Star', 'brittle_star': 'Brittle Stars', 'lizardfish': 'Abyssal Lizardfish',
    'supergiant_amphipod': 'Supergiant Amphipod', 'cusk_eel': 'Hadal Cusk Eel', 'hadal_amphipod': 'Hadal Amphipod', 'scaly_foot_snail': 'Scaly-foot Snail',
    'vent_shrimp': 'Vent Shrimp', 'pompeii_worm': 'Pompeii Worms', 'yeti_crab': 'Yeti Crab', 'ice_worm': 'Ice Worm', 'zombie_worm': 'Bone-eating Worms',
    'coelacanth': 'Coelacanth', 'remipede': 'Remipede', 'lumivore': 'Lumivore', 'barojelly': 'Barojelly', 'echo_shoal': 'Echo Shoal',
    'ferric_eel': 'Ferric Eel', 'crystal_crab': 'Crystal Crab', 'umbra_ray': 'Umbra Ray', 'watcher': 'Lantern Watcher', 'boneweaver': 'Boneweaver',
    'thermocline_wraith': 'Thermocline Wraith', 'methane_beetle': 'Methane Beetle', 'amberlight_cuttle': 'Amberlight Cuttle', 'reef_warden': 'Reef Warden',
    'wreckling': 'Wreckling', 'storm_eel': 'Storm Eel',
}

LOOT = {
    'crustacean': [('minecraft:bone_meal', 0, 2)],
    'iron': [('minecraft:iron_nugget', 2, 6)],
    'crystal': [('minecraft:amethyst_shard', 1, 3)],
    'bone': [('minecraft:bone', 1, 4)],
    'whale': [('fts_deepwaters:fish_steak', 6, 12)],
}
LOOT_OF = {
    'bluefish': 'fish', 'swordfish': 'big_fish', 'sailfish': 'big_fish', 'sunfish': 'big_fish', 'manta_ray': 'none', 'whale_shark': 'none',
    'tiger_shark': 'shark', 'blue_whale': 'none', 'dugong': 'none', 'leatherback': 'none', 'barracuda': 'fish', 'stonefish': 'fish',
    'electric_ray': 'fish', 'box_jelly': 'jelly', 'lions_mane': 'jelly', 'sea_snake': 'none', 'king_crab': 'crustacean', 'crown_of_thorns': 'none',
    'cleaner_shrimp': 'none', 'turbot': 'fish', 'red_mullet': 'small_fish', 'krill': 'none', 'bristlemouth': 'small_fish', 'barreleye': 'small_fish',
    'opah': 'big_fish', 'oarfish': 'big_fish', 'sixgill_shark': 'shark', 'goblin_shark': 'shark', 'cookiecutter': 'small_fish', 'megamouth': 'shark',
    'atolla': 'jelly', 'viperfish': 'small_fish', 'chimaera': 'fish', 'vomit_shrimp': 'crustacean', 'pelican_eel': 'fish', 'black_swallower': 'small_fish',
    'fangtooth': 'small_fish', 'dragonfish': 'small_fish', 'colossal_squid': 'glow_cephalopod', 'greenland_shark': 'shark', 'headless_chicken': 'none',
    'glowing_octopus': 'glow_cephalopod', 'bigfin_squid': 'cephalopod', 'tripod_fish': 'small_fish', 'brisingid': 'none', 'brittle_star': 'none',
    'lizardfish': 'fish', 'supergiant_amphipod': 'crustacean', 'cusk_eel': 'fish', 'hadal_amphipod': 'none', 'scaly_foot_snail': 'iron',
    'vent_shrimp': 'none', 'pompeii_worm': 'none', 'yeti_crab': 'crustacean', 'ice_worm': 'none', 'zombie_worm': 'none', 'coelacanth': 'big_fish',
    'remipede': 'none', 'lumivore': 'big_fish', 'barojelly': 'jelly', 'echo_shoal': 'small_fish', 'ferric_eel': 'iron', 'crystal_crab': 'crystal',
    'umbra_ray': 'big_fish', 'watcher': 'small_fish', 'boneweaver': 'bone', 'thermocline_wraith': 'jelly', 'methane_beetle': 'crustacean',
    'amberlight_cuttle': 'glow_cephalopod', 'reef_warden': 'big_fish', 'wreckling': 'crustacean', 'storm_eel': 'fish',
}
# How common: shoals and floor-crawlers often, the great and the strange seldom.
WEIGHT = {
    'krill': 30, 'bristlemouth': 30, 'echo_shoal': 20, 'red_mullet': 16, 'brittle_star': 14, 'hadal_amphipod': 14, 'vent_shrimp': 14,
    'bluefish': 10, 'supergiant_amphipod': 10, 'cleaner_shrimp': 8, 'atolla': 8, 'vomit_shrimp': 10, 'scaly_foot_snail': 10, 'pompeii_worm': 10,
    'zombie_worm': 8, 'ice_worm': 8, 'methane_beetle': 8, 'king_crab': 6, 'yeti_crab': 8, 'turbot': 6, 'barracuda': 6, 'viperfish': 6, 'dragonfish': 5,
    'fangtooth': 6, 'black_swallower': 5, 'lizardfish': 5, 'chimaera': 5, 'tripod_fish': 6, 'brisingid': 6, 'crown_of_thorns': 5, 'stonefish': 4,
    'electric_ray': 4, 'box_jelly': 4, 'lions_mane': 4, 'sea_snake': 4, 'barreleye': 3, 'headless_chicken': 5, 'glowing_octopus': 3,
    'amberlight_cuttle': 5, 'wreckling': 5, 'boneweaver': 3, 'crystal_crab': 3, 'watcher': 3, 'storm_eel': 3, 'ferric_eel': 3, 'cusk_eel': 4,
    'opah': 3, 'swordfish': 3, 'sailfish': 3, 'sunfish': 2, 'leatherback': 2, 'dugong': 2, 'tiger_shark': 2, 'sixgill_shark': 2, 'goblin_shark': 1,
    'cookiecutter': 4, 'oarfish': 1, 'megamouth': 1, 'manta_ray': 2, 'whale_shark': 1, 'blue_whale': 1, 'greenland_shark': 1, 'colossal_squid': 1,
    'bigfin_squid': 1, 'umbra_ray': 1, 'lumivore': 1, 'barojelly': 2, 'thermocline_wraith': 1, 'reef_warden': 1, 'coelacanth': 1, 'remipede': 3,
}


def install(c):
    """Adds this batch to creatures.py's tables."""
    global wave, pulse, whole
    wave, pulse, whole = c.wave, c.pulse, c.whole
    c.PLANS.update({'crab': crab, 'shrimp': shrimp, 'starfish': starfish, 'snail': snail})
    c.FIRST.update(REST)
    c.EN.update(EN)
    c.LOOT.update(LOOT)
    c.LOOT_OF.update(LOOT_OF)
    c.WEIGHT.update(WEIGHT)
    c.EXTRAS.update(ADDITIONS)
