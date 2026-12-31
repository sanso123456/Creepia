package com.creepia.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class Debris extends Particle {
    private static final ParticleRenderType BLOCKS = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textures) {
        }

        @Override
        public void end(Tesselator tesselator) {
            Minecraft game = Minecraft.getInstance();
            game.renderBuffers().bufferSource().endBatch();
            game.gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.enableDepthTest();
        }

        @Override
        public String toString() {
            return "creepia:blocks";
        }
    };

    private final BlockState state;
    private final float size, spinX, spinY;

    Debris(ClientLevel level, double x, double y, double z, BlockState state, float size) {
        super(level, x, y, z);
        this.state = state;
        this.size = size;
        setSize(size * 0.8F, size * 0.8F);
        spinX = (random.nextFloat() - 0.5F) * 40;
        spinY = (random.nextFloat() - 0.5F) * 40;
        lifetime = 26 + random.nextInt(16);
        gravity = 1.1F;
        friction = 0.98F;
    }

    void motion(double x, double y, double z) {
        xd = x;
        yd = y;
        zd = z;
    }

    @Override
    public void render(VertexConsumer unused, Camera camera, float partial) {
        Vec3 eye = camera.getPosition();
        float t = onGround ? age : age + partial, k = Mth.clamp((lifetime - age - partial) / 8, 0, 1) * size;
        PoseStack stack = new PoseStack();
        stack.translate(Mth.lerp(partial, xo, x) - eye.x, Mth.lerp(partial, yo, y) - eye.y + size / 2, Mth.lerp(partial, zo, z) - eye.z);
        stack.mulPose(Axis.YP.rotationDegrees(t * spinY));
        stack.mulPose(Axis.XP.rotationDegrees(t * spinX));
        stack.scale(k, k, k);
        stack.translate(-0.5, -0.5, -0.5);
        Minecraft game = Minecraft.getInstance();
        game.getBlockRenderer().renderSingleBlock(state, stack, game.renderBuffers().bufferSource(), getLightColor(partial), OverlayTexture.NO_OVERLAY);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return BLOCKS;
    }
}
