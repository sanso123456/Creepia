package com.creepiaversus;

import com.creepia.CreepiaRegistry;
import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.CreepiaEntity;
import com.creepia.entity.SingularityCreepia;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@Mod("creepia_versus")
public final class Versus {
    private static MinecraftServer server;
    private static int failures;

    public Versus() {
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            server = event.getServer();
            Thread thread = new Thread(Versus::run, "versus");
            thread.setDaemon(true);
            thread.start();
        });
    }

    private static void run() {
        try {
            on(() -> {
                level().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        level().setChunkForced(x, z, true);
                    }
                }
                return null;
            });
            ticks(40);
            for (String name : System.getProperty("creepia.scenario", "damage").split(",")) {
                log("=== " + name);
                clear();
                Versus.class.getDeclaredMethod(name).invoke(null);
            }
        } catch (Throwable t) {
            failures++;
            t.printStackTrace();
        }
        log("DONE, failures: " + failures);
        server.halt(false);
    }

    static void damage() throws Exception {
        CreepiaEntity bomber = spawn(CreepiaRegistry.CREEPIA.get(), 0, 60);
        LivingEntity foe = opponent(0, 0);
        for (int i = 1; i <= 3; i++) {
            float before = health(foe);
            on(() -> call("com.creepia.entity.CreepiaMoves", "explodeAt", null, bomber, bomber, foe, 100F));
            float now = health(foe);
            ticks(25);
            check(Math.abs(before - 100 - now) < 0.01, "explosion of 100, number " + i + ": " + before + " -> " + now + ", 25 ticks later " + health(foe));
        }
        discard(bomber);
        SingularityCreepia she = spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), 0, 40);
        for (int i = 1; i <= 2; i++) {
            float before = health(foe), part = foe.getMaxHealth() * 0.3F;
            on(() -> call("com.creepia.entity.VoidGrip", "rend", null, she, foe, part));
            float now = health(foe);
            ticks(25);
            check(Math.abs(before - part - now) < 0.01, "30 % of " + foe.getMaxHealth() + ", number " + i + ": " + before + " -> " + now + ", 25 ticks later " + health(foe));
        }
        LivingEntity second = opponent(6, 0);
        on(() -> call("com.creepia.entity.VoidGrip", "rend", null, she, second, 16777216F));
        ticks(60);
        check(isGone(second), "devoured: dead and gone (" + health(second) + ")");
        LivingEntity third = opponent(6, 6);
        on(() -> call("com.creepia.entity.VoidGrip", "doom", null, she, third));
        ticks(60);
        check(isGone(third), "instant death: dead and gone (" + health(third) + ")");
        LivingEntity held = opponent(0, 6);
        ticks(5);
        on(() -> call("com.creepia.entity.VoidGrip", "seize", null, she, held, 60));
        ticks(3);
        int age = held.tickCount;
        ticks(30);
        check(held.tickCount - age <= 1, "bound: its clock stands still (" + (held.tickCount - age) + " ticks)");
        ticks(60);
        check(held.tickCount - age > 10, "and goes on afterwards");
        on(() -> {
            Method tear = Class.forName("com.creepia.entity.Wounds").getDeclaredMethod("tear", ServerLevel.class, int.class, java.util.UUID.class, Object.class);
            tear.setAccessible(true);
            tear.invoke(null, level(), held.getId(), held.getUUID(), held);
            return null;
        });
        ticks(5);
        age = held.tickCount;
        ticks(10);
        check(isGone(held) && held.tickCount == age, "torn out of the world by force");
    }

    static void forms() {
        CreepiaEntity first = spawn(CreepiaRegistry.CREEPIA.get(), 0, 0);
        LivingEntity foe = opponent(3, 0);
        ticks(5);
        String note = "";
        for (int i = 0; i < 8 && first.form() == CreepiaEntity.Form.FIRST; i++) {
            strike(foe, first, 200);
            log("struck: " + first.getHealth() + " " + first.action() + " " + first.getPersistentData());
            ticks(12);
        }
        ticks(80);
        check(first.form() == CreepiaEntity.Form.DOWNED, "lies there until somebody strikes her: " + first.form());
        strike(foe, first, 200);
        boolean second = until(() -> first.form() == CreepiaEntity.Form.SECOND || first.isRemoved(), 200);
        log("after " + first.tickCount + " ticks: " + first.form() + " " + first.getHealth() + " data " + first.getPersistentData());
        check(second && first.form() == CreepiaEntity.Form.SECOND && first.getHealth() > 1000, "she gets her second form with all its health: " + first.getHealth());
        discard(foe);
        discard(first);
        SingularityCreepia she = spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), 0, 0);
        LivingEntity again = opponent(3, 0);
        strike(again, she, 20);
        ticks(5);
        double life = she.life();
        note = she.getPersistentData().toString();
        discard(again);
        on(() -> {
            she.heal(100000);
            return null;
        });
        log("note: " + note + ", now " + she.getPersistentData());
        check(she.life() == Math.min(SingularityCreepia.HEALTH, life + 100000) && she.getHealth() == (float) she.life(), "healing is not limited: " + life + " -> " + she.life() + ", shown " + she.getHealth());
        life = she.life();
        LivingEntity more = opponent(3, 0);
        strike(more, she, 1_000_000);
        check(she.life() < life && life - she.life() <= SingularityCreepia.MOST * 2, "a million at once: " + (life - she.life()));
    }

    static void erase() {
        for (EntityType<? extends AbstractCreepia> type : List.of(CreepiaRegistry.CREEPIA.get(), CreepiaRegistry.CREEPIA_ELECTRIFICATION.get(), CreepiaRegistry.CREEPIA_SINGULARITY.get())) {
            AbstractCreepia she = spawn(type, 0, 0);
            ticks(5);
            on(() -> {
                Class.forName("flashfur.omnimobs.util.entity.removal.EntityRemovalUtil").getMethod("removeEntityWithEffects", Entity.class, net.minecraft.world.level.Level.class).invoke(null, she, level());
                return null;
            });
            ticks(4);
            boolean back = level().getEntity(she.getId()) == she && !she.isRemoved() && she.isAlive();
            int age = she.tickCount;
            ticks(10);
            check(back && she.tickCount > age && she.position().horizontalDistance() < 8, type + " is back: " + she.getHealth() + " at " + she.position() + " doing " + she.action());
            on(() -> {
                she.kill();
                return null;
            });
            check(until(() -> isGone(she), 300), "/kill still ends her");
            ticks(10);
            check(all(AbstractCreepia.class).isEmpty(), "and she stays away");
        }
        AbstractCreepia put = spawn(CreepiaRegistry.CREEPIA.get(), 0, 0);
        ticks(5);
        discard(put);
        ticks(10);
        check(all(AbstractCreepia.class).isEmpty(), "discard() is respected");
    }

    static void ultimate() {
        SingularityCreepia she = spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), 0, 0);
        LivingEntity foe = opponent(5, 0);
        ticks(3);
        begin(she, foe, CreepiaAction.COLLAPSE);
        ticks(2);
        double life = she.life();
        float start = she.getHealth();
        net.minecraft.world.phys.Vec3 from = she.position();
        boolean found = false, hurt = false, aimed = false;
        for (int i = 0; i < 20; i++) {
            ticks(10);
            strike(foe, she, 500);
            hurt |= on(() -> she.hurt(level().damageSources().mobAttack(foe), 1000));
            on(() -> {
                she.setHealth(5);
                return null;
            });
            boolean now = !on(() -> level().getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(she.position(), 60, 300, 60), e -> e == she)).isEmpty();
            if (now) {
                log("found at " + i + " " + she.action() + " " + she.getBoundingBox());
            }
            found |= now;
            aimed |= she.getTarget() != null;
        }
        check(she.life() == life && !hurt, "invulnerable: " + life + " -> " + she.life() + ", shown " + start + " -> " + she.getHealth());
        check(!found, "no hitbox: " + she.getBoundingBox());
        check(!aimed, "she does not care about anybody");
        double away = she.position().subtract(from).dot(foe.position().subtract(from));
        check(she.position().distanceTo(from) > 3.5 && she.isInvisible(), "has gone through the gap: " + from + " -> " + she.position() + " (" + (away < 0 ? "away from" : "towards") + " the foe)");
        ticks(80);
        check(isGone(foe) || foe.isDeadOrDying(), "the great hole has taken the foe: " + health(foe));
        until(() -> she.action() == CreepiaAction.IDLE, 200);
        on(() -> she.hurt(level().damageSources().generic(), 1000));
        check(she.life() < life && she.getBoundingBox().getYsize() > 1, "and afterwards she is there again: " + she.life() + " " + she.getBoundingBox());
    }

    static void fight() {
        SingularityCreepia she = spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), 0, 0);
        int killed = 0;
        LivingEntity foe = opponent(8, 0);
        ticks(3);
        strike(foe, she, 20);
        for (int i = 0; i < 45; i++) {
            ticks(40);
            if (isGone(foe)) {
                killed++;
                foe = opponent(8, 0);
                ticks(3);
                strike(foe, she, 20);
            }
        }
        log("killed " + killed + ", she has " + she.life() + " left, foe " + health(foe));
        check(killed > 0 && !she.isRemoved() && level().getEntity(she.getId()) == she, "she wins");
    }

    static void show() {
        until(() -> !server.getPlayerList().getPlayers().isEmpty(), 400);
        net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        on(() -> {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            level().setDayTime(6000);
            player.teleportTo(level(), 9, -60, 9, 135, 5);
            return null;
        });
        CreepiaEntity first = spawn(CreepiaRegistry.CREEPIA.get(), 0, 0);
        LivingEntity foe = opponent(4, -4);
        ticks(40);
        strike(foe, first, 300);
        ticks(10);
        float there = Client.health(first.getId());
        check(there == first.getHealth(), "the client sees her health: " + there + " of " + first.getHealth());
        on(() -> {
            first.heal(200);
            return null;
        });
        ticks(10);
        there = Client.health(first.getId());
        check(there == first.getHealth() && there > 500, "also after healing: " + there + " of " + first.getHealth());
        Client.shoot("first");
        discard(first);
        SingularityCreepia she = spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), 0, 0);
        ticks(20);
        Client.shoot("back");
        begin(she, foe, CreepiaAction.COLLAPSE);
        for (int t : new int[]{16, 40, 75, 110, 150, 190, 235, 266}) {
            until(() -> she.actionTime(0) >= t, 400);
            Client.shoot("collapse_" + t);
        }
    }

    private static final class Client {
        static float health(int id) {
            return net.minecraft.client.Minecraft.getInstance().submit(() -> net.minecraft.client.Minecraft.getInstance().level.getEntity(id) instanceof LivingEntity e ? e.getHealth() : -1F).join();
        }

        static void shoot(String name) {
            net.minecraft.client.Minecraft game = net.minecraft.client.Minecraft.getInstance();
            game.submit(() -> net.minecraft.client.Screenshot.grab(game.gameDirectory, name + ".png", game.getMainRenderTarget(), text -> {
            })).join();
        }
    }

    private static void begin(SingularityCreepia she, LivingEntity foe, CreepiaAction action) {
        on(() -> {
            java.lang.reflect.Field combat = SingularityCreepia.class.getDeclaredField("combat");
            combat.setAccessible(true);
            Object moves = combat.get(she);
            java.lang.reflect.Field prey = moves.getClass().getSuperclass().getDeclaredField("prey");
            prey.setAccessible(true);
            prey.set(moves, foe);
            Method begin = moves.getClass().getDeclaredMethod("begin", CreepiaAction.class);
            begin.setAccessible(true);
            begin.invoke(moves, action);
            return null;
        });
    }

    private static void strike(LivingEntity by, LivingEntity victim, float amount) {
        on(() -> viaHandle(by, victim, amount));
    }

    private static boolean viaHandle(LivingEntity by, LivingEntity victim, float amount) throws Exception {
        try {
            Class<?> type = Class.forName("flashfur.omnimobs.entity.base.handlers.damage.IDamageHandler");
            Class<?> boss = Class.forName("flashfur.omnimobs.entity.base.AbstractBossEntity");
            Object handler = java.lang.invoke.MethodHandles.lookup().findVirtual(boss, "getDamageHandler", java.lang.invoke.MethodType.methodType(type)).invoke(by);
            Method apply = null;
            for (Method m : type.getMethods()) {
                apply = m.getName().equals("applyDamage") && m.getParameterCount() == 4 && m.getParameterTypes()[3] == double.class ? m : apply;
            }
            return (boolean) apply.invoke(handler, level().damageSources().mobAttack(by), victim, amount, 1.0);
        } catch (Throwable t) {
            throw new Exception(t);
        }
    }

    private static Object call(String type, String name, Object owner, Object... arguments) throws Exception {
        for (Method m : Class.forName(type).getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == arguments.length) {
                m.setAccessible(true);
                return m.invoke(owner, arguments);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static ServerLevel level() {
        return server.overworld();
    }

    private interface Task<T> {
        T run() throws Exception;
    }

    private static <T> T on(Task<T> task) {
        return server.submit((Supplier<T>) () -> {
            try {
                return task.run();
            } catch (InvocationTargetException e) {
                throw new RuntimeException(e.getCause());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).join();
    }

    private static LivingEntity opponent(double x, double z) {
        String type = System.getProperty("creepia.versus", "minecraft:zombie");
        EntityType<?> kind = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(type));
        return on(() -> {
            List<Entity> before = new ArrayList<>(), after = new ArrayList<>();
            level().getAllEntities().forEach(before::add);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "summon " + type + " " + (x + 0.5) + " -60 " + (z + 0.5));
            level().getAllEntities().forEach(after::add);
            return (LivingEntity) after.stream().filter(e -> e.getType() == kind && before.stream().noneMatch(b -> b == e)).findFirst().orElseThrow();
        });
    }

    private static <T extends Mob> T spawn(EntityType<T> type, double x, double z) {
        return on(() -> {
            T e = type.create(level());
            e.moveTo(x + 0.5, -60, z + 0.5, 0, 0);
            if (e.distanceToSqr(x + 0.5, -60, z + 0.5) > 1) {
                throw new IllegalStateException("it does not let itself be placed: " + e.position());
            }
            level().addFreshEntity(e);
            return e;
        });
    }

    private static void discard(Entity e) {
        on(() -> {
            e.discard();
            if (level().getEntity(e.getId()) == e) {
                Class.forName("flashfur.omnimobs.util.entity.removal.EntityRemovalUtil").getMethod("removeEntityWithEffects", Entity.class, net.minecraft.world.level.Level.class).invoke(null, e, level());
            }
            return null;
        });
    }

    private static <T extends Entity> List<T> all(Class<T> type) {
        return on(() -> {
            List<T> found = new ArrayList<>();
            level().getAllEntities().forEach(e -> {
                if (type.isInstance(e)) {
                    found.add(type.cast(e));
                }
            });
            return found;
        });
    }

    private static void clear() {
        all(Entity.class).stream().filter(e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Versus::discard);
        ticks(3);
    }

    private static boolean isGone(Entity e) {
        return on(() -> level().getEntity(e.getId()) != e);
    }

    private static float health(LivingEntity e) {
        return on(e::getHealth);
    }

    private static boolean until(BooleanSupplier condition, int ticks) {
        long end = server.getTickCount() + ticks;
        while (!condition.getAsBoolean()) {
            if (server.getTickCount() > end) {
                return false;
            }
            sleep();
        }
        return true;
    }

    private static void ticks(int n) {
        int end = server.getTickCount() + n;
        while (server.getTickCount() < end) {
            sleep();
        }
    }

    private static void sleep() {
        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static void log(String text) {
        System.out.println("[versus] " + text);
    }

    private static void check(boolean ok, String what) {
        log((ok ? "PASS " : "FAIL ") + what);
        failures += ok ? 0 : 1;
    }
}
