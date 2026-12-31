import math
import numpy as np
from PIL import Image

DENSITY = 4

FACES = ("down", "up", "west", "north", "east", "south")


class Cube:
    def __init__(self, origin, size, mat, grow=0.0, uv=None, share=None, **kw):
        self.o = tuple(float(v) for v in origin)
        self.s = tuple(float(v) for v in size)
        self.mat = mat
        self.grow = grow
        self.uv = uv
        self.share = share
        self.kw = kw
        self.part = None

    def net(self):
        dx, dy, dz = self.s
        return 2 * (dx + dz), dz + dy

    def face_rect(self, f):
        u, v = self.uv
        dx, dy, dz = self.s
        return {
            "down": (u + dz, v, u + dz + dx, v + dz),
            "up": (u + dz + dx, v, u + dz + dx + dx, v + dz),
            "west": (u, v + dz, u + dz, v + dz + dy),
            "north": (u + dz, v + dz, u + dz + dx, v + dz + dy),
            "east": (u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy),
            "south": (u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy),
        }[f]

    def quad(self, f):
        g = self.grow
        x0, y0, z0 = (self.o[i] - g for i in range(3))
        x1, y1, z1 = (self.o[i] + self.s[i] + g for i in range(3))
        return {
            "down": ([(x1, y0, z1), (x0, y0, z1), (x0, y0, z0), (x1, y0, z0)], (0, -1, 0)),
            "up": ([(x1, y1, z0), (x0, y1, z0), (x0, y1, z1), (x1, y1, z1)], (0, 1, 0)),
            "west": ([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], (-1, 0, 0)),
            "north": ([(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], (0, 0, -1)),
            "east": ([(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)], (1, 0, 0)),
            "south": ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1)),
        }[f]

    def face_uvs(self, f):
        u0, v0, u1, v1 = self.face_rect(f)
        if f == "up":
            v0, v1 = v1, v0
        return [(u1, v0), (u0, v0), (u0, v1), (u1, v1)]


class Part:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), cubes=(), children=(), hidden=False):
        self.name = name
        self.pivot = tuple(float(v) for v in pivot)
        self.rot = tuple(float(v) for v in rot)
        self.cubes = list(cubes)
        self.children = []
        self.parent = None
        self.hidden = hidden
        for c in self.cubes:
            c.part = self
        for c in children:
            self.add(c)

    def add(self, *parts):
        for p in parts:
            p.parent = self
            self.children.append(p)
        return self

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()

    def find(self, name):
        for p in self.walk():
            if p.name == name:
                return p
        raise KeyError(name)


def rot_matrix(rx, ry, rz):
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


def matrices(root, pose=None):
    out = {}
    pose = pose or {}

    def rec(p, m):
        d = pose.get(p.name, {})
        r = np.add(p.rot, d.get("rot", (0, 0, 0)))
        t = np.add(p.pivot, d.get("pos", (0, 0, 0)))
        s = d.get("scale", (1, 1, 1))
        l = np.eye(4)
        l[:3, :3] = rot_matrix(*r) @ np.diag(s)
        l[:3, 3] = t
        mm = m @ l
        out[p.name] = mm
        for c in p.children:
            rec(c, mm)

    rec(root, np.eye(4))
    return out


def pack(root, tex_w, tex_h):
    cubes = [c for p in root.walk() for c in p.cubes]
    seen, todo = {}, []
    for c in cubes:
        if c.share and c.share in seen:
            continue
        if c.share:
            seen[c.share] = c
        todo.append(c)
    occ = np.zeros((tex_h, tex_w), bool)
    todo.sort(key=lambda c: (-c.net()[1], -c.net()[0]))
    for c in todo:
        w, h = (int(math.ceil(v - 1e-6)) for v in c.net())
        ii = np.pad(np.cumsum(np.cumsum(occ, 0), 1), ((1, 0), (1, 0)))
        s = ii[h:, w:] - ii[:-h, w:] - ii[h:, :-w] + ii[:-h, :-w]
        ys, xs = np.nonzero(s == 0)
        if not len(ys):
            raise RuntimeError("texture full at %s" % c.part.name)
        k = np.lexsort((xs, ys))[0]
        y, x = int(ys[k]), int(xs[k])
        occ[y:y + h, x:x + w] = True
        c.uv = (x, y)
    for c in cubes:
        if c.uv is None:
            c.uv = seen[c.share].uv
    return int(np.nonzero(occ.any(1))[0].max()) + 1


class Texel:
    __slots__ = ("face", "i", "j", "w", "h", "x", "y", "z", "ax", "ay", "az", "cube")


def paint(root, tex_w, tex_h, materials):
    img = np.zeros((tex_h * DENSITY, tex_w * DENSITY, 4), np.uint8)
    glow = np.zeros_like(img)
    rest = matrices(root)
    done = set()
    for p in root.walk():
        for c in p.cubes:
            if c.uv in done:
                continue
            done.add(c.uv)
            fn = materials[c.mat]
            for f in FACES:
                u0, v0, u1, v1 = c.face_rect(f)
                px0, py0, px1, py1 = (int(round(k * DENSITY)) for k in (u0, v0, u1, v1))
                w, h = px1 - px0, py1 - py0
                if w <= 0 or h <= 0:
                    continue
                ox, oy, oz = c.o
                dx, dy, dz = c.s
                for j in range(h):
                    for i in range(w):
                        a, b = (i + .5) / w, (j + .5) / h
                        if f == "north":
                            q = (ox + a * dx, oy + b * dy, oz)
                        elif f == "south":
                            q = (ox + dx - a * dx, oy + b * dy, oz + dz)
                        elif f == "west":
                            q = (ox, oy + b * dy, oz + dz - a * dz)
                        elif f == "east":
                            q = (ox + dx, oy + b * dy, oz + a * dz)
                        elif f == "down":
                            q = (ox + a * dx, oy, oz + dz - b * dz)
                        else:
                            q = (ox + a * dx, oy + dy, oz + dz - b * dz)
                        t = Texel()
                        t.face, t.i, t.j, t.w, t.h, t.cube = f, i, j, w, h, c
                        t.x, t.y, t.z = q
                        A = rest[p.name] @ np.array([*q, 1.0])
                        t.ax, t.ay, t.az = A[0], A[1], A[2]
                        r = fn(t)
                        if r is None:
                            continue
                        if len(r) == 2:
                            col, g = r
                            if g is not None:
                                glow[py0 + j, px0 + i] = (*[int(max(0, min(255, k))) for k in g[:3]], 255)
                        else:
                            col = r
                        if col is not None:
                            al = col[3] if len(col) > 3 else 255
                            img[py0 + j, px0 + i] = (*[int(max(0, min(255, round(k)))) for k in col[:3]], al)
    return img, glow


L0 = np.array([0.2, 1.0, -0.7]); L0 = L0 / np.linalg.norm(L0)
L1 = np.array([-0.2, 1.0, 0.7]); L1 = L1 / np.linalg.norm(L1)


def view_matrix(yaw, pitch):
    flip = np.diag([-1.0, -1.0, 1.0])
    R = rot_matrix(pitch, 0, 0) @ rot_matrix(0, 180 + yaw, 0)
    return R @ flip


SOFT = 0.5


def render(root, tex, tex_w, tex_h, pose=None, visible=None, yaw=25, pitch=8, size=(600, 800), center=(0, 8, 0),
           scale=20.0, persp=0.0, glow=None, bg=(120, 150, 190, 255), ss=2, light=True, only=None, extra=None):
    W, H = size[0] * ss, size[1] * ss
    col = np.zeros((H, W, 4), np.float32)
    col[:] = np.array(bg, np.float32)
    zb = np.full((H, W), -1e9, np.float32)
    V = view_matrix(yaw, pitch)
    th, tw = tex.shape[:2]
    c0 = np.array(center, float)
    mats = matrices(root, pose)
    flip = np.diag([-1.0, -1.0, 1.0])
    jobs = [(root, mats)]

    def vis(p):
        q = p
        while q is not None:
            if visible is not None and q.name in visible:
                if not visible[q.name]:
                    return False
            elif q.hidden:
                return False
            q = q.parent
        return True

    for p in root.walk():
        if not p.cubes or not vis(p):
            continue
        if only is not None and not only(p):
            continue
        M = mats[p.name]
        for c in p.cubes:
            for f in FACES:
                q, n = c.quad(f)
                u0, v0, u1, v1 = c.face_rect(f)
                if u1 - u0 <= 0 or v1 - v0 <= 0:
                    continue
                uv = np.array(c.face_uvs(f))
                P = np.array([(M @ np.array([*k, 1.0]))[:3] for k in q])
                N = M[:3, :3] @ np.array(n, float)
                N = flip @ N
                nl = np.linalg.norm(N)
                N = N / nl if nl > 1e-9 else N
                N = N + np.array([0, SOFT, 0]); N = N / np.linalg.norm(N)
                lam = 1.0
                if light:
                    lam = min(1.0, (max(0, L0 @ N) + max(0, L1 @ N)) * 0.6 + 0.4)
                S = (V @ (P - c0).T).T
                if persp > 0:
                    k = persp / (persp - S[:, 2])
                else:
                    k = np.ones(4)
                sx = W / 2 + S[:, 0] * scale * ss * k
                sy = H / 2 - S[:, 1] * scale * ss * k
                for tri in ((0, 1, 2), (0, 2, 3)):
                    _tri(col, zb, sx[list(tri)], sy[list(tri)], S[list(tri), 2], k[list(tri)], uv[list(tri)] / (tex_w, tex_h),
                         tex, glow, lam, tw, th)
    im = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGBA")
    if ss > 1:
        im = im.resize(size, Image.BOX)
    return im


def _tri(col, zb, x, y, z, k, uv, tex, glow, lam, tw, th):
    H, W = zb.shape
    x0, x1 = max(0, int(math.floor(x.min()))), min(W - 1, int(math.ceil(x.max())))
    y0, y1 = max(0, int(math.floor(y.min()))), min(H - 1, int(math.ceil(y.max())))
    if x0 > x1 or y0 > y1:
        return
    d = (y[1] - y[2]) * (x[0] - x[2]) + (x[2] - x[1]) * (y[0] - y[2])
    if abs(d) < 1e-9:
        return
    X, Y = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
    a = ((y[1] - y[2]) * (X - x[2]) + (x[2] - x[1]) * (Y - y[2])) / d
    b = ((y[2] - y[0]) * (X - x[2]) + (x[0] - x[2]) * (Y - y[2])) / d
    c = 1 - a - b
    e = -1e-6
    m = (a >= e) & (b >= e) & (c >= e)
    if not m.any():
        return
    zz = a * z[0] + b * z[1] + c * z[2]
    w = a * k[0] + b * k[1] + c * k[2]
    U = (a * uv[0, 0] * k[0] + b * uv[1, 0] * k[1] + c * uv[2, 0] * k[2]) / w
    Vv = (a * uv[0, 1] * k[0] + b * uv[1, 1] * k[1] + c * uv[2, 1] * k[2]) / w
    ti = np.clip((U * tw).astype(int), 0, tw - 1)
    tj = np.clip((Vv * th).astype(int), 0, th - 1)
    t = tex[tj, ti]
    sub = zb[y0:y1 + 1, x0:x1 + 1]
    m &= (t[..., 3] > 25) & (zz > sub + 1e-4)
    if not m.any():
        return
    rgb = t[..., :3].astype(np.float32) * lam
    if glow is not None:
        g = glow[tj, ti]
        gm = g[..., 3] > 0
        rgb[gm] = np.maximum(rgb[gm], g[gm][:, :3])
    cs = col[y0:y1 + 1, x0:x1 + 1]
    cs[m, :3] = rgb[m]
    cs[m, 3] = 255
    sub[m] = zz[m]


def sheet(images, cols, pad=6, bg=(40, 44, 52)):
    w = max(i.width for i in images); h = max(i.height for i in images)
    rows = math.ceil(len(images) / cols)
    out = Image.new("RGB", (cols * (w + pad) + pad, rows * (h + pad) + pad), bg)
    for n, im in enumerate(images):
        out.paste(im.convert("RGB"), (pad + (n % cols) * (w + pad), pad + (n // cols) * (h + pad)))
    return out
