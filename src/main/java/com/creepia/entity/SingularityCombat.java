package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.Fx;
import com.creepia.fx.Tint;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static com.creepia.entity.CreepiaAction.*;

final class SingularityCombat extends CreepiaMoves<SingularityCreepia> {
    static final double SENSE = 48, SENSE_WALLS = 16;
    static final float DEVOUR_DAMAGE = 16777216;
    static final float PALM_SHARE = 0.1F, NOVA_SHARE = 0.3F, RIFT_SHARE = 0.5F, KICK_SHARE = 0.5F;
    static final double DEVOUR_RADIUS = 14, PALM_RADIUS = 7, NOVA_RADIUS = 32, RIFT_RADIUS = 5, KICK_RADIUS = 7;
    static final double END_RADIUS = 64, END_ENEMIES = 160;
    static final int BOUND = 200;
    private static final int FIRST_COLLAPSE = 300, COLLAPSE_REST = 1200;
    private static final double NEAR = 4, DRIFT = 0.13;

    private static final int PALM_DOWN = 29, PALM_BLAST = 34, NOVA_BLAST = 22, NOVA_WAVES = 12, GAZE = 6, KICKED = 8, WELL_OPENS = 18;
    private static final int RAISED = 20, GATE_OPENS = 64, WALK = 86, GONE = 158, BACK = RAISED + VoidEntity.SCENE_END + 4;
    private static final double GATE_AWAY = 4.2;

    private record Meal(LivingEntity victim, Vec3 from) {
    }

    private final Set<UUID> foes = new HashSet<>();
    private final List<Meal> meals = new ArrayList<>();
    private int devour = -1;
    private boolean again;
    @Nullable
    private LivingEntity held;
    private Vec3 flight = Vec3.ZERO;
    private int stuck;

    SingularityCombat(SingularityCreepia self) {
        super(self, Tint.VOID);
    }

    @Override
    void begin(CreepiaAction action) {
        if (held != null) {
            VoidGrip.release(held);
            held = null;
        }
        super.begin(action);
        if (action != IDLE) {
            self.setAsleep(false);
        }
        self.setNoGravity(!self.isAsleep());
        if (action == DEATH) {
            devour = -1;
            meals.clear();
        }
        if (action == COLLAPSE) {
            devour = -1;
            again = false;
            meals.clear();
            self.setTarget(null);
        }
        if (self.isAway()) {
            self.setInvisible(false);
        }
    }

    @Override
    int rest() {
        return 16 + random.nextInt(16);
    }

    @Override
    void beside() {
        if (self.isDeadOrDying()) {
            return;
        }
        if (self.isUntouchable()) {
            if (self.tickCount % 5 == 0) {
                vanish();
            }
            return;
        }
        if (self.tickCount % 5 == 0) {
            sense();
        }
        if (devour >= 0) {
            devouring();
        }
        if (self.action() == IDLE) {
            boolean sleep = self.getTarget() == null;
            if (sleep != self.isAsleep()) {
                self.setAsleep(sleep);
                self.setNoGravity(!sleep);
                pause = Math.max(pause, 20);
            }
            if (sleep) {
                Vec3 motion = self.getDeltaMovement();
                self.setDeltaMovement(0, Math.max(motion.y, -0.16), 0);
            }
        }
    }

    private boolean canHarm(Entity e) {
        return e instanceof LivingEntity living && Wounds.isThere(living) && e != self && !(e instanceof AbstractCreepia) && !(e instanceof ArmorStand)
                && EntitySelector.NO_SPECTATORS.test(e) && (!(e instanceof Player player) || !player.getAbilities().invulnerable || foes.contains(e.getUUID()));
    }

    boolean isEnemy(LivingEntity e) {
        return canHarm(e) && e.level() == self.level() && (foes.contains(e.getUUID()) || e instanceof Player && level().getDifficulty() != Difficulty.PEACEFUL
                || e instanceof Mob mob && mob.getTarget() == self);
    }

    private void sense() {
        foes.removeIf(id -> level().getEntity(id) instanceof LivingEntity e && e.isDeadOrDying());
        LivingEntity nearest = null, old = self.getTarget();
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(SENSE), this::isEnemy)) {
            double d = self.distanceTo(e);
            if (d < best && d < SENSE && (d < SENSE_WALLS || e == old || self.hasLineOfSight(e))) {
                best = d;
                nearest = e;
            }
        }
        if (nearest != old) {
            self.setTarget(nearest);
        }
    }

    private void vanish() {
        for (Mob mob : level().getEntitiesOfClass(Mob.class, AABB.ofSize(self.position(), SENSE * 2, SENSE * 2, SENSE * 2), mob -> mob.getTarget() == self)) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    @Override
    void approach(LivingEntity target) {
        double distance = self.distanceTo(target);
        if (distance > 20 || stuck > 50) {
            stuck = 0;
            appear(target, 5);
        }
        drift(target);
        facePrey(8);
        ready.putIfAbsent(COLLAPSE, self.level().getGameTime() + FIRST_COLLAPSE);
        if (--pause <= 0 && distance < 14 && devour < 0) {
            prey = target;
            begin(choose(distance));
        }
    }

    private void drift(LivingEntity target) {
        Vec3 out = self.position().subtract(target.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.01 ? forward().scale(-1) : out.normalize();
        Vec3 goal = target.position().add(out.yRot(0.25F).scale(NEAR + target.getBbWidth() / 2));
        Vec3 way = goal.subtract(self.position()).multiply(1, 0, 1);
        double far = way.length();
        Vec3 motion = far < 0.05 ? Vec3.ZERO : way.scale(Math.min(DRIFT, far * 0.08) / far);
        if (self.horizontalCollision) {
            motion = new Vec3(motion.x, 0.14, motion.z);
            stuck++;
        } else {
            stuck = Math.max(0, stuck - 1);
            motion = motion.add(0, rise(target.getY() + 0.7), 0);
        }
        self.setDeltaMovement(motion);
    }

    private double rise(double height) {
        double ground = surface(self.getX(), self.getY(), self.getZ(), 1, 4);
        double goal = (Double.isNaN(ground) ? height : Math.max(height, ground + 0.7)) + Math.sin(self.tickCount * 0.07) * 0.22;
        return Mth.clamp((goal - self.getY()) * 0.12, -DRIFT, DRIFT);
    }

    private void hang() {
        self.setDeltaMovement(0, rise(origin.y), 0);
    }

    private void appear(LivingEntity victim, double gap) {
        Vec3 front = Vec3.directionFromRotation(0, victim.getYHeadRot());
        gap += victim.getBbWidth() / 2;
        for (double g = gap; g > 0.8; g -= 1) {
            for (int angle : new int[]{0, 30, -30, 60, -60, 100, -100, 180}) {
                Vec3 spot = victim.position().add(front.yRot(angle * Mth.DEG_TO_RAD).scale(g)).add(0, 0.5, 0);
                if (isFree(spot)) {
                    blinkInto(spot);
                    face(victim.position());
                    return;
                }
            }
        }
        blinkInto(victim.position().add(0, 0.5, 0));
    }

    private CreepiaAction choose(double distance) {
        long now = self.level().getGameTime();
        if (ready.get(COLLAPSE) <= now) {
            ready.put(COLLAPSE, now + COLLAPSE_REST);
            return COLLAPSE;
        }
        Map<CreepiaAction, Integer> bag = new HashMap<>();
        bag.put(PALM, 30);
        bag.put(NOVA, 26);
        bag.put(KICK, 28);
        bag.put(RIFT, 16);
        return draw(bag, action -> switch (action) {
            case RIFT -> 500;
            case KICK, NOVA -> 120;
            default -> 0;
        }, PALM);
    }

    void struck(@Nullable Entity attacker) {
        if (attacker instanceof LivingEntity living && living != self && !(living instanceof AbstractCreepia)) {
            foes.add(living.getUUID());
            self.setLastHurtByMob(living);
        }
        if (self.isDeadOrDying() || self.isAway()) {
            return;
        }
        if (devour >= 0) {
            again = true;
        } else {
            devour = 0;
            self.showDevouring();
        }
    }

    private void devouring() {
        if (self.isAway()) {
            devour = -1;
            meals.clear();
            return;
        }
        devour++;
        Vec3 hole = self.hole();
        if (devour == SingularityCreepia.FLASH) {
            Vec3 eyes = self.position().add(0, 1.45, 0).add(forward().scale(0.45));
            show(CreepiaRegistry.GLOW, eyes, Vec3.ZERO, 1.6F, 0, 0, 8);
            Fx.sound(level(), eyes, CreepiaRegistry.GLINT.get(), 1.6F, 1.05F);
            Fx.cue(level(), hole, CreepiaRegistry.SWALLOW.get(), 1.8F, 1.38F);
            meals.clear();
            for (LivingEntity e : around(hole, DEVOUR_RADIUS, DEVOUR_RADIUS)) {
                if (canHarm(e) && e != held && !VoidGrip.holds(e)) {
                    e.stopRiding();
                    meals.add(new Meal(e, e.position()));
                }
            }
        } else if (devour > SingularityCreepia.FLASH && devour < SingularityCreepia.SPIT) {
            float k = Mth.clamp((devour - SingularityCreepia.FLASH) / (float) (SingularityCreepia.BITE - SingularityCreepia.FLASH), 0, 1);
            for (Meal meal : meals) {
                Vec3 centre = hole.subtract(0, meal.victim.getBbHeight() / 2, 0);
                if (devour >= SingularityCreepia.BITE) {
                    carry(meal.victim, centre);
                } else {
                    Vec3 way = meal.from.lerp(centre, k * k);
                    Vec3 side = forward().yRot(Mth.HALF_PI).scale(Mth.sin(k * Mth.PI) * (meal.victim.getId() % 2 == 0 ? 1.6 : -1.6));
                    drag(meal.victim, way.add(side));
                }
            }
            if (devour == SingularityCreepia.BITE && !meals.isEmpty()) {
                show(CreepiaRegistry.GLOW, hole, Vec3.ZERO, 9, 0, 0, 8);
                show(CreepiaRegistry.RING, hole.subtract(0, 1.8, 0), 9);
                Fx.sound(level(), hole, CreepiaRegistry.KICK.get(), 2, 0.75F);
                for (Meal meal : meals) {
                    VoidGrip.rend(self, meal.victim, DEVOUR_DAMAGE);
                }
            }
        } else if (devour == SingularityCreepia.SPIT) {
            for (Meal meal : meals) {
                spit(meal, hole);
            }
            if (!meals.isEmpty()) {
                burst(hole, 4);
            }
            meals.clear();
        } else if (devour >= SingularityCreepia.DEVOURED) {
            devour = -1;
            if (again) {
                again = false;
                struck(null);
            }
        }
    }

    private static void drag(LivingEntity victim, Vec3 to) {
        Vec3 way = to.subtract(victim.position());
        launch(victim, way.length() > 3 ? way.normalize().scale(3) : way);
        if (victim instanceof Mob mob && mob.isNoAi()) {
            victim.move(MoverType.SELF, way);
        }
    }

    private static void launch(LivingEntity victim, Vec3 motion) {
        victim.setDeltaMovement(motion);
        victim.setOnGround(false);
        victim.fallDistance = 0;
        if (victim instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        } else {
            victim.hurtMarked = true;
        }
    }

    private static void carry(LivingEntity victim, Vec3 to) {
        if (victim instanceof ServerPlayer player) {
            if (victim.distanceToSqr(to) > 0.04) {
                player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
            }
        } else {
            victim.moveTo(to.x, to.y, to.z, victim.getYRot(), victim.getXRot());
        }
        launch(victim, Vec3.ZERO);
    }

    private void spit(Meal meal, Vec3 hole) {
        LivingEntity victim = meal.victim;
        if (victim.isRemoved()) {
            return;
        }
        if (!level().noCollision(victim)) {
            carry(victim, meal.from);
        }
        Vec3 way = meal.from.subtract(hole).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? forward().scale(-1) : way.normalize();
        launch(victim, way.scale(1.5).add(0, 0.55, 0));
        for (int i = 0; i < 10; i++) {
            show(CreepiaRegistry.STREAK, hole, way.add(random.nextGaussian() * 0.25, 0.2 + random.nextGaussian() * 0.2, random.nextGaussian() * 0.25).scale(0.7), 0.8F, 0, 0, 10);
        }
    }

    @Override
    void perform(CreepiaAction action) {
        if (time == 1) {
            origin = self.position();
            held = prey;
        }
        if (action != COLLAPSE) {
            hang();
        }
        if (held == null || held.isRemoved()) {
            if (action != COLLAPSE && action != NOVA) {
                finish();
                return;
            }
        }
        switch (action) {
            case PALM -> palm();
            case NOVA -> nova();
            case RIFT -> rift();
            case KICK -> kick();
            case COLLAPSE -> collapse();
            default -> {
            }
        }
    }

    private void reap(Vec3 centre, double radius, double height, Consumer<LivingEntity> effect) {
        for (LivingEntity e : around(centre, radius, height)) {
            if (canHarm(e) && hit.add(e)) {
                effect.accept(e);
            }
        }
    }

    private void take(LivingEntity victim, float share) {
        VoidGrip.rend(self, victim, Wounds.full(victim) * share);
    }

    private void palm() {
        if (time == 1 && self.distanceTo(held) > 4) {
            appear(held, 2.2);
            origin = self.position();
        }
        if (time < PALM_DOWN - 4) {
            facePrey(12);
        }
        if (time == 7) {
            Fx.sound(level(), self.position(), CreepiaRegistry.PALM.get(), 2, 1);
        } else if (time == PALM_DOWN) {
            aim = onGround(self.position().add(forward().scale(Mth.clamp(self.distanceTo(held), 1.4, 3.5))));
            show(CreepiaRegistry.CRACK, aim, Vec3.ZERO, 6, self.getYRot(), 6, 22);
            show(CreepiaRegistry.GLOW, aim.add(0, 0.4, 0), Vec3.ZERO, 7, 0, 0, 12);
            show(CreepiaRegistry.RING, aim.add(0, 0.1, 0), Vec3.ZERO, 6, 0, 0, 10);
            for (int i = 0; i < 26; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * PALM_RADIUS * 0.8;
                show(CreepiaRegistry.STREAK, aim.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), new Vec3(0, 0.25 + random.nextDouble() * 0.3, 0), 0.9F, 0, 0, 12);
            }
            Fx.sound(level(), aim, CreepiaRegistry.SLAM.get(), 2.5F, 0.85F);
            Fx.sound(level(), aim, CreepiaRegistry.GLINT.get(), 2, 0.7F);
        } else if (time == PALM_BLAST) {
            Fx.sound(level(), aim, CreepiaRegistry.BIG_BLAST.get(), 3, 1.15F);
            burst(aim.add(0, 1, 0), 5);
            for (int i = 0; i < 9; i++) {
                double a = Math.PI * 2 * i / 9, r = PALM_RADIUS * 0.72;
                burst(onGround(aim.add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 0.8, 0), 2.6F);
            }
            breakBlocks(aim, 3);
            reap(aim, PALM_RADIUS, 6, e -> {
                take(e, PALM_SHARE);
                push(e, aim, 0.7, 0.6);
            });
        }
    }

    private void nova() {
        if (time < NOVA_BLAST - 2) {
            facePrey(6);
        }
        if (time == NOVA_BLAST - 18) {
            Fx.cue(level(), self.position(), CreepiaRegistry.SWALLOW.get(), 3, 1);
        }
        int k = time - NOVA_BLAST;
        if (k < 0) {
            Vec3 hole = self.hole();
            for (int i = 0; i < 6; i++) {
                Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(7);
                show(CreepiaRegistry.STREAK, hole.add(out), out.scale(-0.11), 0.7F, 0, 0, 8);
            }
        } else if (k < NOVA_WAVES) {
            if (k == 0) {
                aim = self.hole();
                burst(aim, 8);
                show(CreepiaRegistry.GLOW, aim, Vec3.ZERO, 18, 0, 0, 12);
                for (int i = 0; i < 3; i++) {
                    show(CreepiaRegistry.RING, aim.add(0, i * 0.8 - 1, 0), Vec3.ZERO, (float) NOVA_RADIUS - i * 4, 0, 0, NOVA_WAVES + 2 + i * 2);
                }
                Fx.sound(level(), aim, CreepiaRegistry.BIG_BLAST.get(), 5, 0.95F);
                breakBlocks(self.position(), 4);
            }
            double r = NOVA_RADIUS * (k + 1) / NOVA_WAVES;
            int n = 6 + k * 3 / 2;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + k * 0.4;
                burst(onGround(aim.add(Math.cos(a) * r, -1, Math.sin(a) * r)).add(0, 1, 0), 3.4F);
            }
            reap(aim, r, 10, e -> {
                take(e, NOVA_SHARE);
                push(e, aim, 1.7, 0.7);
            });
        }
    }

    private void rift() {
        LivingEntity victim = held;
        if (time == 1) {
            appear(victim, 2.2);
            origin = self.position();
        }
        if (victim.isDeadOrDying() && time < GAZE + VoidEntity.RIFT_BURST) {
            finish();
            return;
        }
        face(victim.position());
        self.getLookControl().setLookAt(victim, 60, 60);
        int age = time - GAZE;
        if (age == 0) {
            Vec3 eyes = self.position().add(0, 1.45, 0).add(forward().scale(0.5));
            show(CreepiaRegistry.GLOW, eyes, Vec3.ZERO, 3, 0, 0, 12);
            show(CreepiaRegistry.CROSS, eyes, Vec3.ZERO, 1.6F, self.getYRot(), 0, 10);
            Fx.sound(level(), eyes, CreepiaRegistry.GLINT.get(), 3, 1);
            if (!(victim instanceof Player)) {
                float yaw = self.getYRot() + 180;
                victim.setYRot(yaw);
                victim.setYHeadRot(yaw);
                victim.setYBodyRot(yaw);
            }
            Fx.sound(level(), victim.position(), CreepiaRegistry.LOCK.get(), 3, 0.9F);
            VoidGrip.seize(self, victim, BOUND);
            VoidEntity.open(level(), VoidEntity.Kind.RIFT, victim.position().add(0, victim.getBbHeight() * 0.55, 0), self.getYRot() + 180,
                    Mth.clamp(victim.getBbHeight() / 1.8F, 1, 3), victim);
        } else if (age == VoidEntity.RIFT_OPEN - 26) {
            Fx.sound(level(), victim.position(), CreepiaRegistry.RIFT.get(), 3, 1);
        } else if (age == VoidEntity.BLADE || age == VoidEntity.DRAWN - 20) {
            Fx.sound(level(), victim.position(), CreepiaRegistry.HURL.get(), 3, 0.65F);
        } else if (age == VoidEntity.STRUCK - 1) {
            Fx.sound(level(), victim.position(), CreepiaRegistry.BLADE.get(), 3, 0.95F);
            show(CreepiaRegistry.CROSS, victim.position().add(0, victim.getBbHeight() * 0.55, 0), Vec3.ZERO, 3, self.getYRot(), 30, 10);
        } else if (age == VoidEntity.RIFT_BURST) {
            aim = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
            burst(aim, 5.5F);
            show(CreepiaRegistry.RING, aim.subtract(0, 0.6, 0), 9);
            show(CreepiaRegistry.GLOW, aim, Vec3.ZERO, 8, 0, 0, 10);
            Fx.sound(level(), aim, CreepiaRegistry.BIG_BLAST.get(), 3, 1.1F);
            breakBlocks(victim.position(), 3);
            hit.add(victim);
            take(victim, RIFT_SHARE);
            reap(victim.position(), RIFT_RADIUS, 5, e -> {
                take(e, RIFT_SHARE);
                push(e, aim, 1, 0.6);
            });
        } else if (age >= BOUND) {
            VoidGrip.release(victim);
        }
    }

    private void kick() {
        LivingEntity victim = held;
        if (time == 1) {
            blinkBehind(victim);
            Vec3 lifted = self.position().add(0, 0.35, 0);
            if (isFree(lifted)) {
                self.setPos(lifted);
            }
            origin = self.position();
        }
        if (time < KICKED) {
            self.setDeltaMovement(Vec3.ZERO);
            face(victim.position());
        } else if (time == KICKED) {
            victim.stopRiding();
            flight = towards(victim).scale(1.7);
            launch(victim, flight.add(0, 0.42, 0));
            Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
            show(CreepiaRegistry.CROSS, at, Vec3.ZERO, 2.2F, self.getYRot(), 20, 8);
            show(CreepiaRegistry.RING, at.subtract(0, 0.5, 0), 4);
            burst(at, 1.6F);
            Fx.sound(level(), at, CreepiaRegistry.KICK.get(), 3, 1);
        } else if (time < WELL_OPENS) {
            if (victim instanceof Mob mob && mob.isNoAi()) {
                victim.move(MoverType.SELF, flight.add(0, 0.1, 0));
            }
            show(CreepiaRegistry.STREAK, victim.position().add(0, 0.9, 0), flight.scale(-0.2), 1.1F, 0, 0, 9);
        } else if (time == WELL_OPENS && !victim.isDeadOrDying()) {
            aim = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
            VoidGrip.seize(self, victim, VoidEntity.CRUSHED + 2);
            VoidEntity.open(level(), VoidEntity.Kind.WELL, aim, self.getYRot(), Mth.clamp(victim.getBbHeight() / 1.8F, 1, 4), victim);
            Fx.cue(level(), aim, CreepiaRegistry.SWALLOW.get(), 3, 1);
        } else if (time == WELL_OPENS + VoidEntity.CRUSHED) {
            VoidGrip.release(victim);
            hit.add(victim);
            take(victim, KICK_SHARE);
            push(victim, self.position(), 0.8, 0.8);
            burst(aim, 7);
            for (int i = 0; i < 12; i++) {
                Vec3 out = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()) * 0.7, random.nextGaussian()).normalize().scale(KICK_RADIUS * 0.7);
                burst(aim.add(out), 2.8F);
            }
            show(CreepiaRegistry.RING, onGround(aim).add(0, 0.2, 0), 12);
            show(CreepiaRegistry.GLOW, aim, Vec3.ZERO, 11, 0, 0, 12);
            Fx.sound(level(), aim, CreepiaRegistry.BIG_BLAST.get(), 5, 1);
            breakBlocks(aim, 5);
            reap(aim, KICK_RADIUS, 7, e -> {
                take(e, KICK_SHARE);
                push(e, aim, 1.4, 0.7);
            });
        }
    }

    private void collapse() {
        if (time == 1) {
            origin = onGround(self.position());
            if (held != null) {
                turn((float) (Mth.atan2(self.getZ() - held.getZ(), self.getX() - held.getX()) * Mth.RAD_TO_DEG) - 90);
            }
            self.setYHeadRot(self.getYRot());
        } else if (time == SingularityCreepia.LETS_GO) {
            Fx.sound(level(), self.hole(), CreepiaRegistry.WARP.get(), 4, 0.55F);
        }
        if (time < BACK) {
            self.setPos(origin.add(forward().scale(GATE_AWAY * Mth.clamp((time - WALK) / (double) (GONE - WALK), 0, 1))));
            self.setDeltaMovement(Vec3.ZERO);
        }
        int age = time - RAISED;
        if (age == 0) {
            aim = origin.add(0, VoidEntity.HEIGHT, 0);
            VoidEntity.open(level(), VoidEntity.Kind.COLLAPSE, aim, self.getYRot(), 1, self);
            Fx.cue(level(), aim, CreepiaRegistry.OMEN.get(), 9, 1);
        } else if (age > 0 && age < VoidEntity.TURN && age % 28 == 0) {
            Fx.sound(level(), aim, CreepiaRegistry.PULSE.get(), 7, 0.8F);
        }
        if (age == VoidEntity.TURN - 34) {
            Fx.cue(level(), aim, CreepiaRegistry.IMPLODE.get(), 8, 1);
        } else if (age == VoidEntity.TURN) {
            Fx.cue(level(), aim, CreepiaRegistry.WHITEHOLE.get(), 9, 1);
        }
        if (time == GATE_OPENS) {
            VoidEntity.open(level(), VoidEntity.Kind.GATE, origin.add(forward().scale(GATE_AWAY)).add(0, 1.15, 0), self.getYRot(), 1, null);
            Fx.sound(level(), self.position(), CreepiaRegistry.RIFT.get(), 2.5F, 1.2F);
        } else if (time == GONE) {
            self.setInvisible(true);
            Fx.sound(level(), self.position(), CreepiaRegistry.WARP.get(), 3, 0.7F);
        }
        if (age >= VoidEntity.BURST && age < VoidEntity.BURST + 16) {
            explosion(aim, origin, age - VoidEntity.BURST);
        }
        if (time == BACK) {
            self.setInvisible(false);
            self.setNoGravity(true);
            blinkInto(isFree(origin.add(0, 0.7, 0)) ? origin.add(0, 0.7, 0) : self.position());
        } else if (time > BACK) {
            hang();
        }
    }

    private void explosion(Vec3 hole, Vec3 ground, int k) {
        if (k == 0) {
            Fx.cue(level(), ground, CreepiaRegistry.CATACLYSM.get(), 14, 1);
            burst(hole, 12);
            for (int i = 0; i < 4; i++) {
                show(CreepiaRegistry.RING, ground.add(0, 0.4 + i, 0), Vec3.ZERO, 64 - i * 10, 0, 0, 22 + i * 4);
            }
            breakBlocks(ground, 11);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(ground, END_ENEMIES * 2, END_ENEMIES * 2, END_ENEMIES * 2), this::canHarm)) {
                if (e.distanceToSqr(ground) < END_RADIUS * END_RADIUS || isEnemy(e) || e == held) {
                    VoidGrip.doom(self, e);
                }
            }
        }
        double r = 2 + k * 3.4;
        int n = 3 + k * 3 / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + k * 0.7;
            burst(onGround(ground.add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 1.5, 0), 5.5F);
        }
    }

    @Override
    int deathBlast() {
        return SingularityCreepia.GRAVE + VoidEntity.GRAVE_BURST;
    }

    @Override
    int deathLength() {
        return 170;
    }

    @Override
    void death() {
        self.setDeltaMovement(Vec3.ZERO);
        int age = time - SingularityCreepia.GRAVE;
        if (time == 1) {
            self.setNoGravity(true);
            origin = onGround(self.position());
        }
        if (age == 0) {
            aim = self.hole();
            VoidEntity.open(level(), VoidEntity.Kind.GRAVE, aim, self.getYRot(), 1, self);
            Fx.cue(level(), aim, CreepiaRegistry.IMPLODE.get(), 4, 0.68F);
        } else if (age == 50) {
            self.setInvisible(true);
            show(CreepiaRegistry.GLOW, aim, Vec3.ZERO, 4, 0, 0, 8);
            Fx.sound(level(), aim, CreepiaRegistry.PULSE.get(), 5, 0.8F);
        } else if (age == VoidEntity.GRAVE_TURN) {
            Fx.cue(level(), aim, CreepiaRegistry.WHITEHOLE.get(), 7, 1.06F);
        } else if (age == VoidEntity.GRAVE_BURST) {
            self.dropExperience();
        }
        if (age >= VoidEntity.GRAVE_BURST && age < VoidEntity.GRAVE_BURST + 16) {
            explosion(aim, origin, age - VoidEntity.GRAVE_BURST);
        }
    }
}
