package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.entity.ThrownCreepiaSword;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class ThrownSwordRenderer extends EntityRenderer<ThrownCreepiaSword> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Creepia.id("thrown_sword"), "main");

    private final ModelPart sword;

    public ThrownSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
        sword = context.bakeLayer(LAYER);
    }

    @Override
    public void render(ThrownCreepiaSword entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        stack.pushPose();
        stack.translate(0, entity.getBbHeight() / 2, 0);
        stack.mulPose(Axis.ZP.rotationDegrees(12));
        stack.mulPose(Axis.YP.rotationDegrees(-(entity.tickCount + partial) * 58));
        stack.mulPose(Axis.XP.rotationDegrees(90));
        stack.translate(0, 11 / 16F, 0);
        sword.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(CreepiaRenderer.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        sword.render(stack, buffers.getBuffer(RenderType.entityTranslucentEmissive(CreepiaRenderer.GLOW)), CreepiaRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        stack.popPose();
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownCreepiaSword entity) {
        return CreepiaRenderer.TEXTURE;
    }
}
