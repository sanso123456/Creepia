package com.creepia.client.render;

import com.creepia.fx.Tint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Shocks {
    private static final int SHOWN = 5, KEPT = 24;
    private static final float LEAST = 2;

    private static final class Shock {
        final Vec3 at;
        final float radius, life, scorch;
        final boolean fire;
        final Tint tint;
        final long start;

        Shock(Vec3 at, float radius, Tint tint, boolean fire, long start) {
            this.at = at;
            this.radius = radius;
            this.tint = tint;
            this.fire = fire;
            this.start = start;
            life = Mth.clamp(6 + radius * 0.7F, 8, 26);
            scorch = fire && radius >= 3 ? 34 + Math.min(40, radius * 4) : 0;
        }

        float age(float partial) {
            return Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime() - start + partial;
        }

        double weight(Vec3 eye, float partial) {
            float age = age(partial);
            return radius * (age < life ? 3 - 2 * age / life : 0.4) / (6 + at.distanceTo(eye));
        }
    }

    private static final List<Shock> SHOCKS = new ArrayList<>();
    private static ClientLevel world;

    private Shocks() {
    }

    public static boolean covers(float radius) {
        return radius >= LEAST && Shades.ready();
    }

    public static void add(ClientLevel level, Vec3 at, float radius, Tint tint, boolean fire) {
        if (level != world) {
            SHOCKS.clear();
            world = level;
        }
        if (radius < LEAST || SHOCKS.stream().anyMatch(s -> s.fire == fire && s.radius >= radius * 0.8F && level.getGameTime() - s.start < 3 && s.at.distanceToSqr(at) < radius * radius * 0.3)) {
            return;
        }
        SHOCKS.add(new Shock(at, radius, tint, fire, level.getGameTime()));
        if (SHOCKS.size() > KEPT) {
            SHOCKS.remove(0);
        }
    }

    static void draw(Vec3 eye, float partial) {
        if (Minecraft.getInstance().level != world) {
            SHOCKS.clear();
            return;
        }
        SHOCKS.removeIf(s -> s.age(partial) > Math.max(s.life, s.scorch) || s.age(partial) < -1);
        SHOCKS.stream().filter(s -> s.at.distanceToSqr(eye) < 160 * 160).sorted(Comparator.comparingDouble((Shock s) -> -s.weight(eye, partial))).limit(SHOWN).forEach(s -> {
            float age = Math.max(0, s.age(partial)), k = Math.min(1, age / s.life), left = 1 - k, out = 1 - left * left * left;
            Shades.Blast blast = new Shades.Blast(s.at.subtract(eye)).tint(s.tint);
            if (k < 1) {
                float reach = s.radius * (s.fire ? 2.3F : 1);
                blast.wave(reach * out, 0.35F + s.radius * 0.11F, (s.fire ? 0.8F : 1) * left * left, 0.85F * left);
                if (s.fire) {
                    blast.light(1.5F * left * left * left, s.radius * 4.5F);
                }
            }
            if (s.scorch > 0 && age < s.scorch) {
                float cooled = 1 - age / s.scorch;
                blast.scorch(cooled * Math.min(1, age / 2), s.radius * 1.25F, age);
            }
            blast.draw();
        });
    }
}
