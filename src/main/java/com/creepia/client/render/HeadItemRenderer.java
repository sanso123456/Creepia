package com.creepia.client.render;

import com.creepia.client.model.CreepiaModel;
import com.creepia.item.CreepiaSpawnEggItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class HeadItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final float SCALE = 1.12F / 16, MIDDLE = -5.4F;
    private static HeadItemRenderer instance;

    private CreepiaModel model, aura;

    private HeadItemRenderer(Minecraft game) {
        super(game.getBlockEntityRenderDispatcher(), game.getEntityModels());
    }

    public static HeadItemRenderer get() {
        if (instance == null) {
            instance = new HeadItemRenderer(Minecraft.getInstance());
        }
        return instance;
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        model = aura = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof CreepiaSpawnEggItem egg)) {
            return;
        }
        if (model == null) {
            model = new CreepiaModel(Minecraft.getInstance().getEntityModels().bakeLayer(CreepiaRenderer.BODY));
            aura = new CreepiaModel(Minecraft.getInstance().getEntityModels().bakeLayer(CreepiaRenderer.AURA)).withoutFace();
        }
        ResourceLocation texture = switch (egg.look) {
            case FIRE -> CreepiaRenderer.TEXTURE;
            case VOLT -> ElectrifiedRenderer.TEXTURE;
            case VOID -> SingularityRenderer.TEXTURE;
        }, glow = switch (egg.look) {
            case FIRE -> CreepiaRenderer.GLOW;
            case VOLT -> ElectrifiedRenderer.GLOW;
            case VOID -> SingularityRenderer.GLOW;
        };
        String hood = egg.look == CreepiaSpawnEggItem.Look.VOLT ? "deep" : "up";
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        model.setUp(pose);
        aura.setUp(pose);
        pose.scale(-SCALE * 16, -SCALE * 16, SCALE * 16);
        pose.translate(0, -MIDDLE / 16, 0);
        model.renderHead(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay, hood);
        model.renderHead(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(glow)), CreepiaRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, hood);
        if (egg.look == CreepiaSpawnEggItem.Look.VOLT) {
            float age = Util.getMillis() % 1_000_000 / 50F;
            aura.renderHead(pose, buffers.getBuffer(LightType.scrolled(ElectrifiedRenderer.CHARGE, true, age * 0.0075F % 1, age * 0.0125F % 1)), CreepiaRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, hood);
        }
        pose.popPose();
    }
}
