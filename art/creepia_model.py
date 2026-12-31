import random
from core import Cube as C, Part as P

TEX_W, TEX_H = 128, 128
FACES = ("neutral", "closed", "wink", "fierce", "hurt", "smile")
HIP = 13


def tuft(name, x, y, z, w, l, d, rx=0.0, rz=0.0, tone=0.0, ry=0.0, tip=True, root=True, span=(0.0, 1.0)):
    cubes = [C((-w / 2, 0, -d / 2), (w, l, d), "hair", tone=tone, span=span, root=root)]
    if tip:
        tw = max(0.5, round(w * 0.55 * 4) / 4)
        cubes.append(C((-tw / 2 + (0.125 if tone > 0 else -0.125), l, -d / 2 + 0.125), (tw, 0.75, max(0.25, d - 0.25)), "hair", tone=tone, span=(span[1], 1.0), root=False))
    return P(name, (x, y, z), (rx, ry, rz), cubes)


def curtain(name, pivot, rot, seg, bends, lay, seed, d=1.0, hidden=False):
    rnd = random.Random(seed)
    n = len(seg)
    total = sum(seg)
    node = None
    for i in reversed(range(n)):
        a, b = sum(seg[:i]) / total, sum(seg[:i + 1]) / total
        kids = []
        for k, (x, w, z, tone, extra, tilt) in enumerate(lay):
            last = i == n - 1
            l = seg[i] + (extra if last else 0.6)
            kids.append(tuft(f"{name}{i + 1}_{k}", x + tilt * 0.10 * i, 0 if i == 0 else -0.25, z, w - 0.25 * (last and w > 1.2), l, d - 0.25 * last,
                             rnd.uniform(-1.5, 1.5) if i else 0, tilt, tone, tip=last, root=i == 0, span=(a, b)))
        piv = pivot if i == 0 else (0, seg[i - 1], 0)
        r = rot if i == 0 else bends[i - 1]
        node = P(f"{name}{i + 1}", piv, r, [], kids + ([node] if node else []), hidden=hidden and i == 0)
    return node


def arm(side):
    s = -1 if side == "R" else 1
    hand = P("hand" + side, (0, 4.5, 0), cubes=[C((-1, 0, -1), (2, 1.25, 2), "hand", share="palm")], children=[
        P("fingers" + side, (0, 1.25, 0), cubes=[C((-1, 0, -1), (2, 1.25, 1.75), "fingers", share="fingers")]),
        P("thumb" + side, (-s * 0.75, 0.25, -1), (-18, 0, 0),
          cubes=[C((-0.375, 0, -0.375), (0.75, 1.5, 0.75), "hand", share="thumb")]),
    ])
    if side == "R":
        hand.add(P("swordHand", (0, 1.25, 0), (90, 0, 0), hidden=True, children=[sword("H", (0, 90, 0))]),
                 P("greatHand", (0, 1.25, 0), (90, 0, 0), hidden=True, children=[great_sword()]))
    else:
        hand.add(P("swordHandL", (0, 1.25, 0), (90, 0, 0), hidden=True, children=[sword("HL", (0, 90, 0))]))
    fore = P("foreArm" + side, (0, 4.0, 0), cubes=[
        C((-1.625, -0.5, -1.625), (3.25, 2.25, 3.25), "sleeve", share="foreA" + side, lo=.95),
        C((-1.875, 1.75, -1.875), (3.75, 2.25, 3.75), "sleeve", share="foreB" + side, hi=.95, lo=.8),
        C((-1.625, 3.75, -1.625), (3.25, 0.75, 3.25), "rib", share="cuff"),
    ], children=[hand])
    up = P("arm" + side, (s * 4.4, -8.5, 0), cubes=[
        C((-1.5, -1.0, -1.5), (3, 5.0, 3), "sleeve", share="arm" + side, hi=1.05, lo=.95),
    ], children=[fore])
    if side == "L":
        up.add(P("patch", (1.5, 1.0, 0), cubes=[C((0, -1, -1), (0.125, 2, 2), "patch")]))
    return up


def leg(side):
    s = -1 if side == "R" else 1
    foot = P("foot" + side, (0, 3.75, 0), cubes=[
        C((-1.75, -1.75, -1.75), (3.5, 2.0, 3.5), "shoe_top", share="shoetop"),
        C((-1.75, 0.25, -3.0), (3.5, 0.75, 4.75), "shoe", share="shoe"),
        C((-1.5, -0.5, -2.5), (3, 0.75, 1), "tongue", share="tongue"),
        C((-1.875, 1.0, -3.125), (3.75, 0.75, 5), "sole", share="sole"),
    ])
    shin = P("shin" + side, (0, 5.5, 0), cubes=[
        C((-1.5, 0, -1.5), (3, 4, 3), "sock", share="shin"),
    ], children=[foot])
    return P("leg" + side, (s * 1.8, 0, 0), cubes=[
        C((-1.625, 0, -1.625), (3.25, 5.5, 3.25), "thigh", share="thigh"),
        C((-1.625, 3.9, -1.625), (3.25, 0.75, 3.25), "sock_band", grow=0.15, share="band"),
        C((-1.625, -0.25, -1.625), (3.25, 1.75, 3.25), "shorts", grow=0.1, share="legshorts"),
    ], children=[shin])


def sword(sfx, rot=(0, 0, 0)):
    return P("sword" + sfx, rot=rot, cubes=[
        C((-0.5, -2.25, -0.5), (1, 4.5, 1), "grip", share="s_grip"),
        C((-0.875, 2.25, -0.875), (1.75, 1.5, 1.75), "pommel", share="s_pommel"),
        C((-2.5, -5.75, -1), (5, 3.75, 2), "guard", share="s_guard"),
        C((-4, -4.75, -0.625), (1.5, 2, 1.25), "guard_wing", share="s_wing"),
        C((2.5, -4.75, -0.625), (1.5, 2, 1.25), "guard_wing", share="s_wing"),
        C((-1.75, -22.75, -0.375), (3.5, 17, 0.75), "blade", share="s_blade"),
        C((-1.25, -24.75, -0.375), (2.5, 2, 0.75), "blade_tip", share="s_tip1"),
        C((-0.75, -26.25, -0.375), (1.5, 1.5, 0.75), "blade_tip", share="s_tip2"),
    ])


def great_sword():
    return P("great", rot=(0, 90, 0), cubes=[
        C((-0.625, -4, -0.625), (1.25, 9, 1.25), "great_grip"),
        C((-1.25, 5, -1.25), (2.5, 2.25, 2.5), "great_pommel"),
        C((-4.5, -9.5, -1.5), (9, 5.5, 3), "great_guard"),
        C((-7.5, -8.75, -1), (3, 3.25, 2), "great_wing", share="g_wing"),
        C((4.5, -8.75, -1), (3, 3.25, 2), "great_wing", share="g_wing"),
        *[C((-3.25, -21.5 - 12 * i, -0.5), (6.5, 12, 1), "great_blade", share="g_blade") for i in range(3)],
        C((-2.5, -48, -0.5), (5, 2.5, 1), "great_tip"),
        C((-1.5, -50.25, -0.5), (3, 2.25, 1), "great_tip"),
    ])


def sword_root():
    return P("root", children=[sword("")])


def build():
    bangs = P("bangs", children=[tuft(f"bang{i}", *v) for i, v in enumerate([
        (-3.7, -8.2, -4.35, 1.5, 4.1, 0.5, -2, 3, -.04),
        (-2.6, -8.3, -4.6, 1.75, 3.5, 0.5, -3, 7, .03),
        (-1.35, -8.35, -4.4, 1.5, 3.1, 0.5, -2, 9, -.02),
        (-0.2, -8.4, -4.75, 1.5, 4.9, 0.5, -4, 5, .05),
        (0.75, -8.35, -4.45, 1.25, 3.7, 0.5, -2, -4, -.03),
        (1.75, -8.3, -4.65, 1.75, 3.2, 0.5, -3, -9, .02),
        (2.85, -8.25, -4.4, 1.5, 3.5, 0.5, -2, -7, -.04),
        (3.8, -8.2, -4.6, 1.5, 4.2, 0.5, -3, -3, .04),
    ])])
    lock = [(-0.35, 1.25, 0, .03, 0.6, 2), (0.45, 1.0, -0.35, -.04, -0.6, -1)]
    lockl = [(-a, w, z, t, e, -r) for a, w, z, t, e, r in lock]
    locks = [
        curtain("lockR", (-4.55, -6.5, -3.5), (-3, 0, 4), (7.0, 4.5), [(4, 0, -4)], lock, 21, 0.75),
        curtain("lockL", (4.55, -6.5, -3.5), (-3, 0, -4), (7.0, 4.5), [(4, 0, 4)], lockl, 22, 0.75),
    ]

    def lay(seed, flip=1):
        r = random.Random(seed)
        out, x = [], -1.35
        while x < 1.3:
            w = r.choice((1.0, 1.25, 1.5))
            out.append((round(x + w / 2, 2), w, r.choice((-0.4, 0, 0.4)), r.choice((-.06, -.03, 0, .03, .06)), round(r.uniform(-1.2, 1.4), 2), r.uniform(-1.5, 1.5)))
            x += w * 0.86
        return out

    def side(s, seed):
        n = "sideR" if s < 0 else "sideL"
        return curtain(n, (s * 4.5, -6.0, 0.6), (3, 90, 4 * -s), (6.0, 5.5), [(0, 0, 0)], lay(seed), seed, 0.75)

    back = P("hairBack", (0, 0, 0), hidden=True, children=[
        curtain("backA", (-3.7, -6.0, 3.7), (9, 0, 9), (6.5, 5.5, 5.0), [(-4, 0, -2), (-3, 0, -3)], lay(31), 31),
        curtain("backB", (-1.9, -6.25, 4.1), (11, 0, 4), (6.5, 6.0, 5.25), [(-5, 0, 0), (-3, 0, 0)], lay(32), 32),
        curtain("backC", (0.0, -6.25, 4.3), (12, 0, 0), (6.5, 6.25, 5.5), [(-5, 0, 0), (-3, 0, 0)], lay(33), 33),
        curtain("backD", (1.9, -6.25, 4.1), (11, 0, -4), (6.5, 6.0, 5.25), [(-5, 0, 0), (-3, 0, 0)], lay(34), 34),
        curtain("backE", (3.7, -6.0, 3.7), (9, 0, -9), (6.5, 5.5, 5.0), [(-4, 0, 2), (-3, 0, 3)], lay(35), 35),
        side(-1, 36), side(1, 37),
        P("ahoge", (0.5, -8.7, -1.75), (-6, 28, 0), [C((-1.5, -3.75, 0), (4, 3.75, 0), "ahoge")]),
        P("hairpin", (4.55, -6.0, -2.6), (0, 0, -3), [C((0, -1, -1), (0.5, 2, 2), "hairpin")]),
    ])
    hood_up = P("hoodUp", children=[
        P("hoodShell", cubes=[
            C((-5.5, -9.0, -3.75), (0.75, 9.25, 8.25), "hood", share="hoodside"),
            C((4.75, -9.0, -3.75), (0.75, 9.25, 8.25), "hood"),
            C((-5.75, -8.0, -2.75), (0.25, 7.25, 6.5), "hood", share="hoodbulge"),
            C((5.5, -8.0, -2.75), (0.25, 7.25, 6.5), "hood"),
            C((-5.0, -9.0, 4.5), (10, 9.5, 1), "hood"),
            C((-4.25, -8.25, 5.5), (8.5, 7.75, 0.5), "hood"),
            C((-5.0, -11.0, -3.25), (10, 2.75, 8.25), "hood"),
            C((-4.25, -11.75, -2.25), (8.5, 0.75, 6.25), "hood"),
        ]),
        P("hoodOpen", children=[
            P("hoodFace", (0, -7.6, -5.45), (-13, 0, 0), [C((-5.25, -4.25, 0), (10.5, 4.5, 2.25), "hood_face")]),
            P("hoodRimR", (-5.2, -7.75, -4.35), (-2, 0, -1), [C((-0.375, 0, -0.5), (0.75, 8.5, 1.25), "hood_rim", share="rim")]),
            P("hoodRimL", (5.2, -7.75, -4.35), (-2, 0, 1), [C((-0.375, 0, -0.5), (0.75, 8.5, 1.25), "hood_rim", share="rim")]),
        ]),
        P("hoodDeep", hidden=True, cubes=[
            C((-5.5, -10.5, -6.75), (0.75, 9.75, 3), "deep_side"),
            C((4.75, -10.5, -6.75), (0.75, 9.75, 3), "deep_side"),
            C((-5.0, -11.0, -6.5), (10, 0.75, 3.25), "deep_top"),
            C((-4.25, -11.75, -5.75), (8.5, 0.75, 3.5), "hood"),
        ], children=[P("hoodBrow", (0, -11.25, -6.5), (-5, 0, 0), [C((-5.25, 0, -0.75), (10.5, 6.5, 0.75), "deep_brow"), C((-5.5, 6.25, -0.9), (11, 0.6, 1), "deep_hem")])]),
    ])
    head = P("head", (0, -9.5, 0), cubes=[
        C((-4, -8, -4), (8, 8, 8), "head"),
        C((-4, -8, -4), (8, 6.5, 8), "hair_cap", grow=0.3),
        C((-3.5, -8.75, -3.5), (7, 0.5, 7), "hair_top"),
    ], children=[bangs, *locks, back, hood_up])
    for f in FACES:
        head.add(P("face_" + f, hidden=f != "neutral", cubes=[C((-4, -8, -4.04), (8, 8, 0), "face", expr=f)]))

    hood_down = P("hoodDown", (0, -9.0, 1.5), hidden=True, children=[
        P("hoodCollar", cubes=[
            C((-4.25, -1.25, -4.0), (1.25, 2, 5), "hood", share="collar"),
            C((3.0, -1.25, -4.0), (1.25, 2, 5), "hood", share="collar"),
            C((-4.25, -1.5, 0.75), (8.5, 2.5, 1.5), "hood"),
        ]),
        P("hoodBag", (0, -0.75, 1.5), (7, 0, 0), [
            C((-4.0, -0.5, -0.5), (8, 5.5, 1.5), "hood_bag"),
            C((-3.25, 5.0, -0.25), (6.5, 1, 1), "hood"),
        ]),
    ])
    torso = P("torso", (0, -1, 0), cubes=[
        C((-1.25, -10.5, -1.25), (2.5, 2, 2.5), "neck"),
        C((-3.5, -9.5, -2.25), (7, 5.25, 4.5), "hoodie", back=True, hi=1.06, lo=.98),
        C((-3.875, -4.25, -2.625), (7.75, 3.75, 5.25), "hoodie", hi=.98, lo=.82),
        C((-3.625, -0.5, -2.375), (7.25, 1.0, 4.75), "rib"),
    ], children=[
        P("bust", (0, -7.6, -1.8), (20, 0, 0), [C((-3, 0, -1.0), (6, 2.75, 1.5), "hoodie", hi=1.06, lo=.98)]),
        P("pocket", (0, -3.9, -2.5), (0, 0, 0), [C((-2.75, 0, -1.25), (5.5, 2.75, 1.25), "pocket")]),
        P("collarUp", (0, -9.5, -0.25), cubes=[C((-3.25, -0.75, -2.6), (6.5, 1.25, 5.2), "hood_collar")]),
        P("stringR", (-1.25, -8.9, -2.75), (-4, 0, 3), [C((-0.25, 0, -0.25), (0.5, 3.75, 0.5), "string", share="string")]),
        P("stringL", (1.25, -8.9, -2.75), (-4, 0, -3), [C((-0.25, 0, -0.25), (0.5, 3.75, 0.5), "string", share="string")]),
        head, hood_down, arm("R"), arm("L"),
    ])

    def panel(name, pivot, rot, w, sh):
        return P(name, pivot, rot, [C((-w / 2, 0, -0.375), (w, 3.5, 0.75), "skirt", share=sh)])

    skirt = P("skirt", (0, -1.0, 0), cubes=[C((-3.75, -0.25, -2.5), (7.5, 1.25, 5), "skirt_top")], children=[
        panel("skirtFR", (-1.95, 0.5, -2.2), (-24, 8, 4), 4.75, "skirtF"),
        panel("skirtFL", (1.95, 0.5, -2.2), (-24, -8, -4), 4.75, "skirtF"),
        panel("skirtBR", (-1.95, 0.5, 2.2), (24, -8, 4), 4.75, "skirtB"),
        panel("skirtBL", (1.95, 0.5, 2.2), (24, 8, -4), 4.75, "skirtB"),
        panel("skirtR", (-3.35, 0.5, 0), (-24, 90, 0), 6.75, "skirtS"),
        panel("skirtL", (3.35, 0.5, 0), (24, 90, 0), 6.75, "skirtS"),
    ])
    body = P("all", (0, HIP, 0), cubes=[C((-3.375, -1, -2.125), (6.75, 1.75, 4.25), "shorts")],
             children=[torso, skirt, leg("R"), leg("L")])
    sky = P("swordSky", (-1.5, 6, -11), (180, 0, 0), hidden=True, children=[sword("S")])
    sky_left = P("swordSkyL", (1.5, 6, -11), (180, 0, 0), hidden=True, children=[sword("SL")])
    torso.add(P("swordBack", (-5.5, -11, 7.75), (0, 0, -145), hidden=True, children=[sword("B")]))
    return P("root", children=[body, sky, sky_left])
