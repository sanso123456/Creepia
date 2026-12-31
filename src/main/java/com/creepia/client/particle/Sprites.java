package com.creepia.client.particle;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.FxOptions;
import com.creepia.fx.Tint;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Sprites {
    private static final int[] SKIN = {0x5FD14A, 0x7BE05C, 0x4CB04A, 0xB6F56A, 0x2F8A3A, 0xEAFFD0}, VOLT = {0x4FC3FF, 0x8CE8FF, 0x2F8CFF, 0xC8F6FF, 0x1E5FD0, 0xFFFFFF},
            VOID = {0x9A46FF, 0xC98CFF, 0x6A22D8, 0xEBCBFF, 0x3A1080, 0xFFFFFF};

    private Sprites() {
    }

    static final class Puff extends FxParticle {
        private static final int FRAMES = 12, VARIANTS = 3;
        private final SpriteSet frames;
        private final float size;
        private final int variant = random.nextInt(VARIANTS) + options.tint().ordinal() * VARIANTS;

        Puff(ClientLevel level, double x, double y, double z, FxOptions options, SpriteSet frames, float size, int life) {
            super(level, x, y, z, options, life);
            this.frames = frames;
            this.size = size;
            lifetime = life;
            friction = 0.84F;
            gravity = -0.03F;
            roll = oRoll = (random.nextFloat() - 0.5F) * 0.7F;
            age = random.nextInt(3);
            show();
        }

        void ripen(int ticks) {
            age += ticks;
            show();
        }

        private void show() {
            int frame = Math.min(FRAMES - 1, age * FRAMES / lifetime);
            setSprite(frames.get(variant * FRAMES + frame, 3 * VARIANTS * FRAMES - 1));
        }

        @Override
        public void tick() {
            super.tick();
            show();
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            if (camera.getPosition().distanceToSqr(x, y, z) > (1 + size) * (1 + size)) {
                super.render(out, camera, partial);
            }
        }

        @Override
        public float getQuadSize(float partial) {
            float k = 1 - progress(partial);
            return size * (1.12F - 0.45F * k * k * k);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    static final class Glow extends FxParticle {
        Glow(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 7);
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            float k = progress(partial), a = 0.7F * (1 - k) * (1 - k * 0.3F);
            if (options.charged()) {
                Vec3 at = local(camera, partial);
                float near = 1 - (float) Math.min(0.8, options.size() / Math.max(0.01, at.length()));
                Vec3 shown = at.scale(near);
                float r = getQuadSize(partial) * near;
                if (options.tint() == Tint.VOID) {
                    setColor(0.62F * a, 0.26F * a, a);
                } else {
                    setColor(0.42F * a, 0.78F * a, a);
                }
                Vec3 left = new Vec3(camera.getLeftVector()).scale(r), up = new Vec3(camera.getUpVector()).scale(r);
                corner(out, shown.add(left).subtract(up), 0, 1, 1);
                corner(out, shown.add(left).add(up), 0, 0, 1);
                corner(out, shown.subtract(left).add(up), 1, 0, 1);
                corner(out, shown.subtract(left).subtract(up), 1, 1, 1);
                return;
            }
            setColor(0.66F * a, a, 0.47F * a);
            super.render(out, camera, partial);
        }

        @Override
        public float getQuadSize(float partial) {
            float k = 1 - progress(partial);
            return options.size() * (1 - 0.45F * k * k);
        }
    }

    static final class Spark extends FxParticle {
        Spark(ClientLevel level, double x, double y, double z, FxOptions options, SpriteSet sprites) {
            super(level, x, y, z, options, 16);
            boolean face = random.nextInt(7) == 0;
            setSprite(sprites.get(face ? 1 : 0, 1));
            int i = random.nextInt(SKIN.length);
            color(face ? 0x6FD858 : SKIN[i], face ? 0x9CEBFF : VOLT[i], face ? 0xD49BFF : VOID[i]);
            quadSize = options.size() * (face ? 1.5F : 0.7F + random.nextFloat() * 0.7F);
            lifetime += random.nextInt(8);
            gravity = 0.7F;
            friction = 0.95F;
            hasPhysics = true;
        }

        @Override
        public float getQuadSize(float partial) {
            float k = progress(partial);
            return quadSize * (1 - k * k * k);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    static final class Heart extends FxParticle {
        Heart(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 10);
            friction = 1;
        }

        @Override
        public float getQuadSize(float partial) {
            return options.size() * (1 + 0.18F * Mth.sin((age + partial) * 1.3F));
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    static final class Streak extends FxParticle {
        Streak(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 10);
            friction = 0.9F;
            color(0x9CFF6A, 0x7FDCFF, 0xC27BFF);
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 at = local(camera, partial);
            float k = progress(partial), wide = (0.06F + options.size() * 0.05F) * (1 - k), tall = options.size() * (0.5F + 0.5F * k);
            Vec3 side = new Vec3(at.z, 0, -at.x).normalize().scale(wide), up = new Vec3(0, tall, 0);
            float a = 1 - k * k;
            corner(out, at.add(side).add(up), 1, 0, a);
            corner(out, at.subtract(side).add(up), 0, 0, a);
            corner(out, at.subtract(side).subtract(up), 0, 1, a);
            corner(out, at.add(side).subtract(up), 1, 1, a);
        }
    }

    static FxOptions plain(float size, Tint tint) {
        return new FxOptions(CreepiaRegistry.BLAST.get(), size, 0, 0, 0, tint);
    }
}
