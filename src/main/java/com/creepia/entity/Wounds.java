package com.creepia.entity;

import com.creepia.Creepia;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = Creepia.MODID)
final class Wounds {
    private static final int OPEN = 600, OPEN_PLAYER = 200;
    private static final float RELIEF = 0.1F, MOST_RELIEF = 8;
    private static final int TRIAL = 3;
    private static final int REFUSAL = 10, SCENE = 400;
    private static final int PHASES = 2;
    private static final int WATCH_PLAYER = 100, GRAVE = 200;

    private static final class Wound {
        final LivingEntity victim;
        DamageSource source;
        double left;
        float before;
        float relief;
        long hit;
        boolean trial;
        boolean undoes;
        boolean opaque;

        Wound(LivingEntity victim) {
            this.victim = victim;
        }
    }

    private static final class Doomed {
        final LivingEntity victim;
        final DamageSource source;
        int ticks;

        Doomed(LivingEntity victim, DamageSource source) {
            this.victim = victim;
            this.source = source;
        }
    }

    private static final Map<LivingEntity, Wound> WOUNDS = new IdentityHashMap<>();
    private static final Map<LivingEntity, Doomed> DOOMED = new IdentityHashMap<>();
    private static final Map<LivingEntity, Integer> SPARED = new WeakHashMap<>();
    private static final Map<UUID, Long> GRAVES = new HashMap<>();

    private Wounds() {
    }

    static float tolerance(float health) {
        return Math.max(0.001F, Math.ulp(health) * 2);
    }

    static boolean isThere(LivingEntity e) {
        return !isGone(e) && !DOOMED.containsKey(e) && (e.isAlive() || !(e instanceof Player) && e.deathTime == 0 && !e.dead);
    }

    private static boolean isGone(LivingEntity e) {
        return e.isRemoved() || e.level() instanceof ServerLevel level && level.getEntity(e.getId()) != e;
    }

    static float full(LivingEntity e) {
        float max = e.getMaxHealth(), now = e.getHealth();
        max = Float.isNaN(now) ? max : Math.max(max, now);
        return Float.isNaN(max) || max <= 0 ? 20 : Math.min(max, Float.isInfinite(max) ? Integer.MAX_VALUE : max);
    }

    private static long now(LivingEntity e) {
        return e.level().getGameTime();
    }

    static float health(LivingEntity e) {
        float now = e.getHealth();
        if (!(now > 0) || Float.isInfinite(now)) {
            now = full(e);
        }
        Wound wound = WOUNDS.get(e);
        return wound == null || wound.trial ? now : (float) Math.min(now, wound.left);
    }

    static void cut(AbstractCreepia by, LivingEntity victim, DamageSource source, float amount) {
        if (!isThere(victim)) {
            return;
        }
        double left = (double) health(victim) - amount;
        victim.setLastHurtByMob(by);
        victim.getCombatTracker().recordDamage(source, amount);
        victim.level().broadcastDamageEvent(victim, source);
        victim.hurtTime = victim.hurtDuration = 10;
        hold(victim, source, left);
        Wound wound = WOUNDS.get(victim);
        if (wound != null && wound.opaque) {
            victim.invulnerableTime = 0;
            victim.hurt(source, amount);
        }
    }

    static void hold(LivingEntity victim, DamageSource source, double left) {
        if (!(left > 0)) {
            doom(victim, source);
            return;
        }
        Wound wound = WOUNDS.computeIfAbsent(victim, Wound::new);
        wound.source = source;
        wound.left = left;
        wound.trial = false;
        wound.hit = now(victim);
        press(wound);
    }

    static void observe(LivingEntity victim, DamageSource source, float before) {
        Wound wound = WOUNDS.get(victim);
        float left = victim.getHealth();
        if (wound == null) {
            wound = new Wound(victim);
            wound.trial = true;
            wound.before = before;
            WOUNDS.put(victim, wound);
        } else if (!wound.trial) {
            wound.left = Math.min(wound.left, left);
            wound.hit = now(victim);
            return;
        } else if (wound.hit < now(victim) && isUndone(wound, before)) {
            hold(victim, source, Math.min(left, wound.left - (before - left)));
            wound.undoes = true;
            return;
        }
        wound.source = source;
        wound.left = left;
        wound.hit = now(victim);
    }

    private static boolean isUndone(Wound wound, float health) {
        return health > wound.left + tolerance(health) && Math.abs(health - wound.before) <= tolerance(health);
    }

    static boolean spare(LivingEntity victim) {
        return SPARED.merge(victim, 1, Integer::sum) <= PHASES;
    }

    static void forget(LivingEntity victim) {
        WOUNDS.remove(victim);
    }

    private static boolean isAbove(LivingEntity victim, float goal) {
        float now = victim.getHealth();
        return Float.isNaN(now) || now > goal + tolerance(goal);
    }

    private static void press(Wound wound) {
        LivingEntity victim = wound.victim;
        float goal = (float) wound.left, before = victim.getHealth();
        if (!isAbove(victim, goal)) {
            return;
        }
        if (!wound.opaque) {
            force(victim, goal);
        }
        if (isAbove(victim, goal) && !(victim instanceof Player)) {
            wound.opaque = !Vault.write(victim, before, goal);
        }
    }

    private static void force(LivingEntity victim, float health) {
        victim.setHealth(health);
        if (isAbove(victim, health)) {
            victim.getEntityData().set(LivingEntity.DATA_HEALTH_ID, health);
        }
        if (isAbove(victim, health)) {
            Vault.writeRaw(victim, health);
        }
    }

    static void doom(LivingEntity victim, DamageSource source) {
        if (!isThere(victim)) {
            return;
        }
        WOUNDS.remove(victim);
        VoidGrip.release(victim);
        victim.getCombatTracker().recordDamage(source, Math.max(1, victim.getHealth()));
        Doomed doomed = new Doomed(victim, source);
        DOOMED.put(victim, doomed);
        slay(doomed);
    }

    private static void slay(Doomed doomed) {
        LivingEntity victim = doomed.victim;
        float before = victim.getHealth();
        force(victim, 0);
        if (doomed.ticks % 5 == 0 && isAbove(victim, 0) && !(victim instanceof Player)) {
            Vault.write(victim, before, 0);
        }
        victim.die(doomed.source);
        if (!victim.isDeadOrDying()) {
            victim.kill();
        }
    }

    private static boolean isOver(Doomed doomed) {
        LivingEntity victim = doomed.victim;
        doomed.ticks++;
        if (isGone(victim)) {
            return true;
        }
        if (victim instanceof Player) {
            if (!victim.isDeadOrDying()) {
                slay(doomed);
            }
            return doomed.ticks > WATCH_PLAYER;
        }
        boolean refuses = !victim.isDeadOrDying();
        if (refuses) {
            slay(doomed);
            refuses = !victim.isDeadOrDying() || doomed.ticks >= REFUSAL;
        }
        if (refuses && doomed.ticks >= REFUSAL || doomed.ticks >= SCENE) {
            banish(doomed);
            return true;
        }
        return false;
    }

    private static void banish(Doomed doomed) {
        LivingEntity victim = doomed.victim;
        if (!victim.dead && victim.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            victim.dead = true;
            victim.dropAllDeathLoot(doomed.source);
        }
        GRAVES.put(victim.getUUID(), now(victim) + GRAVE);
        victim.level().broadcastEntityEvent(victim, (byte) 60);
        victim.remove(Entity.RemovalReason.KILLED);
        if (!isGone(victim)) {
            victim.setRemoved(Entity.RemovalReason.KILLED);
        }
        if (!isGone(victim) && victim.level() instanceof ServerLevel level) {
            tear(level, victim.getId(), victim.getUUID(), victim);
            victim.removalReason = Entity.RemovalReason.KILLED;
        }
    }

    private static void tear(ServerLevel level, int id, UUID uuid, Object body) {
        ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.remove(id);
        if (tracked != null) {
            tracked.broadcastRemoved();
        }
        level.entityTickList.active.remove(id);
        PersistentEntitySectionManager<Entity> manager = level.entityManager;
        manager.visibleEntityStorage.byId.remove(id);
        manager.visibleEntityStorage.byUuid.remove(uuid);
        manager.knownUuids.remove(uuid);
        for (EntitySection<Entity> section : manager.sectionStorage.sections.values()) {
            section.storage.byClass.values().forEach(list -> list.remove(body));
        }
        level.navigatingMobs.removeIf(mob -> mob == body);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (Wound wound : List.copyOf(WOUNDS.values())) {
            if (isClosed(wound)) {
                WOUNDS.remove(wound.victim, wound);
            }
        }
        for (Doomed doomed : List.copyOf(DOOMED.values())) {
            if (isOver(doomed)) {
                DOOMED.remove(doomed.victim);
            }
        }
    }

    private static boolean isClosed(Wound wound) {
        LivingEntity victim = wound.victim;
        if (!isThere(victim)) {
            return true;
        }
        long age = now(victim) - wound.hit;
        float health = victim.getHealth();
        if (wound.trial) {
            if (!isUndone(wound, health)) {
                return age > TRIAL || age < 0;
            }
            wound.trial = false;
            wound.undoes = true;
        } else if (victim instanceof Player ? age > OPEN_PLAYER : !wound.undoes && !wound.opaque && age > OPEN) {
            return true;
        }
        boolean player = victim instanceof Player;
        wound.relief = wound.undoes && !player ? 0 : Math.min(MOST_RELIEF, wound.relief + RELIEF);
        if (!isAbove(victim, (float) wound.left)) {
            wound.left = health > 0 ? Math.min(wound.left, health) : wound.left;
        } else if (wound.opaque) {
            if (age % 10 == 0) {
                press(wound);
            }
        } else {
            if (health - wound.left <= wound.relief) {
                wound.relief -= (float) (health - wound.left);
                wound.left = health;
            } else {
                wound.undoes = true;
                wound.left += player ? wound.relief : 0;
                wound.relief = 0;
                press(wound);
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && !GRAVES.isEmpty()) {
            long now = event.getLevel().getGameTime();
            GRAVES.values().removeIf(until -> until < now);
            if (GRAVES.containsKey(event.getEntity().getUUID())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        WOUNDS.clear();
        DOOMED.clear();
        GRAVES.clear();
        SPARED.clear();
    }
}
