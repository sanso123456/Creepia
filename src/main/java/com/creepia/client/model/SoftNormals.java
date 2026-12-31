package com.creepia.client.model;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class SoftNormals implements VertexConsumer {
    private static final float AMOUNT = 0.5F;

    private final VertexConsumer out;
    private final float upX, upY, upZ;

    SoftNormals(VertexConsumer out, Vector3f up) {
        this.out = out;
        upX = up.x * AMOUNT;
        upY = up.y * AMOUNT;
        upZ = up.z * AMOUNT;
    }

    @Override
    public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        nx += upX;
        ny += upY;
        nz += upZ;
        float f = Mth.invSqrt(Math.max(1e-6F, nx * nx + ny * ny + nz * nz));
        out.vertex(x, y, z, r, g, b, a, u, v, overlay, light, nx * f, ny * f, nz * f);
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        return out.vertex(x, y, z);
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        return out.color(r, g, b, a);
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        return out.uv(u, v);
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return out.overlayCoords(u, v);
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        return out.uv2(u, v);
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return out.normal(x, y, z);
    }

    @Override
    public void endVertex() {
        out.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        out.defaultColor(r, g, b, a);
    }

    @Override
    public void unsetDefaultColor() {
        out.unsetDefaultColor();
    }
}
