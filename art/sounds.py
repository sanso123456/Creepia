import os
import subprocess
import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "creepia", "sounds")
rng = np.random.default_rng(1)


def band(n, lo, hi, tilt=0.0):
    s = np.fft.rfft(rng.normal(size=n))
    f = np.fft.rfftfreq(n, 1 / SR)
    m = 1 / (1 + (lo / np.maximum(f, 1)) ** 6) / (1 + (f / hi) ** 6) / np.maximum(f, 30) ** tilt
    x = np.fft.irfft(s * m, n)
    return x / np.abs(x).max()


def sweep(f):
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def save(name, x, peak=.9):
    fade = min(400, len(x) // 8)
    x[:fade // 4] *= np.linspace(0, 1, fade // 4)
    x[-fade:] *= np.linspace(1, 0, fade)
    pcm = (x / np.abs(x).max() * peak * 32767).astype("<i2").tobytes()
    os.makedirs(OUT, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4",
                    "-map_metadata", "-1", os.path.join(OUT, name + ".ogg")], input=pcm, check=True)


def breath():
    n = int(1.15 * SR)
    t = np.linspace(0, 1, n)
    env = np.sin(np.pi * t ** 1.4) ** 1.3
    x = band(n, 350, 900) * .5 * env + band(n, 900, 2600) * env * t ** .6 * .8 + band(n, 2600, 6500) * env * t ** 1.6 * .5
    save("breath", x, .7)


def snap():
    n = int(.32 * SR)
    t = np.arange(n) / SR
    x = band(n, 1500, 4200) * np.exp(-t * 95) + sweep(np.full(n, 1950.)) * np.exp(-t * 130) * .5
    d = int(.009 * SR)
    y = x * .35
    y[d:] += x[:-d]
    tail = band(n, 800, 3000) * np.exp(-t * 16) * .05
    save("snap", y + tail)


def charge():
    n = int(3.0 * SR)
    t = np.linspace(0, 1, n)
    f = 38 + 74 * t ** 2.2
    trem = .72 + .28 * np.sin(2 * np.pi * np.cumsum(5 + 17 * t ** 2) / SR)
    x = (sweep(f) + .45 * sweep(f * 2.01) + .22 * sweep(f * 3.02)) * trem * (.25 + .75 * t ** 1.5)
    x += band(n, 60, 420, .5) * (.2 + .6 * t ** 2) * trem
    x += band(n, 1800, 5200) * t ** 5 * .22
    save("charge", np.tanh(x * 1.5))


def big_blast():
    n = int(3.4 * SR)
    t = np.arange(n) / SR
    crack = band(n, 900, 7000, .3) * np.exp(-t * 20) * .9
    body = band(n, 50, 900, .7) * np.exp(-t * 3.6) * 1.5
    boom = sweep(30 + 80 * np.exp(-t * 6)) * np.exp(-t * 2.4) * 1.3
    rumble = band(n, 25, 180, .4) * np.exp(-t * 1.25) * (1 - np.exp(-t * 9)) * 1.1
    x = np.tanh((crack + body + boom + rumble) * 1.7)
    for d, g in ((.11, .25), (.23, .16), (.41, .1)):
        k = int(d * SR)
        x[k:] += x[:-k] * g
    save("big_blast", x, .95)


def zap():
    n = int(.42 * SR)
    t = np.arange(n) / SR
    x = np.zeros(n)
    for at in np.sort(rng.uniform(0, .26, 26)) ** 1.3:
        k = int(at * SR)
        m = min(n - k, int(.03 * SR))
        x[k:k + m] += band(m, 1200, 9000) * np.exp(-np.arange(m) / SR * rng.uniform(130, 420)) * rng.uniform(.3, 1) * np.exp(-at * 5)
    hum = np.sign(sweep(np.full(n, 118.))) * band(n, 300, 3500) * np.exp(-t * 13) * .5
    save("zap", np.tanh((x + hum) * 2.2), .8)


def gather():
    n = int(3.2 * SR)
    t = np.linspace(0, 1, n)
    f = 70 * 2 ** (3.1 * t ** 1.5)
    buzz = (np.tanh(3 * sweep(f)) * .4 + np.tanh(3 * sweep(f * 1.503)) * .25 + sweep(f * 4.02) * .22) * (.15 + .85 * t ** 1.4)
    air = band(n, 700, 6000) * t ** 3 * .35 * (.7 + .3 * sweep(9 + 30 * t))
    x = buzz + air
    for at in rng.uniform(0, 1, 90) ** .55:
        k = int(at * n * .985)
        m = min(n - k, int(.025 * SR))
        x[k:k + m] += band(m, 1800, 9500) * np.exp(-np.arange(m) / SR * 260) * .9 * at
    save("gather", np.tanh(x * 1.5), .85)


def beam():
    n = int(5.4 * SR)
    t = np.arange(n) / SR
    wob = 1 + .012 * np.sin(2 * np.pi * 7.3 * t)
    low = np.tanh(2.5 * sweep(55 * wob)) * .7 + np.tanh(3 * sweep(110.7 * wob)) * .4 + np.tanh(3 * sweep(221.9 * wob)) * .18
    roar = band(n, 70, 1300, .55) * 1.1 + band(n, 1500, 7500) * .28 * (.6 + .4 * np.tanh(3 * sweep(np.full(n, 31.))))
    x = (low + roar) * np.minimum(1, t / .05) * np.minimum(1, (5.4 - t) / .7)
    x += band(n, 900, 8000) * np.exp(-t * 9) * 1.2
    save("beam", np.tanh(x * 1.1), .95)


for f in (breath, snap, charge, big_blast, zap, gather, beam):
    f()
