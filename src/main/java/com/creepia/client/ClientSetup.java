package com.creepia.client;

import com.creepia.Creepia;
import com.creepia.CreepiaRegistry;
import com.creepia.client.model.Animations;
import com.creepia.client.model.CreepiaGeometry;
import com.creepia.client.particle.FxFactory;
import com.creepia.client.render.CreepiaRenderer;
import com.creepia.client.render.ElectrifiedRenderer;
import com.creepia.client.render.MeteorRenderer;
import com.creepia.client.render.Shades;
import com.creepia.client.render.SingularityRenderer;
import com.creepia.client.render.ThrownSwordRenderer;
import com.creepia.client.render.VoidRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Function;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CreepiaRenderer.BODY, () -> CreepiaGeometry.body(0));
        event.registerLayerDefinition(CreepiaRenderer.AURA, CreepiaRenderer::auraLayer);
        event.registerLayerDefinition(ThrownSwordRenderer.LAYER, CreepiaGeometry::sword);
        event.registerLayerDefinition(MeteorRenderer.LAYER, MeteorRenderer::layer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreepiaRegistry.CREEPIA.get(), CreepiaRenderer::new);
        event.registerEntityRenderer(CreepiaRegistry.CREEPIA_ELECTRIFICATION.get(), ElectrifiedRenderer::new);
        event.registerEntityRenderer(CreepiaRegistry.CREEPIA_SINGULARITY.get(), SingularityRenderer::new);
        event.registerEntityRenderer(CreepiaRegistry.THROWN_SWORD.get(), ThrownSwordRenderer::new);
        event.registerEntityRenderer(CreepiaRegistry.METEOR.get(), MeteorRenderer::new);
        event.registerEntityRenderer(CreepiaRegistry.VOID.get(), VoidRenderer::new);
    }

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) {
        Shades.register(event);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        FxFactory.register(event);
    }

    @SubscribeEvent
    public static void animations(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new Animations());
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerBelow(VanillaGuiOverlay.HOTBAR.id(), "bind", BindInput::overlay);
    }

    @SubscribeEvent
    public static void tooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(WavyName.class, Function.identity());
    }
}
