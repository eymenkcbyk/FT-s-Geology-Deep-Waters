"""The trailer's edit: which take or card comes when, for how long, and what depth the counter shows over it.

    python3 tools/trailer_edit.py <takes folder> <out folder>

Takes are the harness's k* recordings (run/qa/cinema.sh). Cards and the end title are drawn with tools/logo.py's mark
and Noto Sans Mono (SIL Open Font License). The score is tools/trailer_music.py, cut to these same times.
"""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

# (name, seconds, depth from, depth to, kind): kind is 'take', 'card' (a line of text) or 'end' (the title).
CUTS = [
    ('intro', 5.0, None, None, 'card:THE SEA GOES ON|BELOW THE SHELF'),
    ('k01_lighthouse', 8.0, 0, 0, 'take'),
    ('k02_dive', 7.0, 0, 40, 'take'),
    ('card_breathe', 3.0, None, None, 'card:BREATHE CAREFULLY'),
    ('k05_diver', 6.0, 40, 70, 'take'),
    ('k04_galleon', 8.0, 210, 230, 'take'),
    ('k06_twilight', 7.0, 700, 760, 'take'),
    ('card_deeper', 3.0, None, None, 'card:GO DEEPER'),
    ('k10_bathyscaphe', 8.0, 4110, 4150, 'take'),
    ('k11_abyss_life', 6.0, 4160, 4170, 'take'),
    ('k14_whale_fall', 6.0, 4420, 4430, 'take'),
    ('card_something', 3.5, None, None, 'card:SOMETHING IS|DOWN THERE'),
    ('k08_cave', 8.0, 470, 480, 'take'),
    ('k09_kraken', 7.0, 360, 380, 'take'),
    ('k12_leviathan', 8.0, 6300, 6320, 'take'),
    ('k13_trench', 6.0, 6390, 6400, 'take'),
    ('end_logo', 9.0, None, None, 'end'),
]
# What each take shows, for someone who has never heard of the mod: a lower third, bottom left, title and one line.
LOWER = {
    'k01_lighthouse': ('LIGHTHOUSE', 'Offshore skerries keep their lamps lit through the night'),
    'k02_dive': ('THE DEEP OCEAN', 'The world now goes down to Y −512, about 6,500 m of water'),
    'k05_diver': ('DIVE COMPUTER', 'Real decompression and gas mixes, read off your wrist'),
    'k04_galleon': ('GALLEON WRECK', 'Wrecks of three ages, listing and rotting on the sea floor'),
    'k06_twilight': ('TWILIGHT ZONE', 'Lanternfish, siphonophores and vampire squid glow in the dark'),
    'k10_bathyscaphe': ('BATHYSCAPHE', 'One of three submarines, each built for its own depth'),
    'k11_abyss_life': ('ABYSSAL PLAIN', '99 sea creatures, each where it really lives: here sea pigs and anglerfish'),
    'k14_whale_fall': ('WHALE FALL', 'Hagfish and boneweavers strip a whale that sank to the floor'),
    'k08_cave': ('GUARDED CAVE', 'Come close and its guardian wakes; a hoard waits at the end'),
    'k09_kraken': ('THE KRAKEN', 'One of seven mythic bosses, each with its own home and trophy'),
    'k12_leviathan': ('THE LEVIATHAN', 'A mythic boss that hunts the open deep'),
    'k13_trench': ('HADAL TRENCH', 'Past 6,000 m, the deepest place in the world, and its crawler'),
}
# Under each title card, one plain line on what it means.
CARD_LINES = {
    'intro': 'Deep Waters, an addon for FT\'s Geology, takes the ocean down to its real depth',
    'card_breathe': 'Breathing gases, pressure and decompression, modelled like real diving',
    'card_deeper': 'Submarines and diving bells to reach the abyss',
    'card_something': 'Seven mythic bosses live in the deep',
}
FADE = 0.5
W, H, FPS = 1920, 1080, 30
import tempfile
ASS_DIR = tempfile.mkdtemp(prefix='dw-trailer-')
FONT = '/usr/share/fonts/noto/NotoSansMono-Bold.ttf'
FONT_LIGHT = '/usr/share/fonts/noto/NotoSansMono-Medium.ttf'


def starts():
    """When each cut begins in the finished trailer, with crossfades taken out; and 'end' for the total."""
    out, t = {}, 0.0
    for i, (name, secs, *_rest) in enumerate(CUTS):
        out[name] = t
        t += secs - (FADE if i < len(CUTS) - 1 else 0)
    out['end'] = t
    return out


def depth_track(takes, name):
    """The depth the camera stood at in each frame of a take, as the recorder logged it: [(frame, metres)]."""
    path = os.path.join(takes, name + '.depth')
    if not os.path.exists(path):
        return []
    out = []
    for line in open(path):
        f, d = line.split()
        out.append((int(f), float(d)))
    return out


def splash(takes):
    """Seconds into the dive take when the camera goes under."""
    for f, d in depth_track(takes, 'k02_dive'):
        if d > 0.3:
            return f / FPS
    return 0.0


def stamp(t):
    h, rem = divmod(max(0.0, t), 3600)
    m, sec = divmod(rem, 60)
    return f'{int(h)}:{int(m):02d}:{sec:05.2f}'


def subtitles(name, secs, takes, path):
    """The depth counter, frame by frame from the recorder's log, and the take's caption, as ASS for libass."""
    bone, grey, blue = '&HDCE7EC&', '&HA09C96&', '&HE6AA28&'
    lines = ['[Script Info]', 'ScriptType: v4.00+', f'PlayResX: {W}', f'PlayResY: {H}', '', '[V4+ Styles]',
             'Format: Name, Fontname, Fontsize, PrimaryColour, OutlineColour, BackColour, Bold, Italic, Alignment, MarginL, MarginR, MarginV, '
             'Outline, Shadow, Spacing',
             f'Style: Label,Noto Sans Mono,24,{grey},&H000000&,&H80000000&,0,0,1,96,80,150,0,1.5,2',
             f'Style: Depth,Noto Sans Mono,46,{bone},&H000000&,&H80000000&,-1,0,1,96,80,96,0,1.5,1',
             f'Style: Title,Noto Sans,58,{bone},&H000000&,&H80000000&,-1,0,9,0,0,0,0,2,5',
             f'Style: Line,Noto Sans Medium,31,{bone},&H000000&,&H80000000&,0,0,9,0,0,0,0,1.6,0.5',
             f'Style: Bar,Noto Sans,20,{blue},&H000000&,&H00000000&,0,0,9,0,0,0,0,0,0',
             '', '[Events]', 'Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text']
    # The diver's take has its own dive computer on screen; a second depth beside it would only disagree.
    track = [] if name == 'k05_diver' else [(f, d) for f, d in depth_track(takes, name) if f / FPS < secs]
    if track:
        lines.append(f'Dialogue: 0,{stamp(0)},{stamp(secs)},Label,,0,0,0,,DEPTH')
        run_start, run_value = 0, None
        for f, d in track + [(int(secs * FPS), None)]:
            v = None if d is None else int(round(d))
            if v != run_value:
                if run_value is not None:
                    lines.append(f'Dialogue: 0,{stamp(run_start / FPS)},{stamp(f / FPS)},Depth,,0,0,0,,{run_value:,} m')
                run_start, run_value = f, v
    if name in LOWER:
        title, line = LOWER[name]
        a, b = stamp(0.8), stamp(secs - 0.5)
        x = W - 96
        # Bottom right: a short sea-blue rule, then the title sliding in from the right behind it, then the line.
        lines.append(f'Dialogue: 1,{a},{b},Bar,,0,0,0,,{{\\pos({x},{H - 190})\\fad(300,450)\\p1}}m 0 0 l 74 0 74 6 0 6{{\\p0}}')
        lines.append(f'Dialogue: 1,{a},{b},Title,,0,0,0,,{{\\move({x + 24},{H - 178},{x},{H - 178},0,450)\\fad(450,450)}}{title}')
        lines.append(f'Dialogue: 1,{stamp(1.1)},{b},Line,,0,0,0,,{{\\pos({x - 2},{H - 114})\\fad(500,450)}}{line}')
    open(path, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')


def card(text, path, sub=None):
    """A line or two of text, letterspaced, on black: the trailer's title cards."""
    from PIL import Image, ImageDraw, ImageFont
    img = Image.new('RGB', (W, H), (8, 9, 11))
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, 64)
    lines = text.split('|')
    y = H / 2 - len(lines) * 50 - (60 if sub else 0)
    for line in lines:
        widths = [d.textlength(c, font=f) for c in line]
        total = sum(widths) + 18 * (len(line) - 1)
        x = (W - total) / 2
        for c, w in zip(line, widths):
            d.text((x, y), c, font=f, fill=(241, 239, 233))
            x += w + 18
        y += 100
    # The F/T slash, small, under the words, in the sea's blue.
    d.polygon([(W / 2 + 6, y + 10), (W / 2 + 12, y + 10), (W / 2 - 2, y + 60), (W / 2 - 8, y + 60)], fill=(40, 170, 230))
    if sub:
        fs = ImageFont.truetype('/usr/share/fonts/noto/NotoSans-Medium.ttf', 34)
        d.text(((W - d.textlength(sub, font=fs)) / 2, y + 96), sub, font=fs, fill=(160, 166, 170))
    img.save(path)


def end_title(path):
    import logo
    img = logo.landscape(W, H, 'OUT NOW ON CURSEFORGE')
    from PIL import ImageDraw, ImageFont
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT_LIGHT, 30)
    s = 'AN ADDON FOR FT\'S GEOLOGY  ·  MINECRAFT 1.20.1  ·  FORGE'
    d.text(((W - d.textlength(s, font=f)) / 2, H - 110), s, font=f, fill=(150, 156, 160))
    img.save(path)


def segment(name, secs, d0, d1, kind, takes, work):
    """One cut, rendered alone to the trailer's size and rate."""
    out = os.path.join(work, name + '.mp4')
    if kind == 'take':
        src = os.path.join(takes, name + '.mp4')
        # The window is a little short of 1080, so the take is scaled up and its sides cropped; the diver's take keeps
        # its right edge, where the dive computer sits.
        x = 'iw-ow' if name == 'k05_diver' else '(iw-ow)/2'
        vf = f'scale=-2:{H},crop={W}:{H}:{x}:0,setsar=1,fps={FPS}'
        # libass is given the file through a filter argument, where the quote in "FT's" would end the string: the
        # subtitle files live in a temporary folder with a plain path.
        ass = os.path.join(ASS_DIR, name + '.ass')
        subtitles(name, secs, takes, ass)
        vf += f",subtitles=filename='{ass}':fontsdir=/usr/share/fonts/noto"
        args = ['-i', src, '-t', str(secs), '-vf', vf]
    else:
        png = os.path.join(work, name + '.png')
        if kind == 'end':
            end_title(png)
        else:
            card(kind.split(':', 1)[1], png, CARD_LINES.get(name))
        args = ['-loop', '1', '-framerate', str(FPS), '-i', png, '-t', str(secs), '-vf', f'fade=in:st=0:d=0.6,fade=out:st={secs - 0.8}:d=0.8,format=yuv420p']
    subprocess.run(['ffmpeg', '-v', 'error', '-y', *args, '-an', '-c:v', 'h264_nvenc', '-preset', 'p6', '-cq', '17', '-pix_fmt', 'yuv420p',
                    '-r', str(FPS), out], check=True)
    return out


def main(takes, outdir):
    work = os.path.join(outdir, 'work')
    os.makedirs(work, exist_ok=True)
    parts = [segment(n, s, d0, d1, k, takes, work) for (n, s, d0, d1, k) in CUTS]
    # Crossfade them in one chain.
    inputs = []
    for p in parts:
        inputs += ['-i', p]
    chain, last, t = [], '[0:v]', CUTS[0][1]
    for i in range(1, len(parts)):
        label = f'[x{i}]'
        chain.append(f'{last}[{i}:v]xfade=transition=fade:duration={FADE}:offset={t - FADE:.3f}{label}')
        last = label
        t += CUTS[i][1] - FADE
    video = os.path.join(work, 'video.mp4')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', *inputs, '-filter_complex', ';'.join(chain), '-map', last, '-c:v', 'h264_nvenc', '-preset', 'p6',
                    '-cq', '17', '-pix_fmt', 'yuv420p', video], check=True)
    music = os.path.join(work, 'music.wav')
    import trailer_music
    trailer_music.main(music, splash(takes))
    final = os.path.join(outdir, 'fts-deepwaters-trailer.mp4')
    # Level for YouTube: gently compressed, then to -15 LUFS with peaks under -1.5 dB.
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', video, '-i', music, '-c:v', 'copy',
                    '-af', 'acompressor=threshold=-22dB:ratio=3:attack=15:release=300,loudnorm=I=-15:TP=-1.5:LRA=9', '-ar', '48000',
                    '-c:a', 'aac', '-b:a', '256k', '-shortest',
                    '-movflags', '+faststart', final], check=True)
    print('trailer ->', final, round(starts()['end'], 1), 's')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
