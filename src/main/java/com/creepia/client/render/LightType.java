package com.creepia.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

final class LightType extends RenderType {
    private LightType() {
        super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> {
        }, () -> {
        });
    }

    static final RenderType SOLID = plain("solid", NO_TRANSPARENCY, true), GLOW = plain("glow", LIGHTNING_TRANSPARENCY, false), VEIL = plain("veil", TRANSLUCENT_TRANSPARENCY, false);

    private static RenderType plain(String name, TransparencyStateShard transparency, boolean solid) {
        return create("creepia:" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1024, false, !solid, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER)
                .setTransparencyState(transparency)
                .setCullState(NO_CULL)
                .setWriteMaskState(solid ? COLOR_DEPTH_WRITE : COLOR_WRITE)
                .createCompositeState(false));
    }

    static RenderType scrolled(ResourceLocation texture, boolean cull, float u, float v) {
        return create("creepia:light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true, CompositeState.builder()
                .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTexturingState(new OffsetTexturingStateShard(u, v))
                .setTransparencyState(ADDITIVE_TRANSPARENCY)
                .setCullState(cull ? CULL : NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false));
    }
}
