package com.creepia.client;

import com.creepia.Creepia;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT)
public final class CameraShake {
    private static float power, before;

    private CameraShake() {
    }

    public static void add(Vec3 at, float radius) {
        double distance = at.distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        float felt = radius * 0.2F * (float) (1 - distance / (10 + radius * 6));
        if (felt > 0) {
            power = Math.min(1.6F, Math.max(power, felt) + felt * 0.12F);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) {
            before = power;
            power = power < 0.02F ? 0 : power * 0.84F;
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        float partial = (float) event.getPartialTick(), k = Mth.lerp(partial, before, power) * game.options.screenEffectScale().get().floatValue();
        if (k > 0 && game.player != null) {
            float t = (game.player.tickCount + partial) * 1.9F;
            event.setPitch(event.getPitch() + k * (Mth.sin(t * 1.3F) + Mth.sin(t * 2.9F + 1)));
            event.setYaw(event.getYaw() + k * (Mth.sin(t * 1.1F + 2) + Mth.sin(t * 2.3F)) * 0.8F);
            event.setRoll(event.getRoll() + k * Mth.sin(t * 1.7F + 4) * 1.3F);
        }
    }
}
