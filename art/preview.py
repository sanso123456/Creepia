import os
from core import *
from creepia_model import *
from materials import ELECTRIFIED, MATERIALS, SINGULARITY

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "preview", "")
os.makedirs(OUT, exist_ok=True)


def baked():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    img, glow = paint(root, TEX_W, TEX_H, MATERIALS)
    return root, img, glow, used


def electrified(bake):
    root, _, _, used = bake
    return (root, *paint(root, TEX_W, TEX_H, ELECTRIFIED), used)


def singularity(bake):
    root, _, _, used = bake
    return (root, *paint(root, TEX_W, TEX_H, SINGULARITY), used)


P1 = {}
DEEP = {"hoodOpen": False, "hoodDeep": True}
P2 = {"hoodUp": False, "hoodDown": True, "hairBack": True, "collarUp": False}


def expr(e, base):
    d = dict(base)
    for f in FACES:
        d["face_" + f] = f == e
    return d


if __name__ == "__main__":
    root, img, glow, used = baked()
    print("used v", used)
    Image.fromarray(img).save(OUT + "tex.png")
    from poses import POCKET
    ims = []
    for v in (P1, P2):
        for yaw in (0, 35, 90, 180, 215):
            ims.append(render(root, img, TEX_W, TEX_H, POCKET, v, yaw=yaw, pitch=5, size=(420, 700), center=(0, 6.5, 0), scale=18, persp=140))
    sheet(ims, 5).save(OUT + "p1.png")
    ims = [render(root, img, TEX_W, TEX_H, {}, expr(e, P2), yaw=0, pitch=0, size=(420, 420), center=(0, -3, 0), scale=36) for e in FACES]
    ims += [render(root, img, TEX_W, TEX_H, {}, expr("neutral", P1), yaw=y, pitch=pp, size=(420, 420), center=(0, -4, 0), scale=28) for y, pp in ((0, 0), (25, 10), (-140, 20))]
    sheet(ims, 3).save(OUT + "face.png")
    sr = sword_root()
    for ca, cb in zip(sr.find("sword").cubes, root.find("swordS").cubes):
        ca.uv = cb.uv
    ims = [render(sr, img, TEX_W, TEX_H, {}, None, yaw=y, pitch=0, size=(300, 800), center=(0, -11, 0), scale=22, glow=glow) for y in (0, 40, 90)]
    sheet(ims, 3).save(OUT + "sword.png")
