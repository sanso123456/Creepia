import json
import math
import os
import numpy as np
from anim import Anim, merge, mirror
from core import rot_matrix
from poses import POCKET as _P

POCKET = {k: v["rot"] for k, v in _P.items()}
POCKET_R = {k: v for k, v in POCKET.items() if k.endswith("R")}
POCKET_L = {k: v for k, v in POCKET.items() if k.endswith("L")}
REST = {"torso": (0, 0, 0), "head": (0, 0, 0), "all": (0, 0, 0), "all.pos": (0, 0, 0)}
LEGS = {"legR": (0, 0, 2), "legL": (0, 0, -2), "shinR": (0, 0, 0), "shinL": (0, 0, 0), "footR": (0, 0, -2), "footL": (0, 0, 2)}
OPEN_HAND_R = {"fingersR": (4, 0, 0)}
SHOULDER = {"armR": (-6, 17, 34.5), "foreArmR": (-114, 17, 0), "handR": (0, 35, -36), "fingersR": (-88, 0, 0), "swordHand": (-46, 0, 0)}
ARMED = merge(SHOULDER, POCKET_L)
GRIP = {"fingersR": (-88, 0, 0), "handR": (0, 0, 0)}


def crouch(a, spread=3, front=0):
    d = 11 * (1 - math.cos(math.radians(a)))
    return {"legR": (-a + front, 0, spread), "legL": (-a - front, 0, -spread), "shinR": (2 * a, 0, 0), "shinL": (2 * a, 0, 0),
            "footR": (-a - front, 0, -spread), "footL": (-a + front, 0, spread), "all.pos": (0, d, 0)}


def arms(ax, az, fx=-8, ay=0, fy=0, hx=0):
    return merge({"armR": (ax, ay, az), "foreArmR": (fx, fy, 0), "handR": (hx, 0, 0)},
                 {"armL": (ax, -ay, -az), "foreArmL": (fx, -fy, 0), "handL": (hx, 0, 0)})


LOOSE = {"fingersR": (-22, 0, 0), "fingersL": (-22, 0, 0)}
SPREAD = {"fingersR": (6, 0, 0), "fingersL": (6, 0, 0)}
A = {}


def anim(name, length, loop=False):
    A[name] = Anim(name, length, loop)
    return A[name]


a = anim("idle", 80, True)
a.key(0, merge(REST, LEGS, POCKET, {"torso": (0, 0, 0), "head": (3, 0, 0)}))
a.key(40, merge(REST, LEGS, POCKET, {"torso": (1.6, 0, 0), "head": (0.5, 0, 2), "armR": (1.5, 0, 21.5), "armL": (1.5, 0, -21.5)}))
a.key(80, merge(REST, LEGS, POCKET, {"torso": (0, 0, 0), "head": (3, 0, 0)}))
a.face = [(0, "neutral"), (52, "closed"), (55, "neutral")]

a = anim("idle_armed", 80, True)
base = merge(REST, LEGS, ARMED, {"torso": (0, -6, 0), "head": (2, 6, 0), "legR": (3, 0, 5), "legL": (-3, 0, -5), "footR": (-3, 0, -5), "footL": (3, 0, 5)})
a.key(0, base).key(40, merge(base, {"torso": (1.8, -6, 0), "head": (0, 6, 3), "armR": (-4, 17, 36), "armL": (1.5, 0, -21.5)})).key(80, base)
a.face = [(0, "smile"), (52, "closed"), (55, "smile")]
a.sword = [(0, "hand")]

a = anim("backstab", 32)
a.key(0, merge(REST, LEGS, POCKET))
a.key(7, merge(crouch(28), POCKET, {"torso": (16, 0, 0), "head": (8, 0, 0)}), "out")
a.key(8, merge(crouch(6), POCKET, {"torso": (4, 0, 0), "head": (0, 0, 0)}), "hold")
a.key(12, merge(LEGS, POCKET, {"torso": (24, 0, 5), "head": (-16, 0, 13), "all.pos": (0, 0, 0), "legR": (0, 0, 3), "legL": (0, 0, -3)}), "back")
a.key(17, merge(LEGS, POCKET, {"torso": (28, 0, 6), "head": (-18, 0, 15), "all.pos": (0, 0, 0)}), "l")
a.key(19, merge(POCKET, {"torso": (-12, 0, 0), "head": (-10, 0, 0), "all.pos": (0, -3, 0), "legR": (-18, 0, 8), "legL": (10, 0, -8), "shinR": (24, 0, 0), "shinL": (20, 0, 0)}), "out")
a.key(25, merge(crouch(14), POCKET, {"torso": (8, 0, 0), "head": (0, 0, 0)}))
a.key(32, merge(REST, LEGS, POCKET))
a.face = [(0, "neutral"), (8, "smile"), (19, "wink"), (28, "neutral")]

a = anim("air_chase", 30)
tuck = {"legR": (-95, 0, 4), "legL": (-85, 0, -4), "shinR": (110, 0, 0), "shinL": (100, 0, 0), "footR": (20, 0, 0), "footL": (20, 0, 0)}
a.key(0, merge(POCKET, tuck, {"all": (0, 0, 0), "torso": (30, 0, 0), "head": (15, 0, 0)}))
a.key(9, merge(POCKET, tuck, {"all": (360, 0, 0), "torso": (30, 0, 0), "head": (0, 0, 0)}), "io")
a.key(9.01, merge(POCKET, tuck, {"all": (0, 0, 0), "torso": (30, 0, 0), "head": (0, 0, 0)}), "hold")
a.key(12, merge(POCKET, {"all": (0, 0, 0), "torso": (-14, 0, 0), "head": (-8, 0, 0), "legR": (-20, 0, 12), "legL": (18, 0, -10), "shinR": (18, 0, 0), "shinL": (35, 0, 0), "footR": (25, 0, 0), "footL": (25, 0, 0)}), "out")
a.key(30, merge(POCKET, {"all": (0, 0, 0), "torso": (4, 0, 0), "head": (10, 0, 0), "legR": (-12, 0, 5), "legL": (6, 0, -5), "shinR": (16, 0, 0), "shinL": (22, 0, 0), "footR": (20, 0, 0), "footL": (20, 0, 0)}))
a.face = [(0, "smile"), (9, "fierce")]

a = anim("fan", 34)
a.key(0, merge(REST, LEGS, POCKET))
a.key(5, merge(POCKET_L, {"torso": (0, 20, 0), "head": (2, -18, 0), "armR": (32, 0, 28), "foreArmR": (-70, -10, 0), "handR": (0, 0, 0), "fingersR": (-30, 0, 0)}, crouch(8, 4, 6)))
a.key(12, merge(POCKET_L, OPEN_HAND_R, {"torso": (5, -24, 0), "head": (0, 22, 0), "armR": (-88, 14, 4), "foreArmR": (-4, 0, 0), "handR": (-78, 0, 0)}, crouch(12, 5, 10)), "back")
a.key(14, merge(POCKET_L, OPEN_HAND_R, {"torso": (5, -24, 0), "head": (0, 22, 0), "armR": (-88, 14, 4), "foreArmR": (-4, 0, 0), "handR": (-78, 0, 0)}, crouch(12, 5, 10)))
a.key(16, merge(POCKET_L, OPEN_HAND_R, {"torso": (-5, -12, 0), "head": (-2, 12, 0), "armR": (-104, 10, 6), "foreArmR": (-22, 0, 0), "handR": (-70, 0, 0)}, crouch(16, 5, 14)), "out")
a.key(24, merge(POCKET_L, OPEN_HAND_R, {"torso": (3, -20, 0), "head": (0, 18, 0), "armR": (-88, 12, 4), "foreArmR": (-6, 0, 0), "handR": (-76, 0, 0)}, crouch(12, 5, 10)))
a.key(29, merge(POCKET_L, {"torso": (0, 8, 0), "head": (2, -6, 0), "armR": (20, 0, 30), "foreArmR": (-62, -20, 0), "handR": (0, 0, 0), "fingersR": (-26, 0, 0)}, crouch(5, 3, 3)))
a.key(34, merge(REST, LEGS, POCKET))
a.face = [(0, "smile"), (12, "fierce"), (26, "neutral")]

a = anim("counter", 100)
st = merge(POCKET, crouch(7, 6, 8), {"torso": (-4, 0, 0), "head": (6, 0, 9)})
a.key(0, merge(REST, LEGS, POCKET)).key(8, st, "back")
for t in range(24, 100, 16):
    k = (t // 16) % 2
    a.key(t, merge(st, {"torso": (-4 + 2.5 * k, 0, 0), "head": (6 - 2 * k, 0, 9 - 4 * k), "armR": (2 * k, 0, 20 + 2 * k), "armL": (2 * k, 0, -20 - 2 * k)}))
a.key(100, merge(REST, LEGS, POCKET))
a.face = [(0, "neutral"), (8, "closed"), (22, "smile")]

a = anim("counter_blast", 26)
a.key(0, merge(POCKET, crouch(26, 5), {"torso": (26, 0, 0), "head": (14, 0, 0)}))
a.key(3, merge(POCKET, crouch(30, 5), {"torso": (30, 0, 0), "head": (16, 0, 0)}))
a.key(6, merge(arms(-28, 98, -6, 0, 0, -20), SPREAD, {"torso": (-16, 0, 0), "head": (-14, 0, 0), "all.pos": (0, -3.5, 0), "legR": (10, 0, 16), "legL": (-14, 0, -16), "shinR": (26, 0, 0), "shinL": (18, 0, 0), "footR": (22, 0, 0), "footL": (22, 0, 0)}), "out")
a.key(15, merge(arms(-20, 86, -12, 0, 0, -10), SPREAD, crouch(12, 9), {"torso": (-8, 0, 0), "head": (-6, 0, 0)}))
a.key(26, merge(REST, LEGS, POCKET))
a.face = [(0, "smile"), (4, "fierce"), (20, "neutral")]

a = anim("meteor", 100)
up = {"armR": (-168, 0, 10), "foreArmR": (-8, 0, 0), "handR": (-6, 0, 0), "fingersR": (0, 0, 0)}
a.key(0, merge(REST, LEGS, POCKET))
a.key(5, merge(POCKET_L, {"torso": (4, 12, 0), "head": (4, -8, 0), "armR": (30, 0, 30), "foreArmR": (-60, 0, 0), "handR": (0, 0, 0), "fingersR": (-30, 0, 0)}, crouch(10, 4, 4)))
a.key(12, merge(POCKET_L, up, {"torso": (-9, -8, 0), "head": (-24, 6, 0)}, crouch(3, 5, 6)), "back")
for t, k in ((30, 1), (50, 0), (70, 1), (84, 0)):
    a.key(t, merge(POCKET_L, up, {"armR": (-168 + 5 * k, 0, 10 + 3 * k), "torso": (-9 + 2 * k, -8, 0), "head": (-24 + 3 * k, 6, 4 * k)}, crouch(3, 5, 6)))
a.key(92, merge(POCKET_L, {"torso": (2, 4, 0), "head": (2, -2, 0), "armR": (18, 0, 30), "foreArmR": (-58, -20, 0), "handR": (0, 0, 0), "fingersR": (-26, 0, 0)}, crouch(5, 3, 3)))
a.key(100, merge(REST, LEGS, POCKET))
a.face = [(0, "neutral"), (10, "smile"), (88, "neutral")]

lying = merge({"all": (-90, 0, 0), "all.pos": (0, 7.3, 0), "torso": (12, 0, 0), "head": (4, 0, 14), "legR": (-9, 0, 6), "shinR": (16, 0, 0), "footR": (24, 0, 8), "legL": (0, 0, -8), "shinL": (4, 0, 0), "footL": (30, 0, -12),
               "armR": (0, 0, 62), "foreArmR": (-22, 0, 0), "handR": (0, 0, 0), "armL": (-20, 0, -14), "foreArmL": (-58, 56, 0), "handL": (0, 0, 0), "skirtBR": (-22, 0, 0), "skirtBL": (-22, 0, 0)}, LOOSE)
a = anim("downed", 28)
a.key(0, merge(REST, LEGS, POCKET))
a.key(5, merge(arms(-30, 40, -50), LOOSE, crouch(10, 5), {"torso": (-20, 0, 4), "head": (-16, 0, 8), "all": (0, 0, 0)}), "out")
a.key(12, merge(arms(-10, 30, -40), LOOSE, crouch(48, 5), {"torso": (18, 0, 0), "head": (22, 0, 0), "all": (0, 0, 0)}))
a.key(20, merge(lying, {"all": (-84, 0, 0), "head": (-10, 0, 10), "legR": (-40, 0, 7), "legL": (-22, 0, -9)}), "in")
a.key(23, merge(lying, {"all": (-86, 0, 0), "all.pos": (0, 6.5, 0)}), "out")
a.key(28, lying)
a.face = [(0, "hurt"), (21, "closed")]

HAIR_UP = {}
for n, k in (("A", 1.0), ("B", 1.2), ("C", 1.3), ("D", 1.2), ("E", 1.0)):
    HAIR_UP["back%s1" % n] = (62 * k, 0, 0)
    HAIR_UP["back%s2" % n] = (24 * k, 0, 0)
    HAIR_UP["back%s3" % n] = (-18 * k, 0, 0)
HAIR_REST = {k: (0, 0, 0) for k in HAIR_UP}
a = anim("awaken", 80)
hold = {"armR": (-48, 31, 49), "foreArmR": (-95, 21, 0), "handR": (0, 0, 0), "armL": (-48, -31, -49), "foreArmL": (-95, -21, 0), "handL": (0, 0, 0), "fingersR": (-60, 0, 0), "fingersL": (-60, 0, 0)}
a.key(0, merge(arms(12, 16, -24), LOOSE, crouch(30, 5, 8), {"torso": (24, 0, 0), "head": (24, 0, 0), "all": (0, 0, 0)}))
a.key(18, merge(arms(6, 26, -30), LOOSE, crouch(20, 5, 6), {"torso": (16, 0, 0), "head": (26, 0, 0)}))
a.key(28, merge(hold, crouch(6, 4, 4), {"torso": (6, 0, 0), "head": (22, 0, 0)}))
a.key(35, merge(hold, crouch(8, 4, 4), {"torso": (8, 0, 0), "head": (26, 0, 0)}))
a.key(38, merge(HAIR_UP, {}), "l")
a.key(41, merge(arms(-60, 62, -20, 0, 0, 0), SPREAD, HAIR_UP, crouch(2, 5, 4), {"torso": (-10, 0, 0), "head": (-22, 0, 0)}), "out")
a.key(47, merge(HAIR_UP, {"head": (-12, -24, -8)}))
a.key(52, merge({k: (v[0] * -.18, 0, 0) for k, v in HAIR_UP.items()}, {"head": (-4, 22, 8)}))
a.key(56, merge(arms(14, 34, -16), SPREAD, crouch(10, 7, 8), {"torso": (-6, 0, 0), "head": (2, 0, 0)}), "back")
a.key(60, {k: (v[0] * .1, 0, 0) for k, v in HAIR_UP.items()})
a.key(66, merge(arms(14, 34, -16), LOOSE, crouch(9, 7, 8), HAIR_REST, {"torso": (-4, 0, 0), "head": (1, 0, 0)}))
a.key(73, merge(arms(20, 32, -58, 0, -20), LOOSE, crouch(5, 4, 4), {"torso": (0, 0, 0)}))
a.key(80, merge(REST, LEGS, POCKET, HAIR_REST))
a.face = [(0, "closed"), (54, "fierce"), (76, "smile")]
a.hood = [(0, "up"), (38, "down")]

cross = {"armR": (-96, -24, 57), "foreArmR": (-39, 3, 0), "handR": (-20, 0, 0), "armL": (-102, 23, -56), "foreArmL": (-20, -5, 0), "handL": (-20, 0, 0)}
charge = {"armR": (-60, -32, 33), "foreArmR": (-84, -16, 0), "handR": (0, 0, 0), "armL": (-69, 30, -33), "foreArmL": (-61, 11, 0), "handL": (0, 0, 0)}
a = anim("x_blast", 52)
a.key(0, merge(REST, LEGS, POCKET))
a.key(5, merge(arms(24, 36, -62), LOOSE, crouch(8, 4, 4), {"torso": (-4, 0, 0), "head": (2, 0, 0)}))
a.key(11, merge(charge, SPREAD, crouch(20, 6, 14), {"torso": (-10, 0, 0), "head": (8, 0, 0)}))
a.key(14, merge(charge, SPREAD, crouch(22, 6, 15), {"torso": (-13, 0, 0), "head": (10, 0, 0)}))
a.key(16, merge(cross, SPREAD, crouch(18, 6, 20), {"torso": (16, 0, 0), "head": (-12, 0, 0)}), "back")
a.key(33, merge(cross, SPREAD, crouch(20, 6, 20), {"torso": (14, 0, 0), "head": (-10, 0, 0)}))
a.key(36, merge(arms(-52, 74, -10, 0, 0, -40), SPREAD, crouch(12, 7, 14), {"torso": (-6, 0, 0), "head": (-6, 0, 0)}), "out")
a.key(43, merge(arms(-30, 58, -24), SPREAD, crouch(9, 6, 9), {"torso": (-2, 0, 0), "head": (0, 0, 0)}))
a.key(52, merge(REST, LEGS, POCKET))
a.face = [(0, "smile"), (10, "fierce"), (44, "smile")]

a = anim("wink", 26)
hop = {"torso": (12, 10, -6), "head": (-8, -6, -14), "legL": (0, 0, -2), "legR": (34, 0, 4), "shinR": (62, 0, 0), "footR": (28, 0, 0), "shinL": (0, 0, 0), "footL": (0, 0, 2), "all.pos": (0, 0, 0)}
a.key(0, merge(REST, LEGS, POCKET))
a.key(7, merge(POCKET_R, hop, {"armL": (-12, -10, -30), "foreArmL": (-118, -6, 0), "handL": (0, 0, 0), "fingersL": (-20, 0, 0)}))
a.key(10, merge(POCKET_R, hop, {"head": (-8, -6, -17), "armL": (-33, -16, -29), "foreArmL": (-106, -13, 0), "handL": (-6, 0, 0), "fingersL": (8, 0, 0)}), "back")
a.key(18, merge(POCKET_R, hop, {"head": (-7, -6, -15), "armL": (-31, -16, -31), "foreArmL": (-104, -13, 0), "handL": (-10, 0, 0), "fingersL": (8, 0, 0)}))
a.key(26, merge(REST, LEGS, POCKET))
a.face = [(0, "smile"), (6, "wink"), (20, "smile")]

a = anim("sword_call", 66)
a.key(0, merge(REST, LEGS, POCKET, {"swordSky.pos": (0, -352, 0), "swordSky": (0, 0, 0)}))
a.key(8, merge(POCKET_L, {"torso": (-10, 0, 0), "head": (-30, 0, 0), "armR": (-172, 0, 10), "foreArmR": (-6, 0, 0), "handR": (0, 0, 0), "fingersR": (4, 0, 0)}, crouch(4, 5, 5)), "back")
a.key(8.01, {"swordSky.pos": (0, -352, 0)})
a.key(20, merge(POCKET_L, {"torso": (-10, 0, 0), "head": (-26, 0, 0), "armR": (-172, 0, 10), "foreArmR": (-6, 0, 0), "handR": (0, 0, 0), "fingersR": (4, 0, 0), "swordSky.pos": (0, 0, 0), "swordSky": (0, 0, 0)}, crouch(4, 5, 5)), "l")
a.key(22, merge({"swordSky": (5, 0, 4), "swordSky.pos": (0, -1.4, 0), "torso": (6, 0, 0), "head": (8, 0, 0)}, crouch(20, 6, 8)), "out")
a.key(25, {"swordSky": (-3, 0, -2.5), "swordSky.pos": (0, 0, 0)})
a.key(28, {"swordSky": (1.5, 0, 1)})
a.key(31, merge(POCKET_L, {"swordSky": (0, 0, 0), "torso": (17, -14, 0), "head": (-8, 12, 0), "armR": (-84, -8, 0), "foreArmR": (-10, 0, 0), "handR": (0, 0, 0), "fingersR": (-30, 0, 0)}, crouch(18, 6, 12)))
a.key(35, merge(GRIP, {"swordHand": (174, 0, 0), "armR": (-84, -8, 0), "foreArmR": (-10, 0, 0), "torso": (19, -14, 0)}, crouch(24, 6, 12)))
a.key(41, merge(POCKET_L, GRIP, {"torso": (-10, 6, 0), "head": (-20, 0, 0), "armR": (-172, 0, 8), "foreArmR": (-6, 0, 0), "swordHand": (90, 0, 0)}, crouch(0, 6, 6)), "back")
a.key(48, merge(GRIP, {"torso": (-8, 4, 0), "head": (-18, 0, 0), "armR": (-170, 0, 8), "foreArmR": (-8, 0, 0), "swordHand": (90, 0, 0)}))
a.key(53, merge(GRIP, {"torso": (12, -22, 0), "head": (0, 16, 0), "armR": (-30, 0, 34), "foreArmR": (-8, 0, 0), "swordHand": (-20, 0, 0)}, crouch(16, 7, 12)), "in")
a.key(57, merge(GRIP, {"torso": (11, -22, 0), "head": (0, 16, 0), "armR": (-28, 0, 36), "foreArmR": (-8, 0, 0), "swordHand": (-22, 0, 0)}, crouch(15, 7, 12)))
a.key(66, merge(base, {}))
a.face = [(0, "smile"), (22, "fierce"), (60, "smile")]
a.sword = [(0, "none"), (8, "sky"), (34, "hand")]

a = anim("dash", 8, True)
run = {"torso": (34, 0, 0), "head": (-28, 0, 0), "armR": (52, 0, 26), "foreArmR": (-14, 0, 0), "handR": (0, 0, 0), "swordHand": (122, 0, 0), "armL": (58, 0, -20), "foreArmL": (-18, 0, 0), "handL": (0, 0, 0), "fingersL": (-30, 0, 0), "all": (0, 0, 0)}
s1 = {"legR": (-82, 0, 2), "shinR": (78, 0, 0), "footR": (0, 0, 0), "legL": (42, 0, -2), "shinL": (20, 0, 0), "footL": (30, 0, 0), "all.pos": (0, -1, 0)}
s2 = {"legR": (-20, 0, 2), "shinR": (12, 0, 0), "footR": (4, 0, 0), "legL": (-8, 0, -2), "shinL": (96, 0, 0), "footL": (30, 0, 0), "all.pos": (0, 1, 0)}
a.key(0, merge(run, GRIP, s1)).key(2, merge(run, GRIP, s2)).key(4, merge(run, GRIP, mirror(s1))).key(6, merge(run, GRIP, mirror(s2))).key(8, merge(run, GRIP, s1))
a.face = [(0, "fierce")]
a.sword = [(0, "hand")]

a = anim("slash", 20)
a.key(0, merge(run, GRIP, crouch(20, 5, 16)))
a.key(2, merge(GRIP, {"torso": (4, 40, 0), "head": (-4, -34, 0), "armR": (-128, 30, 40), "foreArmR": (-40, 0, 0), "swordHand": (60, 0, 0), "armL": (-40, 0, -34), "foreArmL": (-30, 0, 0), "handL": (0, 0, 0), "fingersL": (-20, 0, 0)}, crouch(18, 6, 16)), "out")
a.key(5, merge(GRIP, {"torso": (22, -48, 0), "head": (-10, 38, 0), "armR": (-52, -44, 0), "foreArmR": (-8, 0, 0), "swordHand": (12, 0, 0), "armL": (34, 0, -44), "foreArmL": (-26, 0, 0)}, crouch(28, 7, 22)), "in")
a.key(11, merge(GRIP, {"torso": (20, -54, 0), "head": (-10, 44, 0), "armR": (-46, -48, 0), "foreArmR": (-8, 0, 0), "swordHand": (4, 0, 0), "armL": (38, 0, -46), "foreArmL": (-26, 0, 0)}, crouch(27, 7, 22)))
a.key(20, base)
a.face = [(0, "fierce"), (15, "smile")]
a.sword = [(0, "hand")]

a = anim("rising", 42)
low = merge(GRIP, {"torso": (30, 34, 0), "head": (-22, -30, 0), "armR": (38, 0, 24), "foreArmR": (-10, 0, 0), "handR": (0, 0, 0), "swordHand": (110, 0, 0), "armL": (-34, 0, -20), "foreArmL": (-40, 20, 0), "handL": (0, 0, 0), "fingersL": (-30, 0, 0)}, crouch(40, 8, 16))
a.key(0, base)
a.key(9, low)
a.key(13, merge(low, {"torso": (34, 40, 0), "armR": (44, 0, 26)}, crouch(44, 8, 16)))
a.key(17, merge(GRIP, {"torso": (-16, -20, 0), "head": (-14, 14, 0), "armR": (-176, 0, 4), "foreArmR": (-4, 0, 0), "swordHand": (74, 0, 0), "armL": (30, 0, -50), "foreArmL": (-20, 0, 0), "all.pos": (0, -4, 0), "legR": (22, 0, 5), "legL": (-24, 0, -5), "shinR": (30, 0, 0), "shinL": (40, 0, 0), "footR": (24, 0, 0), "footL": (10, 0, 0)}), "in")
a.key(23, merge(GRIP, {"torso": (-12, -18, 0), "head": (-10, 14, 0), "armR": (-170, 0, 6), "foreArmR": (-8, 0, 0), "swordHand": (66, 0, 0), "armL": (26, 0, -44), "foreArmL": (-24, 0, 0)}, crouch(16, 7, 12)))
a.key(31, merge(GRIP, {"torso": (-9, -16, 0), "head": (-8, 12, 0), "armR": (-166, 0, 8), "foreArmR": (-10, 0, 0), "swordHand": (62, 0, 0), "armL": (22, 0, -38), "foreArmL": (-26, 0, 0)}, crouch(12, 7, 11)))
a.key(42, base)
a.face = [(0, "fierce"), (34, "smile")]
a.sword = [(0, "hand")]

a = anim("throw", 24)
a.key(0, base)
a.key(8, merge(GRIP, {"torso": (-4, 58, 0), "head": (0, -50, 0), "armR": (-60, 60, 30), "foreArmR": (-24, 0, 0), "handR": (0, 0, 0), "swordHand": (50, 0, 0), "armL": (-60, 0, -14), "foreArmL": (-20, 0, 0), "handL": (0, 0, 0), "fingersL": (-20, 0, 0)}, crouch(18, 7, -16)))
a.key(11, merge({"fingersR": (0, 0, 0), "torso": (14, -46, 0), "head": (-6, 40, 0), "armR": (-86, -10, 0), "foreArmR": (-4, 0, 0), "swordHand": (0, 0, 0), "armL": (40, 0, -34), "foreArmL": (-30, 0, 0)}, crouch(22, 7, 18)), "in")
a.key(16, merge({"fingersR": (4, 0, 0), "torso": (12, -52, 0), "head": (-6, 46, 0), "armR": (-80, -20, 0), "foreArmR": (-6, 0, 0), "armL": (40, 0, -30), "foreArmL": (-30, 0, 0)}, crouch(18, 7, 16)))
wait = merge(REST, POCKET_L, {"torso": (0, -14, 0), "head": (0, 12, 0), "armR": (-34, 0, 16), "foreArmR": (-36, 0, 0), "handR": (-20, 0, 0), "fingersR": (-8, 0, 0)}, crouch(6, 5, 8))
a.key(24, wait)
a.face = [(0, "fierce"), (18, "smile")]
a.sword = [(0, "hand"), (11, "none")]

a = anim("catch", 14)
a.key(0, merge(wait, {"armR": (-150, 0, 20), "foreArmR": (-10, 0, 0), "swordHand": (90, 0, 0), "torso": (-6, 4, 0), "head": (-14, 0, 0)}))
a.key(3, merge(GRIP, crouch(16, 6, 10), {"armR": (-120, 10, 40), "foreArmR": (-16, 0, 0), "handR": (0, 0, 0), "swordHand": (80, 0, 0), "torso": (6, 26, 0), "head": (0, -22, 0)}), "out")
a.key(14, base)
a.face = [(0, "smile")]
a.sword = [(0, "hand")]

a = anim("parry", 10)
a.key(0, merge(GRIP, {"torso": (10, -30, 0), "head": (-4, 22, 0), "armR": (-62, -42, 0), "foreArmR": (-34, 0, 0), "swordHand": (52, 0, 0)}))
a.key(3, merge(GRIP, {"torso": (-6, 26, 0), "head": (2, -18, 0), "armR": (-104, 34, 34), "foreArmR": (-30, 0, 0), "swordHand": (66, 0, 0)}), "out")
a.key(10, merge(GRIP, {"torso": (-4, 30, 0), "head": (2, -20, 0), "armR": (-98, 38, 38), "foreArmR": (-34, 0, 0), "swordHand": (60, 0, 0)}))
a.face = [(0, "fierce")]
a.sword = [(0, "hand")]

a = anim("ultimate", 180)
fl = {"legR": (4, 0, 2), "legL": (-10, 0, -2), "shinR": (14, 0, 0), "shinL": (30, 0, 0), "footR": (34, 0, 0), "footL": (34, 0, 0), "all.pos": (0, 0, 0), "all": (0, 0, 0)}
calm = merge(GRIP, fl, {"armR": (4, 0, 24), "foreArmR": (-10, 0, 0), "handR": (0, 0, 0), "swordHand": (-4, 0, 0), "armL": (4, 0, -24), "foreArmL": (-10, 0, 0), "handL": (0, 0, 0), "fingersL": (-14, 0, 0)})
a.key(0, base)
a.key(16, merge(calm, {"torso": (4, 0, 0), "head": (14, 0, 0)}))
a.key(24, merge(calm, {"torso": (4, 0, 0), "head": (14, 0, 0)}))
a.key(38, merge(calm, {"torso": (-13, 0, 0), "head": (-20, 0, 0), "armR": (14, 0, 40), "armL": (14, 0, -40), "torso.scale": 1.035, "all.pos": (0, -1.5, 0)}))
a.key(42, merge(calm, {"torso": (-13, 0, 0), "head": (-20, 0, 0), "armR": (14, 0, 40), "armL": (14, 0, -40), "torso.scale": 1.035, "all.pos": (0, -1.5, 0)}))
a.key(50, merge(calm, {"torso": (10, 0, 0), "head": (6, 0, 0), "armR": (-8, 0, 18), "armL": (-8, 0, -18), "torso.scale": 1, "all.pos": (0, 0, 0)}))
a.key(54, merge(calm, {"torso": (4, 44, 0), "head": (0, -36, 0), "armR": (-120, 40, 40), "foreArmR": (-30, 0, 0), "swordHand": (70, 0, 0), "armL": (-30, 0, -30), "foreArmL": (-30, 0, 0)}), "out")
cuts = [
    ((14, -50, 0), (-46, -44, 0), (-8, 0, 0), (20, 0, 0), (0, 0, 12)),
    ((-10, 46, 0), (-150, 36, 40), (-10, 0, 0), (60, 0, 0), (0, 0, -14)),
    ((6, -56, 0), (-92, -40, 0), (-6, 0, 0), (80, 0, 0), (0, -30, 0)),
    ((0, 54, 0), (-88, 60, 20), (-6, 0, 0), (80, 0, 0), (0, 25, 16)),
    ((24, -30, 0), (-24, -30, 0), (-6, 0, 0), (0, 0, 0), (14, 0, -16)),
    ((-18, 24, 0), (-178, 0, 10), (-6, 0, 0), (76, 0, 0), (-10, 0, 0)),
    ((26, -44, 0), (-36, -40, 0), (-6, 0, 0), (10, 0, 0), (10, 0, 14)),
    ((4, 58, 0), (-96, 64, 14), (-10, 0, 0), (80, 0, 0), (0, 30, -10)),
]
for i, (to, ar, fo, sw, al) in enumerate(cuts):
    a.key(57 + i * 3, merge({"torso": to, "head": (-to[0] * .6, -to[1] * .8, 0), "armR": ar, "foreArmR": fo, "swordHand": sw, "all": al,
                             "armL": (30 if i % 2 else -40, 0, -46), "legR": (-14 if i % 2 else 16, 0, 5), "legL": (18 if i % 2 else -26, 0, -5)}), "out")
a.key(82, merge(calm, {"torso": (12, -46, 0), "head": (-2, 38, 0), "armR": (-20, 0, 66), "foreArmR": (-4, 0, 0), "swordHand": (0, 0, 0), "armL": (30, 0, -34), "foreArmL": (-20, 0, 0)}), "out")
a.key(92, merge(calm, {"torso": (8, -40, 0), "head": (6, 32, 0), "armR": (-14, 0, 60), "foreArmR": (-4, 0, 0), "swordHand": (0, 0, 0), "armL": (22, 0, -30), "foreArmL": (-20, 0, 0)}))
a.key(116, merge(calm, {"torso": (4, -10, 0), "head": (8, 8, 0), "armR": (0, 0, 34), "armL": (6, 0, -26)}))
a.key(130, merge(calm, {"torso": (0, 16, 0), "head": (4, -14, 0), "armL": (-88, 0, -6), "foreArmL": (-18, 0, 0), "handL": (-30, 0, 0), "fingersL": (-10, 0, 0)}))
a.key(137, merge(calm, {"torso": (0, 18, 0), "head": (4, -16, 0), "armL": (-90, 0, -6), "foreArmL": (-24, 0, 0), "handL": (-20, 0, 0), "fingersL": (0, 0, 0)}))
a.key(139, merge(calm, {"torso": (2, 14, 0), "head": (6, -12, 0), "armL": (-82, 0, -8), "foreArmL": (-10, 0, 0), "handL": (-10, 0, 0), "fingersL": (-86, 0, 0)}), "out")
a.key(146, merge(calm, {"torso": (-14, 0, 0), "head": (-8, 0, 0), "armR": (-24, 0, 58), "armL": (-24, 0, -58), "legR": (10, 0, 8), "legL": (-12, 0, -8)}), "out")
a.key(166, merge(calm, {"torso": (2, 0, 0), "head": (6, 0, 0)}))
a.key(172, merge(GRIP, crouch(20, 6, 8), {"torso": (14, 0, 0), "head": (0, 0, 0), "all": (0, 0, 0)}))
a.key(180, base)
a.face = [(0, "closed"), (49, "fierce"), (84, "smile"), (139, "wink"), (146, "fierce"), (166, "smile")]
a.sword = [(0, "hand")]

fours = {"lockR1": (34, 0, -8), "lockL1": (34, 0, 8), "lockR2": (-16, 0, 0), "lockL2": (-16, 0, 0), "all": (0, 0, 0), "all.pos": (0, 3.8, 0), "torso": (78, 0, 0), "legR": (0, 0, 5), "legL": (0, 0, -5), "shinR": (88, 0, 0), "shinL": (88, 0, 0), "footR": (72, 0, 0), "footL": (72, 0, 0),
         "armR": (-82, 0, 8), "armL": (-82, 0, -8), "foreArmR": (2, 0, 0), "foreArmL": (2, 0, 0), "handR": (-84, 0, 0), "handL": (-84, 0, 0), "fingersR": (4, 0, 0), "fingersL": (4, 0, 0)}
a = anim("death", 90)
a.key(0, merge(REST, LEGS, {k: (0, 0, 0) for k in ("lockR1", "lockR2", "lockL1", "lockL2")}))
a.key(4, merge(arms(-24, 40, -40), LOOSE, crouch(10, 5), {"torso": (-18, 0, 5), "head": (-18, 0, 8), "all": (0, 0, 0)}), "out")
a.key(11, merge(arms(-30, 14, -10), LOOSE, {"all": (0, 0, 0), "all.pos": (0, 3.8, 0), "torso": (20, 0, 0), "head": (24, 0, 0), "legR": (0, 0, 5), "legL": (0, 0, -5), "shinR": (88, 0, 0), "shinL": (88, 0, 0), "footR": (72, 0, 0), "footL": (72, 0, 0)}), "in")
a.key(18, merge(fours, {"head": (-6, 0, 0)}), "in")
for t in range(22, 58, 4):
    k = -1 if (t // 4) % 2 else 1
    g = 1 + (t - 22) / 36
    a.key(t, merge(fours, {"head": (4 + 3 * k, 2 * k * g, 0), "torso": (76 + 1.5 * k * g, 1.2 * k * g, 0)}))
free = {"lockR1": (0, 0, 0), "lockL1": (0, 0, 0), "lockR2": (0, 0, 0), "lockL2": (0, 0, 0)}
a.key(64, merge(fours, free, {"head": (-48, 0, 0), "torso": (70, 0, 0)}))
a.key(90, merge(fours, free, {"head": (-54, 0, 5), "torso": (68, 0, 0)}))
a.face = [(0, "hurt"), (60, "smile")]
a.sword = [(0, "none")]


def both(k):
    m = {}
    for b, v in mirror({x: y for x, y in k.items() if not x.startswith("swordHand")}).items():
        m[b] = v
    if "swordHand" in k:
        x, y, z = k["swordHand"]
        m["swordHandL"] = (x, -y, -z)
    return merge(k, m)


def towards(d):
    x, z = math.degrees(math.asin(max(-1, min(1, d[2])))), math.degrees(math.atan2(-d[0], d[1]))
    return (x, 0, z) if abs(z) <= 90 else (180 - x if x > 0 else -180 - x, 0, z - math.copysign(180, z))


def chain(pose, *bones):
    m = np.eye(3)
    for b in bones:
        m = m @ rot_matrix(*pose.get(b, (0, 0, 0)))
    return m


def palm(pose, s, target, pole=(.8, 1, .3)):
    k = -1 if s == "R" else 1
    way = np.array(target, float) - (4.4 * k, -8.5, 0)
    far = min(np.linalg.norm(way), 9.1)
    u, a, b = way / np.linalg.norm(way), 4.0, 5.2
    along = (a * a - b * b + far * far) / (2 * far)
    side = np.array((pole[0] * k, *pole[1:]), float)
    side -= u * (side @ u)
    elbow = (u * along + side / np.linalg.norm(side) * math.sqrt(max(0, a * a - along * along))) / a
    upper, rest = towards(elbow), u * far - elbow * a
    return {**pose, "arm" + s: upper, "foreArm" + s: towards(rot_matrix(*upper).T @ (rest / np.linalg.norm(rest)))}


def aim(pose, right):
    out = dict(pose)
    for s, bone, k in (("R", "swordHand", 1), ("L", "swordHandL", -1)):
        d = chain(pose, "all", "torso", "arm" + s, "foreArm" + s, "hand" + s).T @ (np.array((right[0] * k, *right[1:]), float) / np.linalg.norm(right))
        out[bone] = (math.degrees(-math.asin(max(-1, min(1, d[2])))) - 90, 0, math.degrees(math.atan2(d[0], -d[1])))
    return out


FISTS = both({"fingersR": (-88, 0, 0), "handR": (0, 0, 0)})
STAND = {"legR": (4, 0, 7), "legL": (-5, 0, -7), "shinR": (2, 0, 0), "shinL": (4, 0, 0), "footR": (-6, 0, -7), "footL": (1, 0, 7)}
LOW = merge(FISTS, both({"armR": (10, 0, 26), "foreArmR": (-20, 0, 0), "swordHand": (58, 0, 0)}))
ready = merge(REST, STAND, LOW, {"torso": (5, 0, 0), "head": (6, 0, 0)})

a = anim("idle_electrified", 60, True)
a.key(0, ready).key(30, merge(ready, both({"armR": (13, 0, 29)}), {"torso": (7, 0, 0), "head": (3, 0, 0)})).key(60, ready)
a.face = [(0, "fierce")]
a.sword = [(0, "dual")]

CROSSED = aim(palm(palm(merge(FISTS, {"torso": (14, 0, 0)}), "R", (-5, -2.2, -6.5)), "L", (5, -2.2, -6)), (.72, -.66, -.2))
CROSSED.pop("torso")
a = anim("flurry", 56)
a.key(0, ready)
a.key(5, merge(FISTS, crouch(12, 6, 8), both({"armR": (-20, 40, 58), "foreArmR": (-20, 0, 0), "swordHand": (10, 0, 0)}), {"torso": (-6, 0, 0), "head": (4, 0, 0)}), "out")
a.key(9, merge(CROSSED, crouch(24, 7, 16), {"torso": (14, 0, 0), "head": (-8, 0, 0)}), "back")
a.key(13, merge(CROSSED, crouch(28, 7, 18), {"torso": (18, 0, 0), "head": (-12, 0, 0)}))
wide = [
    ({"armR": (-150, 26, 30), "swordHand": (54, 0, 0), "armL": (-40, 40, 4), "swordHandL": (8, 0, 0)}, 26, -4),
    ({"armR": (-46, -40, 4), "swordHand": (6, 0, 0), "armL": (-146, -30, -30), "swordHandL": (54, 0, 0)}, -30, 12),
    ({"armR": (-92, 58, 16), "swordHand": (30, 0, 0), "armL": (-60, 36, -2), "swordHandL": (10, 0, 0)}, 36, 4),
    ({"armR": (-24, -26, 10), "swordHand": (-8, 0, 0), "armL": (-96, -60, -16), "swordHandL": (30, 0, 0)}, -38, 10),
    ({"armR": (-168, 0, 12), "swordHand": (60, 0, 0), "armL": (-24, 24, -10), "swordHandL": (-8, 0, 0)}, 18, -8),
    ({"armR": (-60, -44, 0), "swordHand": (8, 0, 0), "armL": (-166, 0, -12), "swordHandL": (60, 0, 0)}, -26, 14),
]
for i in range(30):
    w, turn, bend = wide[(i * 5) % 6 if i % 12 > 5 else i % 6]
    a.key(14 + i, merge(FISTS, w, {"foreArmR": (-10, 0, 0), "foreArmL": (-10, 0, 0), "torso": (bend, turn, 0), "head": (-bend * .6, -turn * .8, 0)}), "out")
for t in range(14, 44, 6):
    a.key(t, crouch(18 if (t // 6) % 2 else 24, 8, 18 if (t // 6) % 2 else 10))
a.key(46, merge(FISTS, crouch(26, 9, 16), both({"armR": (30, 0, 64), "foreArmR": (-6, 0, 0), "swordHand": (30, 0, 0)}), {"torso": (20, 0, 0), "head": (-16, 0, 0)}), "out")
a.key(56, ready)
a.face = [(0, "fierce")]
a.sword = [(0, "dual")]

fly = {"legR": (4, 0, 3), "legL": (-22, 0, -3), "shinR": (18, 0, 0), "shinL": (46, 0, 0), "footR": (34, 0, 0), "footL": (30, 0, 0), "all.pos": (0, 0, 0), "all": (0, 0, 0)}
TWO = {"fingersR": (-88, 0, 0), "fingersL": (-88, 0, 0), "handR": (0, 0, 0), "handL": (0, 0, 0)}


def great(lift, side, blade, turn=0, bend=0, roll=0, lean=0):
    p = merge(TWO, fly, {"armR": (-lift, side * .55 - 30, 10), "foreArmR": (-30, -14, 0), "greatHand": (blade, 0, 0),
                                  "torso": (bend, turn, 0), "head": (-bend * .6, -turn * .8, 0), "all": (lean, side * .3, roll)})
    hold = chain(p, "armR", "foreArmR", "handR") @ rot_matrix(p["greatHand"][0] + 90, 0, 0) @ [0, 3, 0]
    return palm(p, "L", np.array([-4.4, -8.5, 0]) + chain(p, "armR") @ [0, 4, 0] + chain(p, "armR", "foreArmR") @ [0, 5.75, 0] + hold)


a = anim("great_sword", 140)
a.key(0, merge(ready, {"greatHand": (0, 0, 0), "greatHand.scale": .2}))
a.key(8, merge(FISTS, fly, both({"armR": (-108, 62, 40), "foreArmR": (-8, 0, 0), "swordHand": (-20, 0, 0)}), {"torso": (-8, 0, 0), "head": (-16, 0, 0)}), "out")
a.key(16, merge(FISTS, fly, both({"armR": (-168, -12, 6), "foreArmR": (-14, 0, 0), "swordHand": (76, 0, 0)}), {"torso": (-10, 0, 0), "head": (-26, 0, 0)}), "in")
a.key(17, merge(great(168, 0, 76, 0, -10), {"greatHand.scale": .45, "greatHand": (76, 0, 0)}), "l")
a.key(21, merge(great(170, 0, 80, 0, -12), {"greatHand.scale": 1.12}), "out")
a.key(25, merge(great(172, 0, 84, 8, -12), {"greatHand.scale": 1}))
cuts = [
    great(40, -42, -6, -46, 24, 10, 8), great(150, 46, 50, 42, -10, -14, -6), great(88, -60, 20, -60, 8, 0, 0), great(84, 62, 24, 58, 6, 0, 0), great(24, 10, -30, 10, 34, -8, 14),
    great(176, 0, 86, -8, -18, 0, -12), great(52, 50, 0, 50, 22, -18, 8), great(148, -48, 50, -46, -8, 16, -6), great(96, 64, 30, 62, 0, 20, 0), great(92, -62, 28, -60, 4, -20, 0),
]
order = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 4, 5, 0, 3, 7, 6, 2, 8, 9, 1]
for i in range(50):
    a.key(28 + i * 2, cuts[order[i % 20]], "out")
a.key(130, merge(great(60, -20, 10, -20, 14), {"greatHand.scale": .9}))
a.key(131, merge(FISTS, fly, both({"armR": (-60, 40, 40), "foreArmR": (-10, 0, 0), "swordHand": (10, 0, 0)}), {"torso": (4, 0, 0), "head": (0, 0, 0)}), "l")
a.key(140, ready)
a.face = [(0, "fierce")]
a.sword = [(0, "dual"), (17, "great"), (131, "dual")]

a = anim("ground_wave", 66)
def hang(torso, pos, target, legs):
    return aim(palm(palm(merge(FISTS, legs, {"torso": (torso, 0, 0), "head": (-torso * .7, 0, 0), "all.pos": pos}), "R", (-target[0], *target[1:])), "L", target), (0, 1, 0))


a.key(0, ready)
raised = hang(-14, (0, -5, 0), (4.2, -14.5, -5.5), {"legR": (10, 0, 5), "legL": (-16, 0, -5), "shinR": (30, 0, 0), "shinL": (40, 0, 0), "footR": (22, 0, 0), "footL": (14, 0, 0)})
a.key(8, raised, "out")
a.key(11, merge(raised, {"all.pos": (0, -7, 0)}))
stab = hang(36, crouch(48)["all.pos"], (4.6, -1.5, -7), {k: v for k, v in crouch(48, 11, 14).items() if k != "all.pos"})
a.key(14, stab, "in")
a.key(16, merge(stab, {"all.pos": (0, stab["all.pos"][1] + .8, 0)}), "out")
for t in (26, 36, 46):
    a.key(t, merge(stab, {"head": (-25 + (t // 10) % 2 * 5, 0, 0)}))
a.key(54, merge(hang(8, (0, 0, 0), (4.4, -10, -7), {}), crouch(16, 7, 8)))
a.key(66, ready)
a.face = [(0, "fierce")]
a.sword = [(0, "dual")]

a = anim("execution", 82)
a.key(0, ready)
a.key(5, merge(LOW, crouch(28, 6, 10), {"torso": (22, 0, 0), "head": (-14, 0, 0)}), "out")
over = both({"armR": (-150, 20, 34), "foreArmR": (-30, 0, 0), "swordHand": (40, 0, 0)})
a.key(8, merge(FISTS, over, crouch(8, 7, 10), {"torso": (-8, 0, 0), "head": (6, 0, 0)}), "out")
a.key(17, merge(FISTS, over, crouch(10, 7, 12), {"torso": (-12, 0, 0), "head": (10, 0, 0)}))
for i in range(50):
    w, turn, bend = wide[(i * 7 + i // 6) % 6]
    k = 1 if i % 2 else -1
    a.key(18 + i, merge(FISTS, w, {"foreArmR": (-16, 0, 0), "foreArmL": (-16, 0, 0), "torso": (bend * .7 + 6, turn * .8, 0), "head": (-bend * .4, -turn * .7, 0), "all": (0, 0, 5 * k)}), "out")
for t in range(18, 68, 5):
    a.key(t, crouch(16 if (t // 5) % 2 else 26, 8, 16 if (t // 5) % 2 else -8))
a.key(70, merge(FISTS, crouch(30, 10, 18), both({"armR": (34, 0, 70), "foreArmR": (-4, 0, 0), "swordHand": (36, 0, 0)}), {"torso": (26, 0, 0), "head": (-16, 0, 0), "all": (0, 0, 0)}), "out")
a.key(82, ready)
a.face = [(0, "fierce"), (8, "smile"), (17, "fierce")]
a.sword = [(0, "dual")]

OPEN = both({"handR": (-52, 0, 0), "fingersR": (-14, 0, 0)})
CUP = merge(palm(palm({}, "R", (-5.4, -1.2, -2.8), (1, .4, 1)), "L", (-4.2, -4.6, -4.6), (.6, 1, -.4)), {"handR": (-20, 0, -30), "handL": (-30, 0, 30), "fingersR": (-16, 0, 0), "fingersL": (-16, 0, 0)})
PUSH = merge(palm(palm({}, "R", (-1.7, -6.8, -8.2)), "L", (1.7, -6.8, -8.2)), OPEN)
side = {"swordSky": (0, 0, -12), "swordSky.pos": (-17.5, 0, 13), "swordSkyL": (0, 0, 12), "swordSkyL.pos": (17.5, 0, 13)}
a = anim("overload", 214)
a.key(0, merge(ready, {"swordSky": (150, 0, 60), "swordSky.pos": (-6, -10, 9), "swordSkyL": (150, 0, -60), "swordSkyL.pos": (6, -10, 9)}))
a.key(5, merge(FISTS, crouch(18, 6, 8), CROSSED, {"torso": (16, 0, 0), "head": (6, 0, 0)}))
a.key(9, merge(both({"armR": (-40, 60, 74), "foreArmR": (-4, 0, 0), "handR": (0, 0, 0), "fingersR": (4, 0, 0)}), crouch(6, 7, 8), {"torso": (-10, 0, 0), "head": (-8, 0, 0), "swordSky": (150, 0, 60), "swordSky.pos": (-6, -10, 9), "swordSkyL": (150, 0, -60), "swordSkyL.pos": (6, -10, 9)}), "out")
a.key(13, {"swordSky": (-180, 0, 20), "swordSky.pos": (-13, -26, 11), "swordSkyL": (-180, 0, -20), "swordSkyL.pos": (13, -26, 11)}, "out")
a.key(18, side, "in")
a.key(20, {"swordSky": (4, 0, -16), "swordSkyL": (4, 0, 16)}, "out")
a.key(23, {"swordSky": (0, 0, -12), "swordSkyL": (0, 0, 12)})
a.key(22, merge(PUSH, crouch(10, 8, 12), {"torso": (4, 0, 0), "head": (0, 0, 0)}))
a.key(34, merge(CUP, crouch(26, 10, 22), {"torso": (12, 46, 0), "head": (-6, -40, 0)}))
for t in range(42, 84, 6):
    k, g = (1 if (t // 6) % 2 else -1), (t - 36) / 40
    a.key(t, merge(CUP, crouch(28 + 2 * k * g, 10, 24), {"torso": (14 + 1.6 * k * g, 50 + k * g, 0), "head": (-7 + k * g, -43, k * g)}))
a.key(86, merge(PUSH, crouch(34, 11, 34), {"torso": (22, 0, 0), "head": (-18, 0, 0)}), "back")
for t in range(90, 190, 5):
    k = 1 if (t // 5) % 2 else -1
    a.key(t, merge(PUSH, {"torso": (17 + 1.2 * k, .8 * k, 0), "head": (-14, 0, k)}))
a.key(188, crouch(30, 11, 30))
a.key(196, merge(PUSH, LOOSE, crouch(20, 8, 16), {"torso": (22, 0, 0), "head": (8, 0, 0), "armR": (-60, -8, 10), "armL": (-60, 8, -10), "handR": (-20, 0, 0), "handL": (-20, 0, 0)}, side))
a.key(204, merge(both({"armR": (-30, 0, 62), "foreArmR": (-10, 0, 0), "handR": (0, 0, 0), "fingersR": (0, 0, 0), "swordHand": (0, 0, 0)}), crouch(6, 7, 8), {"torso": (-4, 0, 0), "head": (0, 0, 0), "swordSky": (120, 0, 40), "swordSky.pos": (-8, -9, 9), "swordSkyL": (120, 0, -40), "swordSkyL.pos": (8, -9, 9)}), "in")
a.key(207, merge(FISTS, both({"armR": (-24, 0, 66), "swordHand": (-10, 0, 0)}), {"torso": (-6, 0, 0)}), "out")
a.key(214, ready)
a.face = [(0, "fierce"), (24, "closed"), (52, "fierce")]
a.sword = [(0, "dual"), (9, "ground"), (204, "dual")]


FLOAT = {"legR": (-10, 0, 3), "legL": (12, 0, -3), "shinR": (18, 0, 0), "shinL": (34, 0, 0), "footR": (26, 0, -2), "footL": (32, 0, 2)}
HOVER = merge(REST, FLOAT, POCKET, {"head": (4, 0, 0)})

a = anim("idle_singularity", 120, True)
a.key(0, HOVER)
a.key(60, merge(HOVER, {"torso": (3, 0, 1), "head": (0, 0, -2), "legR": (-6, 0, 4), "legL": (17, 0, -4), "shinR": (24, 0, 0), "shinL": (42, 0, 0), "armR": (1.5, 0, 21.5), "armL": (1.5, 0, -21.5)}))
a.key(120, HOVER)
a.face = [(0, "neutral"), (84, "closed"), (87, "neutral")]

a = anim("sleep_singularity", 120, True)
stand = merge(REST, LEGS, POCKET, {"torso": (3, 0, 0), "head": (13, 0, 0)})
a.key(0, stand).key(60, merge(stand, {"torso": (5, 0, 0), "head": (15, 0, 0), "armR": (1.5, 0, 21.5), "armL": (1.5, 0, -21.5)})).key(120, stand)
a.face = [(0, "closed")]

a = anim("devour", 36)
a.key(0, {"head": (0, 0, 0), "torso": (0, 0, 0)})
a.key(4, {"head": (38, 0, 0), "torso": (10, 0, 0)}, "out")
a.key(9, {"head": (40, 0, 0), "torso": (11, 0, 0)})
a.key(12, {"head": (-7, 0, 0), "torso": (-5, 0, 0)}, "back")
a.key(28, {"head": (-4, 0, 0), "torso": (-3, 0, 0)})
a.key(36, {"head": (0, 0, 0), "torso": (0, 0, 0)})
a.face = [(0, "closed"), (10, "fierce")]

a = anim("palm", 48)
a.key(0, HOVER)
a.key(7, merge(HOVER, {"armR": (24, 0, 30), "foreArmR": (-66, -14, 0), "handR": (0, 0, 0), "fingersR": (-26, 0, 0)}))
a.key(18, merge(HOVER, OPEN_HAND_R, {"torso": (-7, -8, 0), "head": (-2, 6, 0), "armR": (-150, 0, 10), "foreArmR": (-22, 0, 0), "handR": (-14, 0, 0)}), "out")
a.key(22, merge(HOVER, OPEN_HAND_R, {"torso": (-8, -8, 0), "head": (-2, 6, 0), "armR": (-154, 0, 10), "foreArmR": (-20, 0, 0), "handR": (-18, 0, 0)}))
a.key(29, merge(HOVER, OPEN_HAND_R, {"torso": (15, 8, 0), "head": (2, -6, 0), "armR": (-56, 0, 6), "foreArmR": (-8, 0, 0), "handR": (-38, 0, 0), "legL": (22, 0, -4)}))
a.key(39, merge(HOVER, OPEN_HAND_R, {"torso": (13, 8, 0), "head": (0, -6, 0), "armR": (-54, 0, 6), "foreArmR": (-8, 0, 0), "handR": (-38, 0, 0), "legL": (20, 0, -4)}))
a.key(48, HOVER)
a.face = [(0, "neutral"), (18, "smile"), (29, "fierce"), (42, "neutral")]

a = anim("nova", 52)
a.key(0, HOVER)
a.key(17, merge(HOVER, {"torso": (13, 0, 0), "head": (16, 0, 0), "legR": (-30, 0, 4), "legL": (-18, 0, -4), "shinR": (46, 0, 0), "shinL": (50, 0, 0)}))
a.key(22, merge(HOVER, {"torso": (-13, 0, 0), "head": (-6, 0, 0), "legR": (14, 0, 7), "legL": (22, 0, -7), "shinR": (12, 0, 0), "shinL": (20, 0, 0)}), "back")
a.key(36, merge(HOVER, {"torso": (-9, 0, 0), "head": (-4, 0, 0), "legR": (8, 0, 6), "legL": (20, 0, -6)}))
a.key(52, HOVER)
a.face = [(0, "neutral"), (6, "closed"), (19, "fierce"), (44, "neutral")]

a = anim("rift", 226)
a.key(0, HOVER)
a.key(4, merge(HOVER, {"head": (14, 0, 0)}), "out")
a.key(7, merge(HOVER, {"torso": (-5, 0, 0), "head": (-7, 0, 0)}), "back")
for t in range(37, 188, 30):
    k = (t // 30) % 2
    a.key(t, merge(HOVER, {"torso": (-4 + 3 * k, 0, k), "head": (-3 + 2 * k, 0, 7 - 5 * k), "legL": (12 + 5 * k, 0, -3), "shinL": (34 + 7 * k, 0, 0)}))
a.key(192, merge(HOVER, {"torso": (-7, 0, 0), "head": (-5, 0, 0)}), "out")
a.key(210, merge(HOVER, {"torso": (-3, 0, 0), "head": (0, 0, 0)}))
a.key(226, HOVER)
a.face = [(0, "closed"), (6, "fierce"), (212, "neutral")]

a = anim("kick", 54)
a.key(0, merge(HOVER, {"torso": (-6, -20, 0), "legR": (24, 0, 5), "shinR": (70, 0, 0)}))
a.key(5, merge(HOVER, {"torso": (8, -34, 0), "head": (0, 28, 0), "legR": (34, 0, 8), "shinR": (96, 0, 0), "legL": (-8, 0, -4), "shinL": (16, 0, 0)}))
a.key(8, merge(HOVER, {"torso": (-26, 26, 0), "head": (14, -20, 0), "legR": (-98, 0, 6), "shinR": (2, 0, 0), "footR": (34, 0, 0), "legL": (14, 0, -6), "shinL": (12, 0, 0)}), "out")
a.key(15, merge(HOVER, {"torso": (-22, 22, 0), "head": (12, -18, 0), "legR": (-88, 0, 6), "shinR": (8, 0, 0), "footR": (30, 0, 0), "legL": (12, 0, -6), "shinL": (16, 0, 0)}))
a.key(26, HOVER)
a.key(54, HOVER)
a.face = [(0, "fierce"), (20, "smile"), (44, "neutral")]

a = anim("collapse", 320)
high = merge(POCKET_L, OPEN_HAND_R, {"armR": (-172, 0, 8), "foreArmR": (-6, 0, 0), "handR": (-62, 0, 0)})
a.key(0, HOVER)
a.key(9, merge(HOVER, LEGS, {"armR": (24, 0, 30), "foreArmR": (-66, -14, 0), "handR": (0, 0, 0), "fingersR": (-26, 0, 0)}))
a.key(20, merge(REST, LEGS, high, {"torso": (-8, -6, 0), "head": (-24, 4, 0)}), "back")
for t, k in ((38, 1), (56, 0)):
    a.key(t, merge(REST, LEGS, high, {"armR": (-172 + 4 * k, 0, 8 + 3 * k), "torso": (-8 + 2 * k, -6, 0), "head": (-24 + 3 * k, 4, 3 * k)}))
a.key(68, merge(REST, LEGS, POCKET_L, {"head": (6, 0, 0), "armR": (24, 0, 30), "foreArmR": (-66, -14, 0), "handR": (0, 0, 0), "fingersR": (-26, 0, 0)}))
a.key(78, merge(REST, LEGS, POCKET, {"head": (4, 0, 0)}))
for n, t in enumerate(range(88, 158, 10)):
    s = 1 if n % 2 else -1
    a.key(t, merge(POCKET, {"all": (0, 0, 0), "all.pos": (0, .7, 0), "torso": (4, 3 * s, 0), "head": (3, -3 * s, 0), "legR": (-24 * s, 0, 2), "legL": (24 * s, 0, -2), "shinR": (8 + 10 * max(0, -s), 0, 0), "shinL": (8 + 10 * max(0, s), 0, 0), "footR": (6 * s, 0, 0), "footL": (-6 * s, 0, 0)}))
    a.key(t + 5, merge({"all.pos": (0, -.2, 0), "shinR": (34 if s < 0 else 4, 0, 0), "shinL": (34 if s > 0 else 4, 0, 0)}))
a.key(166, HOVER)
a.key(320, HOVER)
a.face = [(0, "neutral"), (18, "fierce"), (66, "neutral"), (112, "closed"), (116, "neutral")]

a = anim("death_singularity", 170)
a.key(0, HOVER)
a.key(6, merge(HOVER, {"torso": (22, 0, 0), "head": (24, 0, 0)}), "out")
a.key(18, merge(HOVER, LOOSE, arms(-18, 40, -30), {"torso": (-18, 0, 0), "head": (-22, 0, 6), "all": (0, 0, 0), "all.pos": (0, 0, 0), "all.scale": 1}))
a.key(34, merge(LOOSE, arms(-70, 34, -20), {"torso": (24, 0, 0), "head": (-12, 0, 0), "all": (-24, 0, 20), "all.pos": (0, -5, 9), "all.scale": .86, "legR": (-60, 0, 8), "legL": (-44, 0, -8), "shinR": (40, 0, 0), "shinL": (54, 0, 0)}))
a.key(56, merge(LOOSE, arms(-120, 20, -10), {"torso": (40, 0, 0), "head": (10, 0, 0), "all": (-70, 0, 420), "all.pos": (0, -11, 22.6), "all.scale": .02, "legR": (-96, 0, 4), "legL": (-90, 0, -4), "shinR": (100, 0, 0), "shinL": (104, 0, 0)}), "in")
a.key(170, {"all.scale": .02})
a.face = [(0, "hurt"), (16, "neutral"), (30, "closed")]


def secondary(pose):
    def rx(b):
        return pose.get(b, {}).get("rot", (0, 0, 0))[0]

    def add(b, x):
        o = p.get(b, {})
        r = o.get("rot", (0, 0, 0))
        p[b] = {**o, "rot": (r[0] + x, r[1], r[2])}
    p = dict(pose)
    R, L = rx("legR"), rx("legL")
    add("skirtFR", max(-80, min(0, R + 18) * .9))
    add("skirtFL", max(-80, min(0, L + 18) * .9))
    add("skirtBR", min(70, max(0, R - 18) * .9))
    add("skirtBL", min(70, max(0, L - 18) * .9))
    tilt = rx("torso") + rx("head") + min(0, max(-60, rx("all")))
    back = max(0, min(70, -tilt))
    for n in "ABCDE":
        add("back%s1" % n, back * .7 - max(0, min(12, (tilt - 30) * .3)))
    for n in "RL":
        add("lock%s1" % n, max(-60, min(12, -tilt * .8)))
    return p


def export(path):
    os.makedirs(path, exist_ok=True)
    for n, an in A.items():
        with open(os.path.join(path, n + ".json"), "w") as f:
            d = an.json()
            bones = d.pop("bones")
            f.write("{\n" + "".join('  "%s": %s,\n' % (k, json.dumps(v)) for k, v in d.items()) + '  "bones": {\n' +
                    ",\n".join('    "%s": %s' % (b, json.dumps(c, separators=(",", ":"))) for b, c in bones.items()) + "\n  }\n}\n")
