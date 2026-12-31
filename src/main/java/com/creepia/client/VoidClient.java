package com.creepia.client;

import com.creepia.Creepia;
import com.creepia.CreepiaRegistry;
import com.creepia.client.render.VoidRenderer;
import com.creepia.client.render.LateLight;
import com.creepia.client.render.Shades;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.VoidEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT)
public final class VoidClient {
    private static final double AUDIENCE = 150;

    private static final List<SingularityCreepia> OWNERS = new ArrayList<>();
    private static final List<VoidEntity> HOLES = new ArrayList<>();

    private VoidClient() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || game.isPaused()) {
            return;
        }
        OWNERS.clear();
        HOLES.clear();
        if (game.level == null) {
            return;
        }
        for (Entity e : game.level.entitiesForRendering()) {
            if (e instanceof SingularityCreepia owner) {
                OWNERS.add(owner);
                if (owner.tickCount % SingularityCreepia.PULSE == 0 && !owner.isInvisible() && !owner.isDeadOrDying() && owner.action() != CreepiaAction.COLLAPSE) {
                    Vec3 at = owner.hole();
                    CameraShake.add(at, 3.4F);
                    game.level.playLocalSound(at.x, at.y, at.z, CreepiaRegistry.PULSE.get(), SoundSource.HOSTILE, 1, 1, false);
                }
            } else if (e instanceof VoidEntity hole) {
                HOLES.add(hole);
                rumble(hole);
            }
        }
    }

    private static void rumble(VoidEntity hole) {
        int age = hole.tickCount;
        Vec3 ground = hole.position().subtract(0, hole.kind() == VoidEntity.Kind.COLLAPSE ? VoidEntity.HEIGHT - 2 : 0, 0);
        switch (hole.kind()) {
            case COLLAPSE -> {
                if (age < VoidEntity.TURN && age % 28 == 0) {
                    CameraShake.add(ground, 7);
                } else if (age >= VoidEntity.TURN - 24 && age < VoidEntity.BURST) {
                    CameraShake.add(ground, 3 + 4F * (age - VoidEntity.TURN + 24) / 60);
                } else if (age == VoidEntity.BURST) {
                    CameraShake.add(ground, 30);
                }
            }
            case GRAVE -> {
                if (age >= VoidEntity.GRAVE_TURN - 24 && age < VoidEntity.GRAVE_BURST) {
                    CameraShake.add(ground, 3);
                } else if (age == VoidEntity.GRAVE_BURST) {
                    CameraShake.add(ground, 30);
                }
            }
            case RIFT -> {
                if (age == VoidEntity.STRUCK) {
                    CameraShake.add(ground, 5);
                }
            }
            case WELL -> {
                if (age < VoidEntity.CRUSHED) {
                    CameraShake.add(ground, 1.5F);
                }
            }
            default -> {
            }
        }
    }

    @Nullable
    private static VoidEntity scene() {
        Minecraft game = Minecraft.getInstance();
        for (VoidEntity hole : HOLES) {
            if (hole.kind() == VoidEntity.Kind.COLLAPSE && !hole.isRemoved() && hole.tickCount < VoidEntity.SCENE_END && game.player != null
                    && hole.level() == game.player.level() && hole.distanceTo(game.player) < AUDIENCE) {
                return hole;
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        VoidEntity hole = scene();
        if (hole == null) {
            return;
        }
        float age = hole.age((float) event.getPartialTick());
        Vec3 top = hole.position(), feet = top.subtract(0, VoidEntity.HEIGHT, 0), ahead = Vec3.directionFromRotation(0, hole.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 from, to;
        if (age < 32) {
            float k = smooth(age / 32);
            from = feet.add(ahead.scale(3.1)).add(side.scale(1.5 - k)).add(0, 0.7 - 0.3 * k, 0);
            to = feet.add(0, Mth.lerp(k * k, 1.9F, 14), 0);
        } else if (age < 60) {
            float a = -0.7F + (age - 32) * 0.008F;
            from = feet.add(ahead.scale(80 * Mth.cos(a))).add(side.scale(80 * Mth.sin(a))).add(0, 12 + (age - 32) * 0.2, 0);
            to = top.subtract(0, 6, 0);
        } else if (age < 104) {
            float k = (age - 60) / 44;
            from = feet.add(ahead.scale(Mth.lerp(k, -1.6F, 0.4F))).add(side.scale(6.2 - 0.8 * k)).add(0, 1.5, 0);
            to = feet.add(ahead.scale(Mth.lerp(k, 1.6F, 2.8F))).add(0, 1.5, 0);
        } else if (age < 146) {
            float k = (age - 104) / 42;
            from = feet.add(ahead.scale(-3.4 - 0.9 * k)).add(side.scale(1.5 - 0.5 * k)).add(0, 0.6, 0);
            to = feet.add(ahead.scale(4.2)).add(0, 2.7 + 1.5 * k * k, 0);
        } else if (age < 176) {
            float a = 2.4F + (age - 146) * 0.012F;
            from = feet.add(ahead.scale(26 * Mth.cos(a))).add(side.scale(26 * Mth.sin(a))).add(0, 1.2, 0);
            to = top;
        } else if (age < VoidEntity.BURST) {
            float k = (age - 176) / (VoidEntity.BURST - 176), a = 0.5F + k * 0.25F;
            double far = Mth.lerp(smooth(k), 74, 104);
            from = feet.add(ahead.scale(far * Mth.cos(a))).add(side.scale(far * Mth.sin(a))).add(0, 16 + 14 * k, 0);
            to = top.subtract(0, 5, 0);
        } else {
            float k = 1 - (float) Math.exp(-(age - VoidEntity.BURST) / 9), a = 0.75F;
            double far = 104 + 90 * k;
            from = feet.add(ahead.scale(far * Mth.cos(a))).add(side.scale(far * Mth.sin(a))).add(0, 30 + 26 * k, 0);
            to = top.subtract(0, 5 + 16 * k, 0);
        }
        HitResult hit = hole.level().clip(new ClipContext(to, from, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, hole));
        if (hit.getType() != HitResult.Type.MISS) {
            from = hit.getLocation().add(to.subtract(from).normalize().scale(0.4));
        }
        Camera camera = event.getCamera();
        camera.setPosition(from.x, from.y, from.z);
        camera.detached = true;
        Vec3 way = to.subtract(from);
        event.setYaw((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        event.setPitch((float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
        event.setRoll(0);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (scene() != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        VoidEntity hole = scene();
        if (hole != null) {
            event.setCanceled(true);
            GuiGraphics gui = event.getGuiGraphics();
            int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
            flash(gui, width, height, event.getPartialTick());
            float age = hole.age(event.getPartialTick());
            int bar = (int) (height * 0.11F * Math.min(smooth(age / 12), smooth((VoidEntity.SCENE_END - age) / 10)));
            gui.fill(0, 0, width, bar, 0xFF000000);
            gui.fill(0, height - bar, width, height, 0xFF000000);
        }
    }

    @SubscribeEvent
    public static void onGuiDone(RenderGuiEvent.Post event) {
        flash(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), event.getPartialTick());
    }

    private static void flash(GuiGraphics gui, int width, int height, float partial) {
        Minecraft game = Minecraft.getInstance();
        for (VoidEntity hole : HOLES) {
            boolean collapse = hole.kind() == VoidEntity.Kind.COLLAPSE;
            if (!collapse && hole.kind() != VoidEntity.Kind.GRAVE || hole.isRemoved() || game.player == null || hole.distanceTo(game.player) > AUDIENCE) {
                continue;
            }
            float t = hole.age(partial) - (collapse ? VoidEntity.BURST : VoidEntity.GRAVE_BURST), turned = hole.age(partial) - (collapse ? VoidEntity.TURN : VoidEntity.GRAVE_TURN);
            float strength = 0.35F + 0.65F * game.options.screenEffectScale().get().floatValue();
            if (t >= -2 && t < 0) {
                gui.fill(0, 0, width, height, (int) (225 * strength) << 24);
            } else if (t >= 0 && t < 16) {
                gui.fill(0, 0, width, height, (int) (245 * strength * (1 - t / 16)) << 24 | 0xFFFFFF);
            } else if (turned >= 0 && turned < 6) {
                gui.fill(0, 0, width, height, (int) (170 * strength * (1 - turned / 6)) << 24 | 0xF4E8FF);
            }
        }
    }

    private static float darkness(float partial) {
        float most = 0;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (VoidEntity hole : HOLES) {
            float age = hole.age(partial), dark = switch (hole.kind()) {
                case COLLAPSE -> 0.97F * smooth((age - 6) / 34) * (1 - smooth((age - VoidEntity.BURST) / 34));
                case GRAVE -> 0.85F * smooth(age / 50) * (1 - smooth((age - VoidEntity.GRAVE_BURST) / 34));
                default -> 0;
            };
            most = Math.max(most, dark * Mth.clamp((float) (2.4 - hole.position().distanceTo(eye) / 170), 0, 1));
        }
        return most;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.ComputeFogColor event) {
        float dark = darkness((float) event.getPartialTick());
        if (dark > 0) {
            event.setRed(Mth.lerp(dark, event.getRed(), 0.035F));
            event.setGreen(Mth.lerp(dark, event.getGreen(), 0.012F));
            event.setBlue(Mth.lerp(dark, event.getBlue(), 0.075F));
        }
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            sky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            Vec3 eye = event.getCamera().getPosition();
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            PoseStack global = RenderSystem.getModelViewStack();
            global.pushPose();
            global.setIdentity();
            RenderSystem.applyModelViewMatrix();
            for (VoidEntity hole : HOLES) {
                if (VoidRenderer.isHuge(hole) && !hole.isRemoved()) {
                    Vec3 at = hole.getPosition(event.getPartialTick()).subtract(eye);
                    event.getPoseStack().pushPose();
                    event.getPoseStack().translate(at.x, at.y, at.z);
                    VoidRenderer.draw(hole, event.getPartialTick(), eye, event.getPoseStack(), buffers);
                    event.getPoseStack().popPose();
                }
            }
            buffers.endBatch();
            global.popPose();
            RenderSystem.applyModelViewMatrix();
            LateLight.draw(event.getPoseStack(), eye, event.getPartialTick(), OWNERS, HOLES);
        }
    }

    private static void sky(RenderLevelStageEvent event) {
        float dark = darkness(event.getPartialTick());
        if (dark <= 0) {
            return;
        }
        VoidEntity eater = HOLES.stream().filter(VoidRenderer::isHuge).findFirst().orElse(null);
        if (eater != null && Shades.ready()) {
            boolean collapse = eater.kind() == VoidEntity.Kind.COLLAPSE;
            float age = eater.age(event.getPartialTick()), burst = age - (collapse ? VoidEntity.BURST : VoidEntity.GRAVE_BURST), turned = age - (collapse ? VoidEntity.TURN : VoidEntity.GRAVE_TURN);
            float flash = burst >= 0 ? (float) Math.exp(-burst / 9) * 1.4F : 0.3F * smooth(turned / 30);
            LateLight.sky(event.getPoseStack(), eater.getPosition(event.getPartialTick()).subtract(event.getCamera().getPosition()), dark, smooth(age / (collapse ? 90 : 60)) * (1 - smooth(turned / 12)), flash, age);
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder out = Tesselator.getInstance().getBuilder();
        PoseStack stack = event.getPoseStack();
        out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int alpha = (int) (dark * 255);
        for (int i = 0; i < 6; i++) {
            stack.pushPose();
            stack.mulPose(i < 4 ? Axis.YP.rotationDegrees(90 * i) : Axis.XP.rotationDegrees(i == 4 ? 90 : -90));
            Matrix4f pose = stack.last().pose();
            for (int c = 0; c < 4; c++) {
                out.vertex(pose, c == 0 || c == 3 ? -50 : 50, c < 2 ? -50 : 50, -50).color(6, 2, 16, alpha).endVertex();
            }
            stack.popPose();
        }
        RandomSource random = RandomSource.create(2147483647);
        for (int i = 0; i < 700; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            float size = 0.07F + 0.16F * random.nextFloat() * random.nextFloat(), violet = random.nextFloat();
            Vec3 at = way.scale(48), u = way.cross(Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(size), v = u.cross(way);
            Matrix4f pose = stack.last().pose();
            for (int c = 0; c < 4; c++) {
                Vec3 p = at.add(c == 0 || c == 3 ? u.reverse() : u).add(c < 2 ? v.reverse() : v);
                out.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(255 - (int) (70 * violet), 255 - (int) (110 * violet), 255, (int) (alpha * (0.4F + 0.6F * random.nextFloat()))).endVertex();
            }
        }
        BufferUploader.drawWithShader(out.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    static boolean isHeld(Entity victim) {
        for (VoidEntity hole : HOLES) {
            if (hole.victim() == victim.getId() && (hole.kind() == VoidEntity.Kind.RIFT || hole.kind() == VoidEntity.Kind.WELL)) {
                return true;
            }
        }
        return false;
    }

    private static float[] squeeze(LivingEntity victim, float partial) {
        for (VoidEntity hole : HOLES) {
            if (hole.kind() == VoidEntity.Kind.WELL && hole.victim() == victim.getId() && hole.age(partial) < VoidEntity.CRUSHED + 1) {
                float k = smooth(hole.age(partial) / VoidEntity.CRUSHED), jitter = 1 + 0.08F * k * Mth.sin(hole.age(partial) * 4.7F);
                return new float[]{(1 - 0.86F * k) * jitter, (1 - 0.9F * k * k) / jitter};
            }
        }
        for (SingularityCreepia owner : OWNERS) {
            float t = owner.devourTime(partial);
            if (t > SingularityCreepia.FLASH && t < SingularityCreepia.SPIT + 5) {
                double d = victim.getPosition(partial).add(0, victim.getBbHeight() / 2, 0).distanceTo(owner.hole());
                if (d < 6) {
                    float s = Mth.clamp((float) d / 6F, 0.12F, 1);
                    return new float[]{s, s};
                }
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onVictim(RenderLivingEvent.Pre<?, ?> event) {
        float[] size = OWNERS.isEmpty() || event.getEntity() instanceof AbstractCreepia ? null : squeeze(event.getEntity(), event.getPartialTick());
        event.getPoseStack().pushPose();
        if (size != null) {
            float middle = event.getEntity().getBbHeight() / 2;
            event.getPoseStack().translate(0, middle, 0);
            event.getPoseStack().scale(size[0], size[1], size[0]);
            event.getPoseStack().translate(0, -middle, 0);
        }
    }

    @SubscribeEvent
    public static void onVictimDone(RenderLivingEvent.Post<?, ?> event) {
        event.getPoseStack().popPose();
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
