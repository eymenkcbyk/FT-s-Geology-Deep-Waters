"""The mythic creatures' things: weapons, earplugs and trophies (icons, models, recipes, names), the harpoon's texture,
the plugged-ears icon, the siren's song and the advancements.

    python3 tools/bosses.py
Icons are drawn from shapes: each is a set of pixels with a shading rule, outlined in a dark edge, so they read like
the game's own.
"""
import json
import math
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'fts_deepwaters')
D = os.path.join(RES, 'data', 'fts_deepwaters')


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


class Icon:
    """A 16x16 canvas: shapes are painted in order, then everything gets a one-pixel dark outline."""

    def __init__(self, size=16):
        self.n = size
        self.px = {}

    def put(self, x, y, colour):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.px[(x, y)] = hexrgb(colour) if isinstance(colour, str) else colour

    def shape(self, inside, shade):
        """inside(x, y) -> bool over pixel centres; shade(x, y) -> colour."""
        for y in range(self.n):
            for x in range(self.n):
                if inside(x + 0.5, y + 0.5):
                    self.put(x, y, shade(x + 0.5, y + 0.5))

    def segment(self, a, b, r, shade):
        ax, ay = a
        bx, by = b
        dx, dy = bx - ax, by - ay
        L2 = dx * dx + dy * dy

        def inside(x, y):
            t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / L2))
            return math.hypot(x - ax - t * dx, y - ay - t * dy) <= r
        self.shape(inside, shade)

    def image(self, outline='#141414'):
        img = Image.new('RGBA', (self.n, self.n), (0, 0, 0, 0))
        edge = hexrgb(outline)
        for (x, y) in list(self.px):
            for ex, ey in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + ex, y + ey)
                if q not in self.px and 0 <= q[0] < self.n and 0 <= q[1] < self.n:
                    img.putpixel(q, edge + (255,))
        for (x, y), c in self.px.items():
            img.putpixel((x, y), tuple(c) + (255,))
        return img


def ramp(colours, t):
    """A colour along a list of shades, t from 0 (dark) to 1 (light)."""
    t = max(0.0, min(0.999, t))
    return colours[int(t * len(colours))]


def lit(colours, cx, cy, r):
    """Shading for a round thing lit from the upper left."""
    return lambda x, y: ramp(colours, 0.9 - (math.hypot(x - (cx - r * 0.4), y - (cy - r * 0.4)) / (r * 1.6)))


STEEL = ['#4e545c', '#6e757e', '#8a929b', '#a7aeb6', '#d0d5da']
YELLOW = ['#8a6418', '#b8902a', '#e8c14f', '#f6dc7c']


def harpoon_gun():
    i = Icon()
    i.segment((3.5, 12.5), (13.5, 2.5), 1.2, lambda x, y: ramp(STEEL, 0.75 - (x - y) * 0.0 + (0.2 if x + y < 16 else -0.1)))  # barrel
    i.segment((3.0, 13.0), (9.0, 7.0), 2.1, lambda x, y: ramp(YELLOW, 0.4 + (16 - x - y) * 0.06))                              # air chamber
    i.segment((5.0, 11.0), (4.0, 15.0), 1.3, lambda x, y: '#2b2f35')                                                          # grip
    i.segment((7.5, 11.0), (7.0, 12.5), 0.6, lambda x, y: '#6e757e')                                                          # trigger
    i.put(13, 2, '#d0d5da')
    i.put(14, 1, '#d0d5da')
    for k in (5, 7):
        i.put(k, 15 - k - 2, '#c83a2a')
    return i.image()


def harpoon():
    i = Icon()
    i.segment((2.0, 14.0), (11.5, 4.5), 0.75, lambda x, y: ramp(STEEL, 0.55 + (y - x) * 0.01))
    i.shape(lambda x, y: x - y > 6.5 and x + y < 18.5 and x < 15.5 and y > 0.5, lambda x, y: ramp(STEEL, 0.6 + (14 - x) * 0.05))  # head
    i.put(9, 4, '#a7aeb6')
    i.put(11, 7, '#a7aeb6')                                                                                                    # barbs
    i.put(1, 14, '#c83a2a')
    i.put(2, 15, '#c83a2a')
    return i.image()


def torpedo():
    i = Icon()
    i.segment((3.5, 12.5), (12.0, 4.0), 2.6, lambda x, y: ramp(['#2f3338', '#454b52', '#5d646c', '#7a828b'], 0.7 - (x - y + 16) * 0.0 + (0.25 if y < 16 - x - 1 else -0.2)))
    i.shape(lambda x, y: math.hypot(x - 12.6, y - 3.4) < 2.2, lambda x, y: '#c8382c' if x + y < 15.5 else '#9a2a22')            # warhead
    i.segment((2.0, 11.0), (1.0, 10.0), 0.9, lambda x, y: '#8a929b')
    i.segment((5.0, 14.0), (6.0, 15.0), 0.9, lambda x, y: '#8a929b')                                                          # fins
    i.put(1, 14, '#e8c14f')
    i.put(2, 13, '#b8902a')
    for k in range(5, 10):
        i.put(k, 15 - k - 1 + 0, '#e8c14f') if k == 7 else None
    return i.image()


def earplugs():
    i = Icon()
    wax = ['#9a6a18', '#c8962a', '#e8c25a', '#f6e09a']
    for cx, cy in ((5.5, 9.5), (10.5, 6.5)):
        i.shape(lambda x, y, cx=cx, cy=cy: ((x - cx) / 2.6) ** 2 + ((y - cy) / 3.4) ** 2 < 1, lit(wax, cx, cy, 3))
    i.put(4, 7, '#fff6d0')
    i.put(9, 4, '#fff6d0')
    return i.image('#5a3a10')


def kraken_beak():
    i = Icon()
    dark = ['#120c14', '#24182a', '#3a2842', '#5a4466']

    def inside(x, y):
        upper = (x - 9) ** 2 / 36 + (y - 9) ** 2 / 30 < 1 and y < 9.5 + (x - 4) * 0.2 and x > 3
        lower = (x - 8) ** 2 / 16 + (y - 10) ** 2 / 9 < 1 and y >= 9.5
        hook = math.hypot(x - 3.5, y - 9.5) < 1.4
        return upper or lower or hook
    i.shape(inside, lambda x, y: ramp(dark, 0.95 - math.hypot(x - 6, y - 5) / 9))
    i.put(9, 5, '#8a6ca0')
    i.put(10, 5, '#8a6ca0')
    return i.image('#050307')


def megalodon_tooth():
    i = Icon()
    enamel = ['#a89a80', '#cfc4aa', '#ebe4d0', '#fbf8ee']

    def inside(x, y):
        w = (y - 1.5) / 11.0 * 6.0
        return 1.5 < y < 12.5 and abs(x - 8) < w or 12.5 <= y < 15 and abs(x - 8) < 5.5 - (y - 12.5) * 0.4
    i.shape(inside, lambda x, y: ('#6a5440' if y >= 12.5 else ramp(enamel, 0.85 - (x - 8) * 0.12 - y * 0.015)))
    for y in range(4, 12, 2):
        w = int((y - 1.5) / 11.0 * 6.0)
        i.put(8 - w - 1, y, '#ebe4d0')
        i.put(8 + w, y, '#cfc4aa')
    return i.image('#2a2016')


def leviathan_scale():
    i = Icon()
    body = ['#0a141e', '#12222e', '#1c3444', '#2a4a5e']

    def inside(x, y):
        return ((x - 8) / 6.5) ** 2 + ((y - 7) / 6.5) ** 2 < 1 and y < 13 or abs(x - 8) < 13.5 - y and 7 <= y < 14.5
    i.shape(inside, lambda x, y: ramp(body, 0.8 - math.hypot(x - 6, y - 5) / 10))
    for a in range(0, 360, 12):
        r = 5.6
        x, y = 8 + math.cos(math.radians(a)) * r, 7.5 + math.sin(math.radians(a)) * r * 1.05
        if (int(x), int(y)) in i.px:
            i.put(int(x), int(y), '#4ae8e0' if a % 24 == 0 else '#2ab8c0')
    for y in range(3, 12):
        i.put(8, y, '#1c3444')
    return i.image('#04080c')


def charybdis_pearl():
    i = Icon()
    pearl = ['#9a8aa0', '#c8bcd0', '#e8e0ee', '#f8f4fc', '#ffffff']
    i.shape(lambda x, y: math.hypot(x - 8, y - 8) < 6.2, lit(pearl, 8, 8, 6))
    for a in range(0, 360, 30):
        x, y = 8 + math.cos(math.radians(a)) * 4.2, 8 + math.sin(math.radians(a)) * 4.2
        if a in (150, 180, 210):
            i.put(int(x), int(y), '#b8e0f0')
    i.put(5, 5, '#ffffff')
    i.put(6, 5, '#ffffff')
    i.put(5, 6, '#ffffff')
    return i.image('#3a3040')


def storm_scale():
    i = Icon()
    green = ['#123a24', '#1e5a36', '#2e7a48', '#4a9a5c']

    def inside(x, y):
        return ((x - 8) / 6.5) ** 2 + ((y - 7) / 6.5) ** 2 < 1 and y < 13 or abs(x - 8) < 13.5 - y and 7 <= y < 14.5
    i.shape(inside, lambda x, y: ramp(green, 0.85 - math.hypot(x - 6, y - 5) / 10))
    bolt = [(9, 2), (8, 3), (8, 4), (7, 5), (7, 6), (8, 6), (9, 6), (9, 7), (8, 8), (8, 9), (7, 10), (7, 11)]
    for x, y in bolt:
        i.put(x, y, '#f6e04a')
    i.put(10, 2, '#fff6a0')
    return i.image('#08180e')


def siren_shell():
    i = Icon()
    pink = ['#8a4a5a', '#c06a7a', '#e898a4', '#f8c8cc', '#fff0ea']

    def inside(x, y):
        body = ((x - 7) / 6) ** 2 + ((y - 8) / 5) ** 2 < 1
        spire = abs(x - 11.5) < (y - 1.5) * 0.45 and 1.5 < y < 8
        lip = ((x - 5) / 4) ** 2 + ((y - 12) / 2.6) ** 2 < 1
        return body or spire or lip

    def shade(x, y):
        ang = math.atan2(y - 8, x - 8)
        band = (math.hypot(x - 8, y - 8) + ang * 1.2) % 3 < 1
        return ramp(pink, 0.8 - math.hypot(x - 5, y - 5) / 12 - (0.18 if band else 0))
    i.shape(inside, shade)
    i.put(4, 12, '#fff0ea')
    i.put(5, 12, '#f8c8cc')
    return i.image('#3a1a22')


def crawler_mandible():
    i = Icon()
    bone = ['#7a7060', '#a89c84', '#cfc4a8', '#ece4cc']

    def inside(x, y):
        r = math.hypot(x - 13, y - 13)
        ang = math.atan2(y - 13, x - 13)
        return 6.5 < r < 10.5 - (ang + math.pi) * 0.9 and -math.pi < ang < -math.pi / 2 + 0.2
    i.shape(inside, lambda x, y: ramp(bone, 0.9 - (x + y) / 30))
    i.shape(lambda x, y: math.hypot(x - 12.5, y - 12.5) < 2.4, lambda x, y: '#5a5040')
    for x, y in ((6, 9), (7, 7), (9, 6)):
        i.put(x, y, '#ece4cc')
    return i.image('#201c14')


ICONS = {
    'harpoon_gun': harpoon_gun, 'harpoon': harpoon, 'torpedo': torpedo, 'earplugs': earplugs,
    'kraken_beak': kraken_beak, 'megalodon_tooth': megalodon_tooth, 'leviathan_scale': leviathan_scale,
    'charybdis_pearl': charybdis_pearl, 'storm_scale': storm_scale, 'siren_shell': siren_shell, 'crawler_mandible': crawler_mandible,
}


def harpoon_entity():
    """The arrow layout: a 16-long shaft along rows 0-4 and a cross of the head in 5-9, 32 wide."""
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for x in range(16):
        c = hexrgb('#c83a2a') if x < 2 else hexrgb(STEEL[3] if x < 11 else STEEL[4])
        img.putpixel((x, 2), c + (255,))
        if x >= 11:
            img.putpixel((x, 1), hexrgb(STEEL[2]) + (255,))
            img.putpixel((x, 3), hexrgb(STEEL[2]) + (255,))
        if x in (11, 12):
            img.putpixel((x, 0), hexrgb(STEEL[1]) + (255,))
            img.putpixel((x, 4), hexrgb(STEEL[1]) + (255,))
    for y in range(5, 10):
        for x in range(5):
            if abs(x - 2) + abs(y - 7) <= 2:
                img.putpixel((x, y), hexrgb(STEEL[2] if (x, y) != (2, 7) else STEEL[4]) + (255,))
    return img


def effect_icon():
    """Plugged ears: an ear with a dab of wax, on the 18x18 effect canvas."""
    i = Icon(18)
    skin = ['#a8705a', '#c88a6e', '#e0a888', '#f0c4a4']
    i.shape(lambda x, y: ((x - 9) / 5.2) ** 2 + ((y - 9) / 7.2) ** 2 < 1, lit(skin, 9, 9, 6))
    i.shape(lambda x, y: ((x - 9.5) / 2.4) ** 2 + ((y - 9) / 3.4) ** 2 < 1, lambda x, y: '#a8705a')
    i.shape(lambda x, y: math.hypot(x - 9.5, y - 9.5) < 1.8, lambda x, y: '#e8c25a' if x + y < 19 else '#c8962a')
    return i.image('#4a2a1a')


# ---------------------------------------------------------------- the siren's song

RATE = 44100


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(n * attack), int(n * release)
    e[:a] = np.linspace(0, 1, a)
    e[n - r:] = np.linspace(1, 0, r)
    return e


def siren_song(seed):
    """A wordless voice: a slow, falling minor line on a breathy vowel, with the cave's echo behind it."""
    rng = np.random.default_rng(seed)
    notes = [69, 72, 76, 74, 72, 71, 69, 64] if seed % 2 else [76, 74, 72, 69, 71, 72, 69, 68]
    out = []
    for k, m in enumerate(notes):
        dur = 0.55 if k < len(notes) - 1 else 1.4
        n = int(RATE * dur)
        t = np.arange(n) / RATE
        f = 440 * 2 ** ((m - 69) / 12) * (1 + 0.006 * np.sin(2 * np.pi * 5.2 * t))
        ph = 2 * np.pi * np.cumsum(f) / RATE
        # Formants of an open "a": strong 2nd-4th harmonics over the fundamental.
        tone = np.sin(ph) + 0.55 * np.sin(2 * ph) + 0.4 * np.sin(3 * ph) + 0.25 * np.sin(4 * ph) + 0.08 * np.sin(6 * ph)
        tone += rng.normal(0, 0.05, n)
        out.append(tone * env(n, 0.25, 0.35))
    x = np.concatenate(out)
    y = x.copy()
    for d, g in ((0.11, 0.45), (0.23, 0.3), (0.41, 0.2), (0.67, 0.12)):
        s = int(RATE * d)
        y[s:] += g * x[:-s]
    return y


def write_ogg(path, x):
    x = x / (np.max(np.abs(x)) + 1e-9) * 0.8
    pcm = (x * 32767).astype(np.int16)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, 'a.wav')
        with wave.open(wav, 'wb') as f:
            f.setnchannels(1)
            f.setsampwidth(2)
            f.setframerate(RATE)
            f.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4', path], check=True)


# ---------------------------------------------------------------- data

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def shaped(pattern, key, result, count=1):
    return {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
            'key': {k: ({'tag': v[1:]} if v.startswith('#') else {'item': v}) for k, v in key.items()}, 'result': {'item': 'fts_deepwaters:' + result, 'count': count}}


def recipes():
    R = lambda name, r: w(os.path.join(D, 'recipes', name + '.json'), r)  # noqa: E731
    R('harpoon_gun', shaped(['  I', 'CPI', 'GC '], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot', 'P': 'minecraft:piston', 'G': 'minecraft:stick'}, 'harpoon_gun'))
    R('harpoon', shaped(['  N', ' I ', 'I  '], {'N': 'minecraft:iron_nugget', 'I': 'minecraft:iron_ingot'}, 'harpoon', 4))
    R('torpedo', shaped([' T ', 'ICI', 'IRI'], {'T': 'minecraft:tnt', 'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot', 'R': 'minecraft:redstone'}, 'torpedo', 2))
    R('earplugs', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:honeycomb'}, {'item': 'minecraft:string'}],
                   'result': {'item': 'fts_deepwaters:earplugs', 'count': 4}})
    # What the trophies are good for.
    # The beak's horn makes torpedo casings: one beak, one charge, a batch of eight.
    R('kraken_torpedoes', {'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'ingredients': [{'item': 'fts_deepwaters:kraken_beak'}, {'item': 'minecraft:tnt'},
                                                                                                          {'item': 'minecraft:iron_ingot'}, {'item': 'minecraft:iron_ingot'}],
                           'result': {'item': 'fts_deepwaters:torpedo', 'count': 8}})
    R('megalodon_harpoon', shaped([' T ', ' H ', ' H '], {'T': 'fts_deepwaters:megalodon_tooth', 'H': 'fts_deepwaters:harpoon'}, 'harpoon', 16))
    # The scale charges a trident the player already has: it calls lightning and comes back to the hand.
    R('storm_trident', {'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'ingredients': [{'item': 'fts_deepwaters:storm_scale'}, {'item': 'minecraft:trident'}],
                        'result': {'item': 'minecraft:trident', 'nbt': '{Enchantments:[{id:"minecraft:channeling",lvl:1s},{id:"minecraft:loyalty",lvl:3s}]}'}})
    R('charybdis_heart', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'fts_deepwaters:charybdis_pearl'}],
                          'result': {'item': 'minecraft:heart_of_the_sea', 'count': 2}})
    R('siren_earplugs', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'fts_deepwaters:siren_shell'}, {'item': 'minecraft:honeycomb'}],
                         'result': {'item': 'fts_deepwaters:earplugs', 'count': 16}})
    R('crawler_plate', shaped(['PMP'], {'P': 'fts_deepwaters:pressure_plate', 'M': 'fts_deepwaters:crawler_mandible'}, 'deep_pressure_plate', 3))


BOSSES = ['kraken', 'megalodon', 'leviathan', 'charybdis', 'sea_serpent', 'siren', 'trench_crawler']
TROPHY = {'kraken': 'kraken_beak', 'megalodon': 'megalodon_tooth', 'leviathan': 'leviathan_scale', 'charybdis': 'charybdis_pearl',
          'sea_serpent': 'storm_scale', 'siren': 'siren_shell', 'trench_crawler': 'crawler_mandible'}


def advancements():
    base = os.path.join(D, 'advancements', 'bosses')
    w(os.path.join(base, 'root.json'), {
        'display': {'icon': {'item': 'fts_deepwaters:harpoon_gun'}, 'title': {'translate': 'advancements.fts_deepwaters.bosses.root.title'},
                    'description': {'translate': 'advancements.fts_deepwaters.bosses.root.description'},
                    'background': 'minecraft:textures/block/prismarine_bricks.png', 'show_toast': False, 'announce_to_chat': False},
        'criteria': {'gun': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ['fts_deepwaters:harpoon_gun']}]}},
                     'torpedo': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ['fts_deepwaters:torpedo']}]}}},
        'requirements': [['gun', 'torpedo']]})
    for b in BOSSES:
        w(os.path.join(base, b + '.json'), {
            'parent': 'fts_deepwaters:bosses/root',
            'display': {'icon': {'item': 'fts_deepwaters:' + TROPHY[b]}, 'title': {'translate': f'advancements.fts_deepwaters.bosses.{b}.title'},
                        'description': {'translate': f'advancements.fts_deepwaters.bosses.{b}.description'},
                        'frame': 'goal' if b == 'trench_crawler' else 'challenge', 'hidden': False},
            'criteria': {'killed': {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [
                {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': 'fts_deepwaters:' + b}}]}}},
            'rewards': {'experience': 250 if b != 'trench_crawler' else 100}})
    w(os.path.join(base, 'all.json'), {
        'parent': 'fts_deepwaters:bosses/leviathan',
        'display': {'icon': {'item': 'minecraft:heart_of_the_sea'}, 'title': {'translate': 'advancements.fts_deepwaters.bosses.all.title'},
                    'description': {'translate': 'advancements.fts_deepwaters.bosses.all.description'}, 'frame': 'challenge'},
        'criteria': {b: {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [
            {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': 'fts_deepwaters:' + b}}]}} for b in BOSSES},
        'requirements': [[b] for b in BOSSES], 'rewards': {'experience': 1000}})


NAMES = {
    'en_us': {
        'item.fts_deepwaters.harpoon_gun': 'Harpoon Gun', 'item.fts_deepwaters.harpoon_gun.desc': 'Pneumatic speargun. Fires harpoons, hits hardest under water.',
        'item.fts_deepwaters.harpoon': 'Harpoon', 'item.fts_deepwaters.harpoon.desc': 'Barbed steel. Bites through a leviathan\'s scales.',
        'item.fts_deepwaters.torpedo': 'Torpedo', 'item.fts_deepwaters.torpedo.desc': 'Carry it aboard a submarine and fire from the bow tube (T).',
        'item.fts_deepwaters.earplugs': 'Wax Earplugs', 'item.fts_deepwaters.earplugs.desc': 'Use: ten minutes deaf to a siren\'s song.',
        'item.fts_deepwaters.kraken_beak': 'Kraken Beak', 'item.fts_deepwaters.kraken_beak.desc': 'Hard as horn. Combined with a conduit, it makes more.',
        'item.fts_deepwaters.megalodon_tooth': 'Megalodon Tooth', 'item.fts_deepwaters.megalodon_tooth.desc': 'Serrated, a hand long. Tips a whole bundle of harpoons.',
        'item.fts_deepwaters.leviathan_scale': 'Leviathan Scale', 'item.fts_deepwaters.leviathan_scale.desc': 'A hull plate no forge can match: +3000 m depth rating.',
        'item.fts_deepwaters.charybdis_pearl': 'Charybdis Pearl', 'item.fts_deepwaters.charybdis_pearl.desc': 'Grown in a whirlpool\'s throat. Breaks into hearts of the sea.',
        'item.fts_deepwaters.storm_scale': 'Storm Scale', 'item.fts_deepwaters.storm_scale.desc': 'Still crackles. The heart of a new trident.',
        'item.fts_deepwaters.siren_shell': 'Siren\'s Shell', 'item.fts_deepwaters.siren_shell.desc': 'Hums when held to the ear. Makes a great many earplugs.',
        'item.fts_deepwaters.crawler_mandible': 'Crawler Mandible', 'item.fts_deepwaters.crawler_mandible.desc': 'Pressure-proof chitin: reinforces hull plates.',
        'entity.fts_deepwaters.harpoon': 'Harpoon', 'entity.fts_deepwaters.torpedo': 'Torpedo',
        'effect.fts_deepwaters.plugged_ears': 'Plugged Ears', 'key.fts_deepwaters.torpedo': 'Fire torpedo',
        'subtitles.fts_deepwaters.siren.song': 'Siren sings',
        'boss.fts_deepwaters.kraken.omen': 'The water darkens under the hull...',
        'boss.fts_deepwaters.megalodon.omen': 'A shadow, far too large, circles below.',
        'boss.fts_deepwaters.leviathan.omen': 'The hull hums. Something answered the ping.',
        'boss.fts_deepwaters.charybdis.omen': 'The sea begins to turn.',
        'boss.fts_deepwaters.sea_serpent.omen': 'Lightning shows a long neck rising.',
        'boss.fts_deepwaters.siren.omen': 'A voice in the cave, singing...',
        'boss.fts_deepwaters.trench_crawler.omen': 'The trench wall moves.',
        'advancements.fts_deepwaters.bosses.root.title': 'Here Be Monsters', 'advancements.fts_deepwaters.bosses.root.description': 'Arm yourself for the deep: a harpoon gun or a torpedo',
        'advancements.fts_deepwaters.bosses.kraken.title': 'Release the Kraken', 'advancements.fts_deepwaters.bosses.kraken.description': 'Kill the kraken',
        'advancements.fts_deepwaters.bosses.megalodon.title': 'Bigger Boat', 'advancements.fts_deepwaters.bosses.megalodon.description': 'Kill a megalodon',
        'advancements.fts_deepwaters.bosses.leviathan.title': 'Out of the Abyss', 'advancements.fts_deepwaters.bosses.leviathan.description': 'Kill the leviathan of the trenches',
        'advancements.fts_deepwaters.bosses.charybdis.title': 'Between Scylla and...', 'advancements.fts_deepwaters.bosses.charybdis.description': 'Kill Charybdis, the whirlpool',
        'advancements.fts_deepwaters.bosses.sea_serpent.title': 'Storm Rider', 'advancements.fts_deepwaters.bosses.sea_serpent.description': 'Kill a sea serpent',
        'advancements.fts_deepwaters.bosses.siren.title': 'Wax and Rope', 'advancements.fts_deepwaters.bosses.siren.description': 'Kill a siren',
        'advancements.fts_deepwaters.bosses.trench_crawler.title': 'Let Sleeping Things Lie', 'advancements.fts_deepwaters.bosses.trench_crawler.description': 'Kill a trench crawler',
        'advancements.fts_deepwaters.bosses.all.title': 'Master of the Seven Seas', 'advancements.fts_deepwaters.bosses.all.description': 'Kill every mythic creature of the sea',
    },
    'tr_tr': {
        'item.fts_deepwaters.harpoon_gun': 'Zıpkın Tüfeği', 'item.fts_deepwaters.harpoon_gun.desc': 'Pnömatik zıpkın tüfeği. Zıpkın atar, su altında en sert vurur.',
        'item.fts_deepwaters.harpoon': 'Zıpkın', 'item.fts_deepwaters.harpoon.desc': 'Dikenli çelik. Leviathan\'ın pullarını deler.',
        'item.fts_deepwaters.torpedo': 'Torpido', 'item.fts_deepwaters.torpedo.desc': 'Denizaltıda taşı, baş tüpünden ateşle (T).',
        'item.fts_deepwaters.earplugs': 'Balmumu Kulak Tıkacı', 'item.fts_deepwaters.earplugs.desc': 'Kullan: on dakika boyunca siren şarkısını duymazsın.',
        'item.fts_deepwaters.kraken_beak': 'Kraken Gagası', 'item.fts_deepwaters.kraken_beak.desc': 'Boynuz gibi sert. Bir kanalcıkla birleşince çoğaltır.',
        'item.fts_deepwaters.megalodon_tooth': 'Megalodon Dişi', 'item.fts_deepwaters.megalodon_tooth.desc': 'Testereli, bir karış boyunda. Bir deste zıpkına uç olur.',
        'item.fts_deepwaters.leviathan_scale': 'Leviathan Pulu', 'item.fts_deepwaters.leviathan_scale.desc': 'Hiçbir ocağın dövemeyeceği gövde plakası: +3000 m derinlik.',
        'item.fts_deepwaters.charybdis_pearl': 'Karybdis İncisi', 'item.fts_deepwaters.charybdis_pearl.desc': 'Bir girdabın boğazında büyüdü. Deniz kalplerine ayrılır.',
        'item.fts_deepwaters.storm_scale': 'Fırtına Pulu', 'item.fts_deepwaters.storm_scale.desc': 'Hâlâ çıtırdıyor. Yeni bir üç dişlinin kalbi.',
        'item.fts_deepwaters.siren_shell': 'Siren Kabuğu', 'item.fts_deepwaters.siren_shell.desc': 'Kulağa tutunca uğulduyor. Bolca kulak tıkacı yapar.',
        'item.fts_deepwaters.crawler_mandible': 'Sürüngen Çenesi', 'item.fts_deepwaters.crawler_mandible.desc': 'Basınca dayanıklı kitin: gövde plakalarını güçlendirir.',
        'entity.fts_deepwaters.harpoon': 'Zıpkın', 'entity.fts_deepwaters.torpedo': 'Torpido',
        'effect.fts_deepwaters.plugged_ears': 'Tıkalı Kulaklar', 'key.fts_deepwaters.torpedo': 'Torpido ateşle',
        'subtitles.fts_deepwaters.siren.song': 'Siren şarkı söylüyor',
        'boss.fts_deepwaters.kraken.omen': 'Teknenin altında su kararıyor...',
        'boss.fts_deepwaters.megalodon.omen': 'Aşağıda, fazlasıyla büyük bir gölge dönüyor.',
        'boss.fts_deepwaters.leviathan.omen': 'Gövde uğulduyor. Ping\'e bir şey cevap verdi.',
        'boss.fts_deepwaters.charybdis.omen': 'Deniz dönmeye başlıyor.',
        'boss.fts_deepwaters.sea_serpent.omen': 'Şimşek, yükselen uzun bir boynu aydınlatıyor.',
        'boss.fts_deepwaters.siren.omen': 'Mağarada bir ses, şarkı söylüyor...',
        'boss.fts_deepwaters.trench_crawler.omen': 'Hendeğin duvarı kıpırdıyor.',
        'advancements.fts_deepwaters.bosses.root.title': 'Burada Canavarlar Var', 'advancements.fts_deepwaters.bosses.root.description': 'Derinlik için silahlan: bir zıpkın tüfeği ya da torpido',
        'advancements.fts_deepwaters.bosses.kraken.title': 'Kraken\'i Salın', 'advancements.fts_deepwaters.bosses.kraken.description': 'Kraken\'i öldür',
        'advancements.fts_deepwaters.bosses.megalodon.title': 'Daha Büyük Bir Tekne', 'advancements.fts_deepwaters.bosses.megalodon.description': 'Bir megalodon öldür',
        'advancements.fts_deepwaters.bosses.leviathan.title': 'Dipsizden Gelen', 'advancements.fts_deepwaters.bosses.leviathan.description': 'Hendeğin leviathan\'ını öldür',
        'advancements.fts_deepwaters.bosses.charybdis.title': 'Skylla ile Arada', 'advancements.fts_deepwaters.bosses.charybdis.description': 'Girdap Karybdis\'i öldür',
        'advancements.fts_deepwaters.bosses.sea_serpent.title': 'Fırtına Binicisi', 'advancements.fts_deepwaters.bosses.sea_serpent.description': 'Bir deniz yılanı öldür',
        'advancements.fts_deepwaters.bosses.siren.title': 'Balmumu ve Halat', 'advancements.fts_deepwaters.bosses.siren.description': 'Bir siren öldür',
        'advancements.fts_deepwaters.bosses.trench_crawler.title': 'Uyuyanı Uyandırma', 'advancements.fts_deepwaters.bosses.trench_crawler.description': 'Bir çukur sürüngeni öldür',
        'advancements.fts_deepwaters.bosses.all.title': 'Yedi Denizin Hakimi', 'advancements.fts_deepwaters.bosses.all.description': 'Denizin bütün efsanevi yaratıklarını öldür',
    },
}


def main():
    for name, draw in ICONS.items():
        draw().save(os.path.join(A, 'textures', 'item', name + '.png'))
        w(os.path.join(A, 'models', 'item', name + '.json'),
          {'parent': 'minecraft:item/handheld' if name in ('harpoon_gun', 'harpoon') else 'minecraft:item/generated', 'textures': {'layer0': 'fts_deepwaters:item/' + name}})
    harpoon_entity().save(os.path.join(A, 'textures', 'entity', 'harpoon.png'))
    os.makedirs(os.path.join(A, 'textures', 'mob_effect'), exist_ok=True)
    effect_icon().save(os.path.join(A, 'textures', 'mob_effect', 'plugged_ears.png'))
    for k in range(2):
        write_ogg(os.path.join(A, 'sounds', 'siren', f'song{k + 1}.ogg'), siren_song(50 + k))
    p = os.path.join(A, 'sounds.json')
    t = json.load(open(p))
    t['siren.song'] = {'subtitle': 'subtitles.fts_deepwaters.siren.song',
                       'sounds': [{'name': f'fts_deepwaters:siren/song{k + 1}', 'attenuation_distance': 40} for k in range(2)]}
    w(p, t)
    recipes()
    advancements()
    for lang, names in NAMES.items():
        p = os.path.join(A, 'lang', lang + '.json')
        t = json.load(open(p, encoding='utf-8'))
        t.update(names)
        w(p, t)
    sheet = Image.new('RGBA', (len(ICONS) * 72, 72), (14, 34, 52, 255))
    for k, name in enumerate(ICONS):
        sheet.alpha_composite(Image.open(os.path.join(A, 'textures', 'item', name + '.png')).resize((64, 64), Image.NEAREST), (k * 72 + 4, 4))
    sheet.save(os.path.join(HERE, '..', 'catalog', 'models', 'boss_items.png'))
    print('ok')


if __name__ == '__main__':
    main()
