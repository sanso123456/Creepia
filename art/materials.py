import math
import hashlib


def hx(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def rnd(*k):
    return int.from_bytes(hashlib.blake2b(repr(k).encode(), digest_size=4).digest(), "big") / 0x100000000


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def mul(c, f):
    return tuple(max(0, min(255, k * f)) for k in c)


def ramp(cols, v):
    n = len(cols)
    return cols[max(0, min(n - 1, int(v * n)))]


CAMO = [(hx(c), w) for c, w in (
    ("82d077", 17), ("89d27c", 10), ("6fc85e", 10), ("5fb750", 13), ("58c149", 11), ("47b239", 8), ("4ab53a", 5),
    ("4a8745", 6), ("3a7a31", 4), ("a5cd9f", 7), ("acdca1", 7), ("c6dcc0", 6), ("d6e6d1", 3), ("00a500", 3))]
CAMO_TOTAL = sum(w for _, w in CAMO)
DARK = [hx(c) for c in ("12200f", "17301a", "1c4c15", "255522", "2f6b2a")]
SHOE = [hx(c) for c in ("0b120a", "142211", "1c3a17", "1c4c15", "2b7b22")]
SOCK = [hx(c) for c in ("0d160d", "121d12", "172517", "1d2e1c", "263a24")]
SKIN = [hx(c) for c in ("e2957a", "f7b79c", "ffd3ba", "ffe6d5", "fff2e9")]
HAIR = [hx(c) for c in ("8f5a18", "c4862c", "ecb23c", "ffd052", "ffe27c", "fff2ae", "fffbe0")]
BLACK = (0, 0, 0)
FACE_ROWS = ("........", "........", ".DE..DE.", ".DK..KD.", "...DD...", "..EKKD..", "..KKKK..", "..D..D..")
FACE_COL = {"D": hx("1c4c15"), "E": hx("385831"), "K": (0, 0, 0)}


def camo(ax, ay, az, seed=0, cell=1.0):
    k = (math.floor(ax / cell + 1e-4), math.floor(ay / cell + 1e-4), math.floor(az / cell + 1e-4), seed)
    r = rnd(*k) * CAMO_TOTAL
    for c, w in CAMO:
        r -= w
        if r <= 0:
            return c
    return CAMO[0][0]


def local(t):
    return t.x - t.cube.o[0], t.y - t.cube.o[1], t.z - t.cube.o[2]


def q(v, n=14):
    return round(v * n) / n


def shade(t, hi=1.04, lo=.88, side=.06):
    if t.face == "up":
        return .66
    if t.face == "down":
        return .97
    v = hi + (lo - hi) * (t.j + .5) / t.h
    e = abs((t.i + .5) / t.w - .5) * 2
    return q(v - side * e ** 3, 40)


SKIN_LIT, SKIN_MID, SKIN_DARK = hx("ffeee6"), hx("f6d5c8"), hx("e3b3a4")


def m_neck(t):
    return mix(SKIN_DARK, SKIN_MID, q(t.j / t.h, 6))


def m_head(t):
    if t.face == "north":
        k = max(0.0, min(1.0, (t.j - 12) / 6 + (.25 if 10 < t.i < 21 else 0)))
        return mix(SKIN_MID, SKIN_LIT, q(k, 6))
    if t.face == "up":
        return SKIN_DARK
    return SKIN_MID


def m_hand(t):
    return SKIN_DARK if t.face == "up" else mix(SKIN_MID, SKIN_LIT, q(1 - t.j / t.h * .6, 6))


def m_fingers(t):
    c = mix(SKIN_MID, SKIN_LIT, q(.55 - .5 * t.j / t.h, 6))
    if t.face in ("east", "west") and t.i in (2, 4):
        return mix(SKIN_DARK, SKIN_MID, .4)
    if t.face == "up":
        return SKIN_DARK if t.j in (2, 4) else SKIN_MID
    return c


LASH, WHITE, WHITE_S = hx("1d1a18"), hx("ffffff"), hx("dfe6e0")
IRIS_TOP, IRIS_LOW, IRIS_EDGE = hx("16b52b"), hx("a9f59b"), hx("0f9a22")
BLUSH, BLUSH_C, BROWC, BROW_S = hx("ffb0ac"), hx("f99a99"), hx("8a5a22"), hx("b07a34")
EYES = {
    "neutral": [
        "............", "..bbbbbbbb..", "............", "............", "LLLLLLLLLLLL", "LLLLLLLLLLLL",
        "LLsssswIIIII", "LLsswwwIIIII", "LLswwwwIIIII", "LLswwwwIIIII", "LLwwwwwiiiii", "LLwwwwwiiiii", "LLwwwwwiiiii"],
    "fierce": [
        "............", "eeee........", "...eeee.....", "............", "LLLL........", "LLLLLLLLLLLL",
        "LLsssswLLLLL", "LLsswwwIIIII", "LLswwwwIIIII", "LLswwwwIIIII", "LLwwwwwiiiii", "LLwwwwwiiiii", "LLwwwwwiiiii"],
    "smile": [
        "..bbbbbbbb..", "............", "............", "............", "............", "LLLLLLLLLLLL",
        "LLLLLLLLLLLL", "LLsssswIIIII", "LLsswwwIIIII", "LLswwwwIIIII", "LLwwwwwiiiii", "LLwwwwwiiiii", "LLwwwwwiiiii"],
    "closed": [
        "............", "..bbbbbbbb..", "............", "............", "............", "............", "............", "............",
        "............", "LL.......LL.", "LLLLLLLLLLL.", ".LLLLLLLLL..", "............"],
    "wink": [
        "..bbbbbbbb..", "............", "............", "............", "............", "............", "............",
        "..LLLLLLLL..", ".LLLLLLLLLL.", "LLL......LLL", "LL........LL", "............", "............"],
    "hurt": [
        "............", "......bbbb..", "..bbbb......", "............", "............", "LLL.........", ".LLLLL......", "...LLLLLL...",
        "......LLLLL.", "...LLLLLL...", ".LLLLL......", "LLL.........", "............"],
}
EYE_ROW = 15
GLOW_IRIS = {"I": hx("22d63a"), "i": hx("baffac")}


def m_face(t):
    if t.face != "north":
        return None
    e = t.cube.kw["expr"]
    x, y = t.i, t.j
    left = x < 16
    lx = x if left else 31 - x
    rows = EYES["smile" if e == "wink" and not left else e]
    ey = y - EYE_ROW
    if 0 <= ey < len(rows) and lx < 12:
        ch = rows[ey][lx]
        if ch != ".":
            c = {"L": LASH, "w": WHITE, "s": WHITE_S, "I": IRIS_TOP, "i": IRIS_LOW, "b": BROWC, "e": BROW_S}[ch]
            if ch == "I" and ey == 6 + (rows is EYES["smile"]):
                c = IRIS_EDGE
            return (c, GLOW_IRIS.get(ch) if e == "fierce" else None)
    if y >= 28 and lx < 9:
        if lx in (2, 3, 4):
            return BLUSH_C
        return BLUSH if lx < 8 else mix(BLUSH, SKIN_LIT, .55)
    return None


HAIR_D, HAIR_M, HAIR_L = hx("e0a52e"), hx("f7cb4c"), hx("ffe48a")


def gold(v, tone=0.0):
    v = max(0.0, min(1.0, q(v, 12) + tone))
    return mix(HAIR_D, HAIR_M, v * 2) if v < .5 else mix(HAIR_M, HAIR_L, v * 2 - 1)


def m_hair(t):
    a, b = t.cube.kw["span"]
    v = a + (b - a) * (local(t)[1] / t.cube.s[1])
    tone = t.cube.kw["tone"] * 2.6
    if t.face in ("down", "up"):
        return gold(.42 + .26 * (a if t.face == "down" else b) - (.1 if t.face == "up" else 0), tone)
    g = .40 + .30 * v
    if t.cube.kw["root"] and t.j < 3:
        g -= .05 * (3 - t.j)
    if t.face in ("east", "west"):
        g -= .22
    elif t.i == t.w - 1 and t.w > 3:
        g -= .12
    return gold(g, tone)


def m_hair_cap(t):
    lx, ly, lz = local(t)
    if t.face == "up":
        return None
    if t.face == "down":
        return gold(.5)
    if t.face == "north":
        return gold(.34) if ly < 2.5 else None
    k = t.i // 5
    return gold(.42 + .05 * (ly / t.cube.s[1]), (rnd("capcol", t.face, k) - .5) * .30 - (.08 if t.i % 5 == 4 else 0))


def m_hair_top(t):
    if t.face == "up":
        return None
    if t.face != "down":
        return gold(.46, (rnd("topside", t.face, t.i // 5) - .5) * .12)
    lx, ly, lz = local(t)
    k = int((math.atan2(lz - 4.4, (lx - 3.5) * .9) + math.pi) * 5)
    return gold(.52, (rnd("top", k) - .5) * .26)


AHOGE = [
    "........yyy.....",
    "......yyyyyyy...",
    ".....yyyyyyyyy..",
    "....yyyy...ooyy.",
    "...yyy.......ooy",
    "...yyy........oo",
    "..yyy..........o",
    "..yyy...........",
    "..yyy...........",
    "..yyo...........",
    "...yyo..........",
    "...yyo..........",
    "....yyo.........",
    "....yyo.........",
    ".....yyo........",
]


def m_ahoge(t):
    if t.face not in ("north", "south"):
        return None
    i = t.i if t.face == "north" else t.w - 1 - t.i
    ch = AHOGE[t.j][i]
    return {"y": gold(.62), "o": gold(.4)}.get(ch)


def m_hairpin(t):
    if t.face in ("east", "west"):
        return FACE_COL.get(FACE_ROWS[t.j][t.i], hx("5fd04c"))
    return hx("3a7a31")


def cloth(t, c, f=1.0):
    return mul(c, f)


def m_hoodie(t):
    kw = t.cube.kw
    lx, ly, lz = local(t)
    if kw.get("back") and t.face == "south":
        k = creeper_face((t.cube.s[0] - lx - .5) / .75, (ly + .75) / .75)
        if k is not None:
            return k
    f = shade(t, kw.get("hi", 1.04), kw.get("lo", .9))
    if t.face == "north" and t.ay < 3.6:
        f *= .9
    return cloth(t, camo(t.ax, t.ay, t.az), f)


def m_sleeve(t):
    kw = t.cube.kw
    return cloth(t, camo(t.ax, t.ay, t.az, 1), shade(t, kw.get("hi", 1.0), kw.get("lo", .85)))


def m_patch(t):
    if t.face in ("east", "west"):
        if t.i in (0, t.w - 1) or t.j in (0, t.h - 1):
            return hx("e4ece0")
        ch = FACE_ROWS[t.j][t.i]
        return hx("9dff6a") if ch in "DK" else DARK[0]
    return hx("c3d2c0")


def m_rib(t):
    c = mix(DARK[1], DARK[3], .8 if t.i % 2 else .25)
    return cloth(t, c, .7 if t.face == "up" else 1.08 - .2 * t.j / t.h)


def m_pocket(t):
    lx, ly, lz = local(t)
    c = camo(t.ax, t.ay, t.az, 2)
    W, H = t.cube.s[0], t.cube.s[1]
    if t.face == "north":
        d = min(lx, W - lx)
        if ly < .25 or d < .25:
            return DARK[3]
        return cloth(t, c, q(1.0 - .16 * ly / H, 40) * (.88 if d < .5 else 1))
    if t.face in ("east", "west"):
        return DARK[0]
    return cloth(t, c, .8)


def m_hood(t):
    f = shade(t, 1.05, .9, .04)
    inner = (t.face == "north" and t.cube.o[2] == 4.5) or \
            (t.cube.s[0] == .75 and t.face == ("east" if t.cube.o[0] < 0 else "west"))
    if inner:
        return cloth(t, DARK[2], 1.05 - .3 * t.j / t.h)
    return cloth(t, camo(t.ax, t.ay, t.az, 3), f)


def creeper_face(gx, gy):
    if 0 <= gx < 8 and 0 <= gy < 8:
        ch = FACE_ROWS[int(gy)][int(gx)]
        return FACE_COL.get(ch)
    return None


def m_hood_face(t):
    lx, ly, lz = local(t)
    if t.face == "north":
        k = creeper_face(lx - 1.25, 2 + (ly - .25) / .75) if ly > .25 else None
        return k if k is not None else cloth(t, camo(t.ax - .25, t.ay, 0, 4), 1.03 - .06 * ly / t.cube.s[1])
    if t.face == "up":
        return DARK[1]
    return cloth(t, camo(t.ax, t.ay, t.az, 3), .95)


def m_hood_bag(t):
    lx, ly, lz = local(t)
    if t.face == "south":
        k = creeper_face((t.cube.s[0] - lx - 1) / .75, (ly + .35) / .75)
        if k is not None:
            return k
    return cloth(t, camo(t.ax, t.ay, t.az, 5), shade(t, 1.02, .9))


def m_hood_rim(t):
    if t.face in ("north", "west", "east"):
        return cloth(t, hx("3a7a31"), 1.05 - .18 * t.j / t.h)
    return DARK[3]


def m_hood_collar(t):
    return cloth(t, camo(t.ax, t.ay, t.az, 3), .92 if t.face != "down" else .5)


def m_string(t):
    lx, ly, lz = local(t)
    if ly > 2.75:
        return DARK[1] if t.i == 0 else DARK[3]
    return hx("e4ece0") if (t.j // 2) % 2 else hx("c3d2c0")


SKIRT = hx("1f3d1b")


def m_shorts(t):
    return SOCK[1]


def m_skirt_top(t):
    return cloth(t, SKIRT, .8)


def m_skirt(t):
    lx, ly, lz = local(t)
    H = t.cube.s[1]
    if t.face in ("north", "south"):
        fold = (1.12, 1.04, .96, .84, .72)[t.i % 5]
        if H - 1.25 <= ly < H - .75:
            return cloth(t, hx("6fd05c"), .9 + .1 * fold)
        return cloth(t, SKIRT, fold * (.92 + .22 * ly / H))
    if t.face in ("east", "west"):
        return hx("4a8745") if H - 1.25 <= ly < H - .75 else cloth(t, SKIRT, .8)
    return cloth(t, SKIRT, .6)


def m_thigh(t):
    lx, ly, lz = local(t)
    if t.face == "down":
        return SOCK[0]
    if t.face == "up" or ly > 4.0:
        return m_sock(t)
    return mix(SKIN_DARK, SKIN_LIT, q(max(0, min(1, (ly - 1.6) / 1.2)), 6))


def m_sock(t):
    if t.face == "up":
        return SOCK[0]
    e = abs((t.i + .5) / t.w - .42) * 2
    return mix(SOCK[4], SOCK[1], q(e, 8))


def m_sock_band(t):
    if t.face in ("up", "down"):
        return SOCK[0]
    return hx("6fd05c") if t.j == 1 else SOCK[1]


def toe(t):
    lx, ly, lz = local(t)
    a = math.floor(lx / .875 + 1e-4) + math.floor(lz / .875 + 1e-4) + math.floor(ly / .5 + 1e-4)
    return hx("1c4c15") if a % 2 else (6, 9, 5)


def m_shoe(t):
    lx, ly, lz = local(t)
    if t.face in ("north", "east", "west", "down") and lz < 2.0:
        return toe(t)
    return cloth(t, camo(t.ax, t.ay, t.az, 7), .95)


def m_shoe_top(t):
    lx, ly, lz = local(t)
    if t.face == "down":
        return SOCK[1]
    if t.j == 0:
        return DARK[3]
    if t.face == "north" and 2 <= t.i < t.w - 2:
        return WHITE if t.j % 2 == 1 and 3 <= t.i < t.w - 3 else DARK[2]
    return cloth(t, camo(t.ax, t.ay, t.az, 7), shade(t, 1.0, .9))


def m_tongue(t):
    if t.face in ("down", "north") and t.j % 2 == 0 and 2 <= t.i < t.w - 2:
        return WHITE
    return DARK[2]


def m_sole(t):
    return hx("e9f1e6") if t.j == 0 and t.face not in ("up", "down") else hx("b9c6b5")


EDGE = hx("eaffe0")


def m_grip(t):
    if t.face in ("up", "down"):
        return DARK[0]
    return ramp(DARK, .7 if ((t.j + t.i // 2) // 2) % 2 else .2)


def m_pommel(t):
    return cloth(t, camo(t.x + 9, t.y, t.z + 9, 9), .8)


def m_guard(t):
    lx, ly, lz = local(t)
    if t.face in ("north", "south"):
        gx, gy = (lx - .5) / .5, (ly + .5) / .5
        k = creeper_face(gx, gy)
        if k is not None:
            if k == BLACK:
                return (hx("caff9a"), hx("9dff6a"))
            return k
        if t.i in (0, t.w - 1) or t.j in (0, t.h - 1):
            return DARK[2]
    return cloth(t, camo(t.x + 9, t.y, t.z + 9, 9), .95)


def m_guard_wing(t):
    lx, ly, lz = local(t)
    if t.face in ("north", "south") and (t.i in (0, t.w - 1) or t.j in (0, t.h - 1)):
        return DARK[1]
    return cloth(t, ramp(DARK, .8), 1)


def m_blade(t):
    lx, ly, lz = local(t)
    W, H = t.cube.s[0], t.cube.s[1]
    if t.face in ("east", "west"):
        return (EDGE, mul(EDGE, .82))
    if t.face in ("up", "down"):
        return EDGE
    d = min(lx, W - lx)
    if d < .25:
        return (EDGE, mul(EDGE, .82))
    if d < .5:
        return hx("a5e898")
    if abs(lx - W / 2) < .25 and ly > 1.0:
        on = rnd("fuse", t.j // 3) > .22
        return (hx("c6ff8f"), hx("a4ff5e")) if on else (hx("2f8f22"), hx("1f6a16"))
    if abs(lx - W / 2) < .5:
        return DARK[1]
    return cloth(t, camo(t.x + 20, t.y, 0, 10, .75), 1.0)


def m_blade_tip(t):
    lx, ly, lz = local(t)
    W, H = t.cube.s[0], t.cube.s[1]
    if t.face in ("east", "west", "down", "up"):
        return (EDGE, mul(EDGE, .82))
    if min(lx, W - lx) < .25 or (ly < .25):
        return (EDGE, mul(EDGE, .82))
    return cloth(t, camo(t.x + 20, t.y, 0, 10, .75), 1.0)


MATERIALS = {k[2:]: v for k, v in list(globals().items()) if k.startswith("m_") and callable(v)}


VOLT = [hx(c) for c in ("0a1c3c", "12407c", "1f7ad8", "4cc4ff", "a8f0ff", "f2ffff")]
NIGHT = hx("0b1322")


def e_head(t):
    c = m_head(t)
    return mul(c, q(max(.80, min(1.0, .80 + (t.j - 13) * .05)), 20)) if t.face == "north" else c


E_EYE = {"L": NIGHT, "w": hx("d6fbff"), "s": hx("8fe4ff"), "I": hx("24b8ff"), "i": hx("86f0ff"), "b": None, "e": None}


def e_face(t):
    if t.face != "north":
        return None
    e = t.cube.kw["expr"]
    x, y = t.i, t.j
    lx = x if x < 16 else 31 - x
    rows = EYES["smile" if e == "wink" and x >= 16 else e]
    ey = y - EYE_ROW
    ch = rows[ey][lx] if 0 <= ey < len(rows) and lx < 12 else "."
    if y >= 28:
        return m_face(t)
    if ch == "." or E_EYE[ch] is None:
        return None
    if ch == "L":
        lit = e in ("closed", "hurt", "wink") and not any(k in "wsIi" for row in rows for k in row)
        return (VOLT[4], VOLT[4]) if lit else NIGHT
    return E_EYE[ch], E_EYE[ch]


def e_hair(t):
    c = m_hair(t)
    return mul(c, .74) if t.cube.part.name.startswith("bang") else c


def e_deep_side(t):
    lx, ly, lz = local(t)
    if t.face == "north":
        return cloth(t, hx("3a7a31"), 1.05 - .25 * t.j / t.h)
    if t.face == ("east" if t.cube.o[0] < 0 else "west"):
        return cloth(t, DARK[1], 1)
    return cloth(t, camo(t.ax, t.ay, t.az, 3), shade(t, 1.05, .9, .04))


def e_deep_top(t):
    return DARK[0] if t.face == "up" else cloth(t, camo(t.ax, t.ay, t.az, 3), 1.0)


def e_deep_brow(t):
    lx, ly, lz = local(t)
    if t.face == "north":
        k = creeper_face((lx - 1.25), 2 + (ly - .75) / .85) if ly > .75 else None
        return k if k is not None else cloth(t, camo(t.ax - .25, t.ay, 0, 4), 1.05 - .10 * ly / t.cube.s[1])
    if t.face in ("south", "up"):
        return DARK[0]
    return cloth(t, camo(t.ax, t.ay, t.az, 3), .95)


def e_deep_hem(t):
    return cloth(t, hx("3a7a31"), {"up": .5, "south": .4}.get(t.face, 1.0))


def volt(t, k):
    c = VOLT[max(0, min(5, int(k * 6)))]
    return c, c


def e_guard(t):
    k = m_guard(t)
    return volt(t, .7) if len(k) == 2 else k


def bolt_at(ly, seed, amp=.55):
    a = ly / 1.5
    i = math.floor(a)
    p = [(rnd("bolt", seed, (i + n) % 8) - .5) * 2 * amp for n in (0, 1)]
    return p[0] + (p[1] - p[0]) * (a - i)


def e_blade(t, W=None, seed=1, edge=.25, core=.2, amp=.35):
    lx, ly, lz = local(t)
    W = t.cube.s[0]
    if t.face in ("east", "west", "up", "down"):
        return volt(t, .72)
    d = min(lx, W - lx)
    if d < edge:
        return volt(t, .9)
    if d < edge * 2:
        return volt(t, .55)
    o = abs(lx - W / 2 - bolt_at(ly, seed, amp))
    if o < core:
        return volt(t, .95)
    if o < core + .25:
        return volt(t, .5)
    c = cloth(t, camo(t.x + 20, t.y, 0, 10, .75), 1.0)
    return mix(c, VOLT[0], .35)


def e_blade_tip(t):
    lx, ly, lz = local(t)
    return volt(t, .9) if t.face not in ("north", "south") or min(lx, t.cube.s[0] - lx) < .25 or ly < .25 else mix(camo(t.x + 20, t.y, 0, 10, .75), VOLT[0], .35)


def e_great_grip(t):
    if t.face in ("up", "down"):
        return DARK[0]
    return volt(t, .5) if (t.j + t.i // 2) % 8 < 1 else ramp(DARK, .7 if ((t.j + t.i // 2) // 4) % 2 else .2)


def e_great_guard(t):
    lx, ly, lz = local(t)
    if t.face in ("north", "south"):
        k = creeper_face(lx - .5, 2 + (ly - .5) / .75) if ly > .5 else None
        if k is not None:
            return volt(t, .75) if k == BLACK else k
        if t.i in (0, t.w - 1) or t.j in (0, t.h - 1):
            return DARK[1]
    return cloth(t, camo(t.x + 9, t.y, t.z + 9, 9), .95)


def e_great_wing(t):
    if t.face in ("north", "south") and (t.i in (0, t.w - 1) or t.j in (0, t.h - 1)):
        return volt(t, .5)
    return cloth(t, ramp(DARK, .8), 1)


def e_great_blade(t):
    return e_blade(t, seed=5, edge=.4, core=.3, amp=1.1)


def e_great_tip(t):
    lx, ly, lz = local(t)
    return volt(t, .9) if t.face not in ("north", "south") or min(lx, t.cube.s[0] - lx) < .5 or ly < .5 else mix(camo(t.x + 20, t.y, 0, 10, .75), VOLT[0], .35)


def e_great_pommel(t):
    return volt(t, .75) if t.face in ("north", "south", "east", "west") and 3 <= t.i < t.w - 3 and 3 <= t.j < t.h - 3 else m_pommel(t)


ELECTRIFIED = {**MATERIALS, **{k[2:]: v for k, v in list(globals().items()) if k.startswith("e_") and callable(v)}}
MATERIALS = {**{k: (lambda t: None) for k in ELECTRIFIED}, **MATERIALS}


VOID = [hx(c) for c in ("0b0514", "2a0f52", "5a1fb0", "9a46ff", "d49bff", "f6e8ff")]
FADE = [hx(c) for c in ("a25cff", "7a35dc", "4c1c98", "281052", "130822", "0a0512")]
SILVER = (hx("8b8fa6"), hx("c3c7d6"), hx("f3f5fc"))
S_EYE = {"L": hx("150d20"), "w": hx("fbf6ff"), "s": hx("d9cbea"), "b": hx("8a8ea2"), "e": hx("a4a8ba")}
S_IRIS = {"I": hx("9a2dff"), "i": hx("dba2ff")}


def fade(ay):
    k = max(0.0, min(.9999, (ay + 6) / 28)) * (len(FADE) - 1)
    return mix(FADE[int(k)], FADE[int(k) + 1], q(k - int(k), 6))


def silver(fn):
    def f(t):
        global HAIR_D, HAIR_M, HAIR_L
        old = HAIR_D, HAIR_M, HAIR_L
        HAIR_D, HAIR_M, HAIR_L = SILVER
        try:
            return fn(t)
        finally:
            HAIR_D, HAIR_M, HAIR_L = old
    return f


def violet(fn, stripes=False, pale=False, creeper=False):
    def f(t):
        r = fn(t)
        if r is None:
            return None
        c = r[0] if len(r) == 2 else r
        if len(r) == 2:
            return VOID[4], VOID[3]
        red, green, blue = c[:3]
        if red > 195 and red > green > blue and red - blue > 10:
            return c
        light = (.30 * red + .59 * green + .11 * blue) / 255
        if creeper and light < .2:
            return mix(VOID[0], VOID[1], q(light * 3, 6))
        if stripes and light > .45:
            return VOID[3], VOID[3]
        if pale and max(c) - min(c) < 34 and light > .72:
            return mix(c, VOID[4], .22)
        return mul(fade(t.ay), .34 + 1.12 * light)
    return f


def s_face(t):
    if t.face != "north":
        return None
    e = t.cube.kw["expr"]
    x, y = t.i, t.j
    lx = x if x < 16 else 31 - x
    rows = EYES["smile" if e == "wink" and x >= 16 else e]
    ey = y - EYE_ROW
    ch = rows[ey][lx] if 0 <= ey < len(rows) and lx < 12 else "."
    if ch in S_IRIS:
        return S_IRIS[ch], S_IRIS[ch]
    return m_face(t) if ch == "." else S_EYE[ch]


SINGULARITY = {k: v if k in ("neck", "head", "hand", "fingers") else silver(v) if k.startswith("hair") and k != "hairpin" or k == "ahoge" else violet(v, k in ("skirt", "sock_band"), k in ("string", "shoe_top", "tongue", "sole", "patch"), k in ("hood_face", "hood_bag"))
               for k, v in MATERIALS.items()}
SINGULARITY["face"] = s_face
