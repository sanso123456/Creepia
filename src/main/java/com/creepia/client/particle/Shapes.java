package com.creepia.client.particle;

import com.creepia.fx.FxOptions;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class Shapes {
    private Shapes() {
    }

    private static float easeOut(float k) {
        k = 1 - Mth.clamp(k, 0, 1);
        return 1 - k * k * k;
    }

    static final class Ring extends FxParticle {
        Ring(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 11);
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 at = local(camera, partial);
            float k = progress(partial), a = (1 - k) * (1 - k * 0.4F);
            color(0x7BEA50, 0x3FB4FF, 0x9A3CFF);
            disc(out, at, options.size() * easeOut(k), a);
            color(0xF2FFD8, 0xE0FAFF, 0xF3DCFF);
            disc(out, at.add(0, 0.03, 0), options.size() * easeOut(k) * 0.95F, a * a * 0.8F);
        }

        private void disc(VertexConsumer out, Vec3 at, float r, float a) {
            corner(out, at.add(-r, 0, -r), 0, 0, a);
            corner(out, at.add(-r, 0, r), 0, 1, a);
            corner(out, at.add(r, 0, r), 1, 1, a);
            corner(out, at.add(r, 0, -r), 1, 0, a);
        }
    }

    static final class Slash extends FxParticle {
        private static final int PARTS = 16;
        private final Vec3 ahead, across;

        Slash(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 7);
            ahead = Vec3.directionFromRotation(0, options.yaw());
            Vec3 left = new Vec3(ahead.z, 0, -ahead.x);
            float tilt = options.roll() * Mth.DEG_TO_RAD;
            across = left.scale(Mth.cos(tilt)).add(0, Mth.sin(tilt), 0);
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 at = local(camera, partial);
            float k = progress(partial), head = easeOut(k * 2.2F), tail = Mth.clamp((k - 0.2F) / 0.8F, 0, 1);
            tail *= tail;
            float a = (1 - k * k) * (options.charged() ? Mth.clamp((head - tail) * 2.2F - 0.4F, 0, 1) : 1);
            color(0x4CE02E, 0x2A8CFF, 0x7A22F0);
            arc(out, at, tail, head, 0.42F, 1, a);
            color(0xF4FFE0, 0xE8FCFF, 0xF6E6FF);
            arc(out, at, tail + (head - tail) * 0.25F, head, 0.74F, 0.985F, a);
        }

        private void arc(VertexConsumer out, Vec3 at, float from, float to, float inner, float outer, float a) {
            for (int i = 0; i < PARTS; i++) {
                float u0 = i / (float) PARTS, u1 = (i + 1F) / PARTS;
                Vec3 d0 = direction(Mth.lerp(u0, from, to)), d1 = direction(Mth.lerp(u1, from, to));
                corner(out, at.add(d0.scale(inner)), u0, 0, a);
                corner(out, at.add(d0.scale(outer)), u0, 1, a);
                corner(out, at.add(d1.scale(outer)), u1, 1, a);
                corner(out, at.add(d1.scale(inner)), u1, 0, a);
            }
        }

        private Vec3 direction(float k) {
            float angle = (k * 210 - 105) * Mth.DEG_TO_RAD;
            return ahead.scale(Mth.cos(angle)).add(across.scale(-Mth.sin(angle))).scale(options.size());
        }
    }

    static final class Cross extends FxParticle {
        Cross(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 12);
            friction = 0.93F;
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 at = local(camera, partial), ahead = Vec3.directionFromRotation(0, options.yaw());
            float k = progress(partial), half = options.size() / 2 * (0.25F + 0.75F * easeOut(k * 2.5F)), a = 1 - k * k * k;
            color(0x52E836, 0x2F9BFF, 0x8A30FF);
            square(out, at, ahead, half * 1.12F, a);
            square(out, at.subtract(ahead.scale(0.35)), ahead, half * 0.98F, a * 0.5F);
            color(0xF4FFE0, 0xE8FCFF, 0xF6E6FF);
            square(out, at.add(ahead.scale(0.02)), ahead, half * 0.86F, a);
        }

        private void square(VertexConsumer out, Vec3 at, Vec3 ahead, float r, float a) {
            Vec3 side = new Vec3(ahead.z, 0, -ahead.x).scale(r), up = new Vec3(0, r, 0);
            corner(out, at.add(side).add(up), 0, 0, a);
            corner(out, at.add(side).subtract(up), 0, 1, a);
            corner(out, at.subtract(side).subtract(up), 1, 1, a);
            corner(out, at.subtract(side).add(up), 1, 0, a);
        }
    }

    static final class Crack extends FxParticle {
        private record Piece(Vec3 l0, Vec3 r0, Vec3 l1, Vec3 r1, float distance, boolean flip) {
        }

        private final List<Piece> pieces = new ArrayList<>();
        private final float growTicks;

        Crack(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 40);
            int branches = Math.max(1, Math.round(options.roll()));
            growTicks = branches == 1 ? options.size() / 1.4F : lifetime * 0.5F;
            for (int i = 0; i < branches; i++) {
                float jitter = branches == 1 ? 0 : (random.nextFloat() - 0.5F) * 200F / branches;
                branch(level, x, y, z, options.yaw() + 360F * i / branches + jitter, 0, options.size() * (branches == 1 ? 1 : 0.8F + random.nextFloat() * 0.2F),
                        branches == 1 ? 0.75F : 0.22F + options.size() * 0.016F, true);
            }
        }

        private void branch(ClientLevel level, double x, double y, double z, float yaw, float done, float length, float width, boolean fork) {
            float heading = yaw;
            Vec3 at = new Vec3(x, y, z), l = null, r = null;
            for (float d = 0; d < length; d += 0.7F) {
                heading += (random.nextFloat() - 0.5F) * 46;
                heading = yaw + Mth.wrapDegrees(heading - yaw) * 0.8F;
                Vec3 dir = Vec3.directionFromRotation(0, heading), next = at.add(dir.scale(0.7));
                float w = width * (1 - (d + 0.7F) / length) * (0.75F + random.nextFloat() * 0.5F);
                Vec3 side = new Vec3(dir.z, 0, -dir.x);
                if (l == null) {
                    l = onGround(level, at.add(side.scale(width * 0.7)));
                    r = onGround(level, at.subtract(side.scale(width * 0.7)));
                }
                next = onGround(level, next);
                Vec3 l1 = new Vec3(next.x + side.x * w, next.y, next.z + side.z * w), r1 = new Vec3(next.x - side.x * w, next.y, next.z - side.z * w);
                pieces.add(new Piece(l, r, l1, r1, done + d, random.nextBoolean()));
                if (fork && d > 1 && random.nextInt(5) == 0) {
                    branch(level, next.x, next.y, next.z, heading + (random.nextBoolean() ? 48 : -48), done + d, Math.min(3.5F, (length - d) * 0.5F), w * 0.6F, false);
                }
                l = l1;
                r = r1;
                at = next;
            }
        }

        private static Vec3 onGround(ClientLevel level, Vec3 at) {
            return new Vec3(at.x, ground(level, at.x, at.y, at.z) + 0.04, at.z);
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 eye = camera.getPosition();
            float t = age + partial, reach = t / growTicks * options.size(), a = Mth.clamp((lifetime - t) / 7, 0, 1);
            float pulse = 0.82F + 0.18F * Mth.sin(t * (0.35F + progress(partial) * 0.5F));
            switch (options.tint()) {
                case FIRE -> setColor(pulse, 1, pulse);
                case VOLT -> setColor(pulse, (1 + pulse) / 2, 1);
                case VOID -> setColor((1 + pulse) / 2, pulse, 1);
            }
            for (Piece p : pieces) {
                if (p.distance < reach) {
                    float u0 = p.flip ? 1 : 0;
                    corner(out, p.l0.subtract(eye), u0, 0, a);
                    corner(out, p.r0.subtract(eye), u0, 1, a);
                    corner(out, p.r1.subtract(eye), 1 - u0, 1, a);
                    corner(out, p.l1.subtract(eye), 1 - u0, 0, a);
                }
            }
        }

        @Override
        public ParticleRenderType getRenderType() {
            return BLENDED;
        }
    }

    static final class Bolt extends FxParticle {
        private Vec3 way = Vec3.ZERO;
        private Vec3[] points = {};
        private final List<Vec3[]> branches = new ArrayList<>();

        Bolt(ClientLevel level, double x, double y, double z, FxOptions options) {
            super(level, x, y, z, options, 6);
        }

        @Override
        void motion(double x, double y, double z) {
            way = new Vec3(x, y, z);
            strike();
        }

        @Override
        public void tick() {
            super.tick();
            if (age % 2 == 0 && options.yaw() > 0) {
                strike();
            }
        }

        private void strike() {
            points = path(Vec3.ZERO, way, options.yaw());
            branches.clear();
            if (options.yaw() > 0) {
                for (int i = 0; i < Math.min(4, way.length() / 2.5); i++) {
                    Vec3 from = points[random.nextInt(points.length - 1)];
                    double l = way.length() * (0.12 + random.nextDouble() * 0.16);
                    Vec3 to = way.normalize().add(random.nextGaussian() * 0.7, random.nextGaussian() * 0.7, random.nextGaussian() * 0.7).normalize().scale(l);
                    branches.add(path(from, from.add(to), options.yaw()));
                }
            }
        }

        private Vec3[] path(Vec3 from, Vec3 to, float stray) {
            Vec3 line = to.subtract(from);
            double length = line.length();
            int n = stray == 0 ? 1 : (int) Mth.clamp(length / 0.55, 4, 26);
            Vec3[] path = new Vec3[n + 1];
            for (int i = 0; i <= n; i++) {
                double k = i / (double) n, off = Math.min(length, 7) * stray * Math.min(1, Math.sin(Math.PI * k) * 1.6);
                path[i] = from.add(line.scale(k)).add(random.nextGaussian() * off * 0.5, random.nextGaussian() * off * 0.5, random.nextGaussian() * off * 0.5);
            }
            return path;
        }

        @Override
        public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 at = local(camera, partial);
            float k = progress(partial), a = 1 - k * k, w = options.size() * (1 - 0.6F * k);
            color(0x4CE02E, 0x2A8CFF, 0x7A22F0);
            ribbon(out, at, points, w * 1.9F, a * 0.8F);
            branches.forEach(b -> ribbon(out, at, b, w, a * 0.7F));
            color(0xF4FFE0, 0xD8F8FF, 0xF0D8FF);
            ribbon(out, at, points, w, a);
            branches.forEach(b -> ribbon(out, at, b, w * 0.5F, a));
        }

        private void ribbon(VertexConsumer out, Vec3 at, Vec3[] path, float width, float strength) {
            Vec3 before = null;
            for (int i = 0; i < path.length; i++) {
                Vec3 along = path[Math.min(i + 1, path.length - 1)].subtract(path[Math.max(i - 1, 0)]), here = at.add(path[i]);
                Vec3 side = along.cross(here).normalize().scale(width / 2);
                if (i > 0) {
                    Vec3 last = at.add(path[i - 1]);
                    corner(out, last.add(before), 0, 0, strength);
                    corner(out, last.subtract(before), 1, 0, strength);
                    corner(out, here.subtract(side), 1, 1, strength);
                    corner(out, here.add(side), 0, 1, strength);
                }
                before = side;
            }
        }
    }
}
