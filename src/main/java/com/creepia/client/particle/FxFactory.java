package com.creepia.client.particle;

import com.creepia.CreepiaRegistry;
import com.creepia.client.CameraShake;
import com.creepia.client.render.Shocks;
import com.creepia.fx.FxOptions;
import com.creepia.fx.Tint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

import java.util.function.Supplier;

public final class FxFactory {
    private static SpriteSet puffs, glow, ring, sparks, bolt;
    private static float crowd;
    private static long crowdTime;

    private FxFactory() {
    }

    private interface Maker {
        FxParticle make(ClientLevel level, double x, double y, double z, FxOptions options, SpriteSet sprites);
    }

    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CreepiaRegistry.BLAST.get(), sprites -> {
            puffs = sprites;
            return (options, level, x, y, z, dx, dy, dz) -> {
                blast(level, new Vec3(x, y, z), options.size(), options.tint());
                return null;
            };
        });
        event.registerSpriteSet(CreepiaRegistry.LINE.get(), sprites -> (options, level, x, y, z, dx, dy, dz) -> {
            line(level, new Vec3(x, y, z), new Vec3(dx, dy, dz), options.size(), options.tint());
            return null;
        });
        simple(event, CreepiaRegistry.GLOW, (level, x, y, z, options, sprites) -> new Sprites.Glow(level, x, y, z, options));
        simple(event, CreepiaRegistry.SPARK, Sprites.Spark::new);
        simple(event, CreepiaRegistry.HEART, (level, x, y, z, options, sprites) -> new Sprites.Heart(level, x, y, z, options));
        simple(event, CreepiaRegistry.STREAK, (level, x, y, z, options, sprites) -> new Sprites.Streak(level, x, y, z, options));
        simple(event, CreepiaRegistry.RING, (level, x, y, z, options, sprites) -> {
            if (options.size() >= 5) {
                Shocks.add(level, new Vec3(x, y, z), options.size(), options.tint(), false);
            }
            return options.size() >= 5 && Shocks.covers(options.size()) ? null : new Shapes.Ring(level, x, y, z, options);
        });
        simple(event, CreepiaRegistry.SLASH, (level, x, y, z, options, sprites) -> new Shapes.Slash(level, x, y, z, options));
        simple(event, CreepiaRegistry.CROSS, (level, x, y, z, options, sprites) -> new Shapes.Cross(level, x, y, z, options));
        simple(event, CreepiaRegistry.CRACK, (level, x, y, z, options, sprites) -> new Shapes.Crack(level, x, y, z, options));
        simple(event, CreepiaRegistry.BOLT, (level, x, y, z, options, sprites) -> new Shapes.Bolt(level, x, y, z, options));
    }

    private static void simple(RegisterParticleProvidersEvent event, Supplier<ParticleType<FxOptions>> type, Maker maker) {
        event.registerSpriteSet(type.get(), sprites -> {
            if (type == CreepiaRegistry.GLOW) {
                glow = sprites;
            } else if (type == CreepiaRegistry.RING) {
                ring = sprites;
            } else if (type == CreepiaRegistry.SPARK) {
                sparks = sprites;
            } else if (type == CreepiaRegistry.BOLT) {
                bolt = sprites;
            }
            return (options, level, x, y, z, dx, dy, dz) -> {
                FxParticle particle = maker.make(level, x, y, z, options, sprites);
                if (particle == null) {
                    return null;
                }
                if (type == CreepiaRegistry.CRACK) {
                    particle.setSprite(sprites.get(options.tint().ordinal(), 2));
                } else if (type != CreepiaRegistry.SPARK) {
                    particle.pickSprite(sprites);
                }
                particle.motion(dx, dy, dz);
                return particle;
            };
        });
    }

    private static void blast(ClientLevel level, Vec3 at, float radius, Tint tint) {
        boolean charged = tint != Tint.FIRE;
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        RandomSource random = level.random;
        float amount = amount();
        if (charged) {
            amount *= crowded(level);
        }
        CameraShake.add(at, charged && radius < 2 ? radius * 0.3F : radius);
        Shocks.add(level, at, radius, tint, true);

        boolean swarming = charged && radius < 2 && crowd > 12;
        if (!swarming || random.nextInt(6) == 0) {
            add(engine, new Sprites.Glow(level, at.x, at.y, at.z, new FxOptions(CreepiaRegistry.GLOW.get(), radius * 1.5F, 0, 0, 6, tint)), glow, Vec3.ZERO);
        }

        int count = Math.round(Mth.clamp(8 + radius * radius * 2.2F, 10, 120) * amount);
        for (int i = 0; i < count; i++) {
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.75 + 0.3, random.nextGaussian()).normalize();
            double far = Math.cbrt(random.nextDouble());
            Vec3 pos = at.add(dir.scale(radius * far * 0.4));
            float size = Math.min(1.05F, radius * 0.22F + 0.1F) * (1.25F - 0.6F * (float) far) * (0.8F + random.nextFloat() * 0.4F);
            Sprites.Puff puff = new Sprites.Puff(level, pos.x, pos.y, pos.z, Sprites.plain(radius, tint), puffs, size, 8 + random.nextInt(7) + (int) Math.min(8, radius * 1.4F));
            if (swarming) {
                puff.ripen(i % 4 + random.nextInt(3));
            }
            double speed = radius * far * 0.085;
            puff.setParticleSpeed(dir.x * speed, dir.y * speed, dir.z * speed);
            engine.add(puff);
        }

        FxOptions spark = new FxOptions(CreepiaRegistry.SPARK.get(), 0.07F + radius * 0.008F, 0, 0, 0, tint);
        count = Math.round(Math.min(5 + radius * 4, 36) * amount);
        for (int i = 0; i < count; i++) {
            Vec3 dir = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()) + 0.3, random.nextGaussian()).normalize().scale(0.12 + random.nextDouble() * (0.12 + radius * 0.055));
            engine.add(with(new Sprites.Spark(level, at.x, at.y, at.z, spark, sparks), dir));
        }

        double floor = FxParticle.ground(level, at.x, at.y, at.z);
        if (floor == at.y || at.y - floor > radius * 0.8 + 0.6 || swarming && random.nextInt(3) > 0) {
            return;
        }
        if (!Shocks.covers(radius)) {
            add(engine, new Shapes.Ring(level, at.x, floor + 0.08, at.z, new FxOptions(CreepiaRegistry.RING.get(), radius * 1.45F, 0, 0, 9, tint)), ring, Vec3.ZERO);
        }
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, floor - 0.1, at.z));
        if (ground.getRenderShape() == RenderShape.MODEL) {
            count = Math.round(Math.min(radius * 1.6F, 9) * amount);
            for (int i = 0; i < count; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = radius * 0.5 * Math.sqrt(random.nextDouble());
                Debris piece = new Debris(level, at.x + Math.cos(a) * r, floor + 0.1, at.z + Math.sin(a) * r, ground, 0.14F + random.nextFloat() * (0.14F + Math.min(radius, 6) * 0.05F));
                double out = 0.05 + random.nextDouble() * 0.04 * radius;
                piece.motion(Math.cos(a) * out, 0.28 + random.nextDouble() * (0.2 + 0.05 * Math.min(radius, 6)), Math.sin(a) * out);
                engine.add(piece);
            }
        }
    }

    private static float amount() {
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        return setting == ParticleStatus.ALL ? 1 : setting == ParticleStatus.DECREASED ? 0.6F : 0.3F;
    }

    private static float crowded(ClientLevel level) {
        long now = level.getGameTime();
        crowd = crowd * (float) Math.pow(0.85, Mth.clamp(now - crowdTime, 0, 60)) + 1;
        crowdTime = now;
        return Math.min(1, 45 / crowd);
    }

    private static void line(ClientLevel level, Vec3 from, Vec3 way, float radius, Tint tint) {
        boolean charged = tint != Tint.FIRE;
        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        RandomSource random = level.random;
        double length = way.length();
        Vec3 dir = way.normalize(), eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        CameraShake.add(from.add(dir.scale(Mth.clamp(eye.subtract(from).dot(dir), 0, length))), radius);
        add(engine, new Shapes.Bolt(level, from.x, from.y, from.z, new FxOptions(CreepiaRegistry.BOLT.get(), radius * 1.5F, 0, 0, 6, tint)), bolt, way);
        add(engine, new Shapes.Bolt(level, from.x, from.y, from.z, new FxOptions(CreepiaRegistry.BOLT.get(), radius * 0.4F, 0.18F, 0, 8, tint)), bolt, way);
        int count = Math.round((float) length / radius * 4.2F * amount() * crowded(level));
        for (int i = 0; i < count; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).cross(dir).normalize();
            double k = (i + random.nextDouble()) / count, far = Math.sqrt(random.nextDouble());
            Vec3 at = from.add(way.scale(k)).add(out.scale(radius * far * 0.5));
            float thin = 0.55F + 0.45F * (float) Math.sin(Math.PI * k);
            Particle puff = new Sprites.Puff(level, at.x, at.y, at.z, Sprites.plain(radius, tint), puffs, radius * (0.62F - 0.22F * (float) far) * thin * (0.8F + random.nextFloat() * 0.4F), 8 + random.nextInt(7));
            double speed = radius * far * 0.1;
            puff.setParticleSpeed(out.x * speed, out.y * speed + 0.01, out.z * speed);
            engine.add(puff);
        }
        FxOptions spark = new FxOptions(CreepiaRegistry.SPARK.get(), 0.09F, 0, 0, 0, tint);
        for (int i = 0; i < count / 4; i++) {
            Vec3 at = from.add(way.scale(random.nextDouble())), fly = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()), random.nextGaussian()).scale(0.16);
            engine.add(with(new Sprites.Spark(level, at.x, at.y, at.z, spark, sparks), fly));
        }
    }

    private static void add(ParticleEngine engine, FxParticle particle, SpriteSet sprites, Vec3 motion) {
        particle.pickSprite(sprites);
        engine.add(with(particle, motion));
    }

    private static FxParticle with(FxParticle particle, Vec3 motion) {
        particle.motion(motion.x, motion.y, motion.z);
        return particle;
    }
}
