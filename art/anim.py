import math


def ease(k, e):
    if e == "l":
        return k
    if e == "in":
        return k * k * k
    if e == "out":
        return 1 - (1 - k) ** 3
    if e == "back":
        c = 1.70158
        return 1 + (c + 1) * (k - 1) ** 3 + c * (k - 1) ** 2
    if e == "hold":
        return 0.0 if k < 1 else 1.0
    return k * k * (3 - 2 * k)


class Anim:
    def __init__(self, name, length, loop=False):
        self.name, self.length, self.loop = name, length, loop
        self.tracks = {}
        self.face, self.sword, self.hood = [], [], []

    def key(self, t, pose, e="io"):
        for k, v in pose.items():
            bone, _, ch = k.partition(".")
            if ch == "scale" and not isinstance(v, (tuple, list)):
                v = (v, v, v)
            self.tracks.setdefault(bone, {}).setdefault(ch or "rot", []).append([t, *[round(float(c), 3) for c in v], e])
        return self

    def sample(self, t):
        if self.loop:
            t = t % self.length
        out = {}
        for bone, chs in self.tracks.items():
            d = {}
            for ch, keys in chs.items():
                keys = sorted(keys, key=lambda k: k[0])
                if t <= keys[0][0]:
                    v = keys[0][1:4]
                elif t >= keys[-1][0]:
                    v = keys[-1][1:4]
                else:
                    for a, b in zip(keys, keys[1:]):
                        if a[0] <= t < b[0]:
                            k = ease((t - a[0]) / (b[0] - a[0]), b[4])
                            v = [a[i] + (b[i] - a[i]) * k for i in (1, 2, 3)]
                            break
                d[ch] = tuple(v)
            out[bone] = d
        return out

    def step(self, track, t, default):
        if self.loop:
            t = t % self.length
        v = default
        for k, x in getattr(self, track):
            if t >= k:
                v = x
        return v

    def json(self):
        d = {"length": self.length}
        if self.loop:
            d["loop"] = True
        for s in ("face", "sword", "hood"):
            if getattr(self, s):
                d[s] = [[k, v] for k, v in getattr(self, s)]
        d["bones"] = {b: {c: sorted(k, key=lambda q: q[0]) for c, k in ch.items()} for b, ch in self.tracks.items()}
        return d


def merge(*ds):
    out = {}
    for d in ds:
        out.update(d)
    return out


def mirror(pose):
    out = {}
    for k, (x, y, z) in pose.items():
        bone, _, ch = k.partition(".")
        b = bone[:-1] + {"R": "L", "L": "R"}[bone[-1]] if bone[-1] in "RL" else bone
        out[b + ("." + ch if ch else "")] = (-x, y, z) if ch == "pos" else (x, y, z) if ch == "scale" else (x, -y, -z)
    return out
