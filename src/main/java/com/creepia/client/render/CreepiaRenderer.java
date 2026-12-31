package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.client.model.CreepiaGeometry;
import com.creepia.client.model.CreepiaModel;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.SingularityCreepia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CreepiaRenderer extends MobRenderer<AbstractCreepia, CreepiaModel> {
    public static final ModelLayerLocation BODY = new ModelLayerLocation(Creepia.id("creepia"), "main"), AURA = new ModelLayerLocation(Creepia.id("creepia"), "aura");
    static final ResourceLocation TEXTURE = Creepia.id("textures/entity/creepia.png"), GLOW = Creepia.id("textures/entity/creepia_glow.png");
    static final int FULL_BRIGHT = 0xF000F0;
    private static final ResourceLocation AURA_TEXTURE = Creepia.id("textures/entity/creepia_aura.png");
    static final float SCALE = 0.92F;

    private final ResourceLocation texture, glow;

    public CreepiaRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE, GLOW);
        addLayer(new AuraLayer(new CreepiaModel(context.bakeLayer(AURA))));
    }

    CreepiaRenderer(EntityRendererProvider.Context context, ResourceLocation texture, ResourceLocation glow) {
        super(context, new CreepiaModel(context.bakeLayer(BODY)), 0.45F);
        this.texture = texture;
        this.glow = glow;
        addLayer(new GlowLayer());
    }

    @Override
    public void render(AbstractCreepia entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        model.setUp(stack);
        shadowStrength = entity.isInvisible() ? 0 : 1;
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractCreepia entity) {
        return texture;
    }

    @Override
    protected void scale(AbstractCreepia entity, PoseStack stack, float partial) {
        stack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(AbstractCreepia entity, PoseStack stack, float age, float yaw, float partial) {
        stack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
    }

    @Override
    protected float getWhiteOverlayProgress(AbstractCreepia entity, float partial) {
        float t = entity.actionTime(partial);
        return switch (entity.action()) {
            case COUNTER_BLAST -> flicker(t, 0, 5, 1);
            case BACKSTAB -> flicker(t, 11, 18, 0.7F);
            case AIR_CHASE -> flicker(t, 4, 10, 0.7F);
            case DEATH -> entity instanceof SingularityCreepia ? 0 : flicker(t, 36, 72, 0.5F + (t - 36) / 45);
            default -> 0;
        };
    }

    private static float flicker(float t, float from, float to, float speed) {
        return t < from || t > to ? 0 : Mth.clamp((t - from) / (to - from), 0.35F, 1) * Math.max(0, Mth.sin((t - from) * speed)) * 0.75F;
    }

    private final class GlowLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        GlowLayer() {
            super(CreepiaRenderer.this);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            if (!entity.isInvisible()) {
                getParentModel().renderToBuffer(stack, buffers.getBuffer(RenderType.entityTranslucentEmissive(glow)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }

    private final class AuraLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        private final CreepiaModel aura;

        AuraLayer(CreepiaModel aura) {
            super(CreepiaRenderer.this);
            this.aura = aura;
        }

        private static float strength(AbstractCreepia entity, float t) {
            return switch (entity.action()) {
                case COUNTER -> Math.min(ramp(t, 0, 8), ramp(CreepiaAction.COUNTER.length - t, 0, 8)) * (0.85F + 0.15F * Mth.sin(t * 0.35F));
                case COUNTER_BLAST -> 1 - ramp(t, 5, 12);
                case AWAKEN -> ramp(t, 20, 54) * 0.7F * (1 - ramp(t, 56, 76));
                case ULTIMATE -> ramp(t, 26, 54) * 0.7F * (1 - ramp(t, 84, 100)) + ramp(t, 130, 140) * 0.8F * (1 - ramp(t, 146, 164));
                default -> 0;
            };
        }

        private static float ramp(float t, float from, float to) {
            return Mth.clamp((t - from) / (to - from), 0, 1);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            float power = entity.isInvisible() ? 0 : strength(entity, entity.actionTime(partial));
            if (power > 0.01F) {
                aura.prepareMobModel(entity, walk, walkAmount, partial);
                aura.setupAnim(entity, walk, walkAmount, age, headYaw, headPitch);
                aura.renderToBuffer(stack, buffers.getBuffer(LightType.scrolled(AURA_TEXTURE, true, age * 0.006F % 1, age * 0.018F % 1)),
                        FULL_BRIGHT, OverlayTexture.NO_OVERLAY, power, power, power, 1);
            }
        }
    }

    public static LayerDefinition auraLayer() {
        return CreepiaGeometry.body(0.45F);
    }
}
