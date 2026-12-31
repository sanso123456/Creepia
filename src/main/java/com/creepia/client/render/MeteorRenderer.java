package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.entity.CreepiaMeteor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class MeteorRenderer extends EntityRenderer<CreepiaMeteor> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Creepia.id("meteor"), "main");
    private static final ResourceLocation TEXTURE = Creepia.id("textures/entity/meteor.png");

    private final ModelPart rock;

    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
        rock = context.bakeLayer(LAYER);
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder cube = CubeListBuilder.create().texOffs(0, 0).addBox(-4, -4, -4, 8, 8, 8);
        mesh.getRoot().addOrReplaceChild("a", cube, PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("b", cube, PartPose.rotation(0.7F, 0.8F, 0.3F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(CreepiaMeteor entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        float spin = (entity.tickCount + partial) * 17 + entity.getId() * 40;
        stack.pushPose();
        stack.translate(0, entity.getBbHeight() / 2, 0);
        stack.mulPose(Axis.YP.rotationDegrees(spin));
        stack.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
        rock.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), CreepiaRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        stack.popPose();
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CreepiaMeteor entity) {
        return TEXTURE;
    }
}
