package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.client.model.CreepiaModel;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.VoidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import static com.creepia.client.render.VoidShapes.*;

public final class SingularityRenderer extends CreepiaRenderer {
    static final ResourceLocation TEXTURE = Creepia.id("textures/entity/creepia_singularity.png"), GLOW = Creepia.id("textures/entity/creepia_singularity_glow.png");

    public SingularityRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, GLOW);
        addLayer(new EyeLayer());
        addLayer(new HandLayer());
    }

    @Override
    public void render(AbstractCreepia mob, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partial, stack, buffers, light);
        SingularityCreepia entity = (SingularityCreepia) mob;
        if (entity.isInvisible()) {
            return;
        }
        float t = entity.actionTime(partial), age = entity.tickCount + partial;
        CreepiaAction action = entity.action();
        if (action == CreepiaAction.DEATH && t >= SingularityCreepia.GRAVE) {
            return;
        }
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot), there = entity.holePresence(partial);
        if (there <= 0) {
            if (t < SingularityCreepia.RISEN + 1 && !Shades.ready()) {
                rise(entity, partial, stack, buffers);
            }
            return;
        }
        Vec3 at = SingularityCreepia.hole(Vec3.ZERO, body), back = Vec3.directionFromRotation(0, body).scale(-1), u = side(back), v = new Vec3(0, 1, 0);
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partial));
        Matrix4f pose = stack.last().pose();

        float beat = age % SingularityCreepia.PULSE / SingularityCreepia.PULSE, hunger = hunger(entity, partial), charge = charge(entity, partial), radius = radius(entity, partial);
        boolean shaded = Shades.ready();
        if (!shaded) {
            float tilt = tilt(age);
            hole(buffers, pose, at, eye, u, v.scale(Mth.cos(tilt)).add(back.scale(Mth.sin(tilt))), radius, age * (1 + hunger), glow(entity, partial));
        }
        digits(buffers, pose, at, u, v, back, radius, 9, 1.15F, 46, age, there);

        if (charge > 0) {
            halo(buffers.getBuffer(LightType.VEIL), pose, at, eye, radius, 9 * charge, 0x8A2EFF, 0.85F * charge, 0x5A18C8);
        }
        if (!shaded && action != CreepiaAction.COLLAPSE) {
            float fade = (1 - beat) * (1 - beat), r = 0.6F + 19 * (1 - (1 - beat) * (1 - beat));
            wave(buffers, pose, new Vec3(at.x, 0.12, at.z), r, 2.4F, 0.8F, 0.85F * fade);
            float upright = 2.4F + 7 * ramp(beat, -0.1F, 0.7F);
            hoop(buffers, pose, at, u, v, upright, upright * 0.2F, 0.85F * fade);
        }
        if (hunger > 0) {
            VertexConsumer out = buffers.getBuffer(LightType.VEIL);
            for (int i = 0; i < 44; i++) {
                float k = (age / 9 + hash(i)) % 1;
                Vec3 way = ball(hash(i + 100), hash(i + 200)).add(back.scale(0.5));
                tail(out, pose, at.add(way.scale(11 * (1 - k) + 2)), at.add(way.scale(11 * (1 - k) + 5)), eye, 0.3F, 0xB45CFF, 0x7A28E8, 0.95F * hunger * ramp(k, 0, 0.3F));
            }
        }
    }

    private static float hunger(SingularityCreepia entity, float partial) {
        float eat = entity.devourTime(partial);
        return ramp(eat, SingularityCreepia.FLASH - 2, SingularityCreepia.BITE) * (1 - ramp(eat, SingularityCreepia.SPIT, SingularityCreepia.DEVOURED));
    }

    private static float charge(SingularityCreepia entity, float partial) {
        float t = entity.actionTime(partial);
        return entity.action() == CreepiaAction.NOVA ? ramp(t, 1, 20) * (1 - ramp(t, 24, 40)) : 0;
    }

    private static float thump(float age) {
        return (float) Math.exp(-(age % SingularityCreepia.PULSE) / SingularityCreepia.PULSE * 9);
    }

    private static float radius(SingularityCreepia entity, float partial) {
        return SingularityCreepia.HOLE_RADIUS * entity.holePresence(partial) * (1 + 0.12F * thump(entity.tickCount + partial) + 0.45F * hunger(entity, partial) + 0.3F * charge(entity, partial));
    }

    private static float glow(SingularityCreepia entity, float partial) {
        return 1 + 0.5F * thump(entity.tickCount + partial) + hunger(entity, partial) + 1.6F * charge(entity, partial);
    }

    private static float tilt(float age) {
        return 0.32F + 0.06F * Mth.sin(age * 0.03F);
    }

    private static Vec3 rising(SingularityCreepia entity, float partial, float body) {
        float k = Mth.clamp((entity.actionTime(partial) - SingularityCreepia.LETS_GO) / (SingularityCreepia.RISEN - SingularityCreepia.LETS_GO), 0, 1);
        Vec3 from = SingularityCreepia.hole(Vec3.ZERO, body);
        double across = 1 - ramp(k, 0, 0.6F);
        return new Vec3(from.x * across, Mth.lerp(k * k * k, from.y, VoidEntity.HEIGHT), from.z * across);
    }

    private void rise(SingularityCreepia entity, float partial, PoseStack stack, MultiBufferSource buffers) {
        Vec3 at = rising(entity, partial, Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)), eye = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partial));
        hole(buffers, stack.last().pose(), at, eye, new Vec3(1, 0, 0), new Vec3(0, 0, 1), SingularityCreepia.HOLE_RADIUS, entity.tickCount + partial, 1.6F);
    }

    static void drawLate(SingularityCreepia entity, float partial, Vec3 camera) {
        float t = entity.actionTime(partial), age = entity.tickCount + partial;
        if (entity.isInvisible() || entity.action() == CreepiaAction.DEATH && t >= SingularityCreepia.GRAVE) {
            return;
        }
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot), there = entity.holePresence(partial), beat = age % SingularityCreepia.PULSE / SingularityCreepia.PULSE;
        Vec3 feet = entity.getPosition(partial).subtract(camera);
        if (there <= 0) {
            if (t < SingularityCreepia.RISEN + 1) {
                Vec3 at = feet.add(rising(entity, partial, body));
                Shades.hole(at, new Vec3(1, 0.1, 0), new Vec3(0, 0, 1), SingularityCreepia.HOLE_RADIUS, age * 2, 1.6F, 5.5F, 0);
            }
            return;
        }
        Vec3 at = feet.add(SingularityCreepia.hole(Vec3.ZERO, body)), back = Vec3.directionFromRotation(0, body).scale(-1);
        float tilt = tilt(age), hunger = hunger(entity, partial), left = 1 - beat;
        Shades.hole(at, side(back), new Vec3(0, Mth.cos(tilt), 0).add(back.scale(Mth.sin(tilt))), radius(entity, partial), age * (1 + hunger), glow(entity, partial), 4.6F, 0);
        if (entity.action() != CreepiaAction.COLLAPSE && !entity.isDeadOrDying()) {
            new Shades.Blast(at).wave(1 + 19 * (1 - left * left), 1.3F + 1.2F * beat, 0.75F * left * left, 0.7F * left).light(0.5F * left * left * left, 15).draw();
        }
    }

    private final class EyeLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        private static final Vec3 AHEAD = new Vec3(0, 0, -1000);

        EyeLayer() {
            super(SingularityRenderer.this);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia mob, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            SingularityCreepia entity = (SingularityCreepia) mob;
            float t = entity.actionTime(partial), struck = entity.devourTime(partial);
            boolean hanging = struck < SingularityCreepia.FLASH - 1;
            if (entity.isInvisible() || hanging || entity.isAsleep() && struck > SingularityCreepia.DEVOURED || entity.isDeadOrDying() && t > 28) {
                return;
            }
            float flash = Math.max(spark(struck - SingularityCreepia.FLASH), entity.action() == CreepiaAction.RIFT ? spark(t - 6) : entity.action() == CreepiaAction.COLLAPSE ? spark(t - 20) : 0);
            stack.pushPose();
            getParentModel().toHead(stack);
            stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
            Matrix4f pose = stack.last().pose();
            float shine = 0.85F + 0.15F * Mth.sin(age * 0.21F) + flash * 1.4F, size = 1.9F + flash * 2.6F;
            VertexConsumer out = buffers.getBuffer(LightType.scrolled(ElectrifiedRenderer.BALL, false, 0, 0));
            for (int eye = -1; eye <= 1; eye += 2) {
                Vec3 iris = new Vec3(eye * 1.75, -1.85, -4.2);
                ElectrifiedRenderer.ray(out, pose, iris.add(0, -size, 0), iris.add(0, size, 0), AHEAD, size, size * 2, 0.42F * shine, 0.12F * shine, 0.62F * shine);
            }
            if (flash > 0.02F) {
                out = buffers.getBuffer(LightType.scrolled(ElectrifiedRenderer.RAY, false, 0, 0));
                for (int eye = -1; eye <= 1; eye += 2) {
                    Vec3 iris = new Vec3(eye * 1.75, -1.85, -4.6);
                    float wide = 13 * flash, high = 7 * flash;
                    for (int i = 0; i < 2; i++) {
                        float half = i == 0 ? 0.9F : 0.4F, red = i == 0 ? 0.6F : 1, green = i == 0 ? 0.2F : 1;
                        for (int s = -1; s <= 1; s += 2) {
                            star(out, pose, iris, new Vec3(s * wide, 0, 0), half * flash, red, green);
                            star(out, pose, iris, new Vec3(0, s * high, 0), half * flash, red, green);
                        }
                    }
                }
            }
            stack.popPose();
        }

        private static float spark(float t) {
            return t < 0 || t > 14 ? 0 : Math.min(1, t / 2) * (1 - ramp(t, 4, 14));
        }

        private static void star(VertexConsumer out, Matrix4f pose, Vec3 from, Vec3 way, float half, float red, float green) {
            Vec3 across = new Vec3(-way.y, way.x, 0).normalize().scale(half), end = from.add(way);
            ElectrifiedRenderer.point(out, pose, from.add(across), 0, 0, red, green, 1);
            ElectrifiedRenderer.point(out, pose, from.subtract(across), 1, 0, red, green, 1);
            ElectrifiedRenderer.point(out, pose, end, 0.5F, 0.1F, red, green, 1);
            ElectrifiedRenderer.point(out, pose, end, 0.5F, 0.1F, red, green, 1);
        }
    }

    private final class HandLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        HandLayer() {
            super(SingularityRenderer.this);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            float t = entity.actionTime(partial);
            float shine = entity.action() == CreepiaAction.PALM ? ramp(t, 7, 15) * (1 - ramp(t, 34, 42)) : entity.action() == CreepiaAction.COLLAPSE ? ramp(t, 12, 20) * (1 - ramp(t, 58, 68)) : 0;
            if (shine <= 0 || entity.isInvisible()) {
                return;
            }
            stack.pushPose();
            getParentModel().toHand(stack, "R");
            Vector4f palm = stack.last().pose().transform(new Vector4f(0, 0, 0, 1));
            stack.popPose();
            shine *= 0.85F + 0.15F * Mth.sin(t * 0.9F);
            VertexConsumer out = buffers.getBuffer(LightType.scrolled(ElectrifiedRenderer.BALL, false, 0, 0));
            ElectrifiedRenderer.ball(out, palm, 0.62F, 0.45F * shine, 0.14F * shine, 0.8F * shine);
            ElectrifiedRenderer.ball(out, palm, 0.3F, 0.85F * shine, 0.65F * shine, shine);
        }
    }
}
