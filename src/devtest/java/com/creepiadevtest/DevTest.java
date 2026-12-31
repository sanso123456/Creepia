package com.creepiadevtest;

import com.creepia.CreepiaRegistry;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.CreepiaEntity;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@Mod("creepia_devtest")
@Mod.EventBusSubscriber(modid = "creepia_devtest", value = Dist.CLIENT)
public final class DevTest {
    static final Minecraft GAME = Minecraft.getInstance();
    static final Vec3 STAGE = new Vec3(0.5, -60, 0.5);

    record Hit(long tick, LivingEntity victim, float amount, String source) {
    }

    static final List<Hit> HITS = new CopyOnWriteArrayList<>();
    private static volatile String shot;
    private static boolean started;
    private static int failures;

    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity().getTags().contains("creepia_cancel")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity().getTags().contains("creepia_undying")) {
            event.getEntity().setHealth(event.getEntity().getMaxHealth());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (event.getEntity().getTags().contains("creepia_cap")) {
            event.setAmount(Math.min(1, event.getAmount()));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!event.getEntity().level().isClientSide) {
            HITS.add(new Hit(event.getEntity().level().getGameTime(), event.getEntity(), event.getAmount(), event.getSource().getMsgId()));
        }
    }

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && shot != null) {
            try (NativeImage image = Screenshot.takeScreenshot(GAME.getMainRenderTarget())) {
                File file = new File("shots", shot + ".png");
                file.getParentFile().mkdirs();
                image.writeToFile(file);
            } catch (Exception e) {
                e.printStackTrace();
            }
            shot = null;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (GAME.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
            GAME.options.onboardAccessibility = false;
            GAME.setScreen(new TitleScreen());
        }
        if (event.phase == TickEvent.Phase.END && !started && GAME.screen instanceof TitleScreen && GAME.getOverlay() == null) {
            started = true;
            GAME.options.pauseOnLostFocus = false;
            GAME.options.renderDistance().set(5);
            GAME.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
            GAME.options.guiScale().set(Integer.getInteger("creepia.gui", 2));
            GAME.resizeDisplay();
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            rules.getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true, null);
            GAME.createWorldOpenFlows().createFreshLevel("devtest" + System.nanoTime(), new LevelSettings("devtest", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            Thread thread = new Thread(DevTest::run, "devtest");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static final int TICK = Integer.getInteger("creepia.tick", 50);

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && TICK > 50) {
            sleep(TICK - 8);
        }
    }

    private static void run() {
        try {
            Object timer = ObfuscationReflectionHelper.findField(Minecraft.class, "f_90991_").get(GAME);
            ObfuscationReflectionHelper.findField(net.minecraft.client.Timer.class, "f_92521_").setFloat(timer, TICK);
            until(() -> GAME.player != null && GAME.screen == null && GAME.player.tickCount > 40, 4000);
            for (String name : System.getProperty("creepia.devtest").split(",")) {
                log("=== " + name);
                Scenarios.class.getDeclaredMethod(name).invoke(null);
            }
        } catch (Throwable t) {
            failures++;
            t.printStackTrace();
        }
        log("DONE, failures: " + failures);
        GAME.execute(GAME::stop);
    }

    static void log(String text) {
        System.out.println("[devtest] " + text);
    }

    static void check(boolean ok, String what) {
        log((ok ? "PASS " : "FAIL ") + what);
        if (!ok) {
            failures++;
        }
    }

    static MinecraftServer server() {
        return GAME.getSingleplayerServer();
    }

    static ServerLevel level() {
        return server().overworld();
    }

    static ServerPlayer player() {
        return server().getPlayerList().getPlayers().get(0);
    }

    static <T> T onServer(Supplier<T> task) {
        return server().submit(task).join();
    }

    static void doServer(Runnable task) {
        server().submit(task).join();
    }

    static boolean until(BooleanSupplier condition, int ticks) {
        long end = System.currentTimeMillis() + ticks * 100L * TICK / 50;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > end) {
                return false;
            }
            sleep(4);
        }
        return true;
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    static void ticks(int n) {
        long end = level().getGameTime() + n;
        until(() -> level().getGameTime() >= end, n * 20);
    }

    static void shoot(String name) {
        shot = name;
        until(() -> shot == null, 200);
    }

    static void command(String text) {
        doServer(() -> server().getCommands().performPrefixedCommand(server().createCommandSourceStack().withSuppressedOutput(), text));
    }

    static void camera(double x, double y, double z, double lookX, double lookY, double lookZ) {
        Vec3 eye = STAGE.add(x, y, z), to = STAGE.add(lookX, lookY, lookZ).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        doServer(() -> player().connection.teleport(eye.x, eye.y - 1.62, eye.z, yaw, pitch));
    }

    static CreepiaEntity spawn(double x, double z, float yaw) {
        return spawn(CreepiaRegistry.CREEPIA.get(), x, z, yaw);
    }

    static <T extends AbstractCreepia> T spawn(EntityType<T> type, double x, double z, float yaw) {
        return onServer(() -> {
            T e = type.create(level());
            e.moveTo(STAGE.x + x, STAGE.y, STAGE.z + z, yaw, 0);
            e.setYHeadRot(yaw);
            e.yBodyRot = yaw;
            level().addFreshEntity(e);
            return e;
        });
    }

    static LivingEntity dummy(EntityType<? extends Mob> type, double x, double z) {
        return onServer(() -> {
            Mob e = type.create(level());
            e.moveTo(STAGE.x + x, STAGE.y, STAGE.z + z, 180, 0);
            e.goalSelector.removeAllGoals(g -> true);
            e.targetSelector.removeAllGoals(g -> true);
            e.setPersistenceRequired();
            e.setSilent(true);
            e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            e.setHealth(1024);
            e.getAttribute(Attributes.ARMOR).setBaseValue(0);
            level().addFreshEntity(e);
            return e;
        });
    }

    static void clear() {
        doServer(() -> {
            List<Entity> all = new java.util.ArrayList<>();
            level().getAllEntities().forEach(all::add);
            all.stream().filter(e -> e != null && !(e instanceof ServerPlayer)).forEach(Entity::discard);
        });
        HITS.clear();
        ticks(3);
    }

    @SuppressWarnings("unchecked")
    static <T extends AbstractCreepia> T twin(T e) {
        return (T) GAME.level.getEntity(e.getId());
    }

    static void act(AbstractCreepia e, CreepiaAction action, LivingEntity prey) {
        doServer(() -> {
            try {
                Object combat = field(e.getClass(), "combat").get(e);
                field(combat.getClass().getSuperclass(), "prey").set(combat, prey);
                Method begin = combat.getClass().getDeclaredMethod("begin", CreepiaAction.class);
                begin.setAccessible(true);
                begin.invoke(combat, action);
            } catch (ReflectiveOperationException ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    static void form(CreepiaEntity e, CreepiaEntity.Form form, boolean armed) {
        doServer(() -> {
            try {
                Method set = CreepiaEntity.class.getDeclaredMethod("setForm", CreepiaEntity.Form.class);
                set.setAccessible(true);
                set.invoke(e, form);
                if (armed) {
                    Method arm = CreepiaEntity.class.getDeclaredMethod("setArmed");
                    arm.setAccessible(true);
                    arm.invoke(e);
                }
                e.setHealth(e.getMaxHealth());
            } catch (ReflectiveOperationException ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    static BlockPos block(double x, double y, double z) {
        return BlockPos.containing(STAGE.add(x, y, z));
    }
}
