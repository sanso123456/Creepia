package com.creepia.client;

import com.creepia.Creepia;
import com.creepia.entity.CreepiaEntity;
import com.creepia.entity.ElectrifiedCreepia;
import com.creepia.entity.SingularityCreepia;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = Creepia.MODID, value = Dist.CLIENT)
public final class BossBar {
    private static final ResourceLocation BAR = Creepia.id("textures/gui/boss_bar.png"), ICONS = Creepia.id("textures/gui/boss_icons.png"), HOLES = Creepia.id("textures/gui/boss_holes.png");
    private static final int WIDTH = 202, INSIDE = 198, ICON = 32;

    private enum Look {FIRST, SECOND, ELECTRIFIED, OVERLOAD, SINGULARITY}

    private static final class Trail {
        float shown = -1, wait, shake;
        float last;
    }

    private static final Map<BossEvent, Trail> TRAILS = new WeakHashMap<>();

    private BossBar() {
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        String bar = event.getBossEvent().getName().getStyle().getInsertion();
        Look look = bar == null ? null : switch (bar) {
            case CreepiaEntity.BAR_FIRST -> Look.FIRST;
            case CreepiaEntity.BAR_SECOND -> Look.SECOND;
            case ElectrifiedCreepia.BAR -> Look.ELECTRIFIED;
            case ElectrifiedCreepia.BAR_OVERLOAD -> Look.OVERLOAD;
            case SingularityCreepia.BAR -> Look.SINGULARITY;
            default -> null;
        };
        if (look != null) {
            event.setCanceled(true);
            event.setIncrement(42);
            draw(event.getGuiGraphics(), event.getBossEvent(), event.getX() + 91, event.getY(), look);
        }
    }

    private static void draw(GuiGraphics gui, BossEvent boss, int centre, int top, Look look) {
        float health = boss.getProgress(), delta = Math.min(2, Minecraft.getInstance().getDeltaFrameTime());
        Trail trail = TRAILS.computeIfAbsent(boss, b -> new Trail());
        if (health < trail.last - 1e-4F) {
            trail.wait = 12;
            trail.shake = 5;
        }
        trail.last = health;
        trail.wait -= delta;
        trail.shake = Math.max(0, trail.shake - delta);
        if (health >= trail.shown) {
            trail.shown = health;
        } else if (trail.wait <= 0) {
            trail.shown = Math.max(health, trail.shown - delta * 0.012F);
        }
        boolean electric = look == Look.ELECTRIFIED || look == Look.OVERLOAD, overload = look == Look.OVERLOAD;
        float time = Util.getMillis() % 1_000_000 / 50F;
        int x = centre - WIDTH / 2, y = top + 13, skin = electric ? 64 : 0;
        int filled = fill(health), lost = fill(trail.shown);
        if (look == Look.SINGULARITY) {
            singularity(gui, x, y, filled, lost, time, trail.shake);
            name(gui, boss.getName(), centre, top - 9, time);
            return;
        }
        bar(gui, x + 2, y + 2, 0, skin + 16, INSIDE, 8);
        bar(gui, x + 2, y + 2, 0, skin + 48, lost, 8);
        bar(gui, x + 2, y + 2, 0, skin + 32, filled, 8);
        if (electric) {
            current(gui, x + 2, y + 2, filled, time, overload);
        }
        bar(gui, x, y, 0, skin, WIDTH, 12);
        if (look != Look.FIRST) {
            int tremble = overload ? Math.round(Mth.sin(time * 5) * 0.8F) : 0;
            icon(gui, x - 21, y - 11 + tremble, 2, skin);
            icon(gui, x + WIDTH + 21 - ICON, y - 11 - tremble, 3, skin);
        }
        int shake = trail.shake > 0 ? Math.round(Mth.sin(trail.shake * 3) * 1.4F) : overload ? Math.round(Mth.sin(time * 4)) : 0;
        boolean flash = electric ? overload || noise((int) (time / 3)) % 5 < 2 : look == Look.SECOND;
        icon(gui, centre - ICON / 2 + shake, y - 11, flash ? 1 : 0, skin);
        if (electric) {
            lightning(gui, x, y, (int) (time / 2.5F), overload);
        }
        Font font = Minecraft.getInstance().font;
        Component name = boss.getName();
        gui.drawString(font, name, centre - font.width(name) / 2, top - 9, electric ? overload && (int) (time / 2) % 2 == 0 ? 0xFFFFFF : 0xBFF4FF : 0xFFFFFF);
    }

    private static void singularity(GuiGraphics gui, int x, int y, int filled, int lost, float time, float hit) {
        gui.pose().pushPose();
        gui.pose().scale(0.5F, 0.5F, 1);
        int left = x * 2, top = y * 2, right = left + WIDTH * 2, bottom = top + 24;
        gui.drawManaged(() -> {
            gui.fill(left + 2, top, right - 2, bottom, 0xFF0A0314);
            gui.fill(left, top + 2, right, bottom - 2, 0xFF0A0314);
            gui.fill(left + 2, top + 1, right - 2, top + 2, 0xFF7A3AD8);
            gui.fill(left + 2, bottom - 2, right - 2, bottom - 1, 0xFF3A1670);
            gui.fill(left + 1, top + 2, left + 2, bottom - 2, 0xFF5A24A8);
            gui.fill(right - 2, top + 2, right - 1, bottom - 2, 0xFF5A24A8);
            gui.fillGradient(left + 4, top + 4, right - 4, bottom - 4, 0xFF170A2A, 0xFF07020E);
            int from = left + 4, floor = bottom - 4;
            if (lost > filled) {
                gui.fill(from + filled * 2, top + 8, from + lost * 2, floor, 0x70D8B0FF);
            }
            float swell = 1.6F + hit * 0.7F;
            for (int i = 0; i < filled * 2; i += 2) {
                float wave = Mth.sin(i * 0.055F + time * 0.17F) + 0.6F * Mth.sin(i * 0.13F - time * 0.23F) + 0.3F * Mth.sin(i * 0.31F + time * 0.4F);
                int surface = top + 7 + Math.round(wave * swell * 0.6F), column = from + i;
                float deep = Mth.sin(i * 0.035F - time * 0.09F) * Mth.sin(i * 0.021F + time * 0.05F) * 0.5F + 0.5F;
                int body = mix(0xFF6A22DC, 0xFF9A46FF, deep), dark = mix(0xFF2A0A66, 0xFF4614A0, deep);
                surface = Math.max(top + 4, surface);
                gui.fillGradient(column, surface, column + 2, floor, body, dark);
                gui.fill(column, surface, column + 2, surface + 1, 0xFFF0DCFF);
                gui.fill(column, surface + 1, column + 2, surface + 2, 0xFFC48CFF);
                float net = Mth.sin(i * 0.16F + time * 0.11F) + Mth.sin(i * 0.09F - time * 0.15F);
                if (net > 1.1F) {
                    int depth = floor - 5 + Math.round(Mth.sin(i * 0.2F + time * 0.1F) * 2);
                    gui.fill(column, depth, column + 2, depth + 1, 0x90D8A8FF);
                }
            }
            for (int i = 0; i < 22; i++) {
                float k = (time * (0.012F + 0.0004F * (noise(i) % 30)) + (noise(i + 50) % 100) / 100F) % 1;
                int bubble = noise(i * 7 + (int) (time * (0.012F + 0.0004F * (noise(i) % 30)) + (noise(i + 50) % 100) / 100F) * 131) % (INSIDE * 2 - 4);
                if (bubble < filled * 2 - 4) {
                    int height = floor - 2 - (int) (k * 9), size = i % 3 == 0 ? 2 : 1;
                    gui.fill(from + bubble, height, from + bubble + size, height + size, 0xB0EAD0FF);
                }
            }
            if (filled > 4) {
                for (int i = 0; i < (hit > 0 ? 16 : 5); i++) {
                    float k = (time * 0.045F + i * 0.37F) % 1;
                    int drop = noise(i * 13 + (int) (time * 0.045F + i * 0.37F) * 977) % (filled * 2 - 4), height = top + 6 - Math.round(Mth.sin(k * Mth.PI) * (9 + noise(i) % 6));
                    gui.fill(from + drop, height, from + drop + 2, height + 2, 0xFFB876FF);
                    gui.fill(from + drop, height, from + drop + 1, height + 1, 0xFFF4E4FF);
                }
            }
        });
        gui.pose().popPose();
        RenderSystem.enableBlend();
        int frame = (int) (time / 2.2F) % 8;
        gui.blit(HOLES, x - 24, y - 10, ICON, ICON, frame * 64, 0, 64, 64, 512, 64);
        gui.blit(HOLES, x + WIDTH + 24 - ICON, y - 10, ICON, ICON, (7 - frame) * 64, 0, 64, 64, 512, 64);
    }

    private static int mix(int a, int b, float k) {
        return FastColor.ARGB32.lerp(Mth.clamp(k, 0, 1), a, b);
    }

    private static void name(GuiGraphics gui, Component name, int centre, int y, float time) {
        Font font = Minecraft.getInstance().font;
        String text = name.getString();
        int x = centre - font.width(text) / 2, i = 0;
        for (int letter : text.codePoints().toArray()) {
            String s = Character.toString(letter);
            gui.drawString(font, s, x, y, mix(0xFF9C4CFF, 0xFFF0DCFF, 0.5F + 0.5F * Mth.sin(i++ * 0.35F - time * 0.12F)));
            x += font.width(s);
        }
    }

    private static void current(GuiGraphics gui, int x, int y, int filled, float time, boolean overload) {
        RenderSystem.enableBlend();
        gui.enableScissor(x, y, x + filled, y + 8);
        for (int wire = 0; wire < 2; wire++) {
            int off = Math.floorMod((int) (time * (wire == 0 ? 3.1F : -1.9F) * (overload ? 2.4F : 1)), INSIDE);
            float glow = (wire == 0 ? 0.95F : 0.6F) * (0.8F + 0.2F * Mth.sin(time * 1.3F + wire));
            gui.setColor(1, 1, 1, glow);
            bar(gui, x + off, y, 0, 104, INSIDE - off, 8);
            bar(gui, x, y, INSIDE - off, 104, off, 8);
        }
        gui.setColor(1, 1, 1, 1);
        if (overload) {
            gui.fill(x, y, x + filled, y + 8, (int) (60 + 50 * Mth.sin(time * 1.1F)) << 24 | 0xDFFBFF);
        }
        int shine = (int) (time * 7 % 420);
        gui.fill(x + shine, y, x + shine + 14, y + 8, 0x40FFFFFF);
        gui.fill(x + shine + 4, y, x + shine + 9, y + 8, 0x70FFFFFF);
        gui.disableScissor();
    }

    private static void lightning(GuiGraphics gui, int x, int y, int frame, boolean overload) {
        RandomSource random = RandomSource.create(frame * 7919L);
        gui.pose().pushPose();
        gui.pose().scale(0.5F, 0.5F, 1);
        int left = x * 2, top = y * 2, right = left + WIDTH * 2, middle = left + WIDTH;
        for (int i = 0; i < (overload ? 7 : 3); i++) {
            int from = left + 10 + random.nextInt(WIDTH * 2 - 120), edge = random.nextBoolean() ? top : top + 23;
            bolt(gui, random, from, edge, from + 40 + random.nextInt(70), edge, 7);
        }
        if (overload || frame % 5 == 0) {
            bolt(gui, random, left - 6, top - 2, middle - 24, top + 4, 11);
            bolt(gui, random, right + 6, top - 2, middle + 24, top + 4, 11);
        }
        gui.pose().popPose();
    }

    private static void bolt(GuiGraphics gui, RandomSource random, int x0, int y0, int x1, int y1, int stray) {
        int n = Math.max(3, Math.abs(x1 - x0) / 9), px = x0, py = y0;
        for (int i = 1; i <= n; i++) {
            int nx = x0 + (x1 - x0) * i / n, ny = y0 + (y1 - y0) * i / n + (i < n ? random.nextInt(stray * 2 + 1) - stray : 0);
            int steps = Math.max(Math.abs(nx - px), Math.abs(ny - py));
            for (int pass = 0; pass < 2; pass++) {
                for (int s = 0; s < steps; s++) {
                    int cx = px + (nx - px) * s / steps, cy = py + (ny - py) * s / steps;
                    if (pass == 0) {
                        gui.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0x703AA8FF);
                    } else {
                        gui.fill(cx, cy, cx + 1, cy + 1, 0xFFE9FCFF);
                    }
                }
            }
            px = nx;
            py = ny;
        }
    }

    private static int noise(int k) {
        return Math.abs(k * 0x9E3779B9 >> 9);
    }

    private static void bar(GuiGraphics gui, int x, int y, int u, int v, int width, int height) {
        gui.blit(BAR, x, y, u, v, width, height, 256, 128);
    }

    private static int fill(float progress) {
        return progress <= 0 ? 0 : Math.max(1, Math.round(progress * INSIDE));
    }

    private static void icon(GuiGraphics gui, int x, int y, int index, int row) {
        gui.blit(ICONS, x, y, ICON, ICON, index * 64, row, 64, 64, 256, 128);
    }
}
