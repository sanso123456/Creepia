package com.creepia.client.render;

import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.VoidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

import static com.creepia.client.render.VoidShapes.*;
import static com.creepia.entity.VoidEntity.*;

public final class VoidRenderer extends EntityRenderer<VoidEntity> {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    private static final float GATE_HEIGHT = 4.8F, GATE_WIDTH = 2.3F;
    private static final int METEORS = 150, PLANETS = 26;

    public VoidRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(VoidEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(VoidEntity entity) {
        return CreepiaRenderer.TEXTURE;
    }

    @Override
    public void render(VoidEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        if (!isHuge(entity)) {
            draw(entity, partial, entityRenderDispatcher.camera.getPosition(), stack, buffers);
        }
    }

    public static boolean isHuge(VoidEntity entity) {
        return entity.kind() == Kind.COLLAPSE || entity.kind() == Kind.GRAVE;
    }

    public static void draw(VoidEntity entity, float partial, Vec3 camera, PoseStack stack, MultiBufferSource buffers) {
        float age = entity.age(partial);
        Vec3 eye = camera.subtract(entity.getPosition(partial)), ahead = Vec3.directionFromRotation(0, entity.getYRot());
        Matrix4f pose = stack.last().pose();
        switch (entity.kind()) {
            case COLLAPSE -> {
                float radius = collapsing(age);
                if (age > SKY && age < TURN) {
                    sky(buffers, pose, eye, radius, age);
                }
                end(buffers, pose, eye, radius, age, TURN, BURST, 130);
            }
            case GRAVE -> {
                float radius = burying(age);
                double up = radius - SingularityCreepia.HOLE_RADIUS;
                stack.pushPose();
                stack.translate(0, up, 0);
                end(buffers, stack.last().pose(), eye.subtract(0, up, 0), radius, age, GRAVE_TURN, GRAVE_BURST, 90);
                stack.popPose();
            }
            case WELL -> well(buffers, pose, eye, entity.size(), age);
            case RIFT -> rift(buffers, pose, eye, ahead, entity.size(), age);
            case GATE -> {
                if (!Shades.ready()) {
                    gap(buffers, pose, Vec3.ZERO, side(ahead), eye, GATE_HEIGHT, GATE_WIDTH, gate(age), age);
                }
            }
        }
    }

    private static float collapsing(float age) {
        return Mth.lerp(ramp(age, 0, SKY), SingularityCreepia.HOLE_RADIUS, RADIUS) * (1 + 0.45F * ramp(age, SKY, SKY_END));
    }

    private static float burying(float age) {
        return Mth.lerp(ramp(age, 14, 58), SingularityCreepia.HOLE_RADIUS, 12);
    }

    private static float gate(float age) {
        return ramp(age, 0, 14) * (1 - ramp(age, Kind.GATE.life - 9, Kind.GATE.life - 1));
    }

    private static float open(float age) {
        return ramp(age, RIFT_OPEN - 28, RIFT_OPEN) * (1 - ramp(age, RIFT_BURST + 4, Kind.RIFT.life - 2));
    }

    private static float snap(float age, float torn, float closed) {
        return 0.9F * ramp(age, torn, torn + 3) * (1 - ramp(age, torn + 3, torn + 13)) + ramp(age, closed - 4, closed) * (1 - ramp(age, closed, closed + 5));
    }

    private static Vec3 tremble(float age, float radius, int turn) {
        float k = ramp(age, turn - 24, turn) * 0.07F;
        return new Vec3(Mth.sin(age * 5.1F), Mth.sin(age * 6.7F), Mth.sin(age * 4.3F)).scale(radius * k);
    }

    static void drawLate(VoidEntity entity, float partial, Vec3 camera) {
        float age = entity.age(partial), size = entity.size();
        Vec3 at = entity.getPosition(partial).subtract(camera), ahead = Vec3.directionFromRotation(0, entity.getYRot());
        switch (entity.kind()) {
            case COLLAPSE -> {
                float radius = collapsing(age);
                if (age > SKY && age < TURN) {
                    worlds(at, radius, age);
                }
                endLate(at, at.subtract(0, HEIGHT, 0), radius, age, TURN, BURST, 130);
            }
            case GRAVE -> {
                float radius = burying(age);
                endLate(at.add(0, radius - SingularityCreepia.HOLE_RADIUS, 0), at.subtract(0, SingularityCreepia.HOLE_UP, 0), radius, age, GRAVE_TURN, GRAVE_BURST, 90);
            }
            case WELL -> {
                float k = ramp(age, 0, CRUSHED);
                if (age < CRUSHED + 2) {
                    Shades.hole(at, X, Z, size * (0.05F + 0.42F * k) * (1 - ramp(age, CRUSHED, CRUSHED + 2)), age * 3, 0.6F + k, 5.5F, 0);
                }
                float over = age - CRUSHED;
                if (over > 0) {
                    float left = 1 - Math.min(1, over / 8);
                    new Shades.Blast(at).wave(size * 7 * (1 - left * left), 0.5F + size * 0.4F, left, left).light(2 * left * left, size * 9).draw();
                }
            }
            case RIFT -> {
                Shades.gap(at.add(ahead.scale(-(1.4 + 2.4 * size))).add(0, 0.6 * size, 0), side(ahead), 7 * size, 3.6F * size, open(age), snap(age, RIFT_OPEN - 28, RIFT_BURST + 14), age);
            }
            case GATE -> Shades.gap(at, side(ahead), GATE_HEIGHT, GATE_WIDTH, gate(age), snap(age, 0, Kind.GATE.life - 5), age);
        }
    }

    private static void endLate(Vec3 at, Vec3 ground, float radius, float age, int turn, int burst, float reach) {
        float over = age - burst;
        if (age < turn) {
            Vec3 here = at.add(tremble(age, radius, turn));
            float k = age / 28 % 1, grown = Math.min(1, age / 30);
            new Shades.Blast(here).wave(radius * (1.2F + 5 * k), radius * 0.35F, 0.30F * (1 - k) * grown, 0.6F * (1 - k) * grown).light(0.34F * grown, radius * 9).draw();
            Shades.hole(here, new Vec3(1, 0.12, 0), new Vec3(0.02, -0.17, 1), radius, age * 1.6F, 1.25F, 5.5F, ramp(age, turn - 20, turn));
        } else if (over < 0) {
            float swell = (age - turn) / (burst - turn);
            new Shades.Blast(at).light(0.7F + 2.2F * swell, radius * 11).draw();
            Shades.nova(at, radius * (0.62F + 0.5F * ramp(age, turn, turn + 4) + 1.15F * swell * swell) * (1 + 0.05F * Mth.sin(age * 2.7F) * swell), swell, 0, age);
        } else {
            float k = Math.min(1, over / 46), left = 1 - k, out = 1 - (float) Math.exp(-over / 9);
            if (left > 0) {
                Shades.nova(at, radius * 2.3F + reach * (1 - (float) Math.exp(-over / 7)), 1, Math.max(0.001F, k), age);
                new Shades.Blast(ground).wave(radius + reach * 1.6F * out, 5 + 9 * out, 1.3F * left, left).light(3.2F * left * left * left, reach * 2.2F).scorch(left, reach * 0.42F, age).draw();
            }
        }
    }

    private static void worlds(Vec3 at, float radius, float age) {
        for (int i = METEORS; i < METEORS + PLANETS; i++) {
            Fall fall = Fall.of(i, radius, age);
            if (fall != null) {
                Vec3 to = fall.at.normalize().scale(-1);
                float near = Mth.clamp(1.6F - (float) fall.at.length() / (radius * 4.5F), 0, 1);
                Shades.planet(at.add(fall.at), fall.size, to, i % 5, i * 3.1F, near, age);
            }
        }
    }

    private record Fall(Vec3 at, Vec3 before, float size, float k) {
        @Nullable
        static Fall of(int i, float radius, float age) {
            boolean world = i >= METEORS;
            RandomSource random = RandomSource.create(i * 3571L + 5);
            random.nextFloat();
            float span = world ? 62 + 30 * random.nextFloat() : 30 + 26 * random.nextFloat();
            float start = SKY + (SKY_END - SKY - span) * random.nextFloat(), k = (age - start) / span;
            if (k <= 0 || k >= 1) {
                return null;
            }
            float lat = 0.04F + 0.52F * random.nextFloat(), lon = random.nextFloat(), far = 170 + 90 * random.nextFloat(), size = world ? 6 + 13 * random.nextFloat() : 0.9F + 2.8F * random.nextFloat();
            Vec3 at = path(lat, lon, far, radius, k);
            float shrink = Mth.clamp((float) ((at.length() - radius * 0.7) / (radius * 2.2)), 0.05F, 1);
            return new Fall(at, path(lat, lon, far, radius, Math.max(0, k - (world ? 0.12F : 0.16F))), size * shrink * Math.min(1, k * 6), k);
        }
    }

    private static void end(MultiBufferSource buffers, Matrix4f pose, Vec3 eye, float radius, float age, int turn, int burst, float reach) {
        if (Shades.ready()) {
            if (age < turn) {
                digits(buffers, pose, tremble(age, radius, turn), X, Z, new Vec3(0, 1, 0), radius, radius * 4.2F, radius * 0.4F, 70, age * 1.3F, 1);
            }
            return;
        }
        Vec3 u = new Vec3(1, 0.12, 0).normalize(), v = u.cross(new Vec3(0.1, 1, 0.3).normalize());
        if (age < turn) {
            Vec3 at = tremble(age, radius, turn);
            hole(buffers, pose, at, eye, u, v, radius, age * 1.6F, 1.25F);
            halo(buffers.getBuffer(LightType.VEIL), pose, at, eye, radius, radius * (3 + 0.4F * Mth.sin(age * 0.22F)), 0x6A1FE0, 0.6F, 0x2A0870);
            for (int i = 0; i < 3; i++) {
                float k = (age / 28 + i / 3F) % 1;
                Vec3 axis = eye.subtract(at).normalize(), a = side(axis), b = a.cross(axis);
                float r = radius * (1.1F + 3 * k);
                hoop(buffers, pose, at, a, b, r, r * 0.16F, 0.8F * (1 - k) * ramp(k, 0, 0.12F));
            }
            digits(buffers, pose, at, X, Z, new Vec3(0, 1, 0), radius, radius * 4.2F, radius * 0.4F, 70, age * 1.3F, 1);
            return;
        }
        float swell = (age - turn) / (burst - turn), over = age - burst;
        if (over < 0) {
            float r = radius * (0.62F + 0.5F * ramp(age, turn, turn + 4) + 1.15F * swell * swell) * (1 + 0.05F * Mth.sin(age * 2.7F) * swell);
            sphere(buffers.getBuffer(LightType.SOLID), pose, Vec3.ZERO, r, 0xFFFFFF, 1, 24);
            VertexConsumer out = buffers.getBuffer(LightType.GLOW);
            halo(out, pose, Vec3.ZERO, eye, r, r * 0.9F, 0xFFFFFF, 0.95F, 0xC8A8FF);
            halo(out, pose, Vec3.ZERO, eye, r, r * 3, 0xD8C0FF, 0.6F, 0x5A18C8);
            disc(out, pose, Vec3.ZERO, u, v, r * 1.1F, r * 2.8F, -age * 4, 1.4F);
            spikes(buffers, pose, eye, r, radius * (1.2F + 4 * swell), age, 1);
        } else {
            float k = Math.min(1, over / 32), left = 1 - k, r = radius * 2.3F + reach * (1 - (float) Math.exp(-over / 7));
            if (left > 0) {
                VertexConsumer out = buffers.getBuffer(LightType.VEIL);
                sphere(out, pose, Vec3.ZERO, r * 0.62F, 0x000000, 0.85F * left, 22);
                sphere(out, pose, Vec3.ZERO, r * 0.94F, 0x12041F, 0.5F * left, 22);
                spikes(buffers, pose, eye, r * 0.4F, radius * (4 + 5 * k), age, left);
                out = buffers.getBuffer(LightType.GLOW);
                sphere(out, pose, Vec3.ZERO, r, 0xE4CCFF, 0.55F * left, 24);
                sphere(out, pose, Vec3.ZERO, r * 0.4F, 0xFFFFFF, 0.95F * left * left, 20);
                halo(out, pose, Vec3.ZERO, eye, r, r * 0.35F, 0xFFFFFF, 0.8F * left, 0x7A28E8);
                for (int i = 0; i < 3; i++) {
                    wave(buffers, pose, new Vec3(0, -8 * i, 0), r * (1.1F + 0.25F * i), 12, 8, 0.8F * left);
                }
            }
        }
    }

    private static void spikes(MultiBufferSource buffers, Matrix4f pose, Vec3 eye, float radius, float length, float age, float power) {
        for (int dark = 0; dark < 2; dark++) {
            VertexConsumer out = buffers.getBuffer(dark == 1 ? LightType.VEIL : LightType.GLOW);
            for (int i = 0; i < 22; i++) {
                RandomSource random = RandomSource.create(i * 6151L + dark * 97);
                random.nextFloat();
                Vec3 way = ball(0.08F + 0.84F * random.nextFloat(), random.nextFloat() + age * 0.004F * (random.nextFloat() - 0.5F));
                float flicker = 0.55F + 0.45F * Mth.sin(age * (0.5F + random.nextFloat()) + i);
                spike(out, pose, way.scale(radius * 0.8), way.scale(length * (0.5F + 0.7F * random.nextFloat()) * flicker), eye, length * (0.06F + 0.16F * random.nextFloat()), dark == 1 ? 0 : 0xFFFFFF, power * (0.4F + 0.55F * flicker));
            }
        }
    }

    private static void sky(MultiBufferSource buffers, Matrix4f pose, Vec3 eye, float radius, float age) {
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffers.getBuffer(pass == 0 ? LightType.SOLID : LightType.GLOW);
            for (int i = 0; i < METEORS + PLANETS; i++) {
                boolean world = i >= METEORS;
                Fall fall = Fall.of(i, radius, age);
                if (fall == null) {
                    continue;
                }
                if (pass == 0) {
                    if (!world || !Shades.ready()) {
                        planet(out, pose, fall.at, fall.at.normalize().scale(-1), fall.size, i, age * 0.004F, !world);
                    }
                } else {
                    float alpha = Math.min(1, fall.k * 5) * (world ? 0.35F : 0.85F);
                    tail(out, pose, fall.at, fall.before, eye, fall.size * (world ? 2 : 2.8F), world ? 0xB070FF : mix(0xFFB060, 0xD48CFF, fall.k * 1.2F), 0x5A18C8, alpha);
                    if (!world) {
                        tail(out, pose, fall.at, fall.at.lerp(fall.before, 0.55), eye, fall.size * 1.3F, 0xFFF4E0, 0xFF8A3C, alpha);
                    }
                }
            }
        }
    }

    private static Vec3 path(float lat, float lon, float far, float radius, float k) {
        return ball(lat + (0.5F - lat) * 0.35F * k, lon + 0.42F * k * k * k).scale(Mth.lerp((float) Math.pow(k, 1.9), far, radius * 0.75F));
    }

    private static void well(MultiBufferSource buffers, Matrix4f pose, Vec3 eye, float size, float age) {
        float k = ramp(age, 0, CRUSHED), gone = 1 - ramp(age, CRUSHED, CRUSHED + 3);
        VertexConsumer out;
        Vec3 axis = eye.normalize(), a = side(axis), b = a.cross(axis);
        for (int i = 0; i < 4; i++) {
            float phase = (age / 9 + i / 4F) % 1, r = size * 4.5F * (1 - phase) + 0.2F, alpha = 0.75F * ramp(phase, 0, 0.3F) * gone;
            hoop(buffers, pose, Vec3.ZERO, a, b, r, r * 0.22F, alpha);
        }
        out = buffers.getBuffer(LightType.VEIL);
        for (int i = 0; i < 26; i++) {
            RandomSource random = RandomSource.create(i * 1931L);
            random.nextFloat();
            float phase = (age / 8 + random.nextFloat()) % 1;
            Vec3 way = ball(random.nextFloat(), random.nextFloat());
            tail(out, pose, way.scale(size * 5 * (1 - phase) + 0.2), way.scale(size * (5 * (1 - phase) + 1.6)), eye, 0.17F * size, 0xB45CFF, 0x7A28E8, 0.8F * gone * ramp(phase, 0, 0.3F));
        }
        halo(out, pose, Vec3.ZERO, eye, 0.12F + 0.4F * k * size, size * 1.6F, 0xB45CFF, 0.6F * gone * k, 0x2A0870);
        float core = size * 0.5F * ramp(age, CRUSHED - 5, CRUSHED - 1) * gone;
        if (core > 0.02F && !Shades.ready()) {
            sphere(buffers.getBuffer(LightType.SOLID), pose, Vec3.ZERO, core, 0x030008, 1, 10);
        }
    }

    private static void rift(MultiBufferSource buffers, Matrix4f pose, Vec3 eye, Vec3 ahead, float size, float age) {
        Vec3 behind = ahead.scale(-(1.4 + 2.4 * size));
        Vec3 at = behind.add(0, 0.6 * size, 0), u = side(ahead);
        if (!Shades.ready()) {
            gap(buffers, pose, at, u, eye, 7 * size, 3.6F * size, open(age), age);
        }
        if (age > BLADE && age < RIFT_BURST) {
            float show = 2.4F * ramp(age, BLADE, BLADE + 40) - 1.6F * ramp(age, DRAWN - 14, DRAWN) + 0.04F * Mth.sin(age * 1.7F);
            float gone = age < DRAWN ? 0 : Mth.clamp((age - DRAWN) / (STRUCK - DRAWN), 0, 1);
            show += gone * gone * gone * (float) (behind.length() / size + 3);
            Vec3 way = ahead.scale(behind.length()).subtract(0, at.y, 0).normalize();
            float charge = ramp(age, STRUCK, RIFT_BURST);
            blade(buffers, pose, at.add(way.scale(show * size)), way, show * size, 2.3F * size, 0.55F + 0.45F * charge);
        }
        if (age < RIFT_BURST) {
            float hold = ramp(age, 0, 6);
            for (int i = 0; i < 3; i++) {
                float a = age * (0.05F + 0.02F * i) * (i == 1 ? -1 : 1), tilt = 0.25F * Mth.sin(age * 0.06F + i * 2);
                Vec3 p = new Vec3(Mth.cos(a), tilt, Mth.sin(a)).normalize(), q = new Vec3(-Mth.sin(a), tilt * 0.6F, Mth.cos(a)).normalize(), middle = new Vec3(0, (i - 1) * 0.55 * size, 0);
                float r = size * (0.75F + 2.4F * (1 - hold));
                hoop(buffers, pose, middle, p, q, r + 0.1F * size, 0.34F * size, 0.9F * hold);
            }
        }
    }
}
