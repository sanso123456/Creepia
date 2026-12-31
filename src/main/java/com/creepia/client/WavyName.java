package com.creepia.client;

import com.creepia.Creepia;
import com.creepia.item.CreepiaSpawnEggItem;
import com.mojang.datafixers.util.Either;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.List;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT)
public record WavyName(String text, CreepiaSpawnEggItem egg) implements ClientTooltipComponent, TooltipComponent {
    private static final float HEIGHT = 1.7F;

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        List<Either<FormattedText, TooltipComponent>> lines = event.getTooltipElements();
        CreepiaSpawnEggItem egg = egg(event.getItemStack());
        if (egg != null && !lines.isEmpty()) {
            lines.set(0, Either.right(new WavyName(event.getItemStack().getHoverName().getString(), egg)));
        }
    }

    @SubscribeEvent
    public static void onHotbar(RenderGuiOverlayEvent.Pre event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getOverlay() != VanillaGuiOverlay.ITEM_NAME.type() || !(game.gui instanceof ForgeGui gui) || egg(gui.lastToolHighlight) == null
                || game.options.hideGui || game.gameMode == null || gui.toolHighlightTimer <= 0) {
            return;
        }
        event.setCanceled(true);
        String text = gui.lastToolHighlight.getHoverName().getString();
        int alpha = Math.min(255, (int) (gui.toolHighlightTimer * 256 / 10F));
        int y = event.getWindow().getGuiScaledHeight() - Math.max(59, Math.max(gui.leftHeight, gui.rightHeight)) + (game.gameMode.canHurtPlayer() ? 0 : 14);
        if (alpha > 8) {
            draw(game.font, text, egg(gui.lastToolHighlight), (event.getWindow().getGuiScaledWidth() - game.font.width(text)) / 2F, y, event.getGuiGraphics().pose().last().pose(), event.getGuiGraphics().bufferSource(), alpha);
            event.getGuiGraphics().flush();
        }
    }

    @Nullable
    private static CreepiaSpawnEggItem egg(ItemStack stack) {
        return stack.getItem() instanceof CreepiaSpawnEggItem egg && !stack.hasCustomHoverName() ? egg : null;
    }

    private static void draw(Font font, String text, CreepiaSpawnEggItem egg, float x, float y, Matrix4f matrix, MultiBufferSource buffers, int alpha) {
        int[] letters = text.codePoints().toArray();
        float time = Util.getMillis() % 1_000_000 * 0.0065F;
        for (int i = 0; i < letters.length; i++) {
            String letter = Character.toString(letters[i]);
            int color = egg.color(i / (float) Math.max(1, letters.length - 1)) | alpha << 24;
            float jump = 0;
            if (egg.look != CreepiaSpawnEggItem.Look.FIRE) {
                float spark = time * 3.2F % (letters.length + 14) - i;
                if (spark > 0 && spark < 3 || twitches(i, time)) {
                    color |= 0xFFFFFF;
                    jump = spark > 0 && spark < 3 ? -1 : 1;
                }
            }
            font.drawInBatch(letter, x, y + Mth.sin(time - i * 0.6F) * HEIGHT + jump, color, true, matrix, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            x += font.width(letter);
        }
    }

    private static boolean twitches(int letter, float time) {
        return Math.floorMod((letter * 73 + (int) (time * 1.6F) * 151) * 2654435761L >> 12, 47) == 0;
    }

    @Override
    public int getHeight() {
        return 12;
    }

    @Override
    public int getWidth(Font font) {
        return font.width(text);
    }

    @Override
    public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
        draw(font, text, egg, x, y, matrix, buffers, 255);
    }
}
