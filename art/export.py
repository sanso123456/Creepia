import json
import os
from PIL import Image
import anims
import effects
import icons
from core import FACES as _F
from creepia_model import TEX_H, TEX_W, sword_root
from poses import POCKET
from preview import DEEP, P1, P2, baked, electrified, expr, singularity

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main")
ASSETS = os.path.join(ROOT, "resources", "assets", "creepia")


def out(*p):
    f = os.path.join(ASSETS, *p)
    os.makedirs(os.path.dirname(f), exist_ok=True)
    return f


def save(img, *p):
    (img if isinstance(img, Image.Image) else Image.fromarray(img)).save(out(*p), optimize=True)


def text(s, *p):
    with open(out(*p), "w") as f:
        f.write(s)


def num(v):
    v = round(float(v), 4)
    return (str(int(v)) if v == int(v) else repr(v)) + "F" * (v != int(v))


def java(root, sword):
    def cubes(p):
        r = []
        for c in p.cubes:
            a = [*c.uv, *c.o, *c.s] + ([c.grow] if c.grow else [])
            r.append("c(%s)" % ", ".join(num(v) for v in a))
        return r

    names = {}
    lines = []

    def rec(p, parent):
        a = [parent, '"%s"' % p.name] + [num(v) for v in p.pivot]
        if any(p.rot):
            a += [num(v) for v in p.rot]
        fn = "r" if any(p.rot) else "p"
        call = "%s(%s)" % (fn, ", ".join(a + cubes(p)))
        if p.children:
            var = p.name[0].lower() + p.name[1:]
            n = names[var] = names.get(var, 0) + 1
            var += str(n) if n > 1 else ""
            lines.append("        PartDefinition %s = %s;" % (var, call))
            for c in p.children:
                rec(c, var)
        else:
            lines.append("        %s;" % call)

    for c in root.children:
        rec(c, "root")
    body = "\n".join(lines)
    lines.clear()
    names.clear()
    for c in sword.children:
        rec(c, "root")
    blade = "\n".join(lines)
    return """package com.creepia.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class CreepiaGeometry {
    private static final int WIDTH = %d, HEIGHT = %d;

    private final float inflate;

    private CreepiaGeometry(float inflate) {
        this.inflate = inflate;
    }

    public static LayerDefinition body(float inflate) {
        MeshDefinition mesh = new MeshDefinition();
        new CreepiaGeometry(inflate).buildBody(mesh.getRoot());
        return LayerDefinition.create(mesh, WIDTH, HEIGHT);
    }

    public static LayerDefinition sword() {
        MeshDefinition mesh = new MeshDefinition();
        new CreepiaGeometry(0).buildSword(mesh.getRoot());
        return LayerDefinition.create(mesh, WIDTH, HEIGHT);
    }

    private static float[] c(float... box) {
        return box;
    }

    private PartDefinition p(PartDefinition parent, String name, float x, float y, float z, float[]... boxes) {
        return r(parent, name, x, y, z, 0, 0, 0, boxes);
    }

    private PartDefinition r(PartDefinition parent, String name, float x, float y, float z, float rx, float ry, float rz, float[]... boxes) {
        CubeListBuilder list = CubeListBuilder.create();
        for (float[] b : boxes) {
            list.texOffs((int) b[0], (int) b[1]).addBox(b[2], b[3], b[4], b[5], b[6], b[7], new CubeDeformation(inflate + (b.length > 8 ? b[8] : 0)));
        }
        float d = (float) (Math.PI / 180);
        return parent.addOrReplaceChild(name, list, PartPose.offsetAndRotation(x, y, z, rx * d, ry * d, rz * d));
    }

    private void buildBody(PartDefinition root) {
%s
    }

    private void buildSword(PartDefinition root) {
%s
    }
}
""" % (TEX_W, TEX_H, body, blade)


if __name__ == "__main__":
    bake = baked()
    root, img, glow, used = bake
    print("texture rows used: %d of %d" % (used, TEX_H))
    sr = sword_root()
    for a, b in zip(sr.find("sword").cubes, root.find("swordS").cubes):
        a.uv = b.uv
    with open(os.path.join(ROOT, "java", "com", "creepia", "client", "model", "CreepiaGeometry.java"), "w") as f:
        f.write(java(root, sr))
    volt = electrified(bake)
    save(img, "textures", "entity", "creepia.png")
    save(glow, "textures", "entity", "creepia_glow.png")
    save(volt[1], "textures", "entity", "creepia_electrification.png")
    save(volt[2], "textures", "entity", "creepia_electrification_glow.png")
    void = singularity(bake)
    save(void[1], "textures", "entity", "creepia_singularity.png")
    save(void[2], "textures", "entity", "creepia_singularity_glow.png")
    save(effects.aura(), "textures", "entity", "creepia_aura.png")
    save(effects.charge(), "textures", "entity", "charge.png")
    save(effects.ray(), "textures", "entity", "ray.png")
    save(effects.ball(), "textures", "entity", "ball.png")
    save(effects.meteor(), "textures", "entity", "meteor.png")
    anims.export(out("creepia_animations", ""))
    for n, frames in effects.SPRITES.items():
        ids = []
        for k, im in enumerate(frames):
            name = n + ("_%d" % k if len(frames) > 1 else "")
            save(im, "textures", "particle", name + ".png")
            ids.append("creepia:" + name)
        text(json.dumps({"textures": ids}, indent=2) + "\n", "particles", n + ".json")
    save(effects.bind_icon(), "textures", "mob_effect", "bind.png")
    save(icons.bars(), "textures", "gui", "boss_bar.png")
    save(icons.holes(), "textures", "gui", "boss_holes.png")
    icons.logo(bake, P1, P2, expr, POCKET).save(os.path.join(ROOT, "resources", "creepia_logo.png"), optimize=True)
    save(icons.boss_sheet(bake, volt, P1, P2, DEEP, expr), "textures", "gui", "boss_icons.png")
    head = {"parent": "builtin/entity", "gui_light": "front", "textures": {"particle": "minecraft:item/spawn_egg"}, "display": {
        "gui": {"rotation": [18, 208, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "head": {"rotation": [0, 180, 0], "translation": [0, 13, 0], "scale": [1, 1, 1]},
        "thirdperson_righthand": {"rotation": [45, 205, 0], "translation": [0, 3, 0], "scale": [0.55, 0.55, 0.55]},
        "firstperson_righthand": {"rotation": [0, 150, 0], "translation": [0, 4, 0], "scale": [0.42, 0.42, 0.42]},
        "firstperson_lefthand": {"rotation": [0, 210, 0], "translation": [0, 4, 0], "scale": [0.42, 0.42, 0.42]}}}
    for name in ("creepia", "creepia_electrification", "creepia_singularity"):
        text(json.dumps(head, indent=2) + "\n", "models", "item", name + "_spawn_egg.json")
