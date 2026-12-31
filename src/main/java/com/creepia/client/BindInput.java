package com.creepia.client;

import com.creepia.Creepia;
import com.creepia.effect.BindEffect;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT)
final class BindInput {
    private static float shown;
    private static int color;

    private BindInput() {
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (BindEffect.isBound(event.getEntity())) {
            Input input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (BindEffect.isBound(Minecraft.getInstance().player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    static void overlay(ForgeGui gui, GuiGraphics graphics, float partial, int width, int height) {
        float delta = Minecraft.getInstance().getDeltaFrameTime() * 0.15F;
        boolean bound = BindEffect.isBound(Minecraft.getInstance().player);
        if (bound) {
            color = VoidClient.isHeld(Minecraft.getInstance().player) ? 0x2A0A5C : 0x0B3A14;
        }
        shown = Mth.clamp(shown + (bound ? delta : -delta), 0, 1);
        if (shown <= 0) {
            return;
        }
        float time = gui.getGuiTicks() + partial, pulse = 0.8F + 0.2F * Mth.sin(time * 0.4F);
        int edge = (int) (shown * 200 * pulse) << 24 | color, none = color, depth = (int) (height * 0.34F * shown);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, -100);
        graphics.fillGradient(0, 0, width, depth, edge, none);
        graphics.fillGradient(0, height - depth, width, height, none, edge);
        for (int side = 0; side < 2; side++) {
            graphics.pose().pushPose();
            graphics.pose().translate(side == 0 ? 0 : width, side == 0 ? height : 0, 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(side == 0 ? -90 : 90));
            graphics.fillGradient(0, 0, height, depth, edge, none);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }
}
