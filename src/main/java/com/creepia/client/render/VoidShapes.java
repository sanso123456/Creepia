package com.creepia.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class VoidShapes {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String NUMBER = "2147483647";
    private static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"};

    private VoidShapes() {
    }

    static void point(VertexConsumer out, Matrix4f pose, Vec3 at, int rgb, float alpha) {
        out.vertex(pose, (float) at.x, (float) at.y, (float) at.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(alpha, 0, 1) * 255)).endVertex();
    }

    static int mix(int a, int b, float k) {
        k = Mth.clamp(k, 0, 1);
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    static float ramp(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    static void sphere(VertexConsumer out, Matrix4f pose, Vec3 at, float radius, int rgb, float alpha, int n) {
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n * 2; j++) {
                for (int c = 0; c < 4; c++) {
                    point(out, pose, at.add(ball((float) (i + (c == 1 || c == 2 ? 1 : 0)) / n, (j + (c > 1 ? 1 : 0)) / (n * 2F)).scale(radius)), rgb, alpha);
                }
            }
        }
    }

    static Vec3 ball(float lat, float lon) {
        float a = lat * Mth.PI, b = lon * Mth.TWO_PI;
        return new Vec3(Mth.sin(a) * Mth.cos(b), Mth.cos(a), Mth.sin(a) * Mth.sin(b));
    }

    static void ring(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 u, Vec3 v, float r0, float r1, int c0, float a0, int c1, float a1) {
        final int n = 64;
        for (int i = 0; i < n; i++) {
            Vec3 p = turn(u, v, Mth.TWO_PI * i / n), q = turn(u, v, Mth.TWO_PI * (i + 1) / n);
            point(out, pose, at.add(p.scale(r0)), c0, a0);
            point(out, pose, at.add(p.scale(r1)), c1, a1);
            point(out, pose, at.add(q.scale(r1)), c1, a1);
            point(out, pose, at.add(q.scale(r0)), c0, a0);
        }
    }

    static Vec3 turn(Vec3 u, Vec3 v, float a) {
        return u.scale(Mth.cos(a)).add(v.scale(Mth.sin(a)));
    }

    static Vec3 side(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : UP).normalize();
    }

    static void halo(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 eye, float radius, float width, int inner, float alpha, int outer) {
        Vec3 way = eye.subtract(at);
        double d = way.length();
        if (d < radius * 1.05) {
            return;
        }
        Vec3 axis = way.scale(1 / d), u = side(axis), v = u.cross(axis);
        float edge = (float) (radius * d / Math.sqrt(d * d - radius * radius));
        ring(out, pose, at, u, v, edge * 0.97F, edge + width * 0.3F, inner, alpha, mix(inner, outer, 0.5F), alpha * 0.5F);
        ring(out, pose, at, u, v, edge + width * 0.3F, edge + width, mix(inner, outer, 0.5F), alpha * 0.5F, outer, 0);
    }

    static void disc(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 u, Vec3 v, float r0, float r1, float time, float power) {
        final int n = 72, bands = 5;
        for (int j = 0; j < bands; j++) {
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < 4; c++) {
                    float k = (j + (c == 1 || c == 2 ? 1 : 0)) / (float) bands, a = Mth.TWO_PI * (i + (c > 1 ? 1 : 0)) / n;
                    float arms = 0.55F + 0.45F * Mth.sin(a * 3 + k * 7 - time * 0.16F) * Mth.cos(a - k * 3 - time * 0.05F);
                    float light = (1 - k) * (1 - k) * 0.9F + 0.35F * k * (1 - k);
                    Vec3 p = at.add(turn(u, v, a).scale(Mth.lerp(k, r0, r1)));
                    point(out, pose, p, k < 0.3F ? mix(0xE6BCFF, 0x9A3CFF, k / 0.3F) : mix(0x9A3CFF, 0x4A12B4, (k - 0.3F) / 0.7F), light * arms * power * 1.15F);
                }
            }
        }
    }

    static void hole(MultiBufferSource buffers, Matrix4f pose, Vec3 at, Vec3 eye, Vec3 u, Vec3 v, float radius, float time, float glow) {
        if (radius <= 0.01F) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(LightType.SOLID);
        sphere(out, pose, at, radius, 0x030008, 1, radius > 8 ? 26 : 18);
        halo(buffers.getBuffer(LightType.VEIL), pose, at, eye, radius, radius * (1.7F + 0.15F * Mth.sin(time * 0.15F)), 0x3A0E8C, 0.92F, 0x6A1FE0);
        out = buffers.getBuffer(LightType.GLOW);
        disc(out, pose, at, u, v, radius * 1.22F, radius * 2.7F, time, glow);
        halo(out, pose, at, eye, radius, radius * 0.3F, 0xE8C4FF, 0.9F, 0x7A28E8);
        halo(out, pose, at, eye, radius, radius * 1.5F, 0x6A1FE0, Mth.clamp(0.45F * (glow - 0.6F), 0, 1), 0x2A0870);
    }

    static void digits(MultiBufferSource buffers, Matrix4f pose, Vec3 at, Vec3 u, Vec3 v, Vec3 back, float radius, float reach, float size, int count, float time, float light) {
        VertexConsumer out = buffers.getBuffer(LightType.SOLID);
        for (int i = 0; i < count; i++) {
            RandomSource random = RandomSource.create(i * 7919L + 17);
            random.nextFloat();
            float life = 70 + random.nextFloat() * 50, k = (time / life + random.nextFloat()) % 1, start = random.nextFloat() * Mth.TWO_PI;
            float r = Mth.lerp((float) Math.pow(k, 1.7), reach * (0.75F + 0.25F * random.nextFloat()), radius * 0.6F);
            float a = start + time * 0.012F + 5.5F * k * k * k;
            Vec3 centre = at.add(turn(u, v, a).scale(r)).add(back.scale(r * (random.nextFloat() * 0.75F - 0.1F)));
            float scale = size * Math.min(1, k * 7) * Mth.clamp((r - radius * 0.6F) / (radius * 1.2F), 0.05F, 1) * (0.75F + random.nextFloat() * 0.5F);
            float tumble = time * (0.03F + random.nextFloat() * 0.05F) + start;
            Vec3 x = new Vec3(Mth.cos(tumble), 0.35 * Mth.sin(tumble * 0.7F), Mth.sin(tumble)).normalize(), y = UP.subtract(x.scale(x.y)).normalize();
            y = y.add(x.cross(y).scale(0.5 * Mth.sin(tumble * 1.3F + 1))).normalize();
            digit(out, pose, NUMBER.charAt(i % 10) - '0', centre, x.scale(scale / 5), y.scale(scale / 5), x.cross(y).scale(scale / 5), mix(0xE9CCFF, 0x8B35FF, k), light);
        }
    }

    private static void digit(VertexConsumer out, Matrix4f pose, int value, Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb, float light) {
        String pixels = DIGITS[value];
        for (int i = 0; i < 15; i++) {
            if (pixels.charAt(i) == '1') {
                box(out, pose, at.add(x.scale(i % 3 - 1)).add(y.scale(2 - i / 3)), x.scale(0.5), y.scale(0.5), z.scale(0.5), rgb, light);
            }
        }
    }

    static void box(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 x, Vec3 y, Vec3 z, int rgb, float light) {
        face(out, pose, at.add(z), x, y, mix(0, rgb, light));
        face(out, pose, at.subtract(z), x, y, mix(0, rgb, light));
        face(out, pose, at.add(x), y, z, mix(0, rgb, light * 0.62F));
        face(out, pose, at.subtract(x), y, z, mix(0, rgb, light * 0.62F));
        face(out, pose, at.add(y), x, z, mix(0, rgb, light * 0.82F));
        face(out, pose, at.subtract(y), x, z, mix(0, rgb, light * 0.42F));
    }

    private static void face(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 x, Vec3 y, int rgb) {
        point(out, pose, at.subtract(x).subtract(y), rgb, 1);
        point(out, pose, at.add(x).subtract(y), rgb, 1);
        point(out, pose, at.add(x).add(y), rgb, 1);
        point(out, pose, at.subtract(x).add(y), rgb, 1);
    }

    static void wave(MultiBufferSource buffers, Matrix4f pose, Vec3 at, float radius, float width, float height, float alpha) {
        Vec3 u = new Vec3(1, 0, 0), v = new Vec3(0, 0, 1);
        final int n = 48;
        VertexConsumer out = buffers.getBuffer(LightType.VEIL);
        ring(out, pose, at, u, v, Math.max(0, radius - width), radius, 0x5A18C8, 0, 0x8A2EFF, alpha * 0.8F);
        for (int i = 0; i < n; i++) {
            Vec3 p = at.add(turn(u, v, Mth.TWO_PI * i / n).scale(radius)), q = at.add(turn(u, v, Mth.TWO_PI * (i + 1) / n).scale(radius));
            for (int side = -1; side <= 1; side += 2) {
                point(out, pose, p, 0x9A3CFF, alpha);
                point(out, pose, q, 0x9A3CFF, alpha);
                point(out, pose, q.add(0, side * height, 0), 0x6A1FE0, 0);
                point(out, pose, p.add(0, side * height, 0), 0x6A1FE0, 0);
            }
        }
        ring(buffers.getBuffer(LightType.GLOW), pose, at, u, v, radius - width * 0.08F, radius, 0x7A28E8, 0, 0xC58CFF, alpha * 0.8F);
    }

    static void hoop(MultiBufferSource buffers, Matrix4f pose, Vec3 at, Vec3 u, Vec3 v, float radius, float width, float alpha) {
        VertexConsumer out = buffers.getBuffer(LightType.VEIL);
        ring(out, pose, at, u, v, radius - width, radius, 0x5A18C8, 0, 0x8A2EFF, alpha);
        ring(out, pose, at, u, v, radius, radius + width * 0.35F, 0x8A2EFF, alpha, 0x5A18C8, 0);
        ring(buffers.getBuffer(LightType.GLOW), pose, at, u, v, radius - width * 0.16F, radius, 0x7A28E8, 0, 0xC58CFF, alpha * 0.8F);
    }

    static void spike(VertexConsumer out, Matrix4f pose, Vec3 from, Vec3 way, Vec3 eye, float width, int rgb, float alpha) {
        Vec3 side = way.cross(eye.subtract(from));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize().scale(width / 2);
        point(out, pose, from, rgb, alpha);
        point(out, pose, from.add(way).add(side), rgb, 0);
        point(out, pose, from.add(way), rgb, alpha * 0.25F);
        point(out, pose, from.add(way).subtract(side), rgb, 0);
    }

    static void tail(VertexConsumer out, Matrix4f pose, Vec3 from, Vec3 to, Vec3 eye, float width, int near, int far, float alpha) {
        Vec3 side = to.subtract(from).cross(eye.subtract(from));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize().scale(width / 2);
        for (int s = -1; s <= 1; s += 2) {
            point(out, pose, from, near, alpha);
            point(out, pose, from.add(side.scale(s)), near, 0);
            point(out, pose, to, far, 0);
            point(out, pose, to, far, 0);
        }
    }

    static void gap(MultiBufferSource buffers, Matrix4f pose, Vec3 at, Vec3 u, Vec3 eye, float height, float width, float open, float time) {
        if (open <= 0) {
            return;
        }
        final int n = 18;
        Vec3[] left = new Vec3[n + 1], right = new Vec3[n + 1];
        RandomSource random = RandomSource.create(4711);
        float tall = height * Math.min(1, open * 2.5F) / 2;
        for (int i = 0; i <= n; i++) {
            float k = i * 2F / n - 1, bulge = (float) Math.pow(1 - k * k, 0.8) * width / 2 * open;
            float jag = i == 0 || i == n ? 0 : 0.72F + random.nextFloat() * 0.56F, jag2 = i == 0 || i == n ? 0 : 0.72F + random.nextFloat() * 0.56F;
            float lean = Mth.sin(i * 1.9F) * 0.05F * height * (1 - k * k) + 0.02F * Mth.sin(time * 0.2F + i);
            left[i] = at.add(u.scale(lean - bulge * jag)).add(0, k * tall, 0);
            right[i] = at.add(u.scale(lean + bulge * jag2)).add(0, k * tall, 0);
        }
        VertexConsumer out = buffers.getBuffer(LightType.SOLID);
        for (int i = 0; i < n; i++) {
            int a = mix(0x07010F, 0x2A0A5C, 0.5F + 0.5F * Mth.sin(i * 0.8F + time * 0.11F)), b = mix(0x07010F, 0x2A0A5C, 0.5F + 0.5F * Mth.sin(i * 0.8F + 0.8F + time * 0.11F));
            Vec3 m0 = left[i].add(right[i]).scale(0.5), m1 = left[i + 1].add(right[i + 1]).scale(0.5);
            for (Vec3[] edge : new Vec3[][]{left, right}) {
                point(out, pose, m0, 0x020005, 1);
                point(out, pose, edge[i], a, 1);
                point(out, pose, edge[i + 1], b, 1);
                point(out, pose, m1, 0x020005, 1);
            }
        }
        out = buffers.getBuffer(LightType.GLOW);
        Vec3 toEye = eye.subtract(at).normalize().scale(0.02);
        float shine = 0.75F + 0.25F * Mth.sin(time * 0.5F);
        for (int i = 0; i < n; i++) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 p = (s < 0 ? left : right)[i].add(toEye), q = (s < 0 ? left : right)[i + 1].add(toEye);
                for (int layer = 0; layer < 2; layer++) {
                    Vec3 rim = u.scale(s * (layer == 0 ? 0.10 : 0.55) * (0.4 + 0.6 * open));
                    int rgb = layer == 0 ? 0xF4DCFF : 0x8A34FF;
                    float alpha = layer == 0 ? shine : 0.5F * shine;
                    point(out, pose, p, rgb, alpha);
                    point(out, pose, q, rgb, alpha);
                    point(out, pose, q.add(rim), rgb, 0);
                    point(out, pose, p.add(rim), rgb, 0);
                    if (layer == 0) {
                        point(out, pose, p, rgb, alpha);
                        point(out, pose, q, rgb, alpha);
                        point(out, pose, q.subtract(rim), rgb, 0);
                        point(out, pose, p.subtract(rim), rgb, 0);
                    }
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            float k = random.nextFloat() * 1.5F - 0.75F, twinkle = Mth.sin(time * (0.1F + random.nextFloat() * 0.2F) + i);
            Vec3 star = at.add(u.scale((random.nextFloat() - 0.5F) * width * 0.6F * open * (1 - k * k))).add(0, k * tall, 0).add(toEye);
            if (twinkle > 0) {
                float r = 0.03F * height / 4;
                point(out, pose, star.add(0, r, 0), 0xE8CCFF, twinkle);
                point(out, pose, star.add(u.scale(r)), 0xE8CCFF, twinkle);
                point(out, pose, star.subtract(0, r, 0), 0xE8CCFF, twinkle);
                point(out, pose, star.subtract(u.scale(r)), 0xE8CCFF, twinkle);
            }
        }
    }

    static void blade(MultiBufferSource buffers, Matrix4f pose, Vec3 tip, Vec3 way, float length, float width, float shine) {
        if (length <= 0.05F) {
            return;
        }
        Vec3 flat = side(way), edge = flat.cross(way);
        float point = Math.min(length, width * 1.7F);
        Vec3 shoulder = tip.subtract(way.scale(point)), end = tip.subtract(way.scale(length));
        VertexConsumer out = buffers.getBuffer(LightType.SOLID);
        float thin = width * 0.17F, grown = point / (width * 1.7F);
        for (int s = -1; s <= 1; s += 2) {
            for (int e = -1; e <= 1; e += 2) {
                Vec3 cutting = edge.scale(e * width / 2 * grown), ridge = flat.scale(s * thin * grown), fuller = cutting.scale(0.34).add(ridge.scale(0.86));
                int dark = e * s > 0 ? 0x2B1050 : 0x1A0833, light = e * s > 0 ? 0xA98CD8 : 0x7A5CB0;
                quad(out, pose, shoulder.add(ridge), end.add(ridge), end.add(fuller), shoulder.add(fuller), dark, 0x0C0418);
                quad(out, pose, shoulder.add(fuller), end.add(fuller), end.add(cutting), shoulder.add(cutting), light, mix(light, 0x1A0833, 0.6F));
                point(out, pose, tip, light, 1);
                point(out, pose, tip, light, 1);
                point(out, pose, shoulder.add(fuller), dark, 1);
                point(out, pose, shoulder.add(ridge), dark, 1);
                point(out, pose, tip, 0xF0E4FF, 1);
                point(out, pose, tip, 0xF0E4FF, 1);
                point(out, pose, shoulder.add(cutting), light, 1);
                point(out, pose, shoulder.add(fuller), light, 1);
            }
        }
        out = buffers.getBuffer(LightType.GLOW);
        for (int e = -1; e <= 1; e += 2) {
            Vec3 cutting = edge.scale(e * width / 2 * grown), out1 = edge.scale(e * width * 0.28);
            quad(out, pose, shoulder.add(cutting), end.add(cutting), end.add(cutting).add(out1), shoulder.add(cutting).add(out1), 0xC58CFF, 0x5A18C8, shine, 0);
            quad(out, pose, tip, shoulder.add(cutting), shoulder.add(cutting).add(out1), tip.add(way.scale(width * 0.3)), 0xE9CCFF, 0x7A28E8, shine, 0);
        }
    }

    private static void quad(VertexConsumer out, Matrix4f pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int front, int back) {
        point(out, pose, a, front, 1);
        point(out, pose, b, back, 1);
        point(out, pose, c, back, 1);
        point(out, pose, d, front, 1);
    }

    private static void quad(VertexConsumer out, Matrix4f pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int inner, int outer, float in, float o) {
        point(out, pose, a, inner, in);
        point(out, pose, b, inner, in);
        point(out, pose, c, outer, o);
        point(out, pose, d, outer, o);
    }

    private static final int[][] WORLDS = {
            {0xC9A06A, 0xE8D0A0, 0xA8743E, 0xF2E2C0},
            {0x3E6FD0, 0x4FA35A, 0x3E6FD0, 0xF4F8FF},
            {0x8E8E98, 0x6A6A74, 0xA8A8B2, 0x55555E},
            {0x9C3A22, 0xD8642C, 0x6A2014, 0xF0A050},
            {0x9AD8F0, 0xD8F4FF, 0x6AB4E0, 0xFFFFFF},
            {0x5A2AA0, 0x8A4AE0, 0x3A1670, 0xC89CFF}};

    static void planet(VertexConsumer out, Matrix4f pose, Vec3 at, Vec3 light, float radius, int seed, float spin, boolean rock) {
        int n = rock ? 5 : 11, kind = Math.floorMod(seed, WORLDS.length);
        int[] colors = rock ? WORLDS[2] : WORLDS[kind];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n * 2; j++) {
                float noise = hash(i * 31 + j * 17 + seed * 101), stripe = hash(i * 13 + seed * 57);
                int rgb = kind == 0 && !rock || kind == 5 && !rock ? colors[(int) (stripe * 3.99F)] : kind == 1 && !rock ? i < 1 || i >= n - 1 ? 0xF4F8FF : patch(i, j, seed) ? 0x4FA35A : 0x3E6FD0 : colors[(int) (noise * 3.99F)];
                rgb = mix(0, rgb, (rock ? 0.55F : 0.88F) + 0.12F * noise);
                Vec3 middle = ball((i + 0.5F) / n, (j + 0.5F) / (n * 2F) + spin);
                float lit = Mth.clamp(0.28F + 0.85F * (float) Math.max(0, middle.dot(light)) + 0.14F * (float) middle.y, 0.14F, 1);
                rgb = mix(0x0A0418, mix(rgb, 0xB070FF, 0.16F), lit);
                for (int c = 0; c < 4; c++) {
                    int a = i + (c == 1 || c == 2 ? 1 : 0), b = j + (c > 1 ? 1 : 0);
                    float rough = rock && a > 0 && a < n ? 0.72F + 0.5F * hash(a * 7 + Math.floorMod(b, n * 2) * 41 + seed * 11) : 1;
                    point(out, pose, at.add(ball((float) a / n, b / (n * 2F) + spin).scale(radius * rough)), rgb, 1);
                }
            }
        }
        if (!rock && (kind == 0 || kind == 5)) {
            Vec3 axis = new Vec3(0.35, 1, 0.2 * (seed % 3 - 1)).normalize(), u = side(axis), v = u.cross(axis);
            ring(out, pose, at, u, v, radius * 1.4F, radius * 1.7F, mix(0, colors[1], 0.7F), 1, mix(0, colors[0], 0.7F), 1);
            ring(out, pose, at, u, v, radius * 1.78F, radius * 2.1F, mix(0, colors[2], 0.7F), 1, mix(0, colors[1], 0.6F), 1);
        }
    }

    private static boolean patch(int i, int j, int seed) {
        return Mth.sin(i * 0.9F + seed) + Mth.sin(j * 0.55F + seed * 2) + Mth.sin((i + j) * 0.7F) > 0.5F;
    }

    static float hash(int k) {
        k = (k ^ k >>> 15) * 0x2C1B3C6D;
        k = (k ^ k >>> 12) * 0x297A2D39;
        return ((k ^ k >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }
}
