"""Synthesised regulator sounds for FT's Geology: Deep Waters, written as mono Ogg Vorbis with ffmpeg.
    python3 tools/sounds.py"""
import os
import subprocess
import tempfile
import wave

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'sounds', 'regulator')
RATE = 44100


def bandpass(x, lo, hi):
    """A band of noise, cut in the frequency domain."""
    f = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / RATE)
    f[(freqs < lo) | (freqs > hi)] = 0
    shape = np.exp(-((freqs - (lo + hi) / 2) / ((hi - lo) / 1.4)) ** 2)
    return np.fft.irfft(f * (0.4 + 0.6 * shape), len(x))


def env(n, attack, release, curve=1.0):
    t = np.linspace(0, 1, n)
    a = np.clip(t / attack, 0, 1)
    r = np.clip((1 - t) / release, 0, 1)
    return (a * r) ** curve


def inhale(seed):
    rng = np.random.default_rng(seed)
    dur = 1.15 + rng.uniform(-0.1, 0.1)
    n = int(RATE * dur)
    hiss = bandpass(rng.normal(0, 1, n), 1800, 7500) * env(n, 0.12, 0.35, 1.3)
    whistle = np.sin(2 * np.pi * (2400 + 300 * np.linspace(0, 1, n)) * np.arange(n) / RATE) * 0.05 * env(n, 0.3, 0.4)
    click = np.zeros(n)
    k = int(0.012 * RATE)
    click[:k] = rng.normal(0, 1, k) * np.exp(-np.linspace(0, 8, k)) * 0.7
    return hiss * 0.55 + whistle + click


def exhale(seed):
    """A rush of air through the exhaust valve, then the bubbles: short decaying tones, each a bubble ringing as it forms."""
    rng = np.random.default_rng(seed)
    dur = 1.6 + rng.uniform(-0.15, 0.15)
    n = int(RATE * dur)
    out = bandpass(rng.normal(0, 1, n), 120, 900) * env(n, 0.05, 0.5, 1.2) * 0.35
    t = np.arange(n) / RATE
    for _ in range(int(140 * dur)):
        start = rng.uniform(0.02, dur * 0.85)
        f = rng.uniform(180, 900) * (1 + 0.6 * start / dur)
        decay = rng.uniform(25, 60)
        amp = rng.uniform(0.05, 0.22) * (1.0 - 0.6 * start / dur)
        s = t - start
        m = s >= 0
        out[m] += amp * np.sin(2 * np.pi * f * s[m] * (1 + 0.15 * s[m])) * np.exp(-decay * s[m])
    return out * env(n, 0.02, 0.25)


def whale(seed):
    """A humpback's unit: a moan sliding in pitch, with its harmonics and a slow beat, then a rising whoop."""
    rng = np.random.default_rng(seed)
    out = []
    for _ in range(3):
        dur = rng.uniform(1.2, 2.4)
        n = int(RATE * dur)
        t = np.arange(n) / RATE
        f0, f1 = rng.uniform(140, 380), rng.uniform(90, 600)
        f = f0 + (f1 - f0) * (t / dur) ** rng.uniform(0.6, 1.8)
        phase = 2 * np.pi * np.cumsum(f) / RATE
        tone = np.sin(phase) + 0.45 * np.sin(2 * phase + 0.3) + 0.2 * np.sin(3 * phase + 1.1)
        tone *= 1 + 0.25 * np.sin(2 * np.pi * rng.uniform(3, 7) * t)
        out.append(tone * env(n, 0.2, 0.3, 1.5))
        out.append(np.zeros(int(RATE * rng.uniform(0.3, 0.8))))
    x = np.concatenate(out)
    x += bandpass(rng.normal(0, 1, len(x)), 60, 400) * 0.03
    return x


def ping(seed):
    """A sonar ping: a clean tone that rings off, and its echo coming back softer."""
    rng = np.random.default_rng(seed)
    n = int(RATE * 1.6)
    t = np.arange(n) / RATE
    f = 3150 + rng.uniform(-60, 60)
    tone = np.sin(2 * np.pi * f * t) * np.exp(-t * 5.5) * (t < 0.9)
    out = tone.copy()
    d = int(RATE * 0.42)
    out[d:] += 0.35 * tone[:-d]
    out += bandpass(rng.normal(0, 1, n), 200, 2000) * 0.02
    return out * env(n, 0.002, 0.2)


def beep(seed):
    n = int(RATE * 0.07)
    t = np.arange(n) / RATE
    return np.sin(2 * np.pi * 1250 * t) * env(n, 0.05, 0.3)


def write(name, x):
    x = x / (np.max(np.abs(x)) + 1e-9) * 0.8
    pcm = (x * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, name + '.wav')
        with wave.open(wav, 'wb') as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4',
                        os.path.join(OUT, name + '.ogg')], check=True)


def main():
    for i in range(3):
        write(f'inhale{i + 1}', inhale(10 + i))
        write(f'exhale{i + 1}', exhale(20 + i))
    global OUT
    OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'sounds', 'whale')
    for i in range(3):
        write(f'song{i + 1}', whale(30 + i))
    OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'sounds', 'sonar')
    write('ping', ping(40))
    write('beep', beep(41))
    print('ok')


main()
