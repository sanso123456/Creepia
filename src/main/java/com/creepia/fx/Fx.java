package com.creepia.fx;

import com.creepia.CreepiaRegistry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class Fx {
    private static final double RANGE = 128;

    private Fx() {
    }

    private static final int BLAST_GAP = 3;
    private static final double BLAST_NEAR = 14;

    private record Blast(ServerLevel level, long time, Vec3 at) {
    }

    private static final List<Blast> BLASTS = new ArrayList<>();

    public static void send(ServerLevel level, Supplier<ParticleType<FxOptions>> type, Vec3 pos, Vec3 motion, float size, float yaw, float roll, int life, Tint tint) {
        FxOptions options = new FxOptions(type.get(), size, yaw, roll, life, tint);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) < RANGE * RANGE) {
                level.sendParticles(player, options, true, pos.x, pos.y, pos.z, 0, motion.x, motion.y, motion.z, 1);
            }
        }
    }

    public static void blast(ServerLevel level, Vec3 pos, float radius, Tint tint) {
        send(level, CreepiaRegistry.BLAST, pos, Vec3.ZERO, radius, 0, 0, 0, tint);
        sound(level, pos, CreepiaRegistry.SMALL_BLAST.get(), Math.min(4, 0.6F + radius * 0.35F), Math.max(0.65F, 1.25F - radius * 0.07F));
    }

    public static void blink(ServerLevel level, Vec3 feet, Tint tint) {
        for (int i = 0; i < 16; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 0.2 + level.random.nextDouble() * 0.4;
            Vec3 out = new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r);
            Vec3 at = feet.add(out).add(0, level.random.nextDouble() * 1.8, 0);
            if (i % 2 == 0) {
                send(level, CreepiaRegistry.SPARK, at, out.scale(0.25).add(0, 0.05, 0), 0.09F, 0, 0, 14, tint);
            } else {
                send(level, CreepiaRegistry.STREAK, at, new Vec3(0, 0.12 + level.random.nextDouble() * 0.12, 0), 0.5F, 0, 0, 9, tint);
            }
        }
        send(level, CreepiaRegistry.GLOW, feet.add(0, 1, 0), Vec3.ZERO, 1.5F, 0, 0, 0, tint);
        sound(level, feet, CreepiaRegistry.WARP.get(), 1.3F, 1.05F);
    }

    public static void cue(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        if (sound == CreepiaRegistry.SMALL_BLAST.get()) {
            long now = level.getGameTime();
            BLASTS.removeIf(b -> b.level != level || b.time > now || now - b.time >= BLAST_GAP);
            if (BLASTS.stream().filter(b -> b.at.distanceToSqr(pos) < BLAST_NEAR * BLAST_NEAR).count() >= 2) {
                return;
            }
            BLASTS.add(new Blast(level, now, pos));
        }
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, pitch * (0.95F + level.random.nextFloat() * 0.1F));
    }
}
