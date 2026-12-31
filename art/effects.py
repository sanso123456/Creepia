import math
import numpy as np
from PIL import Image

RAMP = [(255, 255, 255), (238, 255, 206), (186, 247, 104), (98, 214, 74), (48, 158, 58), (28, 92, 42), (18, 48, 26)]
VOLT = [(255, 255, 255), (222, 252, 255), (140, 236, 255), (64, 184, 255), (30, 112, 226), (22, 58, 142), (14, 26, 66)]

VOID = [(252, 240, 255), (228, 178, 255), (188, 104, 255), (138, 46, 238), (90, 22, 182), (46, 12, 98), (14, 5, 32)]


def noise(w, h, cell, rng, tile=False):
    gw, gh = w // cell + (0 if tile else 2), h // cell + (0 if tile else 2)
    g = rng.random((gh, gw))
    y, x = np.mgrid[0:h, 0:w]
    fx, fy = x / cell, y / cell
    x0, y0 = fx.astype(int), fy.astype(int)
    tx, ty = fx - x0, fy - y0
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    a = lambda i, j: g[(y0 + j) % gh, (x0 + i) % gw]
    return (a(0, 0) * (1 - tx) + a(1, 0) * tx) * (1 - ty) + (a(0, 1) * (1 - tx) + a(1, 1) * tx) * ty


def polar(n):
    y, x = np.mgrid[0:n, 0:n] + .5
    x, y = (x - n / 2) / (n / 2), (y - n / 2) / (n / 2)
    return np.hypot(x, y), np.arctan2(y, x)


def rgba(h, w):
    return np.zeros((h, w, 4), np.uint8)


def white(light):
    im = rgba(*light.shape)
    im[...] = np.round(np.sqrt(np.clip(light, 0, 1)) * 255)[..., None]
    return im


def blast(ramp, frames=12, n=32, variants=3):
    out = []
    y, x = np.mgrid[0:n, 0:n] + .5
    x, y = (x - n / 2) / (n / 2), (y - n / 2) / (n / 2)
    for v in range(variants):
        rng = np.random.default_rng(40 + v)
        lumps = [(0., 0., .50)]
        k = 7
        for i in range(k):
            a = 2 * math.pi * (i + rng.uniform(-.25, .25)) / k
            r = rng.uniform(.34, .56)
            lumps.append((math.cos(a) * r, math.sin(a) * r, rng.uniform(.26, .40)))
        rag = noise(n, n, 3, rng)
        holes = .6 * noise(n, n, 7, rng) + .4 * noise(n, n, 3, rng)
        rays = rng.uniform(0, 6.28)
        for f in range(frames):
            t = f / (frames - 1)
            grow = 1 - (1 - t) ** 2.6
            d, shade = np.full((n, n), -9.), np.zeros((n, n))
            for i, (cx, cy, cr) in enumerate(lumps):
                spread = .35 + .65 * grow
                cr2 = cr * (.55 + .5 * grow)
                q = np.hypot(x - cx * spread, y - cy * spread)
                depth = 1 - q / cr2
                lit = (-(y - cy * spread) * .8 - (x - cx * spread) * .35) / cr2
                m = depth + i * .02 > d
                d, shade = np.where(m, depth + i * .02, d), np.where(m, lit, shade)
            if f < 2:
                r, a = np.hypot(x, y), np.arctan2(y, x)
                spike = (.34 + f * .16) * (1 + .75 * np.abs(np.cos(a * 4 + rays)) ** 5)
                d = np.maximum(d, 1 - r / spike)
            inside = d > .02 + (rag - .5) * .42
            torn = holes < (t - .5) * 1.35
            heat = -.6 + t * 7.2 - np.clip(d, 0, 1) * (1.7 - t) - shade * 1.15 + (rag - .5) * .7
            im = rgba(n, n)
            im[..., :3] = np.array(ramp)[np.clip(np.round(heat), 0, len(ramp) - 1).astype(int)]
            im[..., 3] = np.where(inside & ~torn, 255, 0)
            out.append(im)
    return out


def glow(n=64):
    r, _ = polar(n)
    return white(np.clip(1 - r, 0, 1) ** 2)


def ring(n=128):
    r, a = polar(n)
    rng = np.random.default_rng(4)
    wob = noise(n, n, 16, rng) * .06
    k = r + wob
    body = np.clip((k - .52) / .38, 0, 1) ** 2.2 * (k < .95)
    return white(np.round(body * 8) / 8)


def spark():
    a = rgba(8, 8)
    a[1:7, 1:7] = (255, 255, 255, 255)
    b = rgba(8, 8)
    b[:] = (255, 255, 255, 255)
    for y, row in enumerate(["........", ".xx..xx.", ".xx..xx.", "...xx...", "..xxxx..", "..xxxx..", "..x..x..", "........"]):
        for x, c in enumerate(row):
            if c == "x":
                b[y, x, :3] = 14
    return [a, b]


def streak(w=8, h=32):
    y, x = np.mgrid[0:h, 0:w] + .5
    return white(np.sin(np.pi * y / h) ** 1.5 * np.where(np.abs(x - w / 2) < 1, 1, np.where(np.abs(x - w / 2) < 2, .55, .18)))


def slash(w=64, h=16):
    y, x = np.mgrid[0:h, 0:w] + .5
    u, v = x / w, y / h
    rng = np.random.default_rng(8)
    st = noise(w, h, 2, rng)
    body = np.clip((v - (1 - u ** .6)) / np.maximum(u ** .6, .01), 0, 1)
    a = body ** .9 * (.35 + .5 * st) * np.clip(u * 1.6, 0, 1)
    a = np.where(v > .86, np.clip(u * 1.8, 0, 1), a) * (u < .985)
    return white(a)


def crack(ramp, w=32, h=16):
    rng = np.random.default_rng(21)
    im = rgba(h, w)
    n1 = noise(w, h, 4, rng)
    for x in range(w):
        k = (x + .5) / w
        for y in range(h):
            d = abs(y + .5 - h / 2) / (h / 2) + (n1[y, x] - .5) * .34 * math.sin(math.pi * k)
            if d < .22: c = (*ramp[0], 255)
            elif d < .38: c = (*ramp[1], 255)
            elif d < .54: c = (*ramp[2], 255)
            elif d < .68: c = (*ramp[3], 235)
            elif d < .82: c = (*ramp[5], 210)
            else: continue
            im[y, x] = c
    return im


def cross(n=64):
    y, x = np.mgrid[0:n, 0:n] + .5
    x, y = (x - n / 2) / (n / 2), (y - n / 2) / (n / 2)
    rng = np.random.default_rng(2)
    nz = noise(n, n, 5, rng)
    a = np.zeros((n, n))
    for s in (1, -1):
        along, off = (x + s * y) / math.sqrt(2), np.abs(x - s * y) / math.sqrt(2)
        wid = .17 * np.clip(1.32 - np.abs(along), 0, 1) ** .8
        a = np.maximum(a, np.clip(1.25 - off / np.maximum(wid, .001) + (nz - .5) * .5, 0, 1) * (np.abs(along) < 1.28))
    return white(np.round(a * 8) / 8)


def star():
    rows = ["......rr....rr..", ".....rppr..rppr.", "....rpwppprpppr.", "....rpwppppppPr.", "....rppppppppPr.", ".....rpppppppr..", "......rppppPr...", ".......rppPr....", "........rPr.....", ".........r......"]
    im = rgba(16, 16)
    pal = {"r": (30, 92, 42), "p": (124, 226, 88), "P": (72, 184, 66), "w": (240, 255, 220)}
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in pal:
                im[y + 3, x - 2] = (*pal[c], 255)
    return im


def aura(n=64):
    rng = np.random.default_rng(77)
    a, b = noise(n, n, 16, rng, True), noise(n, n, 8, rng, True)
    v = np.abs(a * .7 + b * .3 - .5)
    im = rgba(n, n)
    im[..., 3] = 255
    k = np.clip(1 - v / .10, 0, 1)
    q = np.floor(k * 4) / 4
    for i, c in enumerate((70, 200, 60)):
        im[..., i] = q * c * .75 + (q > .7) * 40
    return im


def bolt(w=16, h=4):
    x = np.abs(np.arange(w) + .5 - w / 2) / (w / 2)
    k = np.where(x < .13, 1, .5 * np.clip(1 - x, 0, 1) ** 2.2)
    return white(np.tile(k, (h, 1)))


def current(w, h, seed, cells=(16, 8), width=.05, patch=.42):
    rng = np.random.default_rng(seed)
    a, b = noise(w, h, cells[0], rng, True), noise(w, h, cells[1], rng, True)
    vein = np.clip(1 - np.abs(a * .72 + b * .28 - .5) / width, 0, 1)
    where = np.clip((noise(w, h, cells[0], rng, True) - patch) * 5, 0, 1)
    dots = (rng.random((h, w)) > .985) * rng.random((h, w)) * .8
    return np.maximum(vein * where, dots)


def charge(n=512, bolts=30):
    rng = np.random.default_rng(21)
    y, x = np.mgrid[0:n, 0:n] + .5
    d = np.full((n, n), 99.)

    def bolt(px, py, heading, steps, thin):
        for _ in range(steps):
            a = heading + rng.uniform(-1.15, 1.15)
            l = rng.uniform(8, 20)
            qx, qy = px + np.cos(a) * l, py + np.sin(a) * l
            rx, ry = (x - px + n / 2) % n - n / 2, (y - py + n / 2) % n - n / 2
            k = np.clip((rx * (qx - px) + ry * (qy - py)) / l ** 2, 0, 1)
            np.minimum(d, np.hypot(rx - k * (qx - px), ry - k * (qy - py)) + thin, out=d)
            if thin < 1 and rng.random() < .22:
                bolt(qx, qy, a + rng.choice((-1, 1)) * rng.uniform(.7, 1.3), rng.integers(2, 4), 1)
            px, py = qx, qy

    for _ in range(bolts):
        bolt(*rng.uniform(0, n, 2), rng.uniform(0, 2 * np.pi), rng.integers(6, 13), 0)
    pal = np.array([(255, 255, 255), (150, 226, 255), (52, 150, 255), (12, 84, 206), (0, 38, 96), (0, 0, 0)])
    im = rgba(n, n)
    im[..., :3] = pal[np.digitize(d, (1.1, 2.0, 3.0, 4.2, 5.8))]
    im[..., 3] = 255
    return im


def ray(w=32, h=64):
    rng = np.random.default_rng(8)
    x = np.abs(np.arange(w) + .5 - w / 2) / (w / 2)
    streaks = np.repeat(noise(w, h // 4, 4, rng, True) * .55 + noise(w, h // 4, 2, rng, True) * .45, 4, 0)
    k = np.clip(1 - x, 0, 1)[None, :] ** 1.5 * (.72 + .5 * streaks)
    return light(np.clip(k * 1.15, 0, 1))


def ball(n=64):
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2
    return light(np.clip(1 - np.hypot(x, y) / (n / 2), 0, 1) ** 1.7)


def light(k):
    im = rgba(*k.shape)
    im[..., :3] = np.round(k * 255)[..., None]
    im[..., 3] = 255
    return im


def bind_icon(n=18):
    rows = ["..................", "...dddd...dddd....", "..dggggd.dggggd...", ".dgwwgggdggggGGd..", ".dgwggggggggggGd..", ".dggggggggggggGd..", ".kkgggggggggggkk..", "kSSkgggggggggkSSk.", "kSkSkkkkkkkkkSkSk.",
            "kSSSkSSkSSkSSkSSk.", ".kkkSkkSkkSkkSkk..", "..dgkSSkSSkSSkd...", "...dgkkGkkGkkd....", "....dggggGGGd.....", ".....dgggGGd......", "......dgGGd.......", ".......dGd........", "........d........."]
    pal = {"d": (20, 66, 30), "g": (98, 206, 78), "G": (56, 150, 58), "w": (226, 255, 200), "k": (30, 34, 40), "S": (186, 196, 206)}
    im = rgba(n, n)
    for y, r in enumerate(rows):
        for x, c in enumerate(r[:n]):
            if c in pal:
                im[y, x] = (*pal[c], 255)
    return im


def meteor(n=32):
    rng = np.random.default_rng(30)
    w, h = 128, 64
    a, b = noise(w, h, 9, rng), noise(w, h, 4, rng)
    v = np.abs(a - .5) + (b - .5) * .05
    im = rgba(h, w)
    im[..., 3] = 255
    k = np.floor(b * 4) / 4
    rock = np.array((22, 40, 26))[None, None] + k[..., None] * np.array((26, 44, 28))
    im[..., :3] = np.clip(rock, 0, 255)
    for lim, c in ((.105, RAMP[4]), (.07, RAMP[3]), (.042, RAMP[2]), (.018, RAMP[1])):
        im[v < lim, :3] = c
    return np.kron(im[::2, ::2], np.ones((2, 2, 1), np.uint8))


SPRITES = {"glow": [glow()], "ring": [ring()], "spark": spark(), "streak": [streak()], "slash": [slash()], "crack": [crack(RAMP), crack(VOLT), crack(VOID)], "cross": [cross()], "heart": [star()],
           "blast": blast(RAMP) + blast(VOLT) + blast(VOID), "bolt": [bolt()]}

if __name__ == "__main__":
    from preview import OUT
    tiles = [Image.fromarray(i) for s in SPRITES.values() for i in s] + [Image.fromarray(aura()), Image.fromarray(charge()), Image.fromarray(bind_icon())]
    W = Image.new("RGB", (12 * 134, 8 * 134), (70, 90, 120))
    for k, t in enumerate(tiles):
        s = 128 // max(t.size)
        t = t.resize((t.width * s, t.height * s), Image.NEAREST)
        W.paste(t, (k % 12 * 134 + 3, k // 12 * 134 + 3), t)
    W.save(OUT + "fx.png")
