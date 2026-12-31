package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.client.model.CreepiaModel;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.ElectrifiedCreepia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.function.Function;

public final class ElectrifiedRenderer extends CreepiaRenderer {
    private static final ResourceLocation TEXTURE = Creepia.id("textures/entity/creepia_electrification.png"), GLOW = Creepia.id("textures/entity/creepia_electrification_glow.png");
    private static final ResourceLocation CHARGE = Creepia.id("textures/entity/charge.png"), RAY = Creepia.id("textures/entity/ray.png"), BALL = Creepia.id("textures/entity/ball.png");
    private static final Matrix4f VIEW = new Matrix4f();

    public ElectrifiedRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, GLOW);
        addLayer(new ChargeLayer(new CreepiaModel(context.bakeLayer(AURA)).withoutFace()));
        addLayer(new EyeLayer());
        addLayer(new HandLayer());
    }

    @Override
    public void render(AbstractCreepia mob, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partial, stack, buffers, light);
        ElectrifiedCreepia entity = (ElectrifiedCreepia) mob;
        if (!entity.isInvisible()) {
            Vec3 feet = entity.getPosition(partial);
            for (ElectrifiedCreepia.Ghost ghost : entity.ghosts()) {
                ghost(ghost, feet, entity.tickCount + partial, stack, buffers);
            }
            if (entity.action() == CreepiaAction.OVERLOAD) {
                beam(entity, feet, partial, stack, buffers);
            }
        }
    }

    private void ghost(ElectrifiedCreepia.Ghost ghost, Vec3 feet, float now, PoseStack stack, MultiBufferSource buffers) {
        float k = 1 - (now - ghost.since()) / ElectrifiedCreepia.GHOST_TICKS;
        if (k <= 0) {
            return;
        }
        Vec3 off = ghost.at().subtract(feet);
        stack.pushPose();
        stack.translate(off.x, off.y, off.z);
        stack.mulPose(Axis.YP.rotationDegrees(180 - ghost.yaw()));
        stack.scale(-SCALE, -SCALE, SCALE);
        stack.translate(0, -1.501F, 0);
        model.renderToBuffer(stack, buffers.getBuffer(LightType.scrolled(TEXTURE, true, 0, 0)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.25F * k, 0.75F * k, 1.3F * k, 1);
        stack.popPose();
    }

    private void beam(ElectrifiedCreepia entity, Vec3 feet, float partial, PoseStack stack, MultiBufferSource buffers) {
        float t = entity.actionTime(partial) - ElectrifiedCreepia.BEAM_FROM, left = ElectrifiedCreepia.BEAM_TO - ElectrifiedCreepia.BEAM_FROM - t;
        if (t < 0 || left < 0) {
            return;
        }
        Vec3 aim = entity.aim(partial), from = ElectrifiedCreepia.hands(Vec3.ZERO, aim), to = from.add(aim.scale(ElectrifiedCreepia.BEAM_LENGTH));
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(feet);
        float open = Math.min(1, t / 3) * (1 + 0.5F * (float) Math.exp(-t * 0.25F)) * Math.min(1, left / 8);
        float radius = ElectrifiedCreepia.BEAM_RADIUS * open * (1 + 0.05F * Mth.sin(t * 2.3F) + 0.03F * Mth.sin(t * 5.1F));
        Matrix4f pose = stack.last().pose();
        VertexConsumer out = buffers.getBuffer(LightType.scrolled(RAY, false, 0, -t * 0.31F % 1));
        ray(out, pose, from, to, eye, radius * 1.7F, 9, 0.10F, 0.34F, 0.85F);
        ray(out, pose, from, to, eye, radius * 0.95F, 14, 0.42F, 0.85F, 1);
        ray(out, pose, from, to, eye, radius * 0.55F, 20, 1, 1, 1);
        out = buffers.getBuffer(LightType.scrolled(CHARGE, false, t * 0.013F % 1, -t * 0.22F % 1));
        pipe(out, pose, from, to, aim, radius * 0.72F, 1, 1, 1);
        pipe(out, pose, from, to, aim, radius, 0.45F, 0.6F, 0.8F);
        out = buffers.getBuffer(LightType.scrolled(RAY, false, 0, 0));
        RandomSource random = RandomSource.create(entity.getId() * 31L + (long) (t / 2) * 7919);
        Vec3 side = side(aim), up = side.cross(aim);
        for (int i = 0; i < 6; i++) {
            float turn = random.nextFloat() * Mth.TWO_PI, twist = (random.nextFloat() - 0.5F) * 0.5F;
            Vec3 last = from;
            for (float d = 2; d <= ElectrifiedCreepia.BEAM_LENGTH; d += 1.6F + random.nextFloat() * 1.6F) {
                float a = turn + d * twist, r = radius * (0.75F + random.nextFloat() * 0.75F);
                Vec3 next = from.add(aim.scale(d)).add(side.scale(Mth.cos(a) * r)).add(up.scale(Mth.sin(a) * r));
                ray(out, pose, last, next, eye, 0.28F, 8, 0.75F, 0.95F, 1);
                last = next;
            }
        }
        out = buffers.getBuffer(LightType.scrolled(BALL, false, 0, 0));
        for (Vec3 at : new Vec3[]{from, to}) {
            Vector4f v = pose.transform(new Vector4f((float) at.x, (float) at.y, (float) at.z, 1));
            ball(out, v, radius * 1.5F, 0.35F, 0.75F, 1);
            ball(out, v, radius * 0.9F, 1, 1, 1);
        }
    }

    private static Vec3 side(Vec3 aim) {
        return aim.cross(Math.abs(aim.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
    }

    private static void ray(VertexConsumer out, Matrix4f pose, Vec3 from, Vec3 to, Vec3 eye, float half, float tile, float r, float g, float b) {
        Vec3 way = to.subtract(from), side = way.cross(eye.subtract(from));
        side = side.lengthSqr() < 1e-6 ? side(way.normalize()).scale(half) : side.normalize().scale(half);
        float v = (float) way.length() / tile;
        point(out, pose, from.add(side), 0, 0, r, g, b);
        point(out, pose, from.subtract(side), 1, 0, r, g, b);
        point(out, pose, to.subtract(side), 1, v, r, g, b);
        point(out, pose, to.add(side), 0, v, r, g, b);
    }

    private static void pipe(VertexConsumer out, Matrix4f pose, Vec3 from, Vec3 to, Vec3 aim, float radius, float r, float g, float b) {
        Vec3 side = side(aim), up = side.cross(aim);
        final int n = 14;
        float v = (float) to.subtract(from).length() / 12;
        for (int i = 0; i < n; i++) {
            float a0 = Mth.TWO_PI * i / n, a1 = Mth.TWO_PI * (i + 1) / n, u0 = 2F * i / n, u1 = 2F * (i + 1) / n;
            Vec3 p0 = side.scale(Mth.cos(a0) * radius).add(up.scale(Mth.sin(a0) * radius)), p1 = side.scale(Mth.cos(a1) * radius).add(up.scale(Mth.sin(a1) * radius));
            point(out, pose, from.add(p0), u0, 0, r, g, b);
            point(out, pose, from.add(p1), u1, 0, r, g, b);
            point(out, pose, to.add(p1), u1, v, r, g, b);
            point(out, pose, to.add(p0), u0, v, r, g, b);
        }
    }

    private static void ball(VertexConsumer out, Vector4f middle, float radius, float r, float g, float b) {
        float k = 1 - Math.min(0.8F, radius / Math.max(0.01F, Mth.sqrt(middle.x * middle.x + middle.y * middle.y + middle.z * middle.z)));
        Vector4f at = new Vector4f(middle).mul(k);
        radius *= k;
        point(out, VIEW, new Vec3(at.x - radius, at.y - radius, at.z), 0, 0, r, g, b);
        point(out, VIEW, new Vec3(at.x + radius, at.y - radius, at.z), 1, 0, r, g, b);
        point(out, VIEW, new Vec3(at.x + radius, at.y + radius, at.z), 1, 1, r, g, b);
        point(out, VIEW, new Vec3(at.x - radius, at.y + radius, at.z), 0, 1, r, g, b);
    }

    private static void point(VertexConsumer out, Matrix4f pose, Vec3 at, float u, float v, float r, float g, float b) {
        out.vertex(pose, (float) at.x, (float) at.y, (float) at.z).color(r, g, b, 1).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    private final class ChargeLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        private final CreepiaModel aura;

        ChargeLayer(CreepiaModel aura) {
            super(ElectrifiedRenderer.this);
            this.aura = aura;
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            aura.prepareMobModel(entity, walk, walkAmount, partial);
            aura.setupAnim(entity, walk, walkAmount, age, headYaw, headPitch);
            float power = 0.72F + 0.12F * Mth.sin(age * 0.9F) * Mth.sin(age * 0.37F);
            if (entity.action() == CreepiaAction.OVERLOAD) {
                power += 0.6F * Mth.clamp((entity.actionTime(partial) - 26) / 50, 0, 1);
            }
            aura.renderToBuffer(stack, buffers.getBuffer(LightType.scrolled(CHARGE, true, age * 0.0075F % 1, age * 0.0125F % 1)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, power, power, power, 1);
        }
    }

    private final class EyeLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        private static final Vec3 AHEAD = new Vec3(0, 0, -1000);

        EyeLayer() {
            super(ElectrifiedRenderer.this);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            stack.pushPose();
            getParentModel().toHead(stack);
            stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
            Matrix4f pose = stack.last().pose();
            float shine = 0.8F + 0.2F * Mth.sin(age * 1.3F);
            VertexConsumer out = buffers.getBuffer(LightType.scrolled(BALL, false, 0, 0));
            for (int eye = -1; eye <= 1; eye += 2) {
                Vec3 iris = new Vec3(eye * 1.75, -1.85, -4.15);
                ray(out, pose, iris.add(0, -1.7, 0), iris.add(0, 1.7, 0), AHEAD, 1.7F, 3.4F, 0.08F * shine, 0.34F * shine, 0.5F * shine);
            }
            out = buffers.getBuffer(LightType.scrolled(RAY, false, 0, 0));
            for (int eye = -1; eye <= 1; eye += 2) {
                RandomSource random = RandomSource.create(entity.getId() * 31L + (int) (age / 2.5F + eye * 0.25F) * 7919L + eye);
                random.nextFloat();
                for (int i = 0; i < 2; i++) {
                    if (random.nextFloat() < 0.4F) {
                        continue;
                    }
                    Vec3 last = i == 0 ? new Vec3(eye * 3.2, -1.7 - random.nextFloat(), -4.6) : new Vec3(eye * 0.7, -1.9 + (random.nextFloat() - 0.5) * 1.4, -4.4);
                    for (int j = 0; j < 4; j++) {
                        double up = (j % 2 == 0 ? -1 : 1) * (0.35 + random.nextFloat() * 0.6);
                        Vec3 next = last.add(eye * (0.5 + random.nextFloat() * 0.45), i == 0 ? up - 0.4 : -1.9 + up * 0.8 - last.y, -0.06);
                        ray(out, pose, last, next, AHEAD, 0.30F - 0.05F * j, 8, 0.25F, 0.65F, 1);
                        ray(out, pose, last, next, AHEAD, 0.15F - 0.025F * j, 8, 1, 1, 1);
                        last = next;
                    }
                }
            }
            stack.popPose();
        }
    }

    private final class HandLayer extends RenderLayer<AbstractCreepia, CreepiaModel> {
        HandLayer() {
            super(ElectrifiedRenderer.this);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractCreepia entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            float t = entity.actionTime(partial);
            if (entity.action() != CreepiaAction.OVERLOAD || entity.isInvisible() || t < 20 || t > ElectrifiedCreepia.BEAM_TO + 8) {
                return;
            }
            Function<String, Vector4f> palm = side -> {
                stack.pushPose();
                getParentModel().toHand(stack, side);
                Vector4f at = stack.last().pose().transform(new Vector4f(0, 0, 0, 1));
                stack.popPose();
                return at;
            };
            Vector4f right = palm.apply("R"), left = palm.apply("L"), middle = new Vector4f(right).lerp(left, 0.5F);
            float grown = Mth.clamp((t - 30) / (ElectrifiedCreepia.BEAM_FROM - 34), 0, 1), out = Mth.clamp((ElectrifiedCreepia.BEAM_TO + 8 - t) / 8, 0, 1);
            float shine = Mth.clamp((t - 20) / 14, 0, 1) * out * (0.85F + 0.15F * Mth.sin(t * 1.7F));
            VertexConsumer buffer = buffers.getBuffer(LightType.scrolled(BALL, false, 0, 0));
            for (Vector4f hand : new Vector4f[]{right, left}) {
                ball(buffer, hand, 0.34F, 0.35F * shine, 0.7F * shine, shine);
            }
            if (grown > 0 && t < ElectrifiedCreepia.BEAM_FROM + 2) {
                float size = 0.1F + 0.55F * grown * grown + 0.05F * grown * Mth.sin(t * 2.9F);
                ball(buffer, middle, size * 2.4F, 0.12F, 0.42F, 0.9F);
                ball(buffer, middle, size * 1.2F, 0.5F, 0.9F, 1);
                ball(buffer, middle, size * 0.6F, 1, 1, 1);
            }
        }
    }
}
