"""Submarines, the diving bell and the hard suit: models, animations, textures, icons, recipes and names.

In the manner of Immersive Aircraft: riveted brass and copper, bands of dark wood, round glass, lamps that glow.
    python3 tools/vehicles.py
"""
import json
import math
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from creatures import Model, faces, rgb, mix, vnoise, hash3  # noqa: E402
from gear_textures import icon, paint, uv_faces, rect  # noqa: E402

RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'fts_deepwaters')
D = os.path.join(RES, 'data', 'fts_deepwaters')

MATERIALS = {
    'brass': ('#8a6524', '#b5893b', '#d6aa55', '#efcf86'),
    'copper': ('#7a3a20', '#a85530', '#c8703f', '#e09060'),
    'verdigris': ('#2f6a5c', '#3f8a78', '#5aa891', '#7cc4ad'),
    'wood': ('#3a2414', '#4e321c', '#634127', '#74502f'),
    'dark': ('#1c1e22', '#26292e', '#30343a', '#3a3f46'),
    'paint': ('#b8902a', '#d6a92e', '#ebc043', '#f5d66b'),
    'white': ('#b8bcc0', '#cdd1d4', '#dfe2e4', '#eef0f1'),
    'red': ('#7a1e1a', '#9a2a22', '#b8382c', '#d04a3a'),
}


def box(m, bone, cx, cy, cz, w, h, d, mat, **kw):
    return m.box(bone, cx, cy, cz, w, h, d, mat, **kw)


def propeller(m, parent, x, y, z, r=4):
    m.bone('propeller', parent, (x, y, z))
    box(m, 'propeller', x, y, z + 1, 3, 3, 2, 'copper')
    for k in range(3):
        m.cube('propeller', (x - 1, y, z + 1.5), (2, r, 1), 'brass', rotation=(0, 0, k * 120), pivot=(x, y, z + 1.5))
    m.loop('run', 'propeller', 'rotation', [0, 0, 'query.anim_time * 900'])
    m.loop('idle', 'propeller', 'rotation', [0, 0, 'query.anim_time * 40'])


def explorer(m):
    m.bone('root')
    m.bone('body', 'root', (0, 12, 0))
    box(m, 'body', 0, 12, 0, 20, 20, 22, 'brass')
    box(m, 'body', 0, 12, -4, 21, 21, 2, 'wood')
    box(m, 'body', 0, 12, 7, 21, 21, 2, 'wood')
    box(m, 'body', 0, 12, -13, 18, 18, 4, 'copper')
    box(m, 'body', 0, 12, -17, 16, 16, 4, 'glass')
    box(m, 'body', 0, 12, -20, 12, 12, 2, 'glass')
    box(m, 'body', 0, 12, -22, 7, 7, 2, 'glass')
    box(m, 'body', 0, 12, 13, 16, 16, 4, 'brass')
    box(m, 'body', 0, 12, 17, 11, 11, 4, 'brass')
    box(m, 'body', 0, 12, 20, 6, 6, 2, 'copper')
    box(m, 'body', 0, 24.5, -1, 8, 5, 10, 'brass')
    box(m, 'body', 0, 27.5, -1, 6, 1, 6, 'copper')
    box(m, 'body', 0, 30, 2, 1, 5, 1, 'dark')
    box(m, 'body', 0, 32, 1.5, 1, 1, 2, 'dark')
    for sx in (1, -1):
        box(m, 'body', sx * 6, 1, 0, 2, 2, 26, 'dark')
        box(m, 'body', sx * 6, 2.5, -8, 1, 2, 1, 'dark')
        box(m, 'body', sx * 6, 2.5, 8, 1, 2, 1, 'dark')
        box(m, 'body', sx * 7, 6, -14, 3, 3, 2, 'lamp')
        m.bone('plane_' + ('l' if sx > 0 else 'r'), 'body', (sx * 10, 12, -6))
        m.cube('plane_' + ('l' if sx > 0 else 'r'), (10 if sx > 0 else -17, 11.5, -9), (7, 1, 6), 'brass')
    m.bone('rudder', 'body', (0, 12, 20))
    m.cube('rudder', (-0.5, 4, 19), (1, 16, 5), 'brass')
    m.cube('rudder', (-8, 11.5, 19), (16, 1, 5), 'brass')
    propeller(m, 'rudder', 0, 12, 22, 5)
    m.loop('run', 'body', 'rotation', ['math.sin(query.anim_time * 90) * 1.5', 0, 'math.sin(query.anim_time * 60) * 1.0'])
    m.loop('idle', 'body', 'rotation', [0, 0, 'math.sin(query.anim_time * 40) * 1.2'])


def worker(m):
    m.bone('root')
    m.bone('body', 'root', (0, 16, 0))
    box(m, 'body', 0, 17, 2, 30, 22, 36, 'paint')
    box(m, 'body', 0, 17, -8, 31, 23, 2, 'dark')
    box(m, 'body', 0, 17, 10, 31, 23, 2, 'dark')
    box(m, 'body', 0, 16, -19, 22, 20, 4, 'copper')
    box(m, 'body', 0, 16, -23, 20, 18, 4, 'glass')
    box(m, 'body', 0, 16, -26, 14, 13, 2, 'glass')
    box(m, 'body', 0, 30, 4, 10, 6, 12, 'paint')
    box(m, 'body', 0, 33.5, 4, 8, 1, 8, 'copper')
    for sx in (1, -1):
        box(m, 'body', sx * 10, 3, 2, 3, 3, 40, 'dark')
        box(m, 'body', sx * 18, 12, 12, 6, 6, 10, 'brass')
        box(m, 'body', sx * 18, 12, 17.5, 4, 4, 1, 'dark')
        box(m, 'body', sx * 12, 8, -20, 3, 3, 2, 'lamp')
        box(m, 'body', sx * 13, 26, -16, 3, 3, 2, 'lamp')
        name = 'arm_' + ('l' if sx > 0 else 'r')
        m.bone(name, 'body', (sx * 8, 7, -18))
        box(m, name, sx * 8, 7, -23, 3, 3, 10, 'brass')
        m.bone(name + '_claw', name, (sx * 8, 7, -28))
        box(m, name + '_claw', sx * 8 + 1, 6, -30, 1, 4, 4, 'dark')
        box(m, name + '_claw', sx * 8 - 1, 6, -30, 1, 4, 4, 'dark')
        m.loop('idle', name, 'rotation', ['math.sin(query.anim_time * 30) * 4', 0, 0])
        m.loop('run', name, 'rotation', ['math.sin(query.anim_time * 30) * 4', 0, 0])
    box(m, 'body', 0, 5, -14, 18, 4, 10, 'dark')
    m.bone('stern', 'body', (0, 17, 20))
    box(m, 'stern', 0, 17, 21, 16, 14, 2, 'copper')
    propeller(m, 'stern', 0, 17, 22, 6)


def bathyscaphe(m):
    m.bone('root')
    m.bone('body', 'root', (0, 30, 0))
    box(m, 'body', 0, 38, 0, 24, 18, 52, 'paint')
    box(m, 'body', 0, 38, -29, 18, 14, 6, 'paint')
    box(m, 'body', 0, 38, -33, 10, 8, 2, 'dark')
    box(m, 'body', 0, 38, 29, 18, 14, 6, 'paint')
    box(m, 'body', 0, 38, 33, 10, 8, 2, 'dark')
    for z in (-14, 0, 14):
        box(m, 'body', 0, 38, z, 25, 19, 2, 'dark')
    box(m, 'body', 0, 50, -6, 8, 7, 12, 'white')
    box(m, 'body', 0, 54, -6, 6, 1, 8, 'red')
    for sx in (1, -1):
        box(m, 'body', sx * 10, 26, 16, 6, 6, 6, 'dark')
        box(m, 'body', sx * 10, 26, -16, 6, 6, 6, 'dark')
    box(m, 'body', 0, 26, 0, 4, 6, 4, 'dark')
    box(m, 'body', 0, 13, 0, 18, 18, 18, 'white')
    box(m, 'body', 0, 13, 0, 21, 12, 12, 'white')
    box(m, 'body', 0, 13, 0, 12, 21, 12, 'white')
    box(m, 'body', 0, 13, 0, 12, 12, 21, 'white')
    box(m, 'body', 0, 14, -10.5, 4, 4, 1, 'glass')
    box(m, 'body', 6, 8, -8, 3, 3, 2, 'lamp')
    box(m, 'body', -6, 8, -8, 3, 3, 2, 'lamp')
    m.bone('stern', 'body', (0, 38, 34))
    propeller(m, 'stern', 7, 33, 33, 4)
    m.loop('run', 'body', 'rotation', ['math.sin(query.anim_time * 50) * 1', 0, 0])
    m.loop('idle', 'body', 'rotation', [0, 0, 'math.sin(query.anim_time * 30) * 1'])


def bell(m):
    m.bone('root')
    m.bone('bell', 'root', (0, 30, 0))
    box(m, 'bell', 0, 29, 0, 12, 4, 12, 'brass')
    box(m, 'bell', 0, 23, 0, 18, 8, 18, 'brass')
    box(m, 'bell', 0, 15, 0, 22, 8, 22, 'brass')
    box(m, 'bell', 0, 9, 0, 26, 4, 26, 'copper')
    box(m, 'bell', 0, 32, 0, 2, 3, 2, 'dark')
    for sx in (1, -1):
        box(m, 'bell', sx * 11.5, 17, 0, 1, 4, 4, 'glass')
        box(m, 'bell', 0, 17, sx * 11.5, 4, 4, 1, 'glass')
    box(m, 'bell', 0, 6, 0, 20, 2, 6, 'wood')
    box(m, 'bell', 0, 24, 0, 19, 2, 19, 'wood')
    m.loop('idle', 'bell', 'rotation', ['math.sin(query.anim_time * 40) * 2', 0, 'math.sin(query.anim_time * 31) * 2'])


VEHICLES = {'explorer_submarine': explorer, 'work_submarine': worker, 'bathyscaphe': bathyscaphe, 'diving_bell': bell}


def painter(m):
    seed = sum(map(ord, m.ident))

    def colour(mat, x, y, z, face, i, j, fw, fh):
        if mat == 'glass':
            edge = i == 0 or j == 0 or i == fw - 1 or j == fh - 1
            c = rgb('#9fd8f0') if not edge else rgb('#5a8aa8')
            if (i + j) % 7 == 0 and not edge:
                c = rgb('#e6f8ff')
            return c, 150 if not edge else 230
        if mat == 'lamp':
            return rgb('#fff2b8'), 255
        pal = [rgb(c) for c in MATERIALS[mat]]
        # Broad, soft patches of tone: worn metal, not speckle.
        v = vnoise(x, y, z, 5.0, seed) * 0.75 + vnoise(x, y, z, 1.6, seed + 3) * 0.25
        c = mix(pal[1], pal[2], (v - 0.3) / 0.4)
        if v > 0.72:
            c = mix(c, pal[3], 0.5)
        if v < 0.28:
            c = mix(c, pal[0], 0.5)
        if mat == 'wood' and int(y if face in ('east', 'west', 'north', 'south') else z) % 3 == 0:
            c = mix(c, (0, 0, 0), 0.25)
        border = i == 0 or j == 0 or i == fw - 1 or j == fh - 1
        if mat in ('brass', 'copper', 'paint', 'white', 'red'):
            if border:
                c = mix(c, (30, 20, 10), 0.25)
            elif (i % 3 == 1 and (j == 1 or j == fh - 2) or j % 3 == 1 and (i == 1 or i == fw - 2)) and fw > 4 and fh > 4:
                c = mix(c, pal[3], 0.6)
        if face == 'down':
            c = mix(c, (0, 0, 0), 0.25)
        return c, 255

    return colour


def paint_model(m):
    img = Image.new('RGBA', (m.tw, m.th), (0, 0, 0, 0))
    glow = Image.new('RGBA', (m.tw, m.th), (0, 0, 0, 0))
    colour = painter(m)
    for c in m.cubes:
        for name, x0, y0, fw, fh, point in faces(c):
            for j in range(fh):
                for i in range(fw):
                    x, y, z = point(i, j)
                    col, a = colour(c['mat'], x, y, z, name, i, j, fw, fh)
                    img.putpixel((x0 + i, y0 + j), col + (a,))
                    if c['mat'] == 'lamp':
                        glow.putpixel((x0 + i, y0 + j), col + (255,))
    return img, glow


def hard_suit_texture():
    """The suit on the humanoid armour layout, plus its helmet dome and thrusters."""
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    yellow = MATERIALS['paint']
    for u, v, w, h, d in ((16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
        for name, face in uv_faces(u, v, w, h, d).items():
            paint(img, face, yellow, 61, grain=0.15)
            x0, y0, x1, y1 = face
            if name in ('front', 'back', 'left', 'right') and (u, v) != (16, 16):
                rect(img, (x0, y0 + 5, x1, y0 + 7), '#26292e')
    f = uv_faces(16, 16, 8, 12, 4)
    x0, y0, x1, y1 = f['front']
    rect(img, (x0 + 2, y0 + 3, x1 - 2, y0 + 6), '#26292e')
    rect(img, (x0 + 3, y0 + 4, x0 + 4, y0 + 5), '#e04a3f')
    for name, face in uv_faces(0, 32, 12, 12, 12).items():
        paint(img, face, yellow, 62, grain=0.15)
        x0, y0, x1, y1 = face
        if name in ('front', 'left', 'right'):
            for cx, cy in ((x0 + 6, y0 + 5),) if name == 'front' else ((x0 + 6, y0 + 6),):
                for dx in range(-3, 3):
                    for dy in range(-3, 3):
                        if dx * dx + dy * dy <= 7:
                            img.putpixel((cx + dx, cy + dy), rgb('#8fd0ec' if dx * dx + dy * dy <= 4 else '#7a5a20') + (255,))
    for face in uv_faces(48, 32, 3, 9, 3).values():
        paint(img, face, MATERIALS['dark'], 63)
    return img


ICONS = {
    'explorer_submarine': ({'k': '#141414', 'b': '#b5893b', 'B': '#d6aa55', 'c': '#a85530', 'g': '#9fd8f0', 'd': '#26292e', 'w': '#4e321c'}, [
        "................", "................", ".......kk.......", "......kbbk......", "....kkkbbkkk....", "..kkgcbbbbwbbkk.",
        ".kgggcbBBbwbbbck", ".kgggcbbbbwbbbck", ".kgggcbbbbwbbbck", "..kkgcbbbbwbbkk.", "....kkkkkkkk.c..", "....d......d....",
        "...dddddddddd...", "................", "................", "................"]),
    'work_submarine': ({'k': '#141414', 'y': '#d6a92e', 'Y': '#ebc043', 'c': '#a85530', 'g': '#9fd8f0', 'd': '#26292e'}, [
        "................", "........kk......", ".......kyyk.....", "....kkkkyykkkk..", "...kgcyyyyyyyyk.", "..kggcyYYyyyyyk.",
        "..kggcyyyyyyyyk.", "..kggcyyyyyyyyck", "...kgcyyyyyyyyk.", "..ddkkkkkkkkkk..", ".dd..d......d...", "dd..ddddddddddd.",
        "................", "................", "................", "................"]),
    'bathyscaphe': ({'k': '#141414', 'y': '#d6a92e', 'w': '#dfe2e4', 'r': '#b8382c', 'g': '#9fd8f0', 'd': '#26292e'}, [
        "................", ".......ww.......", ".......rr.......", "..kkkkkkkkkkkk..", ".kyyyyyyyyyyyyyk", ".kyyydyyyydyyyyk",
        "..kkkkkkkkkkkk..", "....d..dd..d....", ".......dd.......", "......kwwk......", ".....kwgwwk.....", ".....kwwwwk.....",
        "......kwwk......", ".......kk.......", "................", "................"]),
    'diving_bell': ({'k': '#141414', 'b': '#b5893b', 'B': '#d6aa55', 'c': '#a85530', 'g': '#9fd8f0', 'd': '#26292e'}, [
        ".......dd.......", ".......dd.......", "......kbbk......", ".....kbBbbk.....", "....kbbbbbbk....", "....kbbgbbbk....",
        "...kbbbbbbbbk...", "...kbgbbbbgbk...", "..kbbbbbbbbbbk..", "..kbbbbbbbbbbk..", ".kccccccccccccck", ".k.............k",
        "................", "................", "................", "................"]),
    'hard_suit': ({'k': '#141414', 'y': '#d6a92e', 'Y': '#ebc043', 'g': '#9fd8f0', 'd': '#26292e'}, [
        ".....kkkkkk.....", "....kyyyyyyk....", "....kyggggyk....", "....kyggggyk....", "....kyyyyyyk....", "..kkkkyyyykkkk..",
        ".kyyddyyyyddyyk.", ".kyykyyYYyykyyk.", ".kyykyyyyyykyyk.", ".kddkyyyyyykddk.", ".kyyk.kddk.kyyk.", "....kyyk.kyyk...",
        "....kddk.kddk...", "....kyyk.kyyk...", "...kkkkk.kkkkk..", "................"]),
    'pressure_plate': ({'k': '#141414', 's': '#868d96', 'S': '#b2b8bf', 'r': '#4e555d'}, [
        "................", "................", "..kkkkkkkkkkkk..", "..kSSSSSSSSSSk..", "..kSrSSSSSSrSk..", "..kSSssssssSSk..",
        "..kSSssssssSSk..", "..kSSssssssSSk..", "..kSSssssssSSk..", "..kSrSSSSSSrSk..", "..kSSSSSSSSSSk..", "..kkkkkkkkkkkk..",
        "................", "................", "................", "................"]),
    'deep_pressure_plate': ({'k': '#141414', 's': '#3a3f46', 'S': '#5a626c', 'r': '#7cc4f0'}, [
        "................", "................", "..kkkkkkkkkkkk..", "..kSSSSSSSSSSk..", "..kSrSSSSSSrSk..", "..kSSssssssSSk..",
        "..kSSsrrrrsSSk..", "..kSSsrrrrsSSk..", "..kSSssssssSSk..", "..kSrSSSSSSrSk..", "..kSSSSSSSSSSk..", "..kkkkkkkkkkkk..",
        "................", "................", "................", "................"]),
    'electric_thruster': ({'k': '#141414', 'b': '#b5893b', 'c': '#a85530', 'd': '#26292e', 'r': '#c83a2a', 's': '#a7aeb6'}, [
        "................", "................", "....kkkkkk......", "...kccccccks....", "..kcbbbbbbckb...", "..kcbddddbckbb..",
        "..kcbdrrdbckbbb.", "..kcbddddbckbb..", "..kcbbbbbbckb...", "...kccccccks....", "....kkkkkk......", "................",
        "................", "................", "................", "................"]),
    'battery_pack': ({'k': '#141414', 'd': '#26292e', 'y': '#f2c230', 'r': '#c83a2a', 'b': '#3a5a80', 's': '#a7aeb6'}, [
        "................", "....ss....ss....", "...kkkkkkkkkk...", "...kddddddddk...", "...kdyyyyyydk...", "...kdyddddydk...",
        "...kdyyyyyydk...", "...kddddddddk...", "...kbbbbbbbbk...", "...kbbrbbbbbk...", "...kbbbbbbbbk...", "...kkkkkkkkkk...",
        "................", "................", "................", "................"]),
    'floodlight': ({'k': '#141414', 'b': '#b5893b', 'w': '#fff2b8', 'W': '#ffffff', 'd': '#26292e'}, [
        "................", "................", ".....kkkkkk.....", "....kbbbbbbk....", "...kbwwwwwwbk...", "...kbwWWwwwbk...",
        "...kbwWwwwwbk...", "...kbwwwwwwbk...", "....kbbbbbbk....", ".....kkddkk.....", ".......dd.......", "......dddd......",
        "................", "................", "................", "................"]),
    'co2_scrubber': ({'k': '#141414', 's': '#a7aeb6', 'S': '#6e757e', 'w': '#e8e4d8', 'g': '#6bd18a'}, [
        "................", ".......ss.......", ".....kkkkkk.....", ".....kssssk.....", "....kwwwwwwk....", "....kwgwwwwk....",
        "....kwwwgwwk....", "....kwwwwwwk....", "....kwgwwwwk....", "....kwwwwgwk....", "....kwwwwwwk....", ".....kSSSSk.....",
        "......kkkk......", "................", "................", "................"]),
}

NAMES = {
    'en_us': {
        'item.fts_deepwaters.explorer_submarine': 'Explorer Submarine', 'item.fts_deepwaters.explorer_submarine.desc': 'Two seats. Quick and nimble; floodlights and a sonar mount.',
        'item.fts_deepwaters.work_submarine': 'Work Submarine', 'item.fts_deepwaters.work_submarine.desc': 'Four seats, a hold and a robot arm that takes the block ahead (R).',
        'item.fts_deepwaters.bathyscaphe': 'Bathyscaphe', 'item.fts_deepwaters.bathyscaphe.desc': 'A steel sphere under a float: slow sideways, built for the bottom of a trench.',
        'entity.fts_deepwaters.explorer_submarine': 'Explorer Submarine', 'entity.fts_deepwaters.work_submarine': 'Work Submarine', 'entity.fts_deepwaters.bathyscaphe': 'Bathyscaphe',
        'item.fts_deepwaters.diving_bell': 'Diving Bell', 'item.fts_deepwaters.diving_bell.desc': 'Use on the water from a Small Ships vessel or a quay. Air to breathe at depth; the pressure is still yours.',
        'entity.fts_deepwaters.diving_bell': 'Diving Bell',
        'item.fts_deepwaters.hard_suit': 'Atmospheric Diving Suit', 'item.fts_deepwaters.hard_suit.desc': 'A suit that keeps the surface\'s pressure inside. Heavy; sinks unless the thrusters (jump) lift it.',
        'item.fts_deepwaters.pressure_plate': 'Pressure Hull Plate', 'item.fts_deepwaters.pressure_plate.desc': 'Submarine hull: +600 m.',
        'item.fts_deepwaters.deep_pressure_plate': 'Deep Pressure Hull Plate', 'item.fts_deepwaters.deep_pressure_plate.desc': 'Submarine hull: +2200 m.',
        'item.fts_deepwaters.electric_thruster': 'Electric Thruster', 'item.fts_deepwaters.electric_thruster.desc': 'Submarine drive: +35% thrust.',
        'item.fts_deepwaters.battery_pack': 'Battery Pack', 'item.fts_deepwaters.battery_pack.desc': 'Submarine battery: +120 000 FE.',
        'item.fts_deepwaters.floodlight': 'Floodlight', 'item.fts_deepwaters.floodlight.desc': 'Lights the water ahead of a submarine (L).',
        'item.fts_deepwaters.co2_scrubber': 'CO₂ Scrubber', 'item.fts_deepwaters.co2_scrubber.desc': 'Keeps a submarine\'s cabin air fit to breathe under water.',
        'block.fts_deepwaters.submarine_dock': 'Submarine Dock', 'tooltip.fts_deepwaters.sub': '%s seats · %s m, up to %s m with plates',
        'tooltip.fts_deepwaters.hard_suit': 'Rebreather: %s bar · good to %s m',
        'hud.fts_deepwaters.sub_status': 'Depth %s m / %s m · hull %s%% · battery %s%% · CO₂ %s%%', 'hud.fts_deepwaters.hull': 'Hull', 'hud.fts_deepwaters.battery': 'Battery',
        'hud.fts_deepwaters.cable': 'Cable', 'slot.fts_deepwaters.hull': 'Hull', 'slot.fts_deepwaters.motor': 'Drive', 'slot.fts_deepwaters.battery': 'Battery',
        'slot.fts_deepwaters.sonar': 'Sonar', 'slot.fts_deepwaters.lights': 'Lights', 'slot.fts_deepwaters.scrubber': 'CO₂', 'hud.fts_deepwaters.sub_depth': 'Depth %s / %s m',
        'key.categories.fts_deepwaters': "FT's Deep Waters", 'key.fts_deepwaters.descend': 'Dive (submarine, bell)', 'key.fts_deepwaters.lights': 'Floodlights',
        'key.fts_deepwaters.arm': 'Robot arm', 'key.fts_deepwaters.ping': 'Sonar ping', 'message.fts_deepwaters.hard_suit_crush': 'The suit\'s joints are giving way!',
        'message.fts_deepwaters.bell_ship': 'The bell hangs from your ship.', 'message.fts_deepwaters.bell_quay': 'The bell hangs from the quay.',
        'death.attack.fts_deepwaters.implosion': '%1$s was crushed by the deep', 'death.attack.fts_deepwaters.implosion.player': '%1$s was crushed by the deep',
    },
    'tr_tr': {
        'item.fts_deepwaters.explorer_submarine': 'Keşif Denizaltısı', 'item.fts_deepwaters.explorer_submarine.desc': 'İki kişilik. Hızlı ve çevik; projektör ve sonar yeri.',
        'item.fts_deepwaters.work_submarine': 'İşçi Denizaltı', 'item.fts_deepwaters.work_submarine.desc': 'Dört kişilik, ambarlı; öndeki bloğu alan robot kol (R).',
        'item.fts_deepwaters.bathyscaphe': 'Batiskaf', 'item.fts_deepwaters.bathyscaphe.desc': 'Şamandıra altında çelik küre: yana yavaş, hendek dibi için yapılmış.',
        'entity.fts_deepwaters.explorer_submarine': 'Keşif Denizaltısı', 'entity.fts_deepwaters.work_submarine': 'İşçi Denizaltı', 'entity.fts_deepwaters.bathyscaphe': 'Batiskaf',
        'item.fts_deepwaters.diving_bell': 'Dalış Çanı', 'item.fts_deepwaters.diving_bell.desc': 'Small Ships gemisinden ya da rıhtımdan suya kullan. Derinde nefes havası verir; basınç yine senin sorunun.',
        'entity.fts_deepwaters.diving_bell': 'Dalış Çanı',
        'item.fts_deepwaters.hard_suit': 'Atmosferik Dalış Zırhı', 'item.fts_deepwaters.hard_suit.desc': 'İçinde yüzey basıncını tutar. Ağırdır; iticiler (zıpla) kaldırmazsa batar.',
        'item.fts_deepwaters.pressure_plate': 'Basınç Gövdesi Plakası', 'item.fts_deepwaters.pressure_plate.desc': 'Denizaltı gövdesi: +600 m.',
        'item.fts_deepwaters.deep_pressure_plate': 'Derin Basınç Gövdesi Plakası', 'item.fts_deepwaters.deep_pressure_plate.desc': 'Denizaltı gövdesi: +2200 m.',
        'item.fts_deepwaters.electric_thruster': 'Elektrikli İtici', 'item.fts_deepwaters.electric_thruster.desc': 'Denizaltı tahriki: %35 daha fazla itiş.',
        'item.fts_deepwaters.battery_pack': 'Akü Paketi', 'item.fts_deepwaters.battery_pack.desc': 'Denizaltı aküsü: +120 000 FE.',
        'item.fts_deepwaters.floodlight': 'Su Altı Projektörü', 'item.fts_deepwaters.floodlight.desc': 'Denizaltının önündeki suyu aydınlatır (L).',
        'item.fts_deepwaters.co2_scrubber': 'CO₂ Temizleyici', 'item.fts_deepwaters.co2_scrubber.desc': 'Denizaltı kabininin havasını su altında solunabilir tutar.',
        'block.fts_deepwaters.submarine_dock': 'Denizaltı Rıhtımı', 'tooltip.fts_deepwaters.sub': '%s kişilik · %s m, plakalarla %s m\'ye kadar',
        'tooltip.fts_deepwaters.hard_suit': 'Geri solutucu: %s bar · %s m\'ye dayanır',
        'hud.fts_deepwaters.sub_status': 'Derinlik %s m / %s m · gövde %%%s · akü %%%s · CO₂ %%%s', 'hud.fts_deepwaters.hull': 'Gövde', 'hud.fts_deepwaters.battery': 'Akü',
        'hud.fts_deepwaters.cable': 'Halat', 'slot.fts_deepwaters.hull': 'Gövde', 'slot.fts_deepwaters.motor': 'Tahrik', 'slot.fts_deepwaters.battery': 'Akü',
        'slot.fts_deepwaters.sonar': 'Sonar', 'slot.fts_deepwaters.lights': 'Işık', 'slot.fts_deepwaters.scrubber': 'CO₂', 'hud.fts_deepwaters.sub_depth': 'Derinlik %s / %s m',
        'key.categories.fts_deepwaters': "FT's Derin Sular", 'key.fts_deepwaters.descend': 'Dal (denizaltı, çan)', 'key.fts_deepwaters.lights': 'Projektörler',
        'key.fts_deepwaters.arm': 'Robot kol', 'key.fts_deepwaters.ping': 'Sonar ping', 'message.fts_deepwaters.hard_suit_crush': 'Zırhın eklemleri dayanamıyor!',
        'message.fts_deepwaters.bell_ship': 'Çan geminden sarkıyor.', 'message.fts_deepwaters.bell_quay': 'Çan rıhtımdan sarkıyor.',
        'death.attack.fts_deepwaters.implosion': '%1$s derinliğin basıncında ezildi', 'death.attack.fts_deepwaters.implosion.player': '%1$s derinliğin basıncında ezildi',
    },
}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def shaped(pattern, key, result, count=1):
    return {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
            'key': {k: ({'tag': v[1:]} if v.startswith('#') else {'item': v}) for k, v in key.items()}, 'result': {'item': 'fts_deepwaters:' + result, 'count': count}}


def conditional(name, with_ia, without):
    """One recipe using Immersive Aircraft's parts when that mod is installed, another without it."""
    w(os.path.join(D, 'recipes', name + '.json'), {'type': 'forge:conditional', 'recipes': [
        {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'immersive_aircraft'}], 'recipe': with_ia},
        {'conditions': [{'type': 'forge:not', 'value': {'type': 'forge:mod_loaded', 'modid': 'immersive_aircraft'}}], 'recipe': without}]})


def recipes():
    R = lambda name, r: w(os.path.join(D, 'recipes', name + '.json'), r)  # noqa: E731
    R('pressure_plate', shaped(['III', 'ICI', 'III'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot'}, 'pressure_plate', 2))
    R('deep_pressure_plate', shaped(['DPD', 'PNP', 'DPD'], {'D': 'minecraft:diamond', 'P': 'fts_deepwaters:pressure_plate', 'N': 'minecraft:netherite_scrap'}, 'deep_pressure_plate', 2))
    conditional('electric_thruster', shaped([' C ', 'RER', ' P '], {'C': 'minecraft:copper_ingot', 'R': 'minecraft:redstone', 'E': 'immersive_aircraft:engine', 'P': 'immersive_aircraft:propeller'}, 'electric_thruster'),
                shaped(['ICI', 'RBR', 'ICI'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot', 'R': 'minecraft:redstone', 'B': 'minecraft:copper_block'}, 'electric_thruster'))
    R('battery_pack', shaped(['CRC', 'IBI', 'CRC'], {'C': 'minecraft:copper_ingot', 'R': 'minecraft:redstone', 'I': 'minecraft:iron_ingot', 'B': 'minecraft:redstone_block'}, 'battery_pack'))
    R('floodlight', shaped([' G ', 'GLG', ' C '], {'G': 'minecraft:glass_pane', 'L': 'minecraft:glowstone', 'C': 'minecraft:copper_ingot'}, 'floodlight'))
    R('co2_scrubber', shaped(['ICI', 'KPK', 'ICI'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:calcite', 'K': 'minecraft:charcoal', 'P': 'minecraft:paper'}, 'co2_scrubber'))
    conditional('explorer_submarine', shaped(['PGP', 'HBH', 'PEP'], {'P': 'fts_deepwaters:pressure_plate', 'G': 'minecraft:glass', 'H': 'immersive_aircraft:hull',
                                                                    'B': 'fts_deepwaters:battery_pack', 'E': 'fts_deepwaters:electric_thruster'}, 'explorer_submarine'),
                shaped(['PGP', 'CBC', 'PEP'], {'P': 'fts_deepwaters:pressure_plate', 'G': 'minecraft:glass', 'C': 'minecraft:copper_block',
                                               'B': 'fts_deepwaters:battery_pack', 'E': 'fts_deepwaters:electric_thruster'}, 'explorer_submarine'))
    conditional('work_submarine', shaped(['PGP', 'AXA', 'PEP'], {'P': 'fts_deepwaters:pressure_plate', 'G': 'minecraft:glass', 'A': 'minecraft:piston',
                                                                'X': 'fts_deepwaters:explorer_submarine', 'E': 'immersive_aircraft:industrial_gears'}, 'work_submarine'),
                shaped(['PGP', 'AXA', 'PCP'], {'P': 'fts_deepwaters:pressure_plate', 'G': 'minecraft:glass', 'A': 'minecraft:piston',
                                               'X': 'fts_deepwaters:explorer_submarine', 'C': 'minecraft:chest'}, 'work_submarine'))
    R('bathyscaphe', shaped(['BBB', 'DGD', 'DED'], {'B': 'minecraft:barrel', 'D': 'fts_deepwaters:deep_pressure_plate', 'G': 'minecraft:glass',
                                                    'E': 'fts_deepwaters:electric_thruster'}, 'bathyscaphe'))
    R('diving_bell', shaped([' L ', 'CGC', 'C C'], {'L': 'minecraft:chain', 'C': 'minecraft:copper_block', 'G': 'minecraft:glass'}, 'diving_bell'))
    R('hard_suit', shaped(['PGP', 'IRI', 'P P'], {'P': 'fts_deepwaters:pressure_plate', 'G': 'minecraft:glass', 'I': 'minecraft:iron_block',
                                                  'R': 'fts_deepwaters:co2_scrubber'}, 'hard_suit'))
    R('submarine_dock', shaped(['CRC', 'IBI', 'CIC'], {'C': 'minecraft:copper_block', 'R': 'minecraft:redstone_block', 'I': 'minecraft:iron_ingot',
                                                       'B': 'fts_deepwaters:battery_pack'}, 'submarine_dock'))


def dock():
    """The dock post: a copper bollard with a charging cable drum."""
    tex = os.path.join(A, 'textures', 'block')
    for name, mat in (('dock_side', 'copper'), ('dock_top', 'brass')):
        img = Image.new('RGBA', (16, 16))
        paint(img, (0, 0, 16, 16), MATERIALS[mat], 71 if name == 'dock_side' else 72, 0.2)
        for x in (1, 14):
            for y in range(1, 15, 3):
                img.putpixel((x, y), rgb('#2a1a10') + (255,))
        if name == 'dock_side':
            rect(img, (5, 5, 11, 11), '#26292e')
            rect(img, (7, 7, 9, 9), '#f2c230')
        img.save(os.path.join(tex, name + '.png'))
    w(os.path.join(A, 'models', 'block', 'submarine_dock.json'), {'parent': 'minecraft:block/cube_column', 'textures': {
        'side': 'fts_deepwaters:block/dock_side', 'end': 'fts_deepwaters:block/dock_top'}})
    w(os.path.join(A, 'blockstates', 'submarine_dock.json'), {'variants': {'': {'model': 'fts_deepwaters:block/submarine_dock'}}})
    w(os.path.join(A, 'models', 'item', 'submarine_dock.json'), {'parent': 'fts_deepwaters:block/submarine_dock'})
    w(os.path.join(D, 'loot_tables', 'blocks', 'submarine_dock.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'fts_deepwaters:submarine_dock'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    p = os.path.join(D, '..', 'minecraft', 'tags', 'blocks', 'mineable', 'pickaxe.json')
    t = json.load(open(p))
    if 'fts_deepwaters:submarine_dock' not in t['values']:
        t['values'].append('fts_deepwaters:submarine_dock')
    w(p, t)


def main():
    for ident, build in VEHICLES.items():
        m = Model(ident)
        build(m)
        m.pack()
        xs = [c['origin'][0] for c in m.cubes] + [c['origin'][0] + c['size'][0] for c in m.cubes]
        ys = [c['origin'][1] for c in m.cubes] + [c['origin'][1] + c['size'][1] for c in m.cubes]
        zs = [c['origin'][2] for c in m.cubes] + [c['origin'][2] + c['size'][2] for c in m.cubes]
        bounds = (round(max(max(xs) - min(xs), max(zs) - min(zs)) / 16 + 1, 1), round((max(ys) - min(ys)) / 16 + 1, 1))
        w(os.path.join(A, 'geo', 'entity', ident + '.geo.json'), m.geo(bounds))
        anim = m.animations(2.0, 4.0)
        w(os.path.join(A, 'animations', 'entity', ident + '.animation.json'), anim)
        img, glow = paint_model(m)
        img.save(os.path.join(A, 'textures', 'entity', ident + '.png'))
        glow.save(os.path.join(A, 'textures', 'entity', ident + '_glowmask.png'))
        print(ident, len(m.cubes), 'cubes', m.tw, 'x', m.th)
    hard_suit_texture().save(os.path.join(A, 'textures', 'models', 'gear', 'hard_suit.png'))
    for name, (pal, rows) in ICONS.items():
        icon(pal, rows).save(os.path.join(A, 'textures', 'item', name + '.png'))
        w(os.path.join(A, 'models', 'item', name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'fts_deepwaters:item/' + name}})
    dock()
    recipes()
    w(os.path.join(D, 'damage_type', 'implosion.json'), {'exhaustion': 0.0, 'message_id': 'fts_deepwaters.implosion', 'scaling': 'never'})
    p = os.path.join(D, '..', 'minecraft', 'tags', 'damage_type', 'bypasses_armor.json')
    t = json.load(open(p))
    if 'fts_deepwaters:implosion' not in t['values']:
        t['values'].append('fts_deepwaters:implosion')
    w(p, t)
    for lang, names in NAMES.items():
        p = os.path.join(A, 'lang', lang + '.json')
        t = json.load(open(p, encoding='utf-8'))
        t.update(names)
        w(p, t)
    print('ok')


if __name__ == '__main__':
    main()
