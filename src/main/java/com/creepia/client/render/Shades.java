package com.creepia.client.render;

import com.creepia.Creepia;
import com.creepia.fx.Tint;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;

public final class Shades {
    private enum Shade {
        BLACK_HOLE, BLAST, VOID_SKY, GAP, NOVA, PLANET
    }

    private static final Map<Shade, ShaderInstance> SHADES = new EnumMap<>(Shade.class);
    @Nullable
    private static RenderTarget before;
    private static boolean asked;
    @Nullable
    private static Object packs;
    @Nullable
    private static Method packInUse;

    private Shades() {
    }

    public static void register(RegisterShadersEvent event) {
        SHADES.clear();
        for (Shade shade : Shade.values()) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), Creepia.id(shade.name().toLowerCase(java.util.Locale.ROOT)), DefaultVertexFormat.POSITION_TEX), done -> SHADES.put(shade, done));
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().warn("Creepia has to do without the shader {}", shade, e);
            }
        }
    }

    public static boolean ready() {
        return SHADES.size() == Shade.values().length && !hasPack();
    }

    private static boolean hasPack() {
        if (!asked) {
            asked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                packs = api.getMethod("getInstance").invoke(null);
                packInUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError e) {
                packs = null;
            }
        }
        try {
            return packs != null && packInUse != null && (boolean) packInUse.invoke(packs);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    static void begin(PoseStack view) {
        PoseStack global = RenderSystem.getModelViewStack();
        global.pushPose();
        global.last().pose().set(view.last().pose());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
    }

    static void end() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private static void look() {
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        if (before == null || before.width != screen.width || before.height != screen.height || before.isStencilEnabled() != screen.isStencilEnabled()) {
            if (before != null) {
                before.destroyBuffers();
            }
            before = new TextureTarget(screen.width, screen.height, true, Minecraft.ON_OSX);
            if (screen.isStencilEnabled()) {
                before.enableStencil();
            }
        }
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, screen.frameBufferId);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, before.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, screen.width, screen.height, 0, 0, screen.width, screen.height, GlConst.GL_COLOR_BUFFER_BIT | GlConst.GL_DEPTH_BUFFER_BIT, GlConst.GL_NEAREST);
        screen.bindWrite(false);
        RenderSystem.setShaderTexture(0, before.getColorTextureId());
        RenderSystem.setShaderTexture(1, before.getDepthTextureId());
    }

    private static void set(ShaderInstance shader, String name, float... values) {
        shader.safeGetUniform(name).set(values);
    }

    private static void set(ShaderInstance shader, String name, Vec3 value) {
        shader.safeGetUniform(name).set((float) value.x, (float) value.y, (float) value.z);
    }

    private static void draw(ShaderInstance shader, BufferBuilder out) {
        RenderSystem.setShader(() -> shader);
        shader.apply();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        BufferUploader.drawWithShader(out.end());
    }

    private static BufferBuilder start() {
        BufferBuilder out = Tesselator.getInstance().getBuilder();
        out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        return out;
    }

    private static BufferBuilder box(Vec3 at, double r) {
        if (at.length() + r * 1.8 > Minecraft.getInstance().gameRenderer.getDepthFar() * 0.95) {
            at = Vec3.ZERO;
            r = 1;
        }
        BufferBuilder out = start();
        Vec3[] axes = {new Vec3(r, 0, 0), new Vec3(0, r, 0), new Vec3(0, 0, r)};
        for (int i = 0; i < 6; i++) {
            Vec3 way = axes[i / 2].scale(i % 2 == 0 ? 1 : -1), u = axes[(i / 2 + 1) % 3], v = axes[(i / 2 + 2) % 3], middle = at.add(way);
            if (middle.dot(way) > 0) {
                corner(out, middle.subtract(u).subtract(v), 0, 0);
                corner(out, middle.add(u).subtract(v), 1, 0);
                corner(out, middle.add(u).add(v), 1, 1);
                corner(out, middle.subtract(u).add(v), 0, 1);
            }
        }
        return out;
    }

    private static BufferBuilder pane(Vec3 at, Vec3 u, Vec3 v) {
        BufferBuilder out = start();
        corner(out, at.subtract(u).subtract(v), -1, -1);
        corner(out, at.add(u).subtract(v), 1, -1);
        corner(out, at.add(u).add(v), 1, 1);
        corner(out, at.subtract(u).add(v), -1, 1);
        return out;
    }

    private static void corner(BufferBuilder out, Vec3 at, float u, float v) {
        out.vertex(at.x, at.y, at.z).uv(u, v).endVertex();
    }

    static void hole(Vec3 at, Vec3 u, Vec3 v, float radius, float time, float glow, float reach, float white) {
        if (radius < 0.02F) {
            return;
        }
        look();
        ShaderInstance shader = SHADES.get(Shade.BLACK_HOLE);
        set(shader, "Center", at);
        set(shader, "Radius", radius);
        set(shader, "Time", time);
        set(shader, "Glow", glow);
        set(shader, "Reach", reach);
        set(shader, "AxisU", u.normalize());
        set(shader, "AxisV", v.normalize());
        set(shader, "White", white);
        RenderSystem.enableDepthTest();
        draw(shader, box(at, radius * reach));
    }

    static final class Blast {
        private final Vec3 at;
        private float radius, width = 1, wave, bend, light, lit = 1, scorch, burnt = 1, time;
        private float[] tint = {0.55F, 0.2F, 1};

        Blast(Vec3 at) {
            this.at = at;
        }

        Blast tint(Tint tint) {
            this.tint = switch (tint) {
                case FIRE -> new float[]{0.34F, 1, 0.22F};
                case VOLT -> new float[]{0.22F, 0.66F, 1};
                case VOID -> new float[]{0.55F, 0.2F, 1};
            };
            return this;
        }

        Blast wave(float radius, float width, float power, float bend) {
            this.radius = radius;
            this.width = width;
            this.wave = power;
            this.bend = bend;
            return this;
        }

        Blast light(float power, float reach) {
            light = power;
            lit = reach;
            return this;
        }

        Blast scorch(float power, float radius, float time) {
            scorch = power;
            burnt = radius;
            this.time = time;
            return this;
        }

        void draw() {
            float reach = Math.max(wave > 0 || bend > 0 ? radius + 3 * width : 0, Math.max(light > 0 ? lit : 0, scorch > 0 ? burnt * 1.3F : 0));
            if (reach <= 0) {
                return;
            }
            look();
            ShaderInstance shader = SHADES.get(Shade.BLAST);
            set(shader, "Center", at);
            set(shader, "Radius", radius);
            set(shader, "Width", width);
            set(shader, "Wave", wave);
            set(shader, "Bend", bend);
            set(shader, "Light", light);
            set(shader, "Lit", lit);
            set(shader, "Scorch", scorch);
            set(shader, "Burnt", burnt);
            set(shader, "Time", time);
            set(shader, "Tint", tint);
            RenderSystem.disableDepthTest();
            Shades.draw(shader, box(at, reach));
        }
    }

    static void sky(Vec3 hole, float dark, float pull, float flash, float time) {
        ShaderInstance shader = SHADES.get(Shade.VOID_SKY);
        set(shader, "Hole", hole);
        set(shader, "Dark", dark);
        set(shader, "Pull", pull);
        set(shader, "Flash", flash);
        set(shader, "Time", time);
        RenderSystem.disableDepthTest();
        draw(shader, box(Vec3.ZERO, 50));
    }

    static void gap(Vec3 at, Vec3 u, float height, float width, float open, float snap, float time) {
        if (open <= 0 && snap <= 0) {
            return;
        }
        look();
        ShaderInstance shader = SHADES.get(Shade.GAP);
        float x = width * 1.23F, y = height * 0.675F;
        set(shader, "Size", x, y);
        set(shader, "Open", open);
        set(shader, "Snap", snap);
        set(shader, "Time", time);
        RenderSystem.enableDepthTest();
        draw(shader, pane(at, u.scale(x), new Vec3(0, y, 0)));
    }

    static void nova(Vec3 at, float radius, float swell, float burst, float time) {
        look();
        ShaderInstance shader = SHADES.get(Shade.NOVA);
        float reach = burst > 0 ? 1.25F : 5.5F;
        set(shader, "Center", at);
        set(shader, "Radius", radius);
        set(shader, "Reach", reach);
        set(shader, "Swell", swell);
        set(shader, "Burst", burst);
        set(shader, "Time", time);
        RenderSystem.disableDepthTest();
        draw(shader, box(at, radius * reach));
    }

    static void planet(Vec3 at, float radius, Vec3 sun, int kind, float seed, float heat, float time) {
        ShaderInstance shader = SHADES.get(Shade.PLANET);
        Vec3 way = at.normalize(), u = VoidShapes.side(way), v = u.cross(way);
        set(shader, "AxisU", u);
        set(shader, "AxisV", v);
        set(shader, "Sun", sun);
        set(shader, "Kind", kind);
        set(shader, "Seed", seed);
        set(shader, "Heat", heat);
        set(shader, "Time", time);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        draw(shader, pane(at, u.scale(radius * 1.25), v.scale(radius * 1.25)));
        RenderSystem.depthMask(false);
    }

}
