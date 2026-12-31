package com.creepia.client.particle;

import com.creepia.fx.FxOptions;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

abstract class FxParticle extends TextureSheetParticle {
    static final int LIGHT = 0xF000F0;

    static final ParticleRenderType ADDITIVE = sheet("creepia:additive", GlStateManager.DestFactor.ONE);
    static final ParticleRenderType BLENDED = sheet("creepia:blended", GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

    final FxOptions options;

    FxParticle(ClientLevel level, double x, double y, double z, FxOptions options, int life) {
        super(level, x, y, z);
        this.options = options;
        lifetime = options.life() > 0 ? options.life() : life;
        hasPhysics = false;
    }

    private static ParticleRenderType sheet(String name, GlStateManager.DestFactor destination) {
        return new ParticleRenderType() {
            @Override
            public void begin(BufferBuilder builder, TextureManager textures) {
                Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(false);
                RenderSystem.disableCull();
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, destination);
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
                builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }

            @Override
            public void end(Tesselator tesselator) {
                tesselator.end();
                RenderSystem.defaultBlendFunc();
                RenderSystem.enableCull();
                RenderSystem.depthMask(true);
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    @Override
    public void setSprite(TextureAtlasSprite sprite) {
        super.setSprite(sprite);
    }

    float progress(float partial) {
        return Math.min(1, (age + partial) / lifetime);
    }

    void motion(double x, double y, double z) {
        xd = x;
        yd = y;
        zd = z;
    }

    void color(int rgb) {
        setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
    }

    void color(int green, int blue, int violet) {
        color(switch (options.tint()) {
            case FIRE -> green;
            case VOLT -> blue;
            case VOID -> violet;
        });
    }

    Vec3 local(Camera camera, float partial) {
        Vec3 eye = camera.getPosition();
        return new Vec3(Mth.lerp(partial, xo, x) - eye.x, Mth.lerp(partial, yo, y) - eye.y, Mth.lerp(partial, zo, z) - eye.z);
    }

    void corner(VertexConsumer out, Vec3 at, float u, float v, float strength) {
        boolean light = getRenderType() == ADDITIVE;
        float c = light ? strength : 1;
        out.vertex(at.x, at.y, at.z).uv(Mth.lerp(u, getU0(), getU1()), Mth.lerp(v, getV0(), getV1())).color(rCol * c, gCol * c, bCol * c, light ? 1 : strength).uv2(LIGHT).endVertex();
    }

    static double ground(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean free = false;
        for (int i = 3; i >= -8; i--) {
            pos.set(Mth.floor(x), Mth.floor(y + 1e-3) + i, Mth.floor(z));
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                free = true;
            } else if (free) {
                return pos.getY() + shape.max(Direction.Axis.Y);
            }
        }
        return y;
    }

    @Override
    protected int getLightColor(float partial) {
        return LIGHT;
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ADDITIVE;
    }
}
