import numpy as np
from PIL import Image
from core import render, rot_matrix
from creepia_model import TEX_W, TEX_H, build, sword_root
from effects import VOLT, current, noise

INK = (10, 20, 44, 255)
CAMO = [(46, 120, 50), (64, 150, 60), (86, 178, 74), (112, 204, 90), (148, 226, 120), (52, 134, 54)]


def outline(im, col=(16, 34, 18, 255)):
    a = np.array(im)
    s = a[..., 3] > 0
    p = np.pad(s, 1)
    near = p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]
    a[near & ~s] = col
    return Image.fromarray(a)


def flash(a, points, rng, col=(224, 252, 255, 255), rim=(64, 184, 255, 255)):
    h, w = a.shape[:2]
    line = []
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        n = max(2, int(np.hypot(x1 - x0, y1 - y0) / 6))
        way = [(x0 + (x1 - x0) * k / n + rng.uniform(-3, 3) * (0 < k < n), y0 + (y1 - y0) * k / n + rng.uniform(-3, 3) * (0 < k < n)) for k in range(n + 1)]
        for (p, q), (r, s) in zip(way, way[1:]):
            m = int(max(abs(r - p), abs(s - q))) + 1
            line += [(int(round(p + (r - p) * i / m)), int(round(q + (s - q) * i / m))) for i in range(m + 1)]
    for grow, c in ((1, rim), (0, col)):
        for x, y in line:
            for dx in range(-grow, grow + 1):
                for dy in range(-grow, grow + 1):
                    if abs(dx) + abs(dy) <= grow and 0 <= x + dx < w and 0 <= y + dy < h:
                        a[y + dy, x + dx] = c


def electrified_head(bake, vis, px, size, cy, frame, arcs=3):
    h, w = size[1], size[0]
    im = np.array(head(bake, vis, px, size, cy, INK))
    solid = im[..., 3] > 0
    v = np.roll(current(w, h, 14, (16, 8), .055, .40), (frame * 8, frame * 16), (0, 1))[..., None] * solid[..., None]
    k = np.round(v * 4) / 4
    im[..., :3] = np.clip(im[..., :3] * (1 - k * .6) + np.array(VOLT[2]) * k * .95, 0, 255)
    rng = np.random.default_rng(100 + frame)
    for i in range(arcs):
        t = 2 * np.pi * (i / arcs + rng.uniform(0, .25))
        way = [(w / 2 + np.cos(t + d) * w * r, h / 2 + np.sin(t + d) * h * r) for d, r in ((0, .40), (.35, .47), (.75, .38))]
        flash(im, way, rng)
    return Image.fromarray(im)


def head(bake, vis, px, size, cy, ink=(16, 34, 18, 255)):
    root, img, glow, _ = bake
    names = ("head",)

    def only(p):
        q = p
        while q:
            if q.name in names:
                return not (p.name.startswith("back") or p.name.startswith("side"))
            q = q.parent
        return False
    return outline(render(root, img, TEX_W, TEX_H, {}, vis, yaw=0, pitch=0, size=size, center=(0, cy, 0), scale=px, bg=(0, 0, 0, 0), ss=1, glow=glow, only=only), ink)


def sword_icon(bake, px, size, angle, ink=(16, 34, 18, 255)):
    root, img, glow, _ = bake
    sr = sword_root()
    for a, b in zip(sr.find("sword").cubes, root.find("swordS").cubes):
        a.uv = b.uv
    c = rot_matrix(0, 0, angle) @ np.array([0, -11.2, 0])
    return outline(render(sr, img, TEX_W, TEX_H, {"sword": {"rot": (0, 0, angle)}}, None, yaw=0, pitch=0, size=size, center=tuple(c), scale=px, bg=(0, 0, 0, 0), ss=1, light=False, glow=glow), ink)


def bars():
    im = np.concatenate([bar((14, 30, 17), (58, 128, 56), (120, 206, 96), (30, 78, 36), (226, 255, 190)), bar((8, 18, 40), (36, 104, 190), (150, 232, 255), (18, 52, 120), (225, 250, 255))])
    im[96:104, 0:198, :3] = np.clip(im[96:104, 0:198, :3] * .42 + np.array((4, 44, 92)), 0, 255)
    rng = np.random.default_rng(12)
    v = np.zeros((8, 198))
    for step, core in ((6, 1.0), (9, .8)):
        kinks = rng.uniform(.5, 6.5, 198 // step)
        way = np.interp(np.arange(198), np.arange(len(kinks) + 1) * step, [*kinks, kinks[0]])
        v = np.maximum(v, core * np.clip(1.25 - np.abs(np.arange(8)[:, None] - way) / 1.7, 0, 1))
    im[104:112, 0:198] = (255, 255, 255, 0)
    im[104:112, 0:198, 3] = np.round(v * 5) / 5 * 255
    im[104:112, 0:198, :3] = np.array(VOLT)[np.clip(np.round((1 - v) * 4), 0, 3).astype(int)]
    return Image.fromarray(im)


def bar(edge, middle, light, dark, trail):
    rng = np.random.default_rng(6)
    im = np.zeros((64, 256, 4), np.uint8)
    f = im[0:12, 0:202]
    f[:] = (*edge, 255)
    f[1:11, 1:201] = (*middle, 255)
    f[1, 1:201] = (*light, 255)
    f[10, 1:201] = (*dark, 255)
    f[2:10, 2:200] = 0
    for y, x in ((0, 0), (0, 201), (11, 0), (11, 201)):
        f[y, x] = 0
    g = np.kron(rng.integers(0, 6, (4, 99)), np.ones((2, 2), int))
    pal = np.array(CAMO)
    e = im[16:24, 0:198]
    e[..., :3] = pal[g] * .20 + np.array((6, 10, 8))
    e[..., 3] = 235
    e[0, :, :3] = e[0, :, :3] * .6
    k = im[32:40, 0:198]
    shade = np.array([1.22, 1.12, 1.04, 1, 1, .95, .86, .74])[:, None, None]
    k[..., :3] = np.clip(pal[g] * shade + (np.array([28, 12, 0, 0, 0, 0, 0, 0])[:, None, None]), 0, 255)
    k[..., 3] = 255
    t = im[48:56, 0:198]
    t[..., :3] = np.clip(np.array(trail) * shade * .95, 0, 255)
    t[..., 3] = 255
    return im


def boss_sheet(bake, volt, P1, P2, DEEP, expr):
    s = Image.new("RGBA", (256, 128))
    s.paste(head(bake, expr("neutral", P1), 4, (64, 64), -3.4), (0, 0))
    s.paste(head(bake, expr("fierce", {**P2, "hoodDown": False}), 4, (64, 64), -3.0), (64, 0))
    sword = sword_icon(bake, 2.25, (64, 64), -45)
    s.paste(sword, (128, 0))
    s.paste(sword.transpose(Image.FLIP_LEFT_RIGHT), (192, 0))
    s.paste(head(volt, expr("fierce", DEEP), 4, (64, 64), -3.4, INK), (0, 64))
    s.paste(electrified_head(volt, expr("fierce", DEEP), 4, (64, 64), -3.4, 3, 5), (64, 64))
    sword = sword_icon(volt, 2.25, (64, 64), -45, INK)
    s.paste(sword, (128, 64))
    s.paste(sword.transpose(Image.FLIP_LEFT_RIGHT), (192, 64))
    return s


def holes(frames=8, n=64):
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2
    x, y = x / (n / 2), y / (n / 2)
    sheet = np.zeros((n, n * frames, 4), np.uint8)
    pal = np.array([(20, 6, 40), (58, 16, 120), (112, 38, 208), (168, 84, 255), (222, 170, 255), (255, 246, 255)])
    for f in range(frames):
        turn = 2 * np.pi * f / frames
        r, a = np.hypot(x, y), np.arctan2(y, x)
        core = .36
        halo = np.clip(1 - np.abs(r - .43) / .10, 0, 1) * 1.05
        dx, dy = x * np.cos(.28) + y * np.sin(.28), (-x * np.sin(.28) + y * np.cos(.28)) / .26
        dr, da = np.hypot(dx, dy), np.arctan2(dy, dx)
        arms = .62 + .38 * np.sin(da * 2 + dr * 9 - turn * 2)
        disc = np.clip((dr - .50) / .12, 0, 1) * np.clip((1.0 - dr) / .40, 0, 1) * arms * 1.15
        swirl = np.clip((.98 - r) / .55, 0, 1) ** 1.5 * np.clip(np.sin(a * 3 + r * 8 - turn * 3), 0, 1) * .42 * (r > core)
        inside = r < core
        v = np.where(inside, np.where(dy > 0, disc, 0), np.maximum.reduce([halo, disc, swirl]))
        k = np.round(np.clip(v, 0, 1) * 5).astype(int)
        im = sheet[:, f * n:(f + 1) * n]
        im[..., :3] = np.where((inside & (k == 0))[..., None], np.array((4, 1, 10)), pal[k])
        im[..., 3] = np.where(inside | (k > 0), 255, 0)
    return Image.fromarray(sheet)


def logo(bake, P1, P2, expr, pocket):
    root, img, glow, _ = bake
    s = Image.new("RGBA", (512, 256))
    for x, vis, yaw, face in ((0, P1, 18, "neutral"), (256, P2, -18, "smile")):
        a = render(root, img, TEX_W, TEX_H, pocket, expr(face, vis), yaw=yaw, pitch=4, size=(256, 256), center=(0, 1.0, 0), scale=12, bg=(0, 0, 0, 0), ss=1, persp=200, glow=glow)
        s.paste(outline(a), (x, 0))
    return s


if __name__ == "__main__":
    from preview import DEEP, OUT, P1, P2, baked, electrified, expr
    b = baked()
    v = electrified(b)
    W = Image.new("RGB", (1290, 1050), (120, 140, 160))
    x = 0
    for im, k in ((boss_sheet(b, v, P1, P2, DEEP, expr), 4),):
        im = im.resize((im.width * k, im.height * k), Image.NEAREST)
        W.paste(im, (x, 0), im)
        x += im.width + 5
    q = holes()
    W.paste(q.resize((1024, 128), Image.NEAREST), (0, 540), q.resize((1024, 128), Image.NEAREST))
    q = bars().resize((768, 384), Image.NEAREST)
    W.paste(q, (0, 730), q)
    W.save(OUT + "icons.png")
