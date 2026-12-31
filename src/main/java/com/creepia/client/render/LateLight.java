package com.creepia.client.render;

import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.VoidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class LateLight {
    private static final int OWNERS = 4;

    private LateLight() {
    }

    public static void draw(PoseStack view, Vec3 eye, float partial, List<SingularityCreepia> owners, List<VoidEntity> holes) {
        if (!Shades.ready()) {
            return;
        }
        Shades.begin(view);
        Comparator<Entity> near = Comparator.comparingDouble(e -> e.getPosition(partial).distanceToSqr(eye));
        List<Entity> all = new ArrayList<>(owners.stream().sorted(near).limit(OWNERS).toList());
        holes.stream().filter(e -> !e.isRemoved()).forEach(all::add);
        all.sort(near.reversed());
        Shocks.draw(eye, partial);
        for (Entity e : all) {
            if (e instanceof SingularityCreepia owner) {
                SingularityRenderer.drawLate(owner, partial, eye);
            } else if (e instanceof VoidEntity hole) {
                VoidRenderer.drawLate(hole, partial, eye);
            }
        }
        Shades.end();
    }

    public static void sky(PoseStack view, Vec3 hole, float dark, float pull, float flash, float time) {
        Shades.begin(view);
        Shades.sky(hole, dark, pull, flash, time);
        Shades.end();
    }
}
