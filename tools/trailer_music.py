"""The trailer's score, synthesised from nothing, so it is ours to publish anywhere: a slow descent in D minor.

    python3 tools/trailer_music.py <out.wav>

The cue times follow the edit in tools/trailer_edit.py (CUTS). Sound effects come from the mod's own synthesised
sounds (sonar, regulator, whale), never from Minecraft's.
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

from trailer_edit import CUTS, starts

RATE = 48000
HERE = os.path.dirname(os.path.abspath(__file__))
SOUNDS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'sounds')
rng = np.random.default_rng(7)


def hz(note):
    """MIDI note to frequency."""
    return 440.0 * 2 ** ((note - 69) / 12)


def t_axis(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def adsr(n, a, r):
    e = np.ones(n)
    na, nr = int(a * RATE), int(r * RATE)
    if na: e[:na] = np.linspace(0, 1, na)
    if nr: e[-nr:] *= np.linspace(1, 0, nr)
    return e


def lowpass_fast(x, cutoff):
    """A fixed-cutoff low-pass done in the frequency domain, for long signals."""
    f = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / RATE)
    f *= 1 / np.sqrt(1 + (freqs / cutoff) ** 4)
    return np.fft.irfft(f, len(x))


def saw(freq, t, detune=0.0):
    ph = (freq * (1 + detune)) * t
    return 2 * (ph - np.floor(ph + 0.5))


def pad(notes, seconds, bright=900.0, level=0.12):
    """A slow chord of detuned saws, softened."""
    t = t_axis(seconds)
    x = np.zeros_like(t)
    for n in notes:
        for d in (-0.004, 0.0, 0.005):
            x += saw(hz(n), t, d)
    x = lowpass_fast(x / (len(notes) * 3), bright)
    return x * adsr(len(t), min(2.5, seconds / 3), min(2.5, seconds / 3)) * level


def pluck(note, seconds=1.6, level=0.18):
    t = t_axis(seconds)
    f = hz(note)
    x = (np.sin(2 * np.pi * f * t) + 0.35 * np.sin(4 * np.pi * f * t) + 0.12 * np.sin(6 * np.pi * f * t)) * np.exp(-t * 3.2)
    return x * level * adsr(len(t), 0.004, 0.05)


def boom(seconds=3.0, level=0.9):
    level *= 0.55
    """A deep hit: a falling sine and a breath of noise."""
    t = t_axis(seconds)
    f = 30 + 70 * np.exp(-t * 6)
    phase = 2 * np.pi * np.cumsum(f) / RATE
    x = np.sin(phase) * np.exp(-t * 1.6)
    noise = lowpass_fast(rng.standard_normal(len(t)), 400) * np.exp(-t * 9) * 0.6
    return (x + noise) * level


def riser(seconds, level=0.25):
    t = t_axis(seconds)
    n = rng.standard_normal(len(t))
    k = t / seconds
    f = np.fft.rfft(n)
    freqs = np.fft.rfftfreq(len(n), 1 / RATE)
    out = np.zeros_like(n)
    # Stepped bands so the sweep rises without a per-sample filter.
    steps = 24
    for s in range(steps):
        lo, hi = s * len(n) // steps, (s + 1) * len(n) // steps
        centre = 200 * (40 ** (s / steps))
        g = np.exp(-((np.log(freqs + 1) - np.log(centre)) ** 2) / 0.5)
        band = np.fft.irfft(f * g, len(n))
        out[lo:hi] = band[lo:hi]
    return out / (np.max(np.abs(out)) + 1e-9) * level * k ** 2


def heartbeat(seconds, bpm=60, level=0.5):
    out = np.zeros(int(seconds * RATE))
    beat = 60 / bpm
    t = 0.0
    while t < seconds - 0.4:
        for off, amp in ((0, 1.0), (0.28, 0.6)):
            h = boom(0.5, level * amp)
            i = int((t + off) * RATE)
            out[i:i + len(h)] += h[:len(out) - i]
        t += beat
    return out


def sound(path, gain=1.0):
    """One of the mod's own sounds, decoded to mono at our rate."""
    with tempfile.NamedTemporaryFile(suffix='.wav') as tmp:
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', os.path.join(SOUNDS, path), '-ac', '1', '-ar', str(RATE), tmp.name], check=True)
        with wave.open(tmp.name) as w:
            x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(float) / 32768
    return x * gain


def reverb(x, seconds=3.2, wet=0.35):
    """Convolution with a decaying noise tail: the sense of a large, dark space."""
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    ir = rng.standard_normal(n) * np.exp(-t * 2.2)
    ir = lowpass_fast(ir, 3500)
    ir /= np.sqrt(np.sum(ir ** 2))
    size = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:len(x)]
    return x * (1 - wet) + y * wet


def place(track, clip, at, gain=1.0):
    i = int(at * RATE)
    if i >= len(track): return
    end = min(len(track), i + len(clip))
    track[i:end] += clip[:end - i] * gain


def main(out, splash_at=0.0):
    """`splash_at`: seconds into the dive take when the camera goes under, from the recorder's depth log."""
    S = starts()
    total = S['end']
    L = int(total * RATE)
    music = np.zeros(L)
    sfx = np.zeros(L)

    D2, D3, F3, A3, C4, E4, G3, Bb2, D4, A4 = 38, 50, 53, 57, 60, 64, 55, 46, 62, 69

    # Cold open: the deep's drone, a sonar ping in the dark.
    place(music, pad([D2, A3 - 12], S['k01_lighthouse'] + 1, bright=300, level=0.16), 0)
    place(sfx, sound('sonar/ping.ogg', 0.7), 1.4)
    place(sfx, sound('sonar/ping.ogg', 0.45), 3.6)

    # The surface: warm, open; a slow arpeggio over Dm9.
    a = S['k01_lighthouse']
    b = S['card_breathe']
    place(music, pad([D3, F3, A3, C4, E4], b - a + 2, bright=1400, level=0.11), a)
    arp = [D4, A3 + 12, F3 + 12, E4, C4 + 12, A3 + 12]
    t = a + 0.5
    k = 0
    while t < b - 0.5:
        place(music, pluck(arp[k % len(arp)], level=0.13), t)
        t += 60 / 70 / 2
        k += 1
    # The plunge: the rush of water as the camera goes under, not before.
    under = S['k02_dive'] + splash_at
    place(sfx, riser(1.2, 0.18), under - 1.2)
    place(sfx, boom(2.0, 0.35), under)

    # Breathe: the regulator over the diver's own view.
    place(music, boom(3.0, 0.6), S['card_breathe'])
    d = S['k05_diver']
    for i, at in enumerate(np.arange(d + 0.3, S['k04_galleon'] - 0.5, 2.6)):
        place(sfx, sound(f'regulator/inhale{1 + i % 3}.ogg', 0.6), at)
        place(sfx, sound(f'regulator/exhale{1 + i % 3}.ogg', 0.55), at + 1.2)
    place(music, pad([D3, A3, C4, E4], S['k04_galleon'] - d + 1.5, bright=900, level=0.14), d)
    # The wreck: the same chord gone darker, a slow bell of plucks over it.
    gl = S['k04_galleon']
    place(music, pad([D2 + 12, F3, A3, C4], S['k06_twilight'] - gl + 1.5, bright=650, level=0.15), gl)
    for i, at in enumerate(np.arange(gl + 0.8, S['k06_twilight'], 60 / 70 * 2)):
        place(music, pluck([A3 + 12, F3 + 12, D4][i % 3], 2.4, 0.08), at)

    # Down through the light: the colour goes out of it, a whale calls.
    w = S['k06_twilight']
    place(music, pad([D2, A3 - 12, C4 - 12, F3], S['card_deeper'] - w + 2, bright=420, level=0.14), w)
    place(sfx, sound('whale/song1.ogg', 0.5), w + 0.5)

    # Go deeper: a hit, then the abyss's heartbeat.
    g = S['card_deeper']
    place(music, boom(3.5, 0.8), g)
    ab = S['k10_bathyscaphe']
    place(music, heartbeat(S['card_something'] - ab, 58, 0.32), ab)
    place(music, pad([D2, A3 - 12, Bb2 + 12], S['card_something'] - ab + 1, bright=260, level=0.16), ab)
    place(sfx, sound('sonar/ping.ogg', 0.35), ab + 2.0)

    # Something is down there: a rise, a blow, and the beasts.
    sm = S['card_something']
    place(sfx, riser(S['k08_cave'] - sm, 0.32), sm)
    place(music, boom(4.0, 1.0), S['k08_cave'])
    bo = S['k08_cave']
    tr = S['k13_trench']
    beat = 60 / 70
    t = bo
    n = 0
    while t < tr - 0.2:
        loud = 0.35 + 0.45 * (t - bo) / (tr - bo)
        place(music, boom(1.2, loud * (1.0 if n % 4 == 0 else 0.55)), t)
        t += beat
        n += 1
    place(music, pad([D2, D3, F3, Bb2 + 12, A3], tr - bo, bright=700, level=0.16), bo)
    place(music, pad([D3 + 12, F3 + 12, A3 + 12], tr - S['k12_leviathan'], bright=2200, level=0.08), S['k12_leviathan'])
    place(sfx, sound('siren/song1.ogg', 0.35), S['k09_kraken'] + 0.5)

    # The trench: everything falls away but the drone and one ping.
    place(music, pad([D2 - 12, D2], S['end_logo'] - tr + 1, bright=180, level=0.2), tr)
    place(sfx, sound('sonar/ping.ogg', 0.6), tr + 1.5)

    # The logo: the whole chord at once, and a long fade.
    lg = S['end_logo']
    place(music, boom(5.0, 1.0), lg)
    place(music, pad([D2, D3, A3, D4, F3 + 12, A4], total - lg, bright=1600, level=0.17), lg)

    mix = reverb(music, 3.4, 0.38) + reverb(sfx, 2.0, 0.2)
    mix /= np.max(np.abs(mix)) + 1e-9
    mix *= 0.89
    # A touch of width: a short delay on one side.
    right = np.concatenate([np.zeros(int(0.011 * RATE)), mix[:-int(0.011 * RATE)]])
    stereo = np.stack([mix, right * 0.96 + mix * 0.04], axis=1)
    pcm = (np.clip(stereo, -1, 1) * 32767).astype(np.int16)
    with wave.open(out, 'wb') as wf:
        wf.setnchannels(2)
        wf.setsampwidth(2)
        wf.setframerate(RATE)
        wf.writeframes(pcm.tobytes())
    print('music', round(total, 1), 's ->', out)


if __name__ == '__main__':
    sys.path.insert(0, HERE)
    main(sys.argv[1], float(sys.argv[2]) if len(sys.argv) > 2 else 0.0)
