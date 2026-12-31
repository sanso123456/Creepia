package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.effect.BindEffect;
import com.creepia.entity.CreepiaEntity.Form;
import com.creepia.fx.Fx;
import com.creepia.fx.Tint;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import static com.creepia.entity.CreepiaAction.*;

final class CreepiaCombat extends CreepiaMoves<CreepiaEntity> {
    static final float BACKSTAB_DAMAGE = 15, AIR_CHASE_DAMAGE = 10, FAN_DAMAGE = 10, COUNTER_DAMAGE = 20, METEOR_DAMAGE = 5,
            X_DAMAGE = 15, SLASH_DAMAGE = 10, RISING_DAMAGE = 20, THROW_DAMAGE = 20, ULTIMATE_DAMAGE = 30, BURST_DAMAGE = 7;
    static final int METEORS = 50, BIND_TICKS = 60;
    static final double ULTIMATE_RADIUS = 20, COUNTER_RADIUS = 8, BURST_RADIUS = 3.5;
    private static final float LAST_RESORT = 0.25F;
    private static final float PARRY_CHANCE = 0.8F;

    private int rain;
    @Nullable
    private Entity striker;
    private boolean riposte;

    CreepiaCombat(CreepiaEntity self) {
        super(self, Tint.FIRE);
    }

    @Override
    void begin(CreepiaAction action) {
        super.begin(action);
        riposte = false;
        if (action == DOWNED || action == DEATH) {
            rain = 0;
        }
    }

    @Override
    int rest() {
        return self.form() == Form.FIRST ? 3 + random.nextInt(6) : self.isArmed() ? random.nextInt(4) : 2 + random.nextInt(4);
    }

    @Override
    void beside() {
        if (striker != null) {
            retort(towards(striker));
            striker = null;
        }
        if (rain > 0) {
            rain();
        }
    }

    @Override
    void perform(CreepiaAction action) {
        switch (action) {
            case BACKSTAB -> backstab();
            case AIR_CHASE -> airChase();
            case FAN -> fan();
            case COUNTER -> counter();
            case COUNTER_BLAST -> counterBlast();
            case METEOR -> meteor();
            case AWAKEN -> awaken();
            case X_BLAST -> xBlast();
            case WINK -> wink();
            case SWORD_CALL -> swordCall();
            case DASH -> dash();
            case SLASH -> slash();
            case RISING -> rising();
            case THROW -> throwSword();
            case ULTIMATE -> ultimate();
            default -> {
            }
        }
    }

    @Override
    void approach(LivingEntity target) {
        self.getLookControl().setLookAt(target, 30, 30);
        double distance = self.distanceTo(target);
        double near = self.isArmed() ? 3 : 6;
        if (distance > near && !self.getSensing().hasLineOfSight(target) || distance > near + 1) {
            if (self.tickCount % 5 == 0) {
                self.getNavigation().moveTo(target, distance > 14 ? 1.35 : 1);
            }
        } else {
            self.getNavigation().stop();
        }
        if (self.form() == Form.SECOND && !self.isArmed() && self.getHealth() <= self.getMaxHealth() / 2) {
            begin(SWORD_CALL);
        } else if (--pause <= 0) {
            prey = target;
            begin(choose(target, distance));
        }
    }

    private CreepiaAction choose(LivingEntity target, double d) {
        boolean first = self.form() == Form.FIRST, armed = self.isArmed(), close = Math.abs(target.getY() - self.getY()) < 4;
        Map<CreepiaAction, Integer> bag = new HashMap<>();
        bag.put(BACKSTAB, d > 24 ? 100 : first ? 34 : armed ? 8 : 14);
        if (d < 10 && close) {
            bag.put(FAN, first ? 30 : armed ? 6 : 12);
        }
        if (d < 9) {
            bag.put(COUNTER, first ? 14 : armed ? 4 : 7);
        }
        if (d < 24) {
            bag.put(METEOR, first ? 17 : armed ? 5 : 9);
        }
        if (!first) {
            if (d < 15 && close) {
                bag.put(X_BLAST, armed ? 12 : 46);
            }
            if (d < 3.5) {
                bag.put(WINK, armed ? 14 : 24);
            }
        }
        if (armed) {
            if (d < 26 && close) {
                bag.put(DASH, 34);
            }
            if (d < 15 && close) {
                bag.put(RISING, 18);
            }
            if (d < 24) {
                bag.put(THROW, 18);
            }
            if (d < 16) {
                bag.put(ULTIMATE, 14);
            }
        }
        if (armed && !unleashed && d < 16 && self.getHealth() <= self.getMaxHealth() * LAST_RESORT) {
            return ULTIMATE;
        }
        return draw(bag, action -> switch (action) {
            case COUNTER -> 400;
            case WINK -> 300;
            case METEOR -> 320;
            case ULTIMATE -> 620;
            default -> 0;
        }, BACKSTAB);
    }

    boolean deflect(DamageSource source) {
        switch (self.action()) {
            case AWAKEN, COUNTER_BLAST -> {
                return true;
            }
            case DOWNED -> {
                if (time >= DOWNED.length && source.getEntity() != null) {
                    dodge(source.getEntity());
                }
                return true;
            }
            case COUNTER -> {
                if (!riposte) {
                    riposte = true;
                    if (source.getEntity() instanceof LivingEntity attacker) {
                        prey = attacker;
                        self.setLastHurtByMob(attacker);
                    }
                    Fx.sound(level(), self.position(), CreepiaRegistry.CLANG.get(), 1.5F, 0.8F);
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    boolean parry(DamageSource source) {
        Entity from = source.getDirectEntity() == null ? source.getEntity() : source.getDirectEntity();
        if (from == null || !self.isArmed() || BindEffect.holdsBack(source) || random.nextFloat() >= PARRY_CHANCE) {
            return false;
        }
        Vec3 out = towards(from), at = self.position().add(0, 1.25, 0).add(out.scale(0.9));
        level().broadcastEntityEvent(self, CreepiaEntity.PARRY_EVENT);
        show(CreepiaRegistry.SLASH, self.position().add(0, 1.15, 0), Vec3.ZERO, 2.1F, (float) (Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG) - 90, 35 + random.nextInt(35), 6);
        show(CreepiaRegistry.GLOW, at, 1.3F);
        for (int i = 0; i < 9; i++) {
            Vec3 fly = out.scale(0.1).add(random.nextGaussian() * 0.12, 0.08 + random.nextDouble() * 0.16, random.nextGaussian() * 0.12);
            show(CreepiaRegistry.SPARK, at, fly, 0.06F, 0, 0, 10 + random.nextInt(6));
        }
        Fx.sound(level(), at, CreepiaRegistry.CLANG.get(), 1.5F, 1);
        if (source.getEntity() instanceof LivingEntity attacker) {
            self.setLastHurtByMob(attacker);
        }
        return true;
    }

    void struckBy(Entity attacker) {
        striker = attacker;
    }

    private void retort(Vec3 side) {
        Vec3 at = self.position().add(0, 0.9, 0);
        burst(at.add(side.scale(0.7)), 1.8F);
        show(CreepiaRegistry.RING, self.position().add(0, 0.15, 0), (float) BURST_RADIUS);
        for (LivingEntity e : around(at, BURST_RADIUS, 2.5)) {
            if (explodeAt(self, self, e, BURST_DAMAGE)) {
                push(e, at, 0.35, 0.2);
            }
        }
        breakBlocks(at, 1.3);
    }

    boolean isBetween() {
        return self.action() == DOWNED || self.action() == AWAKEN;
    }

    void lastStand() {
        if (self.action() != ULTIMATE && self.action() != SWORD_CALL) {
            begin(self.isArmed() ? ULTIMATE : SWORD_CALL);
        }
        if (self.action() == SWORD_CALL) {
            forced = ULTIMATE;
        }
    }

    void roused() {
        if (self.action() != DOWNED || time < DOWNED.length) {
            return;
        }
        Entity attacker = self.getLastHurtByMob() != null ? self.getLastHurtByMob() : prey;
        if (attacker == null || attacker.isRemoved() || attacker.level() != level()) {
            attacker = level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(32), m -> m.getTarget() == self).stream().min(Comparator.comparingDouble(self::distanceToSqr)).orElse(null);
        }
        if (attacker != null) {
            dodge(attacker);
        } else {
            begin(AWAKEN);
        }
    }

    private void dodge(Entity attacker) {
        Vec3 away = self.position().subtract(attacker.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, attacker.getYRot()) : away.normalize();
        begin(AWAKEN);
        for (int angle : new int[]{75, -75, 45, -45, 110, -110, 0, 150, -150, 180}) {
            if (blinkTo(attacker.position().add(away.yRot(angle * Mth.DEG_TO_RAD).scale(7)), attacker.getY(), false)) {
                break;
            }
        }
        prey = null;
        if (attacker instanceof LivingEntity living) {
            prey = living;
            self.setLastHurtByMob(living);
        }
        face(attacker.position());
    }

    private void backstab() {
        if (time < 8) {
            facePrey(20);
        } else if (time == 8) {
            if (prey == null) {
                finish();
                return;
            }
            blinkBehind(prey);
        } else if (time < 14) {
            facePrey(12);
        } else if (time == 18) {
            boolean caught = blast(self.position().add(0, 0.9, 0), 4, BACKSTAB_DAMAGE, 1.1, 0.95);
            breakBlocks(self.position(), 2.5);
            if (caught && prey != null && hit.contains(prey) && prey.isAlive() && random.nextInt(4) == 0) {
                forced = AIR_CHASE;
            }
        } else if (time == 23 && forced == AIR_CHASE) {
            begin(AIR_CHASE);
        }
    }

    private void airChase() {
        if (prey == null || !prey.isAlive() && time < 10) {
            finish();
            return;
        }
        if (time < 10) {
            self.setNoGravity(true);
            Vec3 side = self.position().subtract(prey.position()).multiply(1, 0, 1);
            side = side.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 want = prey.position().add(side.scale(prey.getBbWidth() / 2 + 1)).add(0, 0.2, 0);
            if (time == 1) {
                blinkInto(want);
            } else if (level().noCollision(self, self.getBoundingBox().move(want.subtract(self.position())))) {
                self.setPos(want.x, want.y, want.z);
            }
            face(prey.position());
        } else if (time == 10) {
            Vec3 at = self.position().add(0, 0.9, 0);
            blast(at, 3.5, AIR_CHASE_DAMAGE, 0.7, -0.9);
            self.setNoGravity(false);
        }
    }

    private void fan() {
        if (time < 12) {
            facePrey(18);
        } else if (time == 13) {
            origin = self.position();
            aim = forward();
        } else if (time >= 14 && time <= 20 && (time - 14) % 3 == 0) {
            int ring = (time - 14) / 3;
            double r = 2.8 + ring * 3, half = 40;
            for (int i = 0; i < 3 + ring * 2; i++) {
                double angle = -half + 2 * half * i / (2 + ring * 2);
                Vec3 at = onGround(origin.add(aim.yRot((float) (angle * Mth.DEG_TO_RAD)).scale(r)));
                burst(at.add(0, 0.6, 0), 1.5F + ring * 0.25F);
                breakBlocks(at, 1.6);
            }
            strike(origin, r + 1.8, 3.5, FAN_DAMAGE, 0.8, 0.35, e -> {
                Vec3 to = e.position().subtract(origin).multiply(1, 0, 1);
                return to.length() - e.getBbWidth() / 2 < 1.5 || to.normalize().dot(aim) > Math.cos((half + 8) * Mth.DEG_TO_RAD);
            });
        }
    }

    private void counter() {
        facePrey(6);
        if (time == 4) {
            Fx.sound(level(), self.position(), CreepiaRegistry.PALM.get(), 1.4F, 1.2F);
        } else if (riposte) {
            Vec3 at = prey == null ? self.position() : prey.position();
            begin(COUNTER_BLAST);
            if (at.distanceTo(self.position()) > COUNTER_RADIUS - 2 && at.distanceTo(self.position()) < 64) {
                Vec3 dir = self.position().subtract(at).multiply(1, 0, 1).normalize();
                if (!blinkTo(at.add(dir.scale(2.5)), at.y, true)) {
                    blinkInto(at);
                }
            }
            face(at);
        } else if (time % 10 == 0) {
            Fx.sound(level(), self.position(), CreepiaRegistry.PULSE.get(), 1.2F, 1.4F);
        }
    }

    private void counterBlast() {
        if (time == 1) {
            Fx.sound(level(), self.position(), SoundEvents.CREEPER_PRIMED, 1.5F, 1.6F);
        } else if (time == 5) {
            Vec3 at = self.position().add(0, 0.8, 0);
            blast(at, COUNTER_RADIUS, COUNTER_DAMAGE, 1.5, 0.7);
            show(CreepiaRegistry.RING, self.position().add(0, 0.15, 0), 12);
            Fx.sound(level(), at, CreepiaRegistry.BIG_BLAST.get(), 3, 1.25F);
            breakBlocks(self.position(), 5);
        }
    }

    private void meteor() {
        if (time < 12) {
            facePrey(15);
        } else if (time == 12) {
            origin = self.position();
            Fx.sound(level(), origin, CreepiaRegistry.THUNDER.get(), 2, 1.1F);
            show(CreepiaRegistry.STREAK, origin.add(0, 2.4, 0), new Vec3(0, 1.6, 0), 3, 0, 0, 16);
        } else if (time == 14) {
            rain = 1;
        }
    }

    private void rain() {
        Vec3 centre = prey == null || !prey.isAlive() ? self.position() : prey.position();
        for (int i = (rain - 1) * METEORS / 75; i < rain * METEORS / 75; i++) {
            double spread = i % 5 == 0 ? 1.5 : 11, r = spread * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Math.PI * 2;
            Vec3 at = onGround(centre.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            Vec3 from = at.add(random.nextGaussian() * 3, 26, random.nextGaussian() * 3);
            BlockHitResult roof = level().clip(new ClipContext(at.add(0, 0.5, 0), from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
            if (roof.getType() != HitResult.Type.MISS) {
                from = roof.getLocation().add(at.subtract(from).normalize().scale(0.8));
            }
            level().addFreshEntity(new CreepiaMeteor(self, from, at));
        }
        rain = rain < 75 ? rain + 1 : 0;
    }

    private void awaken() {
        if (prey != null && time < 60) {
            facePrey(10);
        }
        Vec3 feet = self.position();
        if (time == 38) {
            self.setForm(Form.SECOND);
            self.setHealth(self.getMaxHealth());
            Fx.sound(level(), feet, SoundEvents.ARMOR_EQUIP_LEATHER, 1.5F, 0.9F);
        } else if (time == 54) {
            show(CreepiaRegistry.RING, feet.add(0, 0.2, 0), 9);
            show(CreepiaRegistry.GLOW, feet.add(0, 1, 0), 5);
            Fx.sound(level(), feet, CreepiaRegistry.AWAKEN.get(), 2.5F, 1);
            for (LivingEntity e : around(feet, 9, 5)) {
                push(e, feet, 1.4, 0.5);
            }
        } else if (time < 54 && time % 6 == 0) {
            Fx.sound(level(), feet, SoundEvents.PHANTOM_FLAP, 1.3F, 0.7F + time / 90F);
        }
    }

    private void xBlast() {
        final double length = 8.5;
        if (time < 14) {
            facePrey(16);
            if (time == 1) {
                Fx.sound(level(), self.position(), SoundEvents.CREEPER_PRIMED, 1.4F, 1.3F);
            }
        } else if (time == 14) {
            aim = forward();
            origin = self.position().add(aim.scale(prey == null ? 7.5 : Mth.clamp(self.distanceTo(prey), 4, 7.5)));
        } else if (time >= 16 && time <= 22 && time % 2 == 0) {
            int k = (time - 16) / 2;
            if (k == 0) {
                show(CreepiaRegistry.CROSS, self.position().add(aim.scale(2)).add(0, 1.6, 0), aim.scale(0.45), 6.5F, self.getYRot(), 0, 12);
                Fx.sound(level(), self.position(), CreepiaRegistry.BIG_BLAST.get(), 2.5F, 1.4F);
            }
            for (int arm = 0; arm < 4; arm++) {
                if (k == 0 && arm > 0) {
                    break;
                }
                Vec3 at = onGround(origin.add(aim.yRot((45 + 90 * arm) * Mth.DEG_TO_RAD).scale(k * 2.7)));
                burst(at.add(0, 0.8, 0), 2.2F);
                breakBlocks(at, 2);
            }
            double reach = k * 2.7 + 1.6;
            strike(origin, Math.min(reach, length) + 0.5, 4.5, X_DAMAGE, 0.35, 0.3, e -> {
                Vec3 to = e.position().subtract(origin).multiply(1, 0, 1);
                double x = Math.abs(to.dot(aim.yRot(Mth.HALF_PI / 2))), z = Math.abs(to.dot(aim.yRot(-Mth.HALF_PI / 2)));
                return Math.min(x, z) < 1.7 + e.getBbWidth() / 2;
            });
        } else if (time == 30) {
            show(CreepiaRegistry.CRACK, onGround(origin), Vec3.ZERO, (float) length, self.getYRot(), 12, 8);
        } else if (time == 35) {
            hit.clear();
            for (int i = 0; i < 13; i++) {
                double r = i == 0 ? 0 : i < 5 ? 3.2 : 6.6, a = i * (i < 5 ? 90 : 45) * Mth.DEG_TO_RAD;
                burst(onGround(origin.add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 1, 0), i == 0 ? 4 : 3);
            }
            show(CreepiaRegistry.RING, onGround(origin).add(0, 0.2, 0), 14);
            Fx.sound(level(), origin, CreepiaRegistry.BIG_BLAST.get(), 4, 1);
            strike(origin, length, 5, X_DAMAGE, 1.1, 0.7, e -> true);
            breakBlocks(origin, 6);
        }
    }

    private void wink() {
        facePrey(25);
        if (time == 8 && prey != null) {
            Vec3 eye = self.getEyePosition().add(forward().scale(0.4));
            Vec3 way = prey.getEyePosition().subtract(eye);
            for (int i = 0; i < 3; i++) {
                show(CreepiaRegistry.HEART, eye.add(0, i * 0.12, 0), way.scale(1 / (6.0 + i * 2)), 0.22F - i * 0.03F, 0, 0, 7 + i * 2);
            }
            Fx.sound(level(), eye, CreepiaRegistry.GLINT.get(), 2, 1.15F);
        } else if (time == 10 && prey != null && prey.isAlive() && self.distanceTo(prey) < 5 && self.getSensing().hasLineOfSight(prey)) {
            prey.addEffect(new MobEffectInstance(CreepiaRegistry.BIND.get(), BIND_TICKS, 0, false, false, true), self);
            Fx.sound(level(), prey.position(), CreepiaRegistry.LOCK.get(), 1.5F, 0.7F);
            show(CreepiaRegistry.GLOW, prey.position().add(0, prey.getBbHeight() / 2, 0), 2);
            forced = X_BLAST;
        }
    }

    private void swordCall() {
        facePrey(8);
        Vec3 spot = self.position().add(forward().scale(0.65));
        if (time == 6) {
            Fx.sound(level(), self.position(), CreepiaRegistry.THUNDER.get(), 2, 1.2F);
            show(CreepiaRegistry.STREAK, spot.add(0, 8, 0), new Vec3(0, 0.6, 0), 10, 0, 0, 14);
        } else if (time == 20) {
            burst(spot.add(0, 0.3, 0), 2.4F);
            show(CreepiaRegistry.RING, spot.add(0, 0.15, 0), 7);
            show(CreepiaRegistry.CRACK, spot, Vec3.ZERO, 3.5F, self.getYRot(), 7, 40);
            Fx.sound(level(), spot, CreepiaRegistry.SLAM.get(), 1.8F, 1);
            for (LivingEntity e : around(self.position(), 5, 4)) {
                push(e, self.position(), 1, 0.4);
            }
        } else if (time == 34) {
            self.setArmed();
            Fx.sound(level(), spot, CreepiaRegistry.HURL.get(), 1.5F, 0.8F);
        } else if (time == 41) {
            show(CreepiaRegistry.GLOW, self.position().add(0, 3.4, 0), 3);
            Fx.sound(level(), spot, CreepiaRegistry.HURL.get(), 1, 1.4F);
        } else if (time == 53) {
            show(CreepiaRegistry.SLASH, self.position().add(0, 1.1, 0), Vec3.ZERO, 3, self.getYRot(), 35, 7);
            Fx.sound(level(), spot, CreepiaRegistry.CUT.get(), 1.5F, 0.7F);
        }
    }

    private void dash() {
        if (prey == null) {
            finish();
            return;
        }
        Vec3 to = prey.position().subtract(self.position());
        double flat = to.horizontalDistance();
        facePrey(time < 3 ? 90 : 30);
        if (time == 1) {
            burst(self.position().subtract(forward().scale(0.8)).add(0, 0.4, 0), 1.6F);
        }
        if (flat < 2.2 + prey.getBbWidth() / 2 || time >= DASH.length) {
            begin(SLASH);
            return;
        }
        Vec3 run = forward().scale(Math.min(0.85, flat));
        self.setDeltaMovement(run.x, self.horizontalCollision && self.onGround() ? 0.42 : self.getDeltaMovement().y, run.z);
        if (time % 3 == 0) {
            burst(self.position().add(0, 0.3, 0), 1.1F);
        }
    }

    private void slash() {
        if (time < 5) {
            facePrey(30);
            if (time < 4) {
                Vec3 run = forward().scale(0.35);
                self.setDeltaMovement(run.x, self.getDeltaMovement().y, run.z);
            }
        } else if (time == 5) {
            Vec3 look = forward(), at = self.position();
            show(CreepiaRegistry.SLASH, at.add(0, 1.1, 0), Vec3.ZERO, 3.8F, self.getYRot(), -18, 7);
            Fx.sound(level(), at, CreepiaRegistry.CUT.get(), 1.6F, 0.8F);
            for (int i = -1; i <= 1; i++) {
                burst(at.add(look.yRot(i * 0.8F).scale(2.7)).add(0, 0.8, 0), 1.5F);
            }
            strike(at, 4.2, 3, SLASH_DAMAGE, 0.8, 0.3, e -> {
                Vec3 to = e.position().subtract(at).multiply(1, 0, 1);
                return to.length() < 1.5 || to.normalize().dot(look) > 0.1;
            });
            breakBlocks(at.add(look.scale(2.5)), 1.8);
        }
    }

    private void rising() {
        if (time < 15) {
            facePrey(time < 10 ? 14 : 5);
        } else if (time == 15) {
            aim = forward();
            origin = self.position();
        } else if (time == 17) {
            show(CreepiaRegistry.SLASH, origin.add(0, 1.2, 0), Vec3.ZERO, 4, self.getYRot(), 88, 7);
            show(CreepiaRegistry.CRACK, onGround(origin.add(aim)), Vec3.ZERO, 14, self.getYRot(), 1, 46);
            Fx.sound(level(), origin, CreepiaRegistry.CUT.get(), 2, 0.55F);
            Fx.sound(level(), origin, CreepiaRegistry.BIG_BLAST.get(), 2.5F, 1.2F);
        }
        if (time >= 17 && time < 27) {
            double r = 1.5 + (time - 17) * 1.4;
            Vec3 at = onGround(origin.add(aim.scale(r)));
            burst(at.add(0, 0.5, 0), 1.7F + (time - 17) * 0.09F);
            breakBlocks(at, 1.7);
            strike(at, 2.1, 3.5, RISING_DAMAGE, 0.25, 1, e -> true);
        }
    }

    private void throwSword() {
        if (time < 10) {
            facePrey(18);
        } else if (time == 11) {
            Vec3 from = self.position().add(0, 1.3, 0).add(forward().scale(0.8));
            Vec3 at = prey == null ? from.add(forward().scale(12)) : prey.position().add(0, prey.getBbHeight() * 0.5, 0);
            level().addFreshEntity(new ThrownCreepiaSword(self, from, at));
            Fx.sound(level(), from, CreepiaRegistry.HURL.get(), 1.8F, 0.9F);
        }
    }

    void catchSword() {
        if (self.isAlive() && self.action() == THROW) {
            begin(CATCH);
            Fx.sound(level(), self.position(), CreepiaRegistry.HURL.get(), 1.5F, 1);
        }
    }

    private void ultimate() {
        self.setNoGravity(time < 168);
        if (time < 168) {
            double rise = time < 6 ? 0 : time < 30 ? 0.1 : 0;
            self.setDeltaMovement(0, rise, 0);
        }
        if (time == 24) {
            Fx.sound(level(), self.position(), CreepiaRegistry.BREATH.get(), 3, 1);
        } else if (time == 50) {
            show(CreepiaRegistry.GLOW, self.getEyePosition(), 3);
            Fx.sound(level(), self.position(), CreepiaRegistry.GLINT.get(), 2, 0.9F);
        }
        if (time < 55) {
            facePrey(5);
        }
        if (time >= 54 && time < 82 && time % 3 != 1) {
            Vec3 at = self.position().add(random.nextGaussian() * 0.8, 1 + random.nextGaussian() * 0.6, random.nextGaussian() * 0.8);
            show(CreepiaRegistry.SLASH, at, Vec3.ZERO, 3.5F + random.nextFloat() * 3, random.nextFloat() * 360, random.nextFloat() * 180, 8);
            Fx.sound(level(), at, CreepiaRegistry.CUT.get(), 1.6F, 0.8F + random.nextFloat() * 0.7F);
        }
        if (time == 81) {
            origin = onGround(self.position());
            show(CreepiaRegistry.CRACK, origin, Vec3.ZERO, (float) ULTIMATE_RADIUS, self.getYRot(), 14, 66);
            Fx.cue(level(), origin, CreepiaRegistry.CHARGE.get(), 4, 1);
        } else if (time == 139) {
            Fx.sound(level(), self.position(), CreepiaRegistry.SNAP.get(), 4, 1);
        } else if (time >= 141 && time < 149) {
            int k = time - 141;
            double r = k * 2.7;
            int n = k == 0 ? 1 : 6 + k * 2;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + k * 0.4;
                burst(onGround(origin.add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 1, 0), k == 0 ? 6 : 3 + k * 0.2F);
            }
            if (k == 0) {
                show(CreepiaRegistry.RING, origin.add(0, 0.3, 0), Vec3.ZERO, 30, 0, 0, 18);
                show(CreepiaRegistry.GLOW, origin.add(0, 2, 0), Vec3.ZERO, 22, 0, 0, 12);
                Fx.sound(level(), origin, CreepiaRegistry.BIG_BLAST.get(), 8, 0.8F);
                breakBlocks(origin, 9);
            }
            strike(origin, Math.min(ULTIMATE_RADIUS, r + 2.7), 9, ULTIMATE_DAMAGE, 1.6, 0.9, e -> true);
            unleashed = time == 148 || unleashed;
        }
    }
}
