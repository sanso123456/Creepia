import glob
import json
import os
import subprocess
import sys
import numpy as np

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "creepia")
OUT = os.path.join(ASSETS, "sounds")


def take(name, a=0.0, b=None):
    pcm = subprocess.run(["ffmpeg", "-v", "error", "-i", os.path.join(HERE, "takes", name + ".flac"), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(pcm, "<f4").astype(float)
    x = x / np.abs(x).max()
    x = x[int(a * SR):None if b is None else int(b * SR)].copy()
    if b is not None:
        n = len(x) * 2 // 5
        x[-n:] *= np.cos(np.linspace(0, np.pi / 2, n))
    return x


def back(x):
    return x[::-1].copy()


def eq(x, *points):
    s = np.fft.rfft(np.pad(x, (0, 4096)))
    f = np.maximum(np.fft.rfftfreq(len(x) + 4096, 1 / SR), 1)
    g = np.interp(np.log(f), np.log([p[0] for p in points]), [p[1] for p in points])
    return np.fft.irfft(s * 10 ** (g / 20), len(x) + 4096)[:len(x)]


def pitch(x, k):
    x = eq(x, (19000 / k, 0), (21000 / k, -60)) if k > 1 else x
    return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def level(x, seconds):
    n = max(1, int(seconds * SR))
    c = np.cumsum(np.concatenate([np.zeros(n), x ** 2, np.zeros(n)]))
    return np.sqrt(np.maximum(1e-9, (c[2 * n // 2 + n // 2:][:len(x)] - c[n // 2:][:len(x)]) / n))


def even(x, amount, seconds=.12):
    e = level(x, seconds)
    return x * np.maximum(e, e.max() * .03) ** -amount


def shape(x, *points):
    return x * np.interp(np.arange(len(x)) / SR, [p[0] for p in points], [p[1] for p in points])


def rise(x, power):
    return x * np.linspace(0, 1, len(x)) ** power


def fit(x, seconds):
    n = int(seconds * SR)
    return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))


def mix(seconds, *layers):
    out = np.zeros(int(seconds * SR))
    for x, at, gain in layers:
        k = int(at * SR)
        x = x[:max(0, len(out) - k)] / np.abs(x).max()
        out[k:k + len(x)] += x * gain
    return out


def until(peak, seconds, x, top):
    shift = int((peak - top) * SR)
    x = np.pad(x, (shift, 0)) if shift > 0 else x[-shift:]
    return fit(x, seconds)


def master(x, loud, drive):
    x = eq(x, (18, -40), (32, -7), (55, -3), (90, 0), (160, 2), (1200, 3), (5000, 2), (12000, 0), (19000, -6))
    x = x / np.abs(x).max()
    x = np.tanh(x * drive) / np.tanh(drive)
    x *= 10 ** (loud / 20) / level(x, .1).max()
    hot = np.abs(x) > .7
    x[hot] = np.sign(x[hot]) * (.7 + .27 * np.tanh((np.abs(x[hot]) - .7) / .27))
    return x


PEAK = {"swallow": .9, "implode": 1.7, "whitehole": 1.8, "charge": 3.0, "gather": 3.2}
SMOOTH = dict(loud=-15, drive=1.1)
HIT = dict(loud=-10.5, drive=1.8)
HUGE = dict(loud=-8, drive=2.2)


def blast():
    return [shape(take("blast_%d" % i, 0, 1.5), (0, 1), (.9, 1), (1.5, 0)) for i in (1, 2, 3, 4)], dict(loud=-13, drive=1.8)


def big_blast():
    return [mix(4, (take("bigblast_1"), 0, 1), (take("thunder_2"), 0, .35)), mix(4, (take("bigblast_2"), 0, 1), (take("blast_2"), 0, .4))], HUGE


def cataclysm():
    tail = pitch(take("bigblast_2"), .62)
    return [mix(7, (take("thunder_2"), 0, .5), (take("cataclysm_2"), 0, 1), (tail, .1, .7), (take("cataclysm_1", .2), .55, .7), (pitch(take("omen_1"), .8), .2, .35))], dict(loud=-6.5, drive=2.4)


def omen():
    return [mix(8, (take("omen_1"), 0, 1), (take("rift_1", .3), 0, .3), (pitch(take("cataclysm_1", .2), .62), .6, .5))], dict(loud=-11, drive=1.6)


def implode():
    p = PEAK["implode"]
    return [mix(p + .25, (until(p, p + .1, take("implode_2"), 1.78), 0, 1), (rise(back(take("bigblast_1", .03, p)), 2), .03, .8), (take("blast_3", 0, .25), p - .01, .35))], HIT


def whitehole():
    p = PEAK["whitehole"]
    glare = rise(even(take("beam_1", .3)[:int(p * SR)], .6), 2.2)
    return [mix(p + .12, (take("glint_2"), 0, .35), (rise(back(take("cataclysm_2", .01, p)), 1.5), .01, 1), (glare, 0, .7),
                (rise(back(pitch(take("glint_2", .09), .84)), 1.5), p - 1.67, .3))], HIT


def swallow():
    p = PEAK["swallow"]
    return [mix(p + .2, (until(p, p + .12, take("swallow_1"), 1.07), 0, .8), (rise(back(take(b, .02, .8)), 1.4), p - .78, .8), (take("kick_2", .2, .4), p - .02, .4))
            for b in ("blast_1", "blast_4")], dict(loud=-12.5, drive=1.6)


def pulse():
    return [mix(1.5, (eq(take("blast_1"), (200, 0), (900, -18), (4000, -34)), 0, 1), (eq(take("palm_2"), (300, 0), (3000, -12)), 0, .45))], dict(loud=-17, drive=1.5)


def glint():
    return [mix(1.5, (take("glint_2", .02), 0, 1), (take("clang_2"), .06, .16)), mix(1.5, (take("glint_1", .22), 0, 1), (take("glint_2", .02), 0, .8))], dict(loud=-15.5, drive=1.2)


def rift():
    return [mix(3, (take("rift_1", .1), 0, 1), (take("rift_2", .25), .16, .45)), mix(3, (take("rift_2", .1), 0, .9), (even(take("rift_1", .1), .3), 0, .7))], dict(loud=-11.5, drive=1.6)


def blade():
    return [mix(2, (take("blade_%d" % i, .1), 0, 1), (take("slam_1", .14), .16, .6), (take("clang_1"), .14, .25)) for i in (1, 2)], HIT


def kick():
    return [mix(1.2, (take("kick_1", .52), 0, 1), (take("slam_2"), 0, .35)), mix(1.2, (take("kick_2", .17), 0, 1), (take("blast_3"), 0, .35))], HIT


def palm():
    return [mix(1.5, (rise(take("palm_2", 0, 1.5), .5), 0, .8), (take("glint_1", .1), .15, .3))], SMOOTH


def lock():
    return [mix(1, (take("lock_2", .38), 0, 1), (take("clang_%d" % i), .11, .4), (take("slam_2", 0, .5), .11, .5)) for i in (1, 2)], dict(loud=-13.5, drive=1.6)


def warp():
    return [mix(.9, (take("warp_%d" % i, .08), 0, 1), (take("swallow_2", .3, .85), 0, .4)) for i in (1, 2, 3)], dict(loud=-15, drive=1.5)


def breath():
    return [take("breath_1"), take("breath_2", .1)], dict(loud=-17, drive=1)


def snap():
    return [take("snap_1"), take("snap_2")], dict(loud=-15, drive=1.6)


def charge():
    p = PEAK["charge"]
    return [mix(p + .05, (rise(even(take("charge_1"), .8), 1), 0, .8), (rise(back(take("bigblast_2", .05, p)), 1), .05, .9), (rise(even(take("slam_2", .1), .7), 1), 1.5, .3))], HIT


def zap():
    return [take("zap_1"), take("zap_3"), take("zap_2", 0, .45)], dict(loud=-15, drive=1.7)


def gather():
    p = PEAK["gather"]
    layers = [(rise(even(take("beam_1")[:int(p * SR)], .7), 1.6), 0, .8), (rise(back(take("thunder_1", .06)), 1), p - 2.44, .7), (even(take("gather_1", .1), .6), 0, .3)]
    for i, at in enumerate((.1, .75, 1.3, 1.75, 2.1, 2.4, 2.62, 2.8, 2.95, 3.05)):
        layers.append((pitch(take("zap_%d" % (1 + i % 3), 0, .4), .85 + .05 * i), at, .25 + .04 * i))
    return [mix(p + .05, *layers)], HIT


def beam():
    x = even(take("beam_1"), .85, .3)
    t = 5.4
    return [mix(t, (shape(x, (0, 1), (4.7, 1), (t, 0)), 0, 1), (shape(even(np.concatenate([take("zap_2")[:int(.55 * SR)]] * 9), .5), (0, 1), (4.4, .8), (4.9, 0)), .1, .35),
                (take("thunder_1"), 0, .5))], dict(loud=-9.5, drive=1.8)


def slash():
    return [take("slash_1", 0, .4), take("slash_2", 0, .5), take("slash_3", .08, .6), take("slash_4", .12, .62)], dict(loud=-15.5, drive=1.4)


def slam():
    return [mix(1.5, (take("slam_1", .15), 0, 1), (take("clang_2"), 0, .12)), mix(1.5, (take("slam_2"), 0, 1), (take("clang_1"), 0, .12))], HIT


def clang():
    return [mix(1, (take("clang_%d" % i), 0, 1), (take("slam_2", 0, .3), 0, .25)) for i in (1, 2)], dict(loud=-13.5, drive=1.4)


def throw():
    return [take("throw_1", .28), take("throw_2", .05, .62)], dict(loud=-14, drive=1.4)


def thunder():
    return [take("thunder_1", .02), take("thunder_2", .02)], dict(loud=-9.5, drive=1.8)


def awaken():
    return [mix(2.5, (take("awaken_1", .05), 0, 1), (take("glint_1", .2), .1, .25), (take("beam_1", 0, 1.6), .1, .3))], HIT


def save(name, x):
    fade = min(int(.05 * SR), len(x) // 6)
    x[:60] *= np.linspace(0, 1, 60)
    x[-fade:] *= np.linspace(1, 0, fade)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "5",
                    "-map_metadata", "-1", "-fflags", "+bitexact", os.path.join(OUT, name + ".ogg")], input=x.astype("<f4").tobytes(), check=True)


ALL = (blast, big_blast, cataclysm, omen, implode, whitehole, swallow, pulse, glint, rift, blade, kick, palm, lock, warp, breath, snap, charge, zap, gather, beam,
       slash, slam, clang, throw, thunder, awaken)
if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    listing = {}
    for f in ALL:
        name = f.__name__
        if len(sys.argv) < 2 or name in sys.argv[1:]:
            for old in glob.glob(os.path.join(OUT, name + ".ogg")) + glob.glob(os.path.join(OUT, name + "[0-9].ogg")):
                os.remove(old)
            versions, how = f()
            for i, x in enumerate(versions):
                save(name + (str(i + 1) if len(versions) > 1 else ""), master(x, **how))
        files = sorted(os.path.basename(p)[:-4] for p in glob.glob(os.path.join(OUT, name + ".ogg")) + glob.glob(os.path.join(OUT, name + "[0-9].ogg")))
        listing[name] = {"subtitle": "subtitles.creepia." + name, "sounds": ["creepia:" + n for n in files]}
    with open(os.path.join(ASSETS, "sounds.json"), "w") as out:
        json.dump(listing, out, indent=2)
        out.write("\n")
