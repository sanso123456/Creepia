package com.creepiadevtest;

import com.creepia.CreepiaRegistry;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.CreepiaEntity;
import com.creepia.entity.ElectrifiedCreepia;
import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.CreepiaEntity.Form;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static com.creepiadevtest.DevTest.*;

final class Scenarios {
    private Scenarios() {
    }

    private static void play(String name, CreepiaAction action, Form form, boolean armed, double preyZ, int... times) {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity prey = dummy(EntityType.HUSK, 0, preyZ);
        if (form != Form.FIRST) {
            form(she, form, armed);
        }
        ticks(12);
        act(she, action, prey);
        until(() -> twin(she) != null && twin(she).action() == action, 40);
        for (int t : times) {
            until(() -> twin(she) == null || twin(she).action() != action || twin(she).actionTime(0) >= t, 200);
            shoot(name + "_" + String.format("%03d", t));
        }
    }

    private static void stage() {
        command("time set 2000");
        command("fill -30 -61 -30 30 -61 30 minecraft:grass_block");
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
        GAME.options.hideGui = true;
        clear();
    }

    static void portrait() {
        stage();
        camera(0, 1.5, 3.2, 0, 1.05, 0);
        CreepiaEntity a = spawn(0, 0, 0);
        ticks(20);
        shoot("portrait_first_front");
        camera(2.2, 1.7, 2.3, 0, 1.05, 0);
        ticks(8);
        shoot("portrait_first_side");
        form(a, Form.SECOND, false);
        camera(0, 1.5, 3.2, 0, 1.05, 0);
        ticks(12);
        shoot("portrait_second_front");
        camera(2.2, 1.7, 2.3, 0, 1.05, 0);
        ticks(8);
        shoot("portrait_second_side");
        camera(-1.5, 1.7, -2.8, 0, 1.05, 0);
        ticks(8);
        shoot("portrait_second_back");
        form(a, Form.SECOND, true);
        camera(1.4, 1.6, 3, 0, 1.05, 0);
        ticks(10);
        shoot("portrait_armed");
    }

    static void first() {
        stage();
        camera(6, 3, 5.5, 0, 1, 2);
        play("backstab", CreepiaAction.BACKSTAB, Form.FIRST, false, 4, 6, 10, 16, 19, 21, 24);
        play("fan", CreepiaAction.FAN, Form.FIRST, false, 6, 12, 15, 18, 21, 24);
    }

    static void counter() {
        stage();
        camera(3, 2, 4, 0, 1, 0);
        play("counter", CreepiaAction.COUNTER, Form.FIRST, false, 3, 12, 30);
        play("counter_blast", CreepiaAction.COUNTER_BLAST, Form.FIRST, false, 3, 3, 5, 7, 10, 14);
    }

    static void meteor() {
        stage();
        camera(14, 6, 12, 0, 3, 3);
        play("meteor", CreepiaAction.METEOR, Form.FIRST, false, 6, 14, 30, 50, 70);
    }

    static void between() {
        stage();
        camera(3, 2.2, 3.4, 0, 0.8, 0);
        play("downed", CreepiaAction.DOWNED, Form.DOWNED, false, 3, 6, 12, 20, 40);
        play("awaken", CreepiaAction.AWAKEN, Form.DOWNED, false, 3, 10, 30, 37, 42, 48, 55, 58, 78);
    }

    static void second() {
        stage();
        camera(9, 5, -3, 0, 1, 6);
        play("x_blast", CreepiaAction.X_BLAST, Form.SECOND, false, 7, 12, 16, 18, 21, 25, 32, 36, 39);
        camera(2.6, 1.9, 2.2, 0, 1.1, 0.8);
        play("wink", CreepiaAction.WINK, Form.SECOND, false, 2.6, 8, 10, 13);
    }

    static void call() {
        stage();
        camera(4, 2.6, 4.4, 0, 1.6, 0);
        play("sword_call", CreepiaAction.SWORD_CALL, Form.SECOND, false, 6, 10, 15, 17, 18, 19, 20, 23, 30, 36, 43, 54);
    }

    static void sword() {
        stage();
        camera(7, 2.8, 3, 0, 1, 3.5);
        play("dash", CreepiaAction.DASH, Form.SECOND, true, 11, 3, 6, 9);
        play("slash", CreepiaAction.SLASH, Form.SECOND, true, 3, 3, 5, 7, 10);
        camera(9, 4, 0, 0, 1, 5);
        play("rising", CreepiaAction.RISING, Form.SECOND, true, 7, 12, 17, 20, 24, 28, 34);
        play("throw", CreepiaAction.THROW, Form.SECOND, true, 9, 9, 13, 17, 20, 26);
    }

    static void ultimate() {
        stage();
        camera(17, 10, 15, 0, 1.5, 0);
        play("ultimate", CreepiaAction.ULTIMATE, Form.SECOND, true, 7, 20, 44, 60, 72, 95, 125, 141, 143, 146, 149, 154, 160);
        camera(3.4, 3.8, 3.4, 0, 3.2, 0);
        play("ultimate_close", CreepiaAction.ULTIMATE, Form.SECOND, true, 7, 30, 44, 52, 62, 139);
    }

    static void death() {
        stage();
        camera(3, 1.7, 3.2, 0, 0.7, 0);
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        form(she, Form.SECOND, true);
        ticks(10);
        doServer(she::kill);
        until(() -> twin(she) != null && twin(she).action() == CreepiaAction.DEATH, 60);
        for (int t : new int[]{5, 12, 30, 50, 66}) {
            until(() -> twin(she).actionTime(0) >= t, 200);
            shoot("death_" + String.format("%03d", t));
        }
        camera(15, 9, 15, 0, 1, 0);
        for (int t : new int[]{73, 75, 77, 80, 85}) {
            until(() -> twin(she) == null || twin(she).actionTime(0) >= t, 200);
            shoot("death_" + String.format("%03d", t));
        }
    }

    private static void mouse(double x, double y) {
        ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.MouseHandler.class, GAME.mouseHandler, x, "f_91507_");
        ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.MouseHandler.class, GAME.mouseHandler, y, "f_91508_");
    }

    static void hud() {
        stage();
        GAME.options.hideGui = false;
        doServer(() -> player().setGameMode(GameType.CREATIVE));
        camera(0, 1.62, 4, 0, 1.4, 0);
        doServer(() -> player().getInventory().setItem(0, new ItemStack(CreepiaRegistry.SPAWN_EGG.get())));
        doServer(() -> player().getInventory().selected = 0);
        CreepiaEntity she = spawn(0, 0, 0);
        ticks(5);
        GAME.execute(() -> GAME.player.getInventory().selected = 1);
        ticks(5);
        GAME.execute(() -> GAME.player.getInventory().selected = 0);
        ticks(8);
        shoot("hud_first");
        doServer(() -> she.setHealth(420));
        ticks(8);
        shoot("hud_first_hurt");
        form(she, Form.SECOND, false);
        ticks(8);
        shoot("hud_second");
        doServer(() -> she.setHealth(900));
        ticks(6);
        shoot("hud_second_hurt");
        doServer(() -> player().addEffect(new MobEffectInstance(CreepiaRegistry.BIND.get(), 60, 0, false, false, true)));
        ticks(14);
        shoot("hud_bind");
        ticks(50);
        GAME.execute(() -> GAME.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(GAME.player)));
        GAME.execute(() -> GAME.setScreen(new CreativeModeInventoryScreen(GAME.player, GAME.player.connection.enabledFeatures(), false)));
        ticks(6);
        GAME.execute(() -> {
            double scale = GAME.getWindow().getGuiScale();
            net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) GAME.screen;
mouse((s.getGuiLeft() + 17) * scale, (s.getGuiTop() + 121) * scale);
        });
        ticks(10);
        shoot("hud_tooltip_a");
        ticks(5);
        shoot("hud_tooltip_b");
        GAME.execute(() -> GAME.setScreen(null));
    }

    private static void damage(CreepiaAction action, Form form, boolean armed, double z, int length, float... expected) {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity prey = dummy(EntityType.HUSK, 0, z);
        if (form != Form.FIRST) {
            form(she, form, armed);
        }
        ticks(8);
        HITS.clear();
        act(she, action, prey);
        ticks(length);
        StringBuilder got = new StringBuilder();
        boolean ok = true;
        List<Hit> hits = HITS.stream().filter(h -> h.victim() == prey && h.source().startsWith("creepia")).toList();
        for (Hit h : hits) {
            got.append(h.amount()).append(' ');
        }
        if (action == CreepiaAction.METEOR) {
            ok = !hits.isEmpty() && hits.stream().allMatch(h -> h.amount() == 5);
        } else {
            ok = hits.size() >= expected.length && hits.size() <= expected.length + (action == CreepiaAction.BACKSTAB ? 1 : 0);
            for (int i = 0; ok && i < expected.length; i++) {
                ok = hits.get(i).amount() == expected[i];
            }
        }
        check(ok, action + " damage: " + got);
    }

    static void numbers() {
        stage();
        camera(12, 8, -12, 0, 1, 3);
        damage(CreepiaAction.BACKSTAB, Form.FIRST, false, 6, 30, 15);
        damage(CreepiaAction.AIR_CHASE, Form.FIRST, false, 4, 20, 10);
        damage(CreepiaAction.FAN, Form.FIRST, false, 6, 30, 10);
        damage(CreepiaAction.COUNTER_BLAST, Form.FIRST, false, 5, 15, 20);
        damage(CreepiaAction.METEOR, Form.FIRST, false, 6, 115);
        damage(CreepiaAction.X_BLAST, Form.SECOND, false, 7.5, 45, 15, 15);
        damage(CreepiaAction.SLASH, Form.SECOND, true, 2.5, 15, 10);
        damage(CreepiaAction.RISING, Form.SECOND, true, 8, 35, 20);
        damage(CreepiaAction.THROW, Form.SECOND, true, 9, 40, 20);
        damage(CreepiaAction.THROW, Form.SECOND, true, 1.5, 40, 20);
        damage(CreepiaAction.ULTIMATE, Form.SECOND, true, 12, 155, 30);
        meteors();
        counterStance();
        bind();
        burst();
    }

    private static void burst() {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity near = dummy(EntityType.HUSK, 0, 2.8), far = dummy(EntityType.HUSK, 0, -9);
        ticks(5);
        HITS.clear();
        doServer(() -> she.hurt(level().damageSources().mobAttack(near), 10));
        ticks(2);
        check(she.getHealth() == 740 && sevens(near) == 1 && sevens(far) == 0, "burst: 7 for whoever stands close: " + sevens(near) + " " + sevens(far));
        doServer(() -> {
            she.invulnerableTime = 0;
            she.hurt(level().damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(level(), far), far), 10);
        });
        ticks(2);
        check(sevens(near) == 2, "burst: an arrow sets it off as well");
        doServer(() -> {
            she.invulnerableTime = 0;
            she.hurt(level().damageSources().magic(), 10);
            she.invulnerableTime = 0;
            she.hurt(level().damageSources().thorns(near), 10);
        });
        ticks(2);
        check(sevens(near) == 2, "burst: not without an attack");
        clear();
        CreepiaEntity her = spawn(0, 0, 0);
        LivingEntity guardian = dummy(EntityType.GUARDIAN, 0, 2);
        ticks(5);
        HITS.clear();
        doServer(() -> her.hurt(level().damageSources().mobAttack(guardian), 10));
        ticks(8);
        check(sevens(guardian) == 1, "burst: no endless exchange with a guardian: " + sevens(guardian));
    }

    private static long sevens(LivingEntity victim) {
        return HITS.stream().filter(h -> h.victim() == victim && h.amount() == 7).count();
    }

    static void resort() {
        stage();
        camera(14, 8, -14, 0, 1, 3);
        for (boolean armed : new boolean[]{true, false}) {
            clear();
            CreepiaEntity she = spawn(0, 0, 0);
            LivingEntity foe = dummy(EntityType.IRON_GOLEM, 0, 6);
            form(she, Form.SECOND, armed);
            ticks(5);
            HITS.clear();
            List<CreepiaAction> seen = new java.util.ArrayList<>();
            boolean dead = until(() -> {
                doServer(() -> {
                    she.invulnerableTime = 0;
                    she.hurt(level().damageSources().mobAttack(foe), 5000);
                    if (seen.isEmpty() || seen.get(seen.size() - 1) != she.action()) {
                        seen.add(she.action());
                    }
                });
                ticks(1);
                return she.isDeadOrDying();
            }, 400);
            check(dead && seen.contains(CreepiaAction.ULTIMATE) && HITS.stream().anyMatch(h -> h.victim() == foe && h.amount() == 30),
                    (armed ? "armed" : "unarmed") + ", 5000 damage per tick: " + seen);
        }
        clear();
        CreepiaEntity low = spawn(0, 0, 0);
        LivingEntity foe = dummy(EntityType.IRON_GOLEM, 0, 6);
        form(low, Form.SECOND, true);
        ticks(5);
        doServer(() -> {
            low.setHealth(370);
            low.hurt(level().damageSources().mobAttack(foe), 1);
        });
        check(until(() -> low.action() != CreepiaAction.IDLE, 60) && low.action() == CreepiaAction.ULTIMATE, "a quarter of her health left: " + low.action());
        ticks(152);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        doServer(() -> low.saveWithoutId(tag));
        check(tag.getBoolean("Unleashed"), "remembers it");
        clear();
        CreepiaEntity killed = spawn(0, 0, 0);
        form(killed, Form.SECOND, false);
        doServer(killed::kill);
        check(killed.isDeadOrDying(), "/kill still kills at once");
        net.minecraft.nbt.CompoundTag dying = new net.minecraft.nbt.CompoundTag();
        doServer(() -> killed.saveWithoutId(dying));
        CreepiaEntity copy = onServer(() -> {
            CreepiaEntity c = CreepiaRegistry.CREEPIA.get().create(level());
            c.load(dying);
            return c;
        });
        check(copy.isDeadOrDying(), "a saved death stays one");
    }

    static void parry() {
        stage();
        camera(6, 3, 4, 0, 1, 1);
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity foe = dummy(EntityType.HUSK, 0, 2.5);
        ticks(5);
        check(through(she, 300, level().damageSources().mobAttack(foe)) == 300, "without the sword everything gets through");
        form(she, Form.SECOND, true);
        ticks(3);
        net.minecraft.world.entity.projectile.Arrow arrow = new net.minecraft.world.entity.projectile.Arrow(level(), foe);
        Map<String, net.minecraft.world.damagesource.DamageSource> kinds = new TreeMap<>(Map.of(
                "melee", level().damageSources().mobAttack(foe), "player", level().damageSources().playerAttack(player()),
                "arrow", level().damageSources().arrow(arrow, foe), "potion", level().damageSources().indirectMagic(arrow, foe),
                "sonic boom", level().damageSources().sonicBoom(foe),
                "void by somebody", new net.minecraft.world.damagesource.DamageSource(level().damageSources().fellOutOfWorld().typeHolder(), foe)));
        kinds.forEach((name, source) -> {
            int hits = through(she, 3000, source);
            check(hits > 500 && hits < 700, name + ": " + (100 - hits / 30F) + "% parried");
        });
        ticks(5);
        check(she.getTarget() != null, "goes for whoever she has parried");
        clear();
        CreepiaEntity her = spawn(0, 0, 0);
        form(her, Form.SECOND, true);
        int turned = 0;
        for (int i = 0; i < 20; i++) {
            net.minecraft.world.entity.projectile.Arrow shot = onServer(() -> {
                net.minecraft.world.entity.projectile.Arrow e = new net.minecraft.world.entity.projectile.Arrow(level(), STAGE.x, STAGE.y + 1.2, STAGE.z + 4);
                e.shoot(0, 0, -1, 2, 0);
                level().addFreshEntity(e);
                return e;
            });
            ticks(4);
            turned += shot.isAlive() ? 1 : 0;
            doServer(() -> { shot.discard(); her.invulnerableTime = 0; });
        }
        check(turned >= 10, "arrows that bounced off: " + turned + " of 20");
        clear();
        CreepiaEntity it = spawn(0, 0, 0);
        form(it, Form.SECOND, true);
        LivingEntity near = dummy(EntityType.HUSK, 0, 2.5);
        ticks(3);
        HITS.clear();
        for (int i = 0; i < 20; i++) {
            doServer(() -> {
                it.invulnerableTime = 0;
                near.setPos(STAGE.x, STAGE.y, STAGE.z + 2.5);
                it.hurt(level().damageSources().mobAttack(near), 1);
            });
            ticks(2);
        }
        check(sevens(near) == 20, "20 blows, small explosions: " + sevens(near));
    }

    private static int through(CreepiaEntity she, int times, net.minecraft.world.damagesource.DamageSource source) {
        return onServer(() -> {
            int hits = 0;
            for (int i = 0; i < times; i++) {
                she.setHealth(she.getMaxHealth());
                she.invulnerableTime = 0;
                hits += she.hurt(source, 1) && she.getHealth() < she.getMaxHealth() ? 1 : 0;
            }
            return hits;
        });
    }

    static void parrylook() {
        stage();
        for (int view = 0; view < 3; view++) {
            clear();
            CreepiaEntity she = spawn(0, 0, 0);
            LivingEntity foe = dummy(EntityType.HUSK, 0, view == 0 ? 2.2 : 3.4);
            form(she, Form.SECOND, true);
            if (view == 0) {
                camera(3.2, 1.8, 3, 0, 1.1, 0.5);
            } else {
                camera(view == 1 ? 0 : -2.6, 1.62, 2.9, 0, 1.1, 0);
            }
            ticks(12);
            if (view == 2) {
                act(she, CreepiaAction.X_BLAST, null);
                ticks(9);
            }
            until(() -> {
                doServer(() -> {
                    if (twin(she).parryTime(0) > 20) {
                        she.invulnerableTime = 0;
                        she.hurt(level().damageSources().mobAttack(foe), 1);
                    }
                });
                sleep(60);
                return twin(she).parryTime(0) < 20;
            }, 200);
            for (int t : new int[]{1, 3, 5, 8}) {
                until(() -> twin(she).parryTime(0) >= t, 20);
                shoot("parry_" + view + "_" + t);
            }
        }
    }

    private static LivingEntity special(java.util.function.Function<ServerLevel, LivingEntity> maker) {
        return onServer(() -> {
            LivingEntity e = maker.apply(level());
            ((net.minecraft.world.entity.Mob) e).setNoAi(true);
            e.moveTo(STAGE.x, STAGE.y, STAGE.z + 6, 180, 0);
            e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
            e.setHealth(100);
            level().addFreshEntity(e);
            return e;
        });
    }

    private static float toll(LivingEntity victim, float damage) {
        return onServer(() -> {
            float before = victim.getHealth();
            try {
                java.lang.reflect.Method explode = Class.forName("com.creepia.entity.CreepiaMoves").getDeclaredMethod("explodeAt",
                        net.minecraft.world.entity.Entity.class, com.creepia.entity.AbstractCreepia.class, LivingEntity.class, float.class);
                explode.setAccessible(true);
                explode.invoke(null, bomber, bomber, victim, damage);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
            return before - victim.getHealth();
        });
    }

    private static CreepiaEntity bomber;

    static void pierce() {
        stage();
        clear();
        bomber = spawn(0, 0, 0);
        class Capped extends net.minecraft.world.entity.monster.Husk {
            Capped(ServerLevel level) {
                super(EntityType.HUSK, level);
            }

            @Override
            public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
                return super.hurt(source, Math.min(amount, 5));
            }
        }
        class Untouchable extends net.minecraft.world.entity.monster.Husk {
            Untouchable(ServerLevel level) {
                super(EntityType.HUSK, level);
            }

            @Override
            public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
                return false;
            }
        }
        class Stubborn extends Untouchable {
            Stubborn(ServerLevel level) {
                super(level);
            }

            @Override
            public void setHealth(float health) {
                if (health >= getHealth()) {
                    super.setHealth(health);
                }
            }
        }
        class Phased extends net.minecraft.world.entity.monster.Husk {
            boolean second;

            Phased(ServerLevel level) {
                super(EntityType.HUSK, level);
            }

            @Override
            public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
                if (!second && amount >= getHealth()) {
                    second = true;
                    setHealth(getMaxHealth());
                    return false;
                }
                return super.hurt(source, amount);
            }
        }
        LivingEntity plain = special(l -> new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, l));
        check(toll(plain, 15) == 15, "nothing: 15");
        check(toll(plain, 15) == 15 && toll(plain, 7) == 7, "straight after another hit: 15, 7");
        doServer(() -> {
            forget(plain);
            plain.setHealth(100);
            net.minecraft.world.item.Item[] armour = {net.minecraft.world.item.Items.NETHERITE_HELMET, net.minecraft.world.item.Items.NETHERITE_CHESTPLATE,
                    net.minecraft.world.item.Items.NETHERITE_LEGGINGS, net.minecraft.world.item.Items.NETHERITE_BOOTS};
            for (net.minecraft.world.item.Item item : armour) {
                ItemStack stack = new ItemStack(item);
                stack.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, 4);
                stack.enchant(net.minecraft.world.item.enchantment.Enchantments.BLAST_PROTECTION, 4);
                plain.setItemSlot(net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(stack), stack);
            }
        });
        ticks(3);
        check(plain.getArmorValue() >= 20 && toll(plain, 15) == 15, "netherite with protection IV and blast protection IV: armour " + plain.getArmorValue());
        doServer(() -> plain.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9999, 4)));
        check(toll(plain, 15) == 15, "and resistance V");
        doServer(() -> plain.setAbsorptionAmount(40));
        check(toll(plain, 15) == 15, "and absorption");
        doServer(() -> plain.setInvulnerable(true));
        check(toll(plain, 15) == 15, "and the invulnerable flag");
        doServer(() -> plain.addTag("creepia_cancel"));
        check(toll(plain, 15) == 15, "and a cancelled attack event");
        doServer(() -> {
            plain.setInvulnerable(false);
            plain.removeTag("creepia_cancel");
            plain.addTag("creepia_cap");
            forget(plain);
            plain.setHealth(100);
        });
        check(toll(plain, 30) == 30, "a cap of 1 by a damage event");
        LivingEntity capped = special(Capped::new);
        check(toll(capped, 30) == 30, "a cap of 5 in hurt()");
        LivingEntity untouchable = special(Untouchable::new);
        check(toll(untouchable, 30) == 30, "hurt() that does nothing");
        LivingEntity stubborn = special(Stubborn::new);
        check(toll(stubborn, 30) == 30, "setHealth() that refuses to go down");
        for (LivingEntity e : List.of(capped, untouchable, stubborn)) {
            int blows = 1;
            while (e.isAlive() && blows < 10) {
                toll(e, 30);
                blows++;
            }
            check(!e.isAlive() && blows == 4, "100 health are gone after 4 times 30: " + blows);
        }
        ticks(25);
        check(capped.isRemoved() && untouchable.isRemoved() && stubborn.isRemoved(), "and they really die");
        LivingEntity phased = special(Phased::new);
        doServer(() -> phased.setHealth(10));
        toll(phased, 30);
        check(phased.getHealth() == 100, "a second phase is not skipped: " + phased.getHealth());
        LivingEntity saved = special(l -> new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, l));
        doServer(() -> {
            saved.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            saved.setHealth(10);
        });
        toll(saved, 30);
        check(saved.isAlive() && saved.getHealth() == 1 && saved.getOffhandItem().isEmpty(), "a totem still brings back: " + saved.getHealth());
        toll(saved, 7);
        check(!saved.isAlive(), "but only once");
        LivingEntity two = special(l -> new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, l));
        doServer(() -> {
            two.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            two.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            two.setHealth(1);
        });
        toll(two, 30);
        toll(two, 30);
        check(two.isAlive(), "two totems, two lives, even with one health left");
        LivingEntity guard = special(l -> new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, l));
        doServer(() -> {
            guard.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.SHIELD));
            guard.setYHeadRot(180);
            guard.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        });
        ticks(8);
        float normal = onServer(() -> {
            float before = guard.getHealth();
            guard.hurt(level().damageSources().mobAttack(bomber), 5);
            return before - guard.getHealth();
        });
        check(guard.isBlocking() && normal == 0 && toll(guard, 15) == 15, "a raised shield: an ordinary blow " + normal + ", hers 15");
        doServer(() -> player().setGameMode(GameType.CREATIVE));
        check(toll(player(), 15) == 0, "creative mode stays out of it");
        CreepiaEntity sister = spawn(4, 4, 0);
        check(toll(sister, 15) == 0, "and so does another Creepia");
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
    }

    static void others() {
        stage();
        for (String id : System.getProperty("creepia.victims", "minecraft:wither").split(",")) {
            clear();
            bomber = spawn(0, 0, 0);
            LivingEntity foe = onServer(() -> {
                EntityType<?> type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(id));
                if (!(type.spawn(level(), net.minecraft.core.BlockPos.containing(STAGE.add(0, 0, 8)), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG) instanceof LivingEntity e)) {
                    return null;
                }
                e.setHealth(e.getMaxHealth());
                return e;
            });
            if (foe == null) {
                log(id + " is nothing that has health");
                continue;
            }
            ticks(20);
            float full = foe.getHealth(), ordinary = onServer(() -> {
                foe.hurt(level().damageSources().mobAttack(bomber), 30);
                return full - foe.getHealth();
            });
            ticks(15);
            log(id + ", " + full + " health: an ordinary blow of 30 takes " + ordinary + ", hers " + toll(foe, 30) + ", now " + foe.getHealth());
            ticks(2);
            log("two ticks later: " + foe.getHealth());
            doServer(() -> foe.setHealth(Math.min(foe.getHealth(), 100)));
            StringBuilder way = new StringBuilder();
            int blows = 0;
            while (foe.isAlive() && blows < 250) {
                float before = foe.getHealth(), took = toll(foe, 30);
                if (blows++ % 10 == 0 || blows < 8) {
                    way.append(before).append('-').append(took).append(' ');
                }
                ticks(4);
            }
            log((foe.isAlive() ? "STILL ALIVE after " : "dead after ") + blows + " from 100: " + way);
        }
    }

    static void burstlook() {
        stage();
        for (int view = 0; view < 2; view++) {
            clear();
            CreepiaEntity she = spawn(0, 0, 0);
            LivingEntity foe = view == 0 ? dummy(EntityType.HUSK, 0, 2.5) : null;
            if (view == 0) {
                camera(6, 3, 4, 0, 1, 1);
            } else {
                camera(0, 1.62, 3, 0, 1.2, 0);
            }
            ticks(10);
            doServer(() -> she.hurt(level().damageSources().mobAttack(foe == null ? player() : foe), 1));
            for (int t : new int[]{2, 4, 7, 12}) {
                until(() -> she.hurtTime <= 10 - t || she.hurtTime == 0, 20);
                shoot("burst_" + view + "_" + String.format("%02d", t));
            }
        }
    }

    private static void meteors() {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity prey = dummy(EntityType.HUSK, 0, 60);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        act(she, CreepiaAction.METEOR, prey);
        until(() -> {
            doServer(() -> level().getAllEntities().forEach(e -> {
                if (e.getType() == CreepiaRegistry.METEOR.get()) {
                    seen.add(e.getId());
                }
            }));
            return seen.size() >= 50 && she.action() != CreepiaAction.METEOR;
        }, 140);
        check(seen.size() == 50, "meteors fallen: " + seen.size());
    }

    private static void counterStance() {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity near = dummy(EntityType.HUSK, 0, 4);
        act(she, CreepiaAction.COUNTER, near);
        ticks(20);
        float before = she.getHealth();
        doServer(() -> she.hurt(level().damageSources().mobAttack(near), 50));
        ticks(12);
        check(she.getHealth() == before && HITS.stream().anyMatch(h -> h.victim() == near && h.amount() == 20), "counter: hit nullified and answered with 20");
        clear();
        CreepiaEntity her = spawn(0, 0, 0);
        LivingEntity far = dummy(EntityType.HUSK, 0, 25);
        act(her, CreepiaAction.COUNTER, far);
        ticks(20);
        doServer(() -> her.hurt(level().damageSources().mobAttack(far), 50));
        ticks(12);
        check(HITS.stream().anyMatch(h -> h.victim() == far && h.amount() == 20), "counter reaches an archer");
        clear();
        CreepiaEntity idle = spawn(0, 0, 0);
        act(idle, CreepiaAction.COUNTER, null);
        ticks(98);
        boolean still = idle.action() == CreepiaAction.COUNTER;
        ticks(6);
        check(still && idle.action() == CreepiaAction.IDLE, "counter stance lasts 5 seconds");
    }

    private static void bind() {
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        form(she, Form.SECOND, false);
        LivingEntity prey = dummy(EntityType.HUSK, 0, 2);
        ticks(5);
        act(she, CreepiaAction.WINK, prey);
        ticks(14);
        check(prey.hasEffect(CreepiaRegistry.BIND.get()), "wink binds");
        float health = she.getHealth();
        doServer(() -> she.hurt(level().damageSources().mobAttack(prey), 10));
        check(she.getHealth() == health, "whoever is bound cannot attack");
        ticks(80);
        check(HITS.stream().filter(h -> h.victim() == prey && h.amount() == 15).count() == 2, "and gets the X");
        check(!prey.hasEffect(CreepiaRegistry.BIND.get()), "binding ends");
    }

    static void life() {
        stage();
        camera(10, 6, -10, 0, 1, 3);
        clear();
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity foe = dummy(EntityType.IRON_GOLEM, 0, 5);
        ticks(100);
        check(she.getTarget() == null && she.action() == CreepiaAction.IDLE && HITS.isEmpty(), "neutral: does nothing by herself");
        check(she.getMaxHealth() == 750 && she.getHealth() == 750, "first form 750: " + she.getHealth());
        doServer(() -> she.hurt(level().damageSources().explosion(null, null), 100));
        check(she.getHealth() == 750, "explosions do not hurt her");
        doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 10));
        ticks(5);
        check(she.getHealth() == 740 && she.getTarget() == foe, "hit back at whoever attacks: " + she.getHealth());
        doServer(() -> {
            she.invulnerableTime = 0;
            she.setHealth(5);
        });
        until(() -> {
            doServer(() -> {
                she.invulnerableTime = 0;
                she.hurt(level().damageSources().mobAttack(foe), 50);
            });
            ticks(1);
            return she.form() == Form.DOWNED;
        }, 200);
        check(she.form() == Form.DOWNED && she.isAlive() && she.action() == CreepiaAction.DOWNED, "collapses instead of dying");
        ticks(60);
        check(she.action() == CreepiaAction.DOWNED, "stays down until attacked");
        net.minecraft.world.phys.Vec3 lay = she.position();
        doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 50));
        ticks(2);
        check(she.action() == CreepiaAction.AWAKEN && she.position().distanceTo(lay) > 1, "dodges by teleport: " + she.position().distanceTo(lay));
        ticks(45);
        check(she.form() == Form.SECOND && she.getHealth() == 1500 && she.getMaxHealth() == 1500, "second form 1500: " + she.getHealth());
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        doServer(() -> she.saveWithoutId(tag));
        CreepiaEntity copy = onServer(() -> {
            CreepiaEntity c = CreepiaRegistry.CREEPIA.get().create(level());
            c.load(tag);
            return c;
        });
        check(copy.form() == Form.SECOND && copy.getHealth() == 1500, "survives saving: " + copy.getHealth());
        ticks(40);
        doServer(() -> she.setHealth(751));
        until(() -> {
            doServer(() -> {
                she.invulnerableTime = 0;
                she.hurt(level().damageSources().mobAttack(foe), 2);
            });
            ticks(1);
            return she.getHealth() <= 750;
        }, 400);
        check(until(() -> she.action() == CreepiaAction.SWORD_CALL, 400), "calls the sword at half health");
        check(until(she::isArmed, 100), "takes it");
        ticks(40);
        doServer(() -> foe.moveTo(she.getX() + 6, she.getY(), she.getZ()));
        HITS.clear();
        doServer(() -> she.setHealth(1));
        until(() -> {
            doServer(() -> {
                she.invulnerableTime = 0;
                she.setLastHurtByPlayer(player());
                she.hurt(level().damageSources().mobAttack(foe), 50);
            });
            ticks(1);
            return she.isDeadOrDying();
        }, 400);
        HITS.clear();
        check(she.action() == CreepiaAction.DEATH, "death sequence");
        ticks(80);
        check(HITS.stream().anyMatch(h -> h.victim() == foe && h.amount() == 35), "last explosion 35");
        int xp = onServer(() -> {
            int sum = 0;
            for (net.minecraft.world.entity.Entity e : level().getAllEntities()) {
                sum += e instanceof ExperienceOrb orb ? orb.getValue() : 0;
            }
            return sum;
        });
        check(xp > 0, "experience: " + xp);
        ticks(20);
        check(she.isRemoved(), "gone");
    }

    static void versus() {
        stage();
        command("difficulty hard");
        GAME.options.hideGui = false;
        doServer(() -> {
            player().setGameMode(GameType.SURVIVAL);
            player().getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            player().getInventory().setItem(0, new ItemStack(CreepiaRegistry.SPAWN_EGG.get()));
            player().getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
        });
        camera(0, 1.62, 3, 0, 1.2, 0);
        ticks(10);
        doServer(() -> player().getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player(), net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(STAGE, net.minecraft.core.Direction.UP, block(0, -1, 0), false))));
        ticks(3);
        List<CreepiaEntity> all = onServer(() -> level().getEntitiesOfClass(CreepiaEntity.class, player().getBoundingBox().inflate(10)));
        check(all.size() == 1 && player().getMainHandItem().isEmpty(), "the egg hatches and is used up");
        CreepiaEntity she = all.get(0);
        doServer(() -> player().getInventory().selected = 1);
        ticks(20);
        doServer(() -> player().attack(she));
        ticks(5);
        check(she.getHealth() < 750 && she.getTarget() == player(), "turns against the player who hits her: " + she.getHealth());
        for (int round = 0; round < 3; round++) {
            if (round > 0) {
                form(she, Form.SECOND, round == 2);
            }
            for (int t = 0; t < 30; t++) {
                int now = t;
                doServer(() -> {
                    player().setHealth(1000);
                    player().getFoodData().setFoodLevel(20);
                    player().lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, she.getEyePosition());
                    she.setHealth(she.getMaxHealth() * (she.isArmed() ? 0.45F : 0.9F));
                    if (player().distanceTo(she) < 3.5) {
                        player().attack(she);
                    }
                });
                ticks(20);
                if (now % 5 == 4) {
                    shoot("player_" + round + "_" + now);
                }
            }
        }
        java.util.Set<Float> amounts = new java.util.TreeSet<>();
        HITS.stream().filter(h -> h.victim() == player() && h.source().startsWith("creepia")).forEach(h -> amounts.add(h.amount()));
        check(amounts.size() >= 5 && amounts.contains(7F) && java.util.Set.of(5F, 7F, 10F, 15F, 20F, 30F).containsAll(amounts), "damage to an unarmoured player on hard: " + amounts);
        net.minecraft.server.level.ServerPlayer victim = player();
        doServer(() -> victim.setHealth(1));
        until(victim::isDeadOrDying, 1200);
        check(victim.isDeadOrDying(), "can lose: " + (victim.getLastDamageSource() == null ? "" : victim.getLastDamageSource().getLocalizedDeathMessage(victim).getString()));
        ticks(60);
        check(she.getTarget() == null && she.isAlive(), "calms down afterwards");
    }

    static void fight1() {
        fight(Form.FIRST, false);
    }

    static void fight2() {
        fight(Form.SECOND, false);
    }

    static void fight3() {
        fight(Form.SECOND, true);
    }

    private static void fight(Form form, boolean armed) {
        stage();
        GAME.options.hideGui = false;
        camera(14, 9, -14, 0, 1, 0);
        CreepiaEntity she = spawn(0, 0, 0);
        LivingEntity foe = dummy(EntityType.IRON_GOLEM, 0, 6);
        doServer(() -> foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0));
        if (form != Form.FIRST) {
            form(she, form, armed);
        }
        doServer(() -> log("struck at the age of " + she.tickCount + " ticks: " + she.hurt(level().damageSources().mobAttack(foe), 1)));
        ticks(5);
        if (she.getTarget() == null) {
            log("no reaction, once more");
            doServer(() -> {
                she.invulnerableTime = 0;
                she.hurt(level().damageSources().mobAttack(foe), 1);
            });
            ticks(5);
        }
        check(she.getTarget() == foe, "hits back");
        Map<CreepiaAction, Integer> count = new TreeMap<>();
        int last = 0;
        long end = level().getGameTime() + 2400;
        while (level().getGameTime() < end) {
            if (she.actionKey() != last) {
                last = she.actionKey();
                count.merge(she.action(), 1, Integer::sum);
            }
            doServer(() -> {
                foe.setHealth(1024);
                she.setHealth(she.getMaxHealth() * (armed ? 0.45F : 0.9F));
            });
            sleep(20);
        }
        float sum = 0;
        for (Hit h : HITS) {
            sum += h.victim() == foe ? h.amount() : 0;
        }
        log(form + (armed ? " with sword: " : ": ") + count + ", attacks per minute: " + (count.values().stream().mapToInt(i -> i).sum()
                - count.getOrDefault(CreepiaAction.IDLE, 0) - count.getOrDefault(CreepiaAction.CATCH, 0) - count.getOrDefault(CreepiaAction.DASH, 0)) / 2F + ", damage per minute: " + sum / 2);
        check(count.size() > 4, "uses different moves");
    }

    private static class Rock extends net.minecraft.world.entity.monster.Husk {
        private static final float HEALTH = 4_000_000;

        Rock(ServerLevel level) {
            super(EntityType.HUSK, level);
        }

        @Override
        public double getAttributeValue(net.minecraft.world.entity.ai.attributes.Attribute attribute) {
            return attribute == net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH ? HEALTH
                    : attribute == net.minecraft.world.entity.ai.attributes.Attributes.ARMOR ? 0 : super.getAttributeValue(attribute);
        }

        float lost() {
            return HEALTH - getHealth();
        }
    }

    private static Rock rock(double x, double z) {
        return onServer(() -> {
            Rock e = new Rock(level());
            e.goalSelector.removeAllGoals(g -> true);
            e.targetSelector.removeAllGoals(g -> true);
            e.setPersistenceRequired();
            e.setSilent(true);
            e.moveTo(STAGE.x + x, STAGE.y, STAGE.z + z, 180, 0);
            e.setYHeadRot(180);
            e.yBodyRot = 180;
            e.setHealth(Rock.HEALTH);
            level().addFreshEntity(e);
            return e;
        });
    }

    private static ElectrifiedCreepia electrified(double x, double z) {
        return spawn(CreepiaRegistry.CREEPIA_ELECTRIFICATION.get(), x, z, 0);
    }

    private static void playElectrified(String name, CreepiaAction action, double preyZ, int... times) {
        clear();
        ElectrifiedCreepia she = electrified(0, 0);
        LivingEntity prey = rock(0, preyZ);
        ticks(12);
        act(she, action, prey);
        until(() -> twin(she) != null && twin(she).action() == action, 40);
        for (int t : times) {
            until(() -> twin(she) == null || twin(she).action() != action || twin(she).actionTime(0) >= t, 200);
            shoot(name + "_" + String.format("%03d", t));
        }
    }

    static void elportrait() {
        stage();
        camera(0, 1.5, 3.2, 0, 1.05, 0);
        ElectrifiedCreepia she = electrified(0, 0);
        doServer(() -> she.setNoAi(true));
        ticks(20);
        shoot("el_front");
        camera(0.35, 1.45, 1.35, 0, 1.4, 0);
        ticks(8);
        shoot("el_face");
        camera(2.2, 1.7, 2.3, 0, 1.05, 0);
        ticks(8);
        shoot("el_side");
        camera(-1.5, 1.7, -2.8, 0, 1.05, 0);
        ticks(8);
        shoot("el_back");
        command("time set 18000");
        camera(-1.6, 1.4, 2.8, 0, 1.05, 0);
        ticks(8);
        shoot("el_night");
        command("time set 2000");
        LivingEntity foe = rock(-2, 2.4);
        doServer(() -> she.setNoAi(false));
        camera(5, 2.6, 4, 0, 1, 0);
        ticks(10);
        doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 1));
        long hitAt = level().getGameTime();
        for (int t : new int[]{2, 3, 5, 8, 12}) {
            until(() -> level().getGameTime() >= hitAt + t, 60);
            shoot("el_dodge_" + String.format("%02d", t));
        }
    }

    static void elflurry() {
        stage();
        camera(5.5, 2.6, 5, 0, 1, 2);
        playElectrified("flurry", CreepiaAction.FLURRY, 4, 6, 12, 15, 18, 22, 30, 43);
        camera(-0.8, 1.7, 3.6, 0, 1.2, 0);
        playElectrified("flurry_front", CreepiaAction.FLURRY, 5, 12, 20);
    }

    static void elgreat() {
        stage();
        camera(15, 8, 13, 0, 2.5, 5);
        playElectrified("great", CreepiaAction.GREAT_SWORD, 8, 16, 18, 25, 28, 31, 40, 60, 90, 126);
        camera(4, 4.5, 4, 0, 4.4, 0);
        playElectrified("great_close", CreepiaAction.GREAT_SWORD, 8, 14, 20, 29, 36);
    }

    static void elwave() {
        stage();
        camera(14, 9, -3, 0, 0, 9);
        playElectrified("wave", CreepiaAction.GROUND_WAVE, 8, 10, 14, 17, 21, 27, 33, 40, 46);
        camera(3, 2, 3.4, 0, 0.9, 0.5);
        playElectrified("wave_close", CreepiaAction.GROUND_WAVE, 9, 11, 14, 30);
    }

    static void elexec() {
        stage();
        camera(4, 2.4, 4, 0, 1, 4);
        playElectrified("exec", CreepiaAction.EXECUTION, 5, 5, 7, 10, 16, 19, 24, 33, 50, 66, 69);
    }

    static void elover() {
        stage();
        camera(-3.6, 2, 3.2, 0, 0.9, 0);
        playElectrified("over_close", CreepiaAction.OVERLOAD, 16, 8, 14, 24, 36, 45, 60, 70, 80, 85, 100, 120);
    }

    static void elover2() {
        stage();
        camera(24, 13, -8, 0, 2, 14);
        playElectrified("over", CreepiaAction.OVERLOAD, 16, 84, 86, 88, 91, 96, 110, 140, 185);
        camera(5, 3, -6, 0, 2, 6);
        playElectrified("over_back", CreepiaAction.OVERLOAD, 16, 80, 90, 120);
        for (java.lang.reflect.Field f : net.minecraft.client.particle.ParticleEngine.class.getDeclaredFields()) {
            try {
                f.setAccessible(true);
                if (f.get(GAME.particleEngine) instanceof Map<?, ?> map && map.keySet().stream().anyMatch(k -> k instanceof net.minecraft.client.particle.ParticleRenderType)) {
                    log("order: " + map.keySet());
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    static void eldeath() {
        stage();
        camera(3, 1.7, 3.2, 0, 0.7, 0);
        ElectrifiedCreepia she = electrified(0, 0);
        ticks(10);
        doServer(she::kill);
        check(she.isDeadOrDying(), "/kill works");
        until(() -> twin(she) != null && twin(she).action() == CreepiaAction.DEATH, 60);
        for (int t : new int[]{5, 12, 30, 50, 66}) {
            until(() -> twin(she).actionTime(0) >= t, 200);
            shoot("el_death_" + String.format("%03d", t));
        }
        camera(15, 9, 15, 0, 1, 0);
        for (int t : new int[]{73, 75, 77, 80, 85}) {
            until(() -> twin(she) == null || twin(she).actionTime(0) >= t, 200);
            shoot("el_death_" + String.format("%03d", t));
        }
        ticks(20);
        check(she.isRemoved(), "gone");
    }

    static void elhud() {
        stage();
        GAME.options.hideGui = false;
        doServer(() -> player().setGameMode(GameType.CREATIVE));
        camera(0, 1.62, 4, 0, 1.4, 0);
        doServer(() -> {
            player().getInventory().setItem(0, new ItemStack(CreepiaRegistry.ELECTRIFICATION_SPAWN_EGG.get()));
            player().getInventory().setItem(1, new ItemStack(CreepiaRegistry.SPAWN_EGG.get()));
            player().getInventory().selected = 0;
        });
        ElectrifiedCreepia she = electrified(0, 0);
        ticks(5);
        GAME.execute(() -> GAME.player.getInventory().selected = 1);
        ticks(5);
        GAME.execute(() -> GAME.player.getInventory().selected = 0);
        for (int i = 0; i < 4; i++) {
            ticks(5);
            shoot("elhud_calm_" + i);
        }
        doServer(() -> {
            for (int i = 0; i < 20000 && she.getHealth() > 640; i++) {
                she.invulnerableTime = 0;
                she.hurt(level().damageSources().generic(), 180);
            }
        });
        ticks(6);
        shoot("elhud_hurt");
        LivingEntity far = rock(0, -25);
        act(she, CreepiaAction.OVERLOAD, far);
        for (int i = 0; i < 4; i++) {
            ticks(17);
            shoot("elhud_over_" + i);
        }
        clear();
        GAME.execute(() -> GAME.setScreen(new CreativeModeInventoryScreen(GAME.player, GAME.player.connection.enabledFeatures(), false)));
        ticks(6);
        GAME.execute(() -> {
            double scale = GAME.getWindow().getGuiScale();
            net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) GAME.screen;
            mouse((s.getGuiLeft() + 17) * scale, (s.getGuiTop() + 121) * scale);
        });
        ticks(8);
        for (int i = 0; i < 4; i++) {
            ticks(4);
            shoot("elhud_tooltip_" + i);
        }
        GAME.execute(() -> GAME.setScreen(null));
    }

    private static void toll(CreepiaAction action, double z, int length, float each, int least, int most) {
        clear();
        ElectrifiedCreepia she = electrified(0, 0);
        Rock prey = rock(0, z);
        ticks(8);
        HITS.clear();
        act(she, action, prey);
        ticks(length);
        List<Hit> hits = HITS.stream().filter(h -> h.victim() == prey && h.source().startsWith("creepia")).toList();
        int inOneTick = hits.stream().collect(java.util.stream.Collectors.groupingBy(Hit::tick, java.util.stream.Collectors.counting())).values().stream().mapToInt(Long::intValue).max().orElse(0);
        check(hits.size() >= least && hits.size() <= most && hits.stream().allMatch(h -> h.amount() == each) && prey.lost() >= each * hits.size() && prey.lost() < each * hits.size() + 8,
                action + " from " + z + " blocks: " + hits.size() + " hits of " + each + " (up to " + inOneTick + " in one tick), health lost: " + prey.lost());
    }

    static void elnumbers2() {
        stage();
        camera(16, 10, -14, 0, 1, 3);
        overload();
    }

    static void elnumbers() {
        stage();
        camera(16, 10, -14, 0, 1, 3);
        check(electrified(0, 0).getHealth() == 1000, "1000 health");
        toll(CreepiaAction.FLURRY, 4, 50, 25, 30, 30);
        toll(CreepiaAction.FLURRY, 25, 50, 25, 30, 30);
        toll(CreepiaAction.GREAT_SWORD, 8, 131, 35, 30, 50);
        toll(CreepiaAction.GREAT_SWORD, 30, 131, 35, 30, 50);
        for (int z : new int[]{3, 8, 15, 22}) {
            toll(CreepiaAction.GROUND_WAVE, z, 60, 15, 1, 40);
        }
        toll(CreepiaAction.EXECUTION, 6, 75, 15, 100, 100);
        toll(CreepiaAction.EXECUTION, 40, 75, 15, 100, 100);
    }

    private static void overload() {
        toll(CreepiaAction.OVERLOAD, 16, 190, 1000, 200, 200);
        toll(CreepiaAction.OVERLOAD, 3, 190, 1000, 200, 200);
        toll(CreepiaAction.OVERLOAD, 60, 190, 1000, 200, 200);
        clear();
        ElectrifiedCreepia she = electrified(0, 0);
        Rock flying = rock(3, -14);
        doServer(() -> {
            flying.setNoGravity(true);
            flying.setPos(STAGE.x + 3, STAGE.y + 12, STAGE.z - 14);
        });
        ticks(8);
        act(she, CreepiaAction.OVERLOAD, flying);
        ticks(190);
        check(flying.lost() == 200_000, "OVERLOAD against somebody behind her in the air: " + flying.lost());
        clear();
        ElectrifiedCreepia her = electrified(0, 0);
        List<Rock> crowd = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            crowd.add(rock(i % 2, 5 + i * 4));
        }
        ticks(8);
        act(her, CreepiaAction.OVERLOAD, crowd.get(5));
        ticks(190);
        check(crowd.stream().allMatch(r -> r.lost() >= 190_000), "OVERLOAD goes through a whole crowd: " + crowd.stream().map(Rock::lost).toList());
        for (boolean fights : new boolean[]{true, false}) {
            clear();
            ElectrifiedCreepia it = electrified(0, 0);
            Rock behind = rock(0, 20);
            doServer(() -> player().setGameMode(GameType.CREATIVE));
            camera(0, 1.62, 10, 0, 1.4, 0);
            ticks(5);
            if (fights) {
                doServer(() -> it.hurt(level().damageSources().playerAttack(player()), 1));
                ticks(3);
                doServer(() -> it.moveTo(STAGE.x, STAGE.y, STAGE.z));
            }
            net.minecraft.server.level.ServerPlayer watcher = player();
            act(it, CreepiaAction.OVERLOAD, behind);
            ticks(100);
            check(watcher.isDeadOrDying() || watcher != player() ? fights : !fights, "OVERLOAD and a player in creative mode who " + (fights ? "attacked" : "only watches") + ": health " + watcher.getHealth());
            until(() -> player().isAlive() && GAME.screen == null, 100);
        }
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
        ticks(5);
    }

    private static float slipped(ElectrifiedCreepia she, int times, java.util.function.BooleanSupplier attack) {
        return onServer(() -> {
            int through = 0;
            for (int i = 0; i < times; i++) {
                she.invulnerableTime = 0;
                through += attack.getAsBoolean() ? 1 : 0;
            }
            return 100 - through * 100F / times;
        });
    }

    private static boolean lowers(ElectrifiedCreepia she, Runnable attack) {
        float before = she.getHealth();
        attack.run();
        boolean lower = she.getHealth() < before;
        she.setHealth(1000);
        return lower;
    }

    static void eldodge() {
        stage();
        camera(9, 5, 8, 0, 1, 0);
        ElectrifiedCreepia she = electrified(0, 0);
        LivingEntity foe = rock(0, 2);
        ticks(8);
        net.minecraft.world.entity.projectile.Arrow arrow = new net.minecraft.world.entity.projectile.Arrow(level(), foe);
        Map<String, net.minecraft.world.damagesource.DamageSource> kinds = new TreeMap<>(Map.of(
                "melee", level().damageSources().mobAttack(foe), "player", level().damageSources().playerAttack(player()),
                "arrow", level().damageSources().arrow(arrow, foe), "potion", level().damageSources().indirectMagic(arrow, foe),
                "sonic boom", level().damageSources().sonicBoom(foe), "explosion", level().damageSources().explosion(foe, foe),
                "explosion of nobody", level().damageSources().explosion(null, null), "nobody", level().damageSources().generic(),
                "void by somebody", new net.minecraft.world.damagesource.DamageSource(level().damageSources().fellOutOfWorld().typeHolder(), foe)));
        kinds.forEach((name, source) -> {
            float rate = slipped(she, 10000, () -> lowers(she, () -> she.hurt(source, 5)));
            check(rate > 98.6 && rate < 99.4, name + ": " + rate + "% dodged");
        });
        float direct = slipped(she, 10000, () -> lowers(she, () -> she.setHealth(she.getHealth() - 5)));
        check(direct > 98.6 && direct < 99.4, "setHealth(): " + direct + "% dodged");
        float poison = slipped(she, 10000, () -> {
            boolean poisoned = she.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100), foe);
            she.removeAllEffects();
            return poisoned;
        });
        check(poison > 98.6 && poison < 99.4, "poison: " + poison + "% dodged");
        check(onServer(() -> she.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 40))), "harmless effects still work");
        clear();
        ElectrifiedCreepia data = electrified(0, 0);
        ticks(5);
        int lost = 0, early = 0;
        for (int i = 0; i < 300; i++) {
            doServer(() -> data.getEntityData().set(healthId(), 0F));
            long now = level().getGameTime();
            until(() -> level().getGameTime() > now, 20);
            early += data.getHealth() < 1000 ? 1 : 0;
            ticks(1);
            lost += onServer(() -> {
                boolean lower = data.getHealth() < 1000 || data.isDeadOrDying();
                data.setHealth(1000);
                return lower;
            }) ? 1 : 0;
        }
        log("seen between the clock and her own tick: " + early);
        check(lost <= 10 && data.isAlive() && !data.isRemoved(), "health overwritten in the entity data 300 times, got through: " + lost);
        doServer(() -> {
            for (net.minecraft.world.damagesource.DamageSource s : List.of(level().damageSources().lava(), level().damageSources().fall(), level().damageSources().drown(),
                    level().damageSources().lightningBolt(), level().damageSources().cactus(), level().damageSources().inWall(), level().damageSources().freeze())) {
                for (int i = 0; i < 300; i++) {
                    data.hurt(s, 500);
                }
            }
        });
        check(data.isAlive() && data.getHealth() > 0, "the surroundings do nothing: " + data.getHealth());
        for (double z : new double[]{1.5, 2, 3, 4.5}) {
            float sum = 0;
            int rounds = 12;
            double away = 0;
            for (int i = 0; i < rounds; i++) {
                clear();
                ElectrifiedCreepia it = electrified(0, 0);
                Rock near = rock(0, z);
                ticks(3);
                HITS.clear();
                net.minecraft.world.phys.Vec3 old = it.position();
                until(() -> onServer(() -> it.hurt(level().damageSources().mobAttack(near), 1) || it.getHealth() == 1000), 5);
                ticks(2);
                away += it.position().distanceTo(old) / rounds;
                List<Hit> hits = HITS.stream().filter(h -> h.victim() == near && h.source().startsWith("creepia") && h.amount() == 15).toList();
                sum += hits.size();
                if (hits.stream().map(Hit::tick).distinct().count() > 1) {
                    log("more than one tick: " + hits);
                }
            }
            log(z + " blocks away: " + sum / rounds + " of the 50 explosions hit on average (" + sum / rounds * 15 + " damage), she appears " + String.format("%.1f", away) + " blocks away");
            check(sum > 0, "her old place explodes");
        }
        clear();
        ElectrifiedCreepia it = electrified(0, 0);
        ticks(5);
        for (int i = 0; i < 25; i++) {
            doServer(() -> {
                level().explode(null, it.getX() + 1, it.getY(), it.getZ(), 4, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
                net.minecraft.world.entity.projectile.Arrow e = new net.minecraft.world.entity.projectile.Arrow(level(), it.getX(), it.getY() + 1.2, it.getZ() + 3);
                e.shoot(0, 0, -1, 2, 0);
                level().addFreshEntity(e);
            });
            ticks(4);
        }
        check(it.getHealth() >= 900, "25 explosions of TNT and 25 arrows: " + it.getHealth());
        check(it.position().distanceTo(STAGE) < 60, "and she has not strayed far: " + it.position().distanceTo(STAGE));
    }

    static void eldodge2() {
        stage();
        camera(9, 5, 8, 0, 1, 0);
        ElectrifiedCreepia over = electrified(0, 0);
        LivingEntity rock = rock(0, 12);
        ticks(5);
        act(over, CreepiaAction.OVERLOAD, rock);
        int through = 0;
        for (int t = 0; t < 205; t += 5) {
            net.minecraft.world.phys.Vec3 place = over.position();
            through += onServer(() -> {
                int n = 0;
                for (int i = 0; i < 1000; i++) {
                    over.invulnerableTime = 0;
                    n += lowers(over, () -> over.hurt(level().damageSources().mobAttack(rock), 5)) ? 1 : 0;
                }
                return n;
            });
            ticks(5);
            if (place.distanceTo(over.position()) > 0.6 && t > 3) {
                log("moved at " + t + ": " + place.distanceTo(over.position()));
            }
        }
        check(through == 0, "41000 blows during the ultimate, got through: " + through);
        clear();
        ElectrifiedCreepia weak = electrified(0, 0);
        LivingEntity killer = rock(0, 5);
        ticks(5);
        List<CreepiaAction> seen = new java.util.ArrayList<>();
        HITS.clear();
        boolean dead = until(() -> {
            doServer(() -> {
                for (int i = 0; i < 60; i++) {
                    weak.invulnerableTime = 0;
                    weak.hurt(level().damageSources().mobAttack(killer), 5000);
                }
                if (seen.isEmpty() || seen.get(seen.size() - 1) != weak.action()) {
                    seen.add(weak.action());
                }
            });
            ticks(1);
            return weak.isDeadOrDying();
        }, 700);
        check(dead && seen.contains(CreepiaAction.OVERLOAD) && HITS.stream().anyMatch(h -> h.amount() == 1000), "60 deadly blows per tick, she dies only after the ultimate: " + seen);
        String grave = String.format("%.1f blocks from him", weak.distanceTo(killer));
        ticks(100);
        check(weak.isRemoved() && HITS.stream().anyMatch(h -> h.victim() == killer && h.amount() == 35), "her death explodes for 35: dies " + grave
                + String.format(", ends %.1f away, removed %s, action %s, death time %d, killer alive %s", weak.distanceTo(killer), weak.isRemoved(), weak.action(), weak.deathTime, killer.isAlive()));
        int xp = onServer(() -> {
            int sum = 0;
            for (net.minecraft.world.entity.Entity e : level().getAllEntities()) {
                sum += e instanceof ExperienceOrb orb ? orb.getValue() : 0;
            }
            return sum;
        });
        log("experience without a player's help: " + xp);
        clear();
        ElectrifiedCreepia saved = electrified(0, 0);
        doServer(() -> {
            for (int i = 0; i < 9999 && saved.getHealth() == 1000; i++) {
                saved.hurt(level().damageSources().generic(), 123);
            }
        });
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        doServer(() -> saved.saveWithoutId(tag));
        ElectrifiedCreepia copy = onServer(() -> {
            ElectrifiedCreepia c = CreepiaRegistry.CREEPIA_ELECTRIFICATION.get().create(level());
            c.load(tag);
            return c;
        });
        check(copy.getHealth() == saved.getHealth() && saved.getHealth() < 1000, "survives saving: " + copy.getHealth());
        clear();
        ElectrifiedCreepia a = electrified(0, 0);
        CreepiaEntity b = spawn(0, 2, 0);
        ticks(5);
        doServer(() -> {
            a.hurt(level().damageSources().mobAttack(b), 5);
            b.hurt(level().damageSources().mobAttack(a), 5);
        });
        ticks(40);
        check(b.getHealth() >= 745, "she does not hurt Creepia: " + b.getHealth());
        clear();
        ElectrifiedCreepia calm = electrified(0, 0);
        dummy(EntityType.IRON_GOLEM, 0, 5);
        doServer(() -> player().setGameMode(GameType.SURVIVAL));
        ticks(100);
        check(calm.getTarget() == null && calm.action() == CreepiaAction.IDLE, "does nothing by herself");
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
    }

    static void eldie() {
        stage();
        camera(16, 8, 14, 0, 1, 0);
        CreepiaAction[] moves = {CreepiaAction.IDLE, CreepiaAction.GREAT_SWORD, CreepiaAction.FLURRY, CreepiaAction.GROUND_WAVE, CreepiaAction.EXECUTION};
        for (int i = 0; i < 10; i++) {
            clear();
            ElectrifiedCreepia she = electrified(0, 0);
            doServer(() -> {
                net.minecraft.nbt.CompoundTag tag = she.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                tag.putBoolean("Unleashed", true);
                she.load(tag);
            });
            Rock foe = rock(0, 5);
            ticks(3);
            CreepiaAction move = moves[i % moves.length];
            if (move != CreepiaAction.IDLE) {
                act(she, move, foe);
                ticks(i < 5 ? 20 : 34);
            }
            boolean dead = until(() -> onServer(() -> {
                for (int j = 0; j < 60; j++) {
                    she.invulnerableTime = 0;
                    she.hurt(level().damageSources().mobAttack(foe), 5000);
                }
                return she.isDeadOrDying();
            }), 400);
            net.minecraft.world.phys.Vec3 at = she.position();
            CreepiaAction then = she.action();
            HITS.clear();
            ticks(71);
            String where = String.format("%s, dies %.1f blocks away, %.1f up; moved %.1f since", move, she.distanceTo(foe), at.y - STAGE.y, she.position().distanceTo(at));
            boolean near = she.position().distanceTo(foe.position()) < 16;
            ticks(25);
            long hits = HITS.stream().filter(h -> h.victim() == foe && h.amount() == 35).count(), due = near ? 1 : 0;
            long swarm = HITS.stream().filter(h -> h.victim() == foe && h.amount() == 15).count();
            check(dead && then == CreepiaAction.DEATH && hits == due && she.isRemoved() && she.position().subtract(at).horizontalDistance() < 0.5, where + ": hits of 35: " + hits + ", hits of 15: " + swarm + ", removed: " + she.isRemoved());
        }
        clear();
        ElectrifiedCreepia she = electrified(0, 0);
        Rock foe = rock(0, 5);
        ticks(3);
        doServer(she::kill);
        ticks(50);
        HITS.clear();
        ElectrifiedCreepia back = onServer(() -> {
            net.minecraft.nbt.CompoundTag tag = she.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            she.discard();
            ElectrifiedCreepia c = CreepiaRegistry.CREEPIA_ELECTRIFICATION.get().create(level());
            c.load(tag);
            level().addFreshEntity(c);
            return c;
        });
        ticks(96);
        long hits = HITS.stream().filter(h -> h.victim() == foe && h.amount() == 35).count();
        check(back.isRemoved() && hits == 1, "saved after 50 ticks of dying and loaded again: hits of 35: " + hits + ", removed: " + back.isRemoved());
    }

    private static net.minecraft.network.syncher.EntityDataAccessor<Float> healthId() {
        return ObfuscationReflectionHelper.getPrivateValue(LivingEntity.class, null, "f_20961_");
    }

    static void elfight() {
        stage();
        GAME.options.hideGui = false;
        camera(16, 10, -16, 0, 1, 0);
        ElectrifiedCreepia she = electrified(0, 0);
        Rock foe = rock(0, 6);
        ticks(5);
        doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 1));
        ticks(5);
        check(she.getTarget() == foe, "hits back");
        Map<CreepiaAction, Integer> count = new TreeMap<>();
        int last = 0, frames = 0, shots = 0;
        long start = level().getGameTime(), end = start + 2400, first = -1, tick = 0;
        double slowest = 0, sum = 0;
        int samples = 0;
        while (level().getGameTime() < end) {
            if (she.actionKey() != last) {
                last = she.actionKey();
                count.merge(she.action(), 1, Integer::sum);
                if (she.action() == CreepiaAction.OVERLOAD && first < 0) {
                    first = level().getGameTime() - start;
                }
            }
            long now = level().getGameTime();
            if (now != tick) {
                tick = now;
                if (now % 10 == 0) {
                    doServer(() -> {
                        she.hurt(level().damageSources().mobAttack(foe), 1);
                        she.setHealth(1000);
                    });
                }
                if (now % 20 == 0) {
                    double ms = server().getAverageTickTime();
                    slowest = Math.max(slowest, ms);
                    sum += ms;
                    samples++;
                    frames += GAME.getFps();
                }
                if ((now - start) % 160 == 159) {
                    shoot("fight_" + shots++);
                }
            }
            sleep(5);
        }
        log("moves: " + count + ", first ultimate after " + first / 20F + " s, damage dealt: " + foe.lost());
        log(String.format("server tick %.1f ms on average, %.1f at worst; %d frames per second with a software renderer", sum / samples, slowest, frames / Math.max(1, samples)));
        check(count.keySet().containsAll(List.of(CreepiaAction.FLURRY, CreepiaAction.GREAT_SWORD, CreepiaAction.GROUND_WAVE, CreepiaAction.EXECUTION, CreepiaAction.OVERLOAD)), "uses all of her moves");
    }

    private static final class Boulder extends Rock {
        private static final float HEALTH = 1_600_000_000;

        Boulder(ServerLevel level) {
            super(level);
        }

        @Override
        public double getAttributeValue(net.minecraft.world.entity.ai.attributes.Attribute attribute) {
            return attribute == net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH ? HEALTH : super.getAttributeValue(attribute);
        }

        @Override
        float lost() {
            return HEALTH - getHealth();
        }
    }

    private static Boulder boulder(double x, double z) {
        return onServer(() -> {
            Boulder e = new Boulder(level());
            e.goalSelector.removeAllGoals(g -> true);
            e.targetSelector.removeAllGoals(g -> true);
            e.setPersistenceRequired();
            e.setSilent(true);
            e.moveTo(STAGE.x + x, STAGE.y, STAGE.z + z, 180, 0);
            e.setYHeadRot(180);
            e.yBodyRot = 180;
            e.setHealth(Boulder.HEALTH);
            level().addFreshEntity(e);
            return e;
        });
    }

    private static SingularityCreepia singular(double x, double z) {
        return spawn(CreepiaRegistry.CREEPIA_SINGULARITY.get(), x, z, 0);
    }

    private static SingularityCreepia playSingular(String name, CreepiaAction action, double preyZ, int... times) {
        clear();
        SingularityCreepia she = singular(0, 0);
        LivingEntity prey = boulder(0, preyZ);
        ticks(12);
        act(she, action, prey);
        until(() -> twin(she) != null && twin(she).action() == action, 40);
        for (int t : times) {
            until(() -> twin(she) == null || twin(she).action() != action || twin(she).actionTime(0) >= t, 200);
            shoot(name + "_" + String.format("%03d", t));
        }
        return she;
    }

    static void sgportrait() {
        stage();
        SingularityCreepia she = singular(0, 0);
        camera(1.5, 2, 11, 0, 2.4, -1);
        ticks(24);
        shoot("sg_asleep");
        LivingEntity far = boulder(0, 7);
        doServer(() -> she.hurt(level().damageSources().mobAttack(far), 5));
        for (int t : new int[]{6, 12, 14, 20, 26, 31}) {
            until(() -> twin(she).devourTime(0) >= t, 100);
            shoot("sg_devour_" + String.format("%02d", t));
        }
        clear();
        SingularityCreepia awake = singular(0, 0);
        LivingEntity foe = boulder(0.5, 5.2);
        doServer(() -> awake.hurt(level().damageSources().mobAttack(foe), 5));
        ticks(60);
        String[] names = {"front", "side", "back", "face"};
        double[][] eyes = {{0, 1.8, 9}, {9, 3, 5}, {-7, 4, -13}, {0.3, 1.5, 1.7}};
        for (int i = 0; i < names.length; i++) {
            double x = awake.getX() - STAGE.x, y = awake.getY() - STAGE.y, z = awake.getZ() - STAGE.z;
            float turn = awake.getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
            net.minecraft.world.phys.Vec3 e = new net.minecraft.world.phys.Vec3(eyes[i][0], eyes[i][1], eyes[i][2]).yRot(-turn);
            camera(x + e.x, y + e.y, z + e.z, x, y + (i == 3 ? 1.4 : 2), z);
            ticks(4);
            shoot("sg_" + names[i]);
        }
    }

    static void sghud() {
        stage();
        GAME.options.hideGui = false;
        doServer(() -> player().setGameMode(GameType.CREATIVE));
        camera(0, 1.62, 11, 0, 2, 0);
        doServer(() -> {
            player().getInventory().setItem(0, new ItemStack(CreepiaRegistry.SPAWN_EGG.get()));
            player().getInventory().setItem(1, new ItemStack(CreepiaRegistry.ELECTRIFICATION_SPAWN_EGG.get()));
            player().getInventory().setItem(2, new ItemStack(CreepiaRegistry.SINGULARITY_SPAWN_EGG.get()));
            player().getInventory().selected = 0;
        });
        SingularityCreepia she = singular(0, 0);
        for (int i = 0; i < 3; i++) {
            int slot = i;
            GAME.execute(() -> GAME.player.getInventory().selected = slot);
            ticks(12);
            shoot("sghud_hand_" + i);
        }
        doServer(() -> set(she, 1_300_000_000D));
        ticks(6);
        shoot("sghud_hurt");
        ticks(10);
        shoot("sghud_hurt2");
        clear();
        for (int i = 0; i < 3; i++) {
            ItemStack egg = player().getInventory().getItem(i).copy();
            double x = i - 1;
            doServer(() -> {
                net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(level(), STAGE.x + x, STAGE.y + 0.5, STAGE.z + 3, egg, 0, 0, 0);
                item.setNeverPickUp();
                level().addFreshEntity(item);
            });
        }
        camera(0, 1.2, 5, 0, 0.4, 3);
        ticks(8);
        shoot("sghud_ground");
        GAME.execute(() -> GAME.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        ticks(8);
        shoot("sghud_third");
        GAME.execute(() -> GAME.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        GAME.execute(() -> GAME.setScreen(new CreativeModeInventoryScreen(GAME.player, GAME.player.connection.enabledFeatures(), false)));
        ticks(6);
        GAME.execute(() -> {
            double scale = GAME.getWindow().getGuiScale();
            net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) GAME.screen;
            mouse((s.getGuiLeft() + 17 + 36) * scale, (s.getGuiTop() + 121) * scale);
        });
        ticks(10);
        shoot("sghud_tooltip");
        GAME.execute(() -> GAME.setScreen(null));
    }

    private static void set(SingularityCreepia she, double life) {
        try {
            field(SingularityCreepia.class, "life").setDouble(she, life);
            java.lang.reflect.Method publish = SingularityCreepia.class.getDeclaredMethod("publish");
            publish.setAccessible(true);
            publish.invoke(she);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    static void sgmoves() {
        stage();
        camera(5.5, 2.8, 5.5, 0, 1.2, 1.5);
        playSingular("sg_palm", CreepiaAction.PALM, 3, 14, 21, 28, 31, 36, 40);
        camera(22, 11, 18, 0, 1.5, 0);
        playSingular("sg_nova", CreepiaAction.NOVA, 8, 16, 23, 27, 32);
        camera(6, 2.8, 2, 0, 1.1, 3);
        playSingular("sg_kick", CreepiaAction.KICK, 3, 4, 9, 13, 24, 32, 38, 42);
    }

    static void sgrift() {
        stage();
        camera(11, 3.5, 3, 0, 1.6, 5);
        playSingular("sg_rift", CreepiaAction.RIFT, 4, 8, 11, 40, 66, 110, 182, 189, 196, 204, 208);
    }

    static void sgcollapse() {
        stage();
        camera(4, 2, 12, 0, 1.4, 0);
        playSingular("sg_collapse", CreepiaAction.COLLAPSE, 6, 10, 14, 18, 24, 34, 46, 60, 72, 84, 98, 112, 126, 140, 152, 158, 164, 172, 184, 194, 204, 214, 224, 227, 236, 248, 258, 260, 262, 265, 270, 278, 290, 304, 312);
    }

    static void sgplain() throws Exception {
        java.lang.reflect.Field shades = Class.forName("com.creepia.client.render.Shades").getDeclaredField("SHADES");
        shades.setAccessible(true);
        Object kept = shades.get(null);
        net.minecraft.client.Minecraft.getInstance().submit(() -> ((java.util.Map<?, ?>) kept).clear()).join();
        stage();
        camera(4, 2, 12, 0, 1.4, 0);
        singular(0, 0);
        ticks(20);
        shoot("plain_back");
        playSingular("plain", CreepiaAction.COLLAPSE, 8, 15, 60, 110, 180, 240, 265, 312);
    }

    static void sgdeath() {
        stage();
        camera(5, 2.4, 6, 0, 1.4, 0);
        clear();
        SingularityCreepia she = singular(0, 0);
        rock(-4, 4);
        ticks(10);
        doServer(she::kill);
        until(() -> twin(she) != null && twin(she).action() == CreepiaAction.DEATH, 60);
        for (int t : new int[]{5, 14, 26, 40, 54, 70}) {
            until(() -> twin(she) == null || twin(she).actionTime(0) >= t, 200);
            shoot("sg_death_" + String.format("%03d", t));
        }
        camera(38, 12, 38, 0, 9, 0);
        for (int t : new int[]{80, 88, 105, 118, 122, 128, 136, 150}) {
            until(() -> twin(she) == null || twin(she).actionTime(0) >= t, 200);
            shoot("sg_death_" + String.format("%03d", t));
        }
    }

    private static void share(CreepiaAction action, double z, int length, float share) {
        clear();
        SingularityCreepia she = singular(0, 0);
        Rock foe = rock(0, z);
        doServer(() -> foe.addTag("creepia_cancel"));
        ticks(5);
        act(she, action, foe);
        ticks(length);
        check(Math.abs(foe.lost() - share * 4_000_000) < 2, action + " from " + z + " blocks takes " + foe.lost() / 40_000 + " % of the maximum health");
    }

    static void sgnumbers() {
        stage();
        SingularityCreepia she = singular(0, 0);
        check(she.getMaxHealth() == 2147483647F && she.getHealth() == 2147483647F && she.life() == 2147483647D, "2147483647 health: " + she.life());
        for (double z : new double[]{2, 9}) {
            share(CreepiaAction.PALM, z, 45, 0.1F);
            share(CreepiaAction.NOVA, z + 6, 45, 0.3F);
            share(CreepiaAction.KICK, z, 48, 0.5F);
            share(CreepiaAction.RIFT, z, 212, 0.5F);
        }
    }

    private static double took(SingularityCreepia she, Runnable attack) {
        return onServer(() -> {
            double before = she.life();
            she.invulnerableTime = 0;
            attack.run();
            return before - she.life();
        });
    }

    static void sglife() {
        stage();
        SingularityCreepia she = singular(0, 0);
        ticks(5);
        net.minecraft.world.damagesource.DamageSources by = level().damageSources();
        check(took(she, () -> she.hurt(by.generic(), 7)) == 7, "a small blow counts exactly");
        check(took(she, () -> she.hurt(by.generic(), 32767)) == 32767, "32767 is taken in full");
        check(took(she, () -> she.hurt(by.generic(), 5_000_000)) == 32767, "more than that is not");
        check(took(she, () -> she.hurt(by.generic(), Float.MAX_VALUE)) == 32767, "not even the greatest number there is");
        check(took(she, () -> she.setHealth(0)) == 32767, "health set to 0 directly is a blow like any other");
        check(took(she, () -> she.die(by.generic())) == 32767 && she.isAlive(), "die() called directly as well");
        double before = she.life();
        doServer(() -> she.getEntityData().set(LivingEntity.DATA_HEALTH_ID, 1F));
        ticks(3);
        check(before - she.life() == 32767 && she.isAlive(), "health written into the synchronised data: " + (before - she.life()));
        double now = she.life();
        SingularityCreepia copy = onServer(() -> {
            net.minecraft.nbt.CompoundTag tag = she.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            SingularityCreepia other = CreepiaRegistry.CREEPIA_SINGULARITY.get().create(level());
            other.load(tag);
            return other;
        });
        check(copy.life() == now, "saved and loaded: " + copy.life());
        clear();
        SingularityCreepia her = singular(0, 0);
        Boulder foe = boulder(0, 6), watcher = boulder(5, -5);
        doServer(() -> foe.addTag("creepia_cancel"));
        ticks(5);
        doServer(() -> her.hurt(by.mobAttack(foe), 3));
        ticks(20);
        check(foe.lost() == 0, "nothing yet while she looks up");
        ticks(9);
        check(foe.distanceTo(her) < 6, "swallowed: " + foe.distanceTo(her));
        check(foe.lost() == 16777216, "the hole takes " + (long) foe.lost());
        check(watcher.lost() == 16777216, "also from somebody else nearby: " + (long) watcher.lost());
        ticks(20);
        check(foe.distanceTo(her) > 4 && foe.getBbHeight() > 1, "and spits them out: " + foe.distanceTo(her));
        doServer(() -> her.kill());
        check(her.isDeadOrDying(), "/kill still works");
        clear();
        SingularityCreepia alone = onServer(() -> {
            SingularityCreepia e = CreepiaRegistry.CREEPIA_SINGULARITY.get().create(level());
            e.moveTo(STAGE.x, STAGE.y + 6, STAGE.z, 0, 0);
            level().addFreshEntity(e);
            return e;
        });
        ticks(80);
        check(alone.isAsleep() && alone.onGround(), "asleep on the ground");
        doServer(() -> {
            player().setGameMode(GameType.SURVIVAL);
            player().getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            player().setHealth(1000);
        });
        camera(0, 1.62, 13, 0, 1.4, 0);
        ticks(12);
        check(!alone.isAsleep() && alone.getTarget() == player(), "wakes up for a survivor");
        double top = 0;
        for (int i = 0; i < 20; i++) {
            ticks(1);
            if (alone.action() != CreepiaAction.IDLE) {
                break;
            }
            top = Math.max(top, alone.position().distanceTo(new net.minecraft.world.phys.Vec3(alone.xo, alone.yo, alone.zo)));
        }
        check(top < 0.25 && !alone.onGround(), "floats, and slowly: " + top + " blocks a tick");
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
        ticks(10);
    }

    static void sgbind() {
        stage();
        SingularityCreepia she = singular(0, 0);
        net.minecraft.world.entity.monster.Zombie foe = onServer(() -> {
            net.minecraft.world.entity.monster.Zombie e = EntityType.ZOMBIE.create(level());
            e.moveTo(STAGE.x, STAGE.y, STAGE.z + 5, 180, 0);
            e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            level().addFreshEntity(e);
            return e;
        });
        act(she, CreepiaAction.RIFT, foe);
        ticks(12);
        net.minecraft.world.phys.Vec3 at = foe.position();
        int age = foe.tickCount;
        double most = 0;
        for (int i = 0; i < 18; i++) {
            doServer(() -> {
                foe.removeAllEffects();
                foe.setDeltaMovement(1, 1, 1);
                foe.setPos(foe.getX() + 5, foe.getY(), foe.getZ());
                foe.teleportTo(STAGE.x + 20, STAGE.y, STAGE.z);
            });
            ticks(10);
            most = Math.max(most, foe.position().distanceTo(at));
        }
        check(most < 0.01 && foe.tickCount - age <= 2, "a zombie that teleports, cures and pushes itself stays: " + most + " blocks, " + (foe.tickCount - age) + " ticks of its own");
        check(foe.hasEffect(CreepiaRegistry.BIND.get()), "still bound after 190 ticks");
        ticks(14);
        check(Math.abs(foe.getHealth() - 10) < 0.01, "the blade takes half: " + foe.getHealth());
        int after = foe.tickCount;
        ticks(10);
        check(foe.tickCount > after + 5 && !foe.hasEffect(CreepiaRegistry.BIND.get()), "and it lives on afterwards");
        clear();
        SingularityCreepia it = singular(0, 0);
        doServer(() -> {
            player().setGameMode(GameType.SURVIVAL);
            player().getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            player().setHealth(1000);
        });
        camera(0, 1.62, 5, 0, 1.4, 0);
        ticks(5);
        act(it, CreepiaAction.RIFT, player());
        ticks(12);
        net.minecraft.world.phys.Vec3 stand = player().position();
        double far = 0;
        double life = it.life();
        for (int i = 0; i < 17; i++) {
            GAME.execute(() -> {
                GAME.options.keyUp.setDown(true);
                GAME.options.keyJump.setDown(true);
                GAME.player.setDeltaMovement(0.5, 0.4, 0.5);
                GAME.player.removeEffect(CreepiaRegistry.BIND.get());
                GAME.gameMode.attack(GAME.player, GAME.level.getEntity(it.getId()));
            });
            ticks(10);
            far = Math.max(far, player().position().distanceTo(stand));
        }
        shoot("sg_bound_player");
        check(far < 0.05, "a player who cheats does not move: " + far);
        check(it.life() == life, "and does not hit her");
        ticks(26);
        check(Math.abs(player().getHealth() - 500) < 3, "half of the player's health: " + player().getHealth());
        GAME.execute(() -> {
            GAME.options.keyUp.setDown(false);
            GAME.options.keyJump.setDown(false);
        });
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
        ticks(10);
        doServer(() -> check(player().connection.connection.channel().pipeline().get("creepia_grip") == null, "the player's packets arrive again"));
    }

    private static net.minecraft.server.level.ServerPlayer mortal(GameType mode, double z) {
        doServer(() -> {
            player().setGameMode(mode);
            player().setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            player().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
        });
        camera(0, 1.62, z, 0, 1.4, 0);
        ticks(4);
        return player();
    }

    static void sgend() {
        stage();
        for (boolean dies : new boolean[]{false, true}) {
            String what = dies ? "her death" : "the ultimate";
            clear();
            SingularityCreepia she = singular(0, 0);
            Boulder huge = boulder(0, 9), stubborn = boulder(30, 9);
            doServer(() -> stubborn.addTag("creepia_cancel"));
            doServer(() -> stubborn.addTag("creepia_undying"));
            net.minecraft.server.level.ServerPlayer survivor = mortal(GameType.SURVIVAL, 12);
            if (dies) {
                doServer(she::kill);
            } else {
                act(she, CreepiaAction.COLLAPSE, huge);
            }
            ticks(dies ? 110 : 250);
            check(survivor.isAlive() && huge.isAlive(), what + ": everybody is alive until the hole bursts");
            ticks(40);
            check(survivor.isDeadOrDying() || survivor != player(), what + ": a survivor with two totems is dead");
            check(huge.isDeadOrDying() || huge.isRemoved(), what + ": somebody with 1600000000 health is dead");
            ticks(30);
            check(stubborn.isDeadOrDying() || stubborn.isRemoved(), what + ": somebody who cancels every attack and every death is gone");
            ticks(30);
            check(dies ? she.isRemoved() : she.isAlive() && !she.isInvisible(), what + ": afterwards she is " + (dies ? "gone" : "back"));
            until(() -> player().isAlive() && GAME.screen == null, 100);
        }
        for (boolean fights : new boolean[]{true, false}) {
            clear();
            SingularityCreepia she = singular(0, 0);
            net.minecraft.server.level.ServerPlayer watcher = mortal(GameType.CREATIVE, 12);
            if (fights) {
                doServer(() -> she.hurt(level().damageSources().playerAttack(player()), 1));
                ticks(45);
            }
            doServer(she::kill);
            ticks(150);
            check((watcher.isDeadOrDying() || watcher != player()) == fights, "a player in creative mode who " + (fights ? "has struck her dies" : "only watches lives"));
            until(() -> player().isAlive() && GAME.screen == null, 100);
        }
        doServer(() -> player().setGameMode(GameType.SPECTATOR));
        ticks(5);
    }

    static void sgfight() {
        stage();
        camera(26, 14, 26, 0, 1.4, 0);
        SingularityCreepia she = singular(0, 0);
        Map<CreepiaAction, Integer> used = new TreeMap<>();
        Boulder foe = boulder(0, 8);
        doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 100));
        int key = 0;
        for (int t = 0; t < 1500; t++) {
            ticks(1);
            if (she.actionKey() != key) {
                key = she.actionKey();
                used.merge(she.action(), 1, Integer::sum);
            }
            if (t % 200 == 0 && foe.isAlive()) {
                doServer(() -> foe.setHealth(Boulder.HEALTH));
                doServer(() -> she.hurt(level().damageSources().mobAttack(foe), 100));
            }
            if (!foe.isAlive()) {
                break;
            }
        }
        log("she used " + used);
        check(used.containsKey(CreepiaAction.COLLAPSE), "the ultimate comes in time");
        check(!foe.isAlive(), "and ends the fight");
        ticks(80);
        check(she.isAsleep() && she.isAlive() && !she.isInvisible(), "then she goes back to sleep");
    }

    private static class Fortress extends net.minecraft.world.entity.monster.Husk {
        boolean built;

        Fortress(ServerLevel level) {
            super(EntityType.HUSK, level);
            goalSelector.removeAllGoals(g -> true);
            targetSelector.removeAllGoals(g -> true);
            getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
            super.setHealth(100);
            built = true;
        }

        @Override
        protected boolean isSunBurnTick() {
            return false;
        }

        @Override
        public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
            return false;
        }
    }

    private static final class Healer extends Fortress {
        Healer(ServerLevel level) {
            super(level);
        }

        @Override
        public void tick() {
            super.tick();
            setHealth(getMaxHealth());
        }
    }

    private static final class SoftHealer extends Fortress {
        SoftHealer(ServerLevel level) {
            super(level);
        }

        @Override
        public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
            setHealth(getHealth() - amount);
            return true;
        }

        @Override
        public void tick() {
            super.tick();
            setHealth(getMaxHealth());
        }
    }

    private static final class Hidden extends Fortress {
        private double real = 100;

        Hidden(ServerLevel level) {
            super(level);
        }

        @Override
        public float getHealth() {
            return built ? (float) real : 100;
        }

        @Override
        public void setHealth(float health) {
        }
    }

    private static final class Counting extends Fortress {
        private static final class Core {
            int taken;
        }

        private final Core core = new Core();

        Counting(ServerLevel level) {
            super(level);
        }

        @Override
        public float getHealth() {
            return core == null ? 100 : 100 - core.taken;
        }

        @Override
        public void setHealth(float health) {
        }
    }

    private static final class Guarded extends Fortress {
        Guarded(ServerLevel level) {
            super(level);
        }

        @Override
        public void setHealth(float health) {
        }

        @Override
        public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
            super.onSyncedDataUpdated(key);
            if (built && key.equals(LivingEntity.DATA_HEALTH_ID) && getHealth() < 100) {
                getEntityData().set(LivingEntity.DATA_HEALTH_ID, 100F);
            }
        }
    }

    private static class Constant extends Fortress {
        Constant(ServerLevel level) {
            super(level);
        }

        @Override
        public float getHealth() {
            return 100;
        }

        @Override
        public boolean isDeadOrDying() {
            return false;
        }

        @Override
        public void die(net.minecraft.world.damagesource.DamageSource source) {
        }

        @Override
        public void kill() {
        }

        @Override
        public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        }
    }

    private static final class Endless extends Fortress {
        Endless(ServerLevel level) {
            super(level);
        }

        @Override
        public float getHealth() {
            return Float.POSITIVE_INFINITY;
        }
    }

    private static final class Ghost extends Fortress {
        Ghost(ServerLevel level) {
            super(level);
        }

        @Override
        public boolean isAlive() {
            return false;
        }
    }

    private static final class Phoenix extends Constant {
        Phoenix(ServerLevel level) {
            super(level);
        }

        @Override
        public void onRemovedFromWorld() {
            super.onRemovedFromWorld();
            ServerLevel level = (ServerLevel) level();
            Phoenix next = new Phoenix(level);
            next.setUUID(getUUID());
            next.copyPosition(this);
            returned = next;
            level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount() + 1, () -> level.addFreshEntity(next)));
        }
    }

    private static Phoenix returned;

    private static List<Fortress> zoo(double radius) {
        return onServer(() -> {
            List<java.util.function.Function<ServerLevel, Fortress>> makers = List.of(Healer::new, SoftHealer::new, Hidden::new, Counting::new, Guarded::new, Constant::new,
                    Endless::new, Ghost::new, Phoenix::new);
            List<Fortress> list = new java.util.ArrayList<>();
            for (int i = 0; i < makers.size(); i++) {
                Fortress e = makers.get(i).apply(level());
                double a = Math.PI * 2 * i / makers.size();
                e.moveTo(STAGE.x + Math.cos(a) * radius, STAGE.y, STAGE.z + Math.sin(a) * radius, 0, 0);
                level().addFreshEntity(e);
                list.add(e);
            }
            return list;
        });
    }

    private static void gather(List<Fortress> zoo) {
        doServer(() -> {
            for (int i = 0; i < zoo.size(); i++) {
                zoo.get(i).teleportTo(STAGE.x + i - 4, STAGE.y, STAGE.z + 9);
            }
        });
    }

    private static String left(List<Fortress> zoo) {
        return onServer(() -> zoo.stream().map(e -> e.getClass().getSimpleName() + (e.isRemoved() ? " gone" : " " + account(e))).toList().toString());
    }

    private static float account(LivingEntity e) {
        try {
            java.lang.reflect.Method health = Class.forName("com.creepia.entity.Wounds").getDeclaredMethod("health", LivingEntity.class);
            health.setAccessible(true);
            return (float) health.invoke(null, e);
        } catch (ReflectiveOperationException x) {
            throw new RuntimeException(x);
        }
    }

    private static void forget(LivingEntity e) {
        try {
            java.lang.reflect.Method forget = Class.forName("com.creepia.entity.Wounds").getDeclaredMethod("forget", LivingEntity.class);
            forget.setAccessible(true);
            forget.invoke(null, e);
        } catch (ReflectiveOperationException x) {
            throw new RuntimeException(x);
        }
    }

    static void sgpierce() {
        stage();
        clear();
        SingularityCreepia she = singular(0, 0);
        List<Fortress> zoo = zoo(9);
        ticks(5);
        for (int i = 1; i <= 3; i++) {
            gather(zoo);
            act(she, CreepiaAction.NOVA, zoo.get(0));
            ticks(45);
            float goal = 100 - 30 * i;
            boolean exact = onServer(() -> zoo.stream().allMatch(e -> !e.isRemoved() && (e instanceof Endless || Math.abs(account(e) - goal) < 0.01)));
            check(exact, i + ". wave of 30 %: " + left(zoo));
            check(onServer(() -> zoo.stream().allMatch(e -> e instanceof Constant || e instanceof Endless || Math.abs(e.getHealth() - goal) < 0.01)), "and they have to admit it");
        }
        gather(zoo);
        act(she, CreepiaAction.NOVA, zoo.get(0));
        ticks(80);
        check(onServer(() -> zoo.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved)), "the 4th one kills all of them: " + left(zoo));
        check(returned != null && onServer(() -> level().getEntity(returned.getUUID()) == null), "whoever comes back is not let in");
        clear();
        SingularityCreepia her = singular(0, 0);
        List<Fortress> last = zoo(20);
        ticks(5);
        act(her, CreepiaAction.COLLAPSE, last.get(0));
        ticks(20 + 240 + 30);
        check(onServer(() -> last.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved)), "the ultimate at once: " + left(last));
    }

    static void pierceall() {
        stage();
        clear();
        bomber = spawn(0, 0, 0);
        List<Fortress> zoo = zoo(9);
        ticks(5);
        for (int i = 1; i <= 4; i++) {
            for (Fortress e : zoo) {
                toll(e, 30);
            }
            ticks(8);
            log(i + " times 30: " + left(zoo));
        }
        ticks(30);
        check(onServer(() -> zoo.stream().allMatch(e -> e.isRemoved() || e instanceof Endless)), "120 damage kill everybody with 100 health: " + left(zoo));
        LivingEntity plain = special(l -> new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, l));
        toll(plain, 40);
        ticks(10);
        doServer(() -> plain.heal(30));
        ticks(3);
        check(plain.getHealth() == 90, "who has no such tricks can be healed as always: " + plain.getHealth());
    }
}
