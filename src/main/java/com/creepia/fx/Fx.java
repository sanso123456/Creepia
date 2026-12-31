package com.creepia.fx;

import com.creepia.CreepiaRegistry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public final class Fx {
    private static final double RANGE = 128;

    private Fx() {
    }

    public static void send(ServerLevel level, Supplier<ParticleType<FxOptions>> type, Vec3 pos, Vec3 motion, float size, float yaw, float roll, int life, boolean charged) {
        FxOptions options = new FxOptions(type.get(), size, yaw, roll, life, charged);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) < RANGE * RANGE) {
                level.sendParticles(player, options, true, pos.x, pos.y, pos.z, 0, motion.x, motion.y, motion.z, 1);
            }
        }
    }

    public static void blast(ServerLevel level, Vec3 pos, float radius, boolean charged) {
        send(level, CreepiaRegistry.BLAST, pos, Vec3.ZERO, radius, 0, 0, 0, charged);
        sound(level, pos, SoundEvents.GENERIC_EXPLODE, Math.min(4, 0.6F + radius * 0.35F), Math.max(0.55F, 1.35F - radius * 0.09F));
    }

    public static void blink(ServerLevel level, Vec3 feet, boolean charged) {
        for (int i = 0; i < 16; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 0.2 + level.random.nextDouble() * 0.4;
            Vec3 out = new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r);
            Vec3 at = feet.add(out).add(0, level.random.nextDouble() * 1.8, 0);
            if (i % 2 == 0) {
                send(level, CreepiaRegistry.SPARK, at, out.scale(0.25).add(0, 0.05, 0), 0.09F, 0, 0, 14, charged);
            } else {
                send(level, CreepiaRegistry.STREAK, at, new Vec3(0, 0.12 + level.random.nextDouble() * 0.12, 0), 0.5F, 0, 0, 9, charged);
            }
        }
        send(level, CreepiaRegistry.GLOW, feet.add(0, 1, 0), Vec3.ZERO, 1.5F, 0, 0, 0, charged);
        sound(level, feet, SoundEvents.ENDERMAN_TELEPORT, 1, 1.5F);
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, pitch * (0.95F + level.random.nextFloat() * 0.1F));
    }
}
