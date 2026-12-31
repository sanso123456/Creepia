package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.effect.BindEffect;
import com.creepia.fx.Fx;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static com.creepia.entity.CreepiaAction.*;

final class ElectrifiedCombat extends CreepiaMoves<ElectrifiedCreepia> {
    static final float CUT_DAMAGE = 25, LINE_DAMAGE = 35, WAVE_DAMAGE = 15, EXECUTION_DAMAGE = 15, OVERLOAD_DAMAGE = 1000, SWARM_DAMAGE = 15;
    static final int CUTS = 30, LINES = 50, EXECUTION_CUTS = 100, JUDGEMENTS = 200, SWARM = 50;
    private static final float EVASION = 0.99F;
    static final double SWARM_SPREAD = 2.8, SWARM_RADIUS = 1.5, CUT_REACH = 9, LINE_LENGTH = 24, LINE_RADIUS = 1.6, WAVE_RADIUS = 1.7, OVERLOAD_RADIUS = 14;
    private static final int FIRST_OVERLOAD = 200, OVERLOAD_REST = 900;

    private record Line(Vec3 from, Vec3 way) {
    }

    private final Deque<Line> lines = new ArrayDeque<>();
    private final Set<UUID> foes = new HashSet<>();
    private boolean evaded, answers;
    @Nullable
    private Entity striker;
    @Nullable
    private LivingEntity held;
    private Vec3 cell = Vec3.ZERO;
    private double floor;

    ElectrifiedCombat(ElectrifiedCreepia self) {
        super(self, true);
    }

    @Override
    void begin(CreepiaAction action) {
        super.begin(action);
        lines.clear();
        held = null;
        if (action == DEATH) {
            evaded = answers = false;
        }
        self.refreshBossBar();
    }

    @Override
    int rest() {
        return random.nextInt(4);
    }

    @Override
    void beside() {
        if (evaded) {
            evaded = false;
            vanish();
            striker = null;
        }
    }

    @Override
    void perform(CreepiaAction action) {
        switch (action) {
            case FLURRY -> flurry();
            case GREAT_SWORD -> greatSword();
            case GROUND_WAVE -> groundWave();
            case EXECUTION -> execution();
            case OVERLOAD -> overload();
            default -> {
            }
        }
    }

    @Override
    void approach(LivingEntity target) {
        self.getLookControl().setLookAt(target, 60, 60);
        double distance = self.distanceTo(target);
        if (distance > 14 && self.tickCount % 10 == 0) {
            appear(target.position(), 4, 7, true);
            face(target.position());
        } else if (distance > 4 && self.tickCount % 5 == 0) {
            self.getNavigation().moveTo(target, 1.2);
        } else if (distance <= 4) {
            self.getNavigation().stop();
        }
        ready.putIfAbsent(OVERLOAD, self.level().getGameTime() + FIRST_OVERLOAD);
        if (--pause <= 0) {
            prey = target;
            begin(choose(target, distance));
        }
    }

    private CreepiaAction choose(LivingEntity target, double d) {
        long now = self.level().getGameTime();
        if (ready.get(OVERLOAD) <= now) {
            ready.put(OVERLOAD, now + OVERLOAD_REST);
            return OVERLOAD;
        }
        Map<CreepiaAction, Integer> bag = new HashMap<>();
        bag.put(EXECUTION, 24);
        bag.put(FLURRY, 30);
        bag.put(GREAT_SWORD, 26);
        if (Math.abs(target.getY() - self.getY()) < 5 && d < 24) {
            bag.put(GROUND_WAVE, 26);
        }
        return draw(bag, action -> switch (action) {
            case EXECUTION -> 180;
            case GREAT_SWORD -> 260;
            default -> 0;
        }, FLURRY);
    }

    void lastStand() {
        if (self.action() != OVERLOAD) {
            begin(OVERLOAD);
        }
    }

    boolean evade(@Nullable Entity attacker, boolean answer) {
        if (attacker instanceof LivingEntity living && !(living instanceof AbstractCreepia)) {
            foes.add(living.getUUID());
            self.setLastHurtByMob(living);
        }
        if (self.action() == OVERLOAD) {
            return true;
        }
        if (random.nextFloat() >= EVASION) {
            return false;
        }
        evaded = true;
        answers |= answer;
        if (attacker != null) {
            striker = attacker;
        }
        return true;
    }

    private void vanish() {
        Vec3 left = self.position();
        Entity centre = held != null ? held : prey != null && prey.isAlive() ? prey : self.getTarget() != null ? self.getTarget() : striker;
        boolean done = false;
        if (self.action() == EXECUTION && held != null) {
            double gap = held.getBbWidth() / 2 + 1.1;
            done = appear(held.position(), gap, gap + 0.4, true);
        } else if (self.action() == GREAT_SWORD && time < 128) {
            Vec3 middle = centre == null ? left : centre.position();
            for (int i = 0; i < 14 && !done; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 5;
                Vec3 spot = new Vec3(middle.x + Math.cos(a) * r, left.y, middle.z + Math.sin(a) * r);
                if (done = isFree(spot)) {
                    blinkInto(spot);
                }
            }
        } else if (centre != null) {
            done = appear(centre.position(), 3 + centre.getBbWidth() / 2, 6 + centre.getBbWidth() / 2, false);
        }
        if (!done) {
            appear(left, 3, 6, false);
        }
        if (centre != null) {
            face(centre.position());
        }
        Vec3 way = self.position().subtract(left);
        if (way.lengthSqr() > 1) {
            show(CreepiaRegistry.BOLT, left.add(0, 1, 0), way, 0.45F, 0.12F, 0, 7);
        }
        if (answers) {
            answers = false;
            swarm(left.add(0, 0.9, 0));
        }
    }

    private void swarm(Vec3 centre) {
        List<Vec3> points = new ArrayList<>(SWARM);
        for (int i = 0; i < SWARM; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize().scale(SWARM_SPREAD * Math.cbrt(random.nextDouble()));
            Vec3 at = centre.add(out.x, Math.max(-0.7, out.y), out.z);
            points.add(at);
            show(CreepiaRegistry.BLAST, at, 1.15F);
        }
        show(CreepiaRegistry.RING, centre.subtract(0, 0.75, 0), (float) (SWARM_SPREAD + SWARM_RADIUS));
        Fx.sound(level(), centre, CreepiaRegistry.ZAP.get(), 1.8F, 1);
        Fx.sound(level(), centre, SoundEvents.GENERIC_EXPLODE, 1.6F, 1.25F);
        Fx.sound(level(), centre, SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR, 1.6F, 1.4F);
        each(around(centre, SWARM_SPREAD + SWARM_RADIUS, 5), points, SWARM_RADIUS, SWARM_DAMAGE, e -> push(e, centre, 0.5, 0.3));
        breakBlocks(centre, 2);
    }

    private void flurry() {
        if (time == 1 && prey != null && self.distanceTo(prey) > 6) {
            appear(prey.position(), 3.5 + prey.getBbWidth() / 2, 4.5 + prey.getBbWidth() / 2, true);
        }
        facePrey(time < 14 ? 40 : time < 44 ? 14 : 0);
        Vec3 look = forward(), at = self.position();
        if (time == 9) {
            show(CreepiaRegistry.GLOW, at.add(look.scale(0.7)).add(0, 1.3, 0), 1.8F);
            Fx.sound(level(), at, SoundEvents.TRIDENT_RIPTIDE_1, 1.2F, 1.7F);
            Fx.sound(level(), at, CreepiaRegistry.ZAP.get(), 1.4F, 1.3F);
        }
        int cut = time - 14;
        if (cut < 0 || cut >= CUTS) {
            return;
        }
        if (prey != null && self.distanceTo(prey) > 2.6 + prey.getBbWidth() / 2) {
            self.setDeltaMovement(look.x * 0.22, self.getDeltaMovement().y, look.z * 0.22);
        }
        float yaw = self.getYRot();
        float roll = (cut % 2 == 0 ? 42 : 138) + (random.nextFloat() - 0.5F) * 50;
        show(CreepiaRegistry.SLASH, at.add(look.scale(0.3)).add(0, 1.2, 0), look.scale(0.1), 2.6F + random.nextFloat(), yaw + (random.nextFloat() - 0.5F) * 24, roll, 5);
        Vec3 ahead = look.yRot((random.nextFloat() - 0.5F) * 1.1F);
        show(CreepiaRegistry.SLASH, at.add(ahead.scale(1.5 + random.nextDouble() * 3)).add(0, 0.9 + random.nextDouble(), 0), ahead.scale(0.75), 2.2F + random.nextFloat() * 1.8F, yaw + (random.nextFloat() - 0.5F) * 40, roll, 7);
        if (cut % 3 == 0) {
            show(CreepiaRegistry.BOLT, at.add(look.scale(1.2)).add(0, 1.2, 0), ahead.scale(CUT_REACH - 1.5), 0.3F, 0.16F, 0, 4);
        }
        Fx.sound(level(), at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 1.1F + random.nextFloat() * 0.7F);
        if (cut % 4 == 0) {
            Fx.sound(level(), at, CreepiaRegistry.ZAP.get(), 0.9F, 1.5F);
        }
        hit.clear();
        double push = cut == CUTS - 1 ? 1.3 : 0;
        strike(at, CUT_REACH, 4.5, CUT_DAMAGE, push, push / 3, e -> {
            Vec3 to = e.position().subtract(at).multiply(1, 0, 1);
            return to.length() - e.getBbWidth() / 2 < 2 || to.normalize().dot(look) > 0.45;
        });
    }

    private void greatSword() {
        boolean aloft = time < 128;
        self.setNoGravity(aloft);
        facePrey(18);
        if (time == 1 && prey != null && self.distanceTo(prey) > 14) {
            appear(prey.position(), 5, 8, true);
            self.setNoGravity(true);
        }
        Vec3 at = self.position();
        if (aloft && time > 3) {
            double height = (prey == null ? onGround(at).y : prey.getY()) + 3.6, away = prey == null ? 0 : prey.position().subtract(at).horizontalDistance();
            Vec3 drift = away > 9 ? forward().scale(0.16) : Vec3.ZERO;
            self.setDeltaMovement(drift.x, Mth.clamp(height - at.y, -0.2, 0.2), drift.z);
        }
        if (time == 17) {
            Vec3 tip = at.add(0, 2.4, 0);
            show(CreepiaRegistry.GLOW, tip, 4);
            show(CreepiaRegistry.BOLT, tip.add(0, 9, 0), new Vec3(0, -9, 0), 0.8F, 0.12F, 0, 8);
            show(CreepiaRegistry.RING, at.add(0, 1, 0), 6);
            Fx.sound(level(), tip, SoundEvents.TRIDENT_THUNDER, 3, 1.5F);
            Fx.sound(level(), tip, SoundEvents.ANVIL_PLACE, 1.2F, 0.6F);
        }
        if (time >= 24 && time < 24 + LINES * 2 && time % 2 == 0) {
            Vec3 middle = prey == null ? onGround(at.add(forward().scale(7))).add(0, 1, 0) : prey.getBoundingBox().getCenter();
            middle = middle.add(random.nextGaussian() * 1.7, random.nextGaussian() * 0.5, random.nextGaussian() * 1.7);
            float steep = random.nextInt(3) == 0 ? 82 : 24;
            Vec3 way = Vec3.directionFromRotation((random.nextFloat() * 2 - 1) * steep, random.nextFloat() * 360).scale(LINE_LENGTH);
            Line line = new Line(middle.subtract(way.scale(0.5)), way);
            lines.add(line);
            show(CreepiaRegistry.BOLT, line.from, line.way, 0.16F, 0, 0, 5);
        }
        if (time >= 28 && time < 28 + LINES * 2 && time % 2 == 0 && !lines.isEmpty()) {
            Line line = lines.poll();
            Vec3 middle = line.from.add(line.way.scale(0.5));
            show(CreepiaRegistry.SLASH, at.add(0, 1.3, 0), Vec3.ZERO, 4.6F, self.getYRot() + (random.nextFloat() - 0.5F) * 80, random.nextFloat() * 180, 6);
            show(CreepiaRegistry.LINE, line.from, line.way, (float) LINE_RADIUS, 0, 0, 0);
            Fx.sound(level(), middle, SoundEvents.GENERIC_EXPLODE, 2.6F, 0.8F + random.nextFloat() * 0.3F);
            Fx.sound(level(), at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
            if (time % 6 == 0) {
                Fx.sound(level(), middle, CreepiaRegistry.ZAP.get(), 2, 0.8F);
            }
            hit.clear();
            for (LivingEntity e : along(line.from, line.way, LINE_RADIUS)) {
                if (explodeAt(self, self, e, LINE_DAMAGE)) {
                    push(e, middle, 0.12, 0.05);
                }
            }
            for (int i = 0; i <= 6; i++) {
                breakBlocks(line.from.add(line.way.scale(i / 6.0)), LINE_RADIUS + 0.6);
            }
        }
    }

    private void groundWave() {
        if (time == 1 && prey != null && self.distanceTo(prey) > 16) {
            appear(prey.position(), 6, 9, false);
        }
        if (time < 13) {
            facePrey(30);
        } else if (time == 14) {
            origin = onGround(self.position());
            floor = origin.y;
            aim = forward();
            for (int i = -1; i <= 1; i++) {
                show(CreepiaRegistry.CRACK, origin.add(aim), Vec3.ZERO, 27, self.getYRot() + i * 17, 1, 40);
            }
            burst(origin.add(aim.scale(0.6)).add(0, 0.3, 0), 2);
            Fx.sound(level(), origin, SoundEvents.ANVIL_LAND, 1.6F, 0.6F);
            Fx.sound(level(), origin, CreepiaRegistry.ZAP.get(), 2.5F, 0.7F);
            Fx.sound(level(), origin, CreepiaRegistry.BIG_BLAST.get(), 2.5F, 1.35F);
        }
        int row = (time - 16) / 2;
        if (time < 16 || time % 2 != 0 || row >= 15) {
            return;
        }
        double away = 2.4 + row * 1.9, wide = 2.4 + row * 0.62;
        int n = (int) Math.round(wide * 2 / 2.2) + 1;
        Vec3 side = new Vec3(aim.z, 0, -aim.x), middle = origin.add(aim.scale(away));
        middle = onGround(new Vec3(middle.x, floor, middle.z));
        floor = middle.y;
        List<Vec3> points = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double off = wide * (2.0 * i / (n - 1) - 1) + (random.nextDouble() - 0.5) * 0.8;
            Vec3 at = onGround(middle.add(side.scale(off)).add(aim.scale((random.nextDouble() - 0.5) * 0.9 - off * off * 0.02))).add(0, 0.6, 0);
            points.add(at);
            show(CreepiaRegistry.BLAST, at, 1.9F);
            breakBlocks(at, 1.8);
        }
        if (row % 2 == 0) {
            Vec3 at = points.get(random.nextInt(n));
            show(CreepiaRegistry.BOLT, at.add(random.nextGaussian(), 7, random.nextGaussian()), new Vec3(0, -7, 0), 0.4F, 0.16F, 0, 6);
            Fx.sound(level(), middle, CreepiaRegistry.ZAP.get(), 2.2F, 0.8F);
        }
        Fx.sound(level(), middle, SoundEvents.GENERIC_EXPLODE, 3.2F, 0.75F + random.nextFloat() * 0.2F);
        each(around(middle, wide + 3, 4), points, WAVE_RADIUS, WAVE_DAMAGE, e -> push(e, e.position().subtract(aim), 0.8 + random.nextDouble() * 0.7, 0.35 + random.nextDouble() * 0.35));
    }

    private void execution() {
        if (time < 6) {
            facePrey(40);
            return;
        }
        if (time == 6) {
            if (prey == null) {
                finish();
                return;
            }
            held = prey;
            cell = held.position();
            blinkBehind(held);
        }
        if (held == null || !held.isAlive() || time == 70) {
            if (held != null && held.isAlive()) {
                held.removeEffect(CreepiaRegistry.BIND.get());
                push(held, self.position(), 1.2, 0.4);
            }
            held = null;
            if (time < 70) {
                finish();
            }
            return;
        }
        if (time == 7) {
            held.addEffect(new MobEffectInstance(CreepiaRegistry.BIND.get(), 66, 0, false, false, true), self);
            Fx.sound(level(), cell, SoundEvents.CHAIN_PLACE, 2, 0.6F);
            Fx.sound(level(), cell, CreepiaRegistry.ZAP.get(), 1.6F, 0.9F);
        }
        hold(held);
        Vec3 middle = held.getBoundingBox().getCenter();
        double wide = held.getBbWidth() / 2 + 0.35;
        if (time % 3 == 1) {
            double a = random.nextDouble() * Math.PI * 2, h = random.nextDouble() * held.getBbHeight();
            Vec3 from = held.position().add(Math.cos(a) * wide, h, Math.sin(a) * wide);
            show(CreepiaRegistry.BOLT, from, held.position().add(Math.cos(a + 2) * wide, h + 0.2, Math.sin(a + 2) * wide).subtract(from), 0.16F, 0.3F, 0, 4);
        }
        int cut = time - 18;
        if (cut < 0 || cut >= EXECUTION_CUTS / 2) {
            return;
        }
        float yaw = self.getYRot(), size = Math.min(6, 1.3F + held.getBbWidth() * 0.6F);
        for (int blade = 0; blade < 2; blade++) {
            Vec3 at = middle.add(random.nextGaussian() * 0.25, random.nextGaussian() * 0.35, random.nextGaussian() * 0.25);
            show(CreepiaRegistry.SLASH, at.subtract(forward().scale(size * 0.6)), forward().scale(0.05), size * (0.9F + random.nextFloat() * 0.5F), yaw + (random.nextFloat() - 0.5F) * 60, (blade == 0 ? 35 : 145) + (random.nextFloat() - 0.5F) * 70, 5);
            explodeAt(self, self, held, EXECUTION_DAMAGE);
        }
        show(CreepiaRegistry.SPARK, middle, new Vec3(random.nextGaussian() * 0.2, 0.15 + random.nextDouble() * 0.2, random.nextGaussian() * 0.2), 0.08F, 0, 0, 10);
        Fx.sound(level(), middle, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.2F + random.nextFloat() * 0.8F);
        if (cut % 5 == 0) {
            show(CreepiaRegistry.GLOW, middle, 1.4F);
            Fx.sound(level(), middle, CreepiaRegistry.ZAP.get(), 1, 1.4F);
        }
        if (cut == EXECUTION_CUTS / 2 - 1) {
            burst(middle, 2.4F);
        }
    }

    private void hold(LivingEntity victim) {
        if (victim.position().distanceToSqr(cell) > 0.01) {
            if (victim instanceof Player && BindEffect.isBound(victim)) {
                cell = victim.position();
            } else {
                victim.teleportTo(cell.x, cell.y, cell.z);
            }
        }
        victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
        if (self.distanceTo(victim) > victim.getBbWidth() / 2 + 3) {
            blinkBehind(victim);
        }
        face(victim.position());
    }

    private void overload() {
        if (time == 1) {
            if (prey != null && self.distanceTo(prey) > 30) {
                appear(prey.position(), 10, 14, true);
            }
            aim = prey == null ? forward() : towards(prey);
        }
        Vec3 at = self.position(), look = forward(), side = new Vec3(look.z, 0, -look.x);
        self.setNoGravity(time > 20 || Double.isNaN(surface(at.x, at.y, at.z, 0, 8)));
        follow(time < 80 ? 12 : time < ElectrifiedCreepia.BEAM_TO ? 1.7F : 0);
        if (time == 9) {
            Fx.sound(level(), at, SoundEvents.TRIDENT_THROW, 1.8F, 0.7F);
        } else if (time == 18) {
            for (int i = -1; i <= 1; i += 2) {
                Vec3 sword = onGround(at.add(side.scale(i * 1.05)));
                show(CreepiaRegistry.CRACK, sword, Vec3.ZERO, 2, self.getYRot(), 6, 30);
                show(CreepiaRegistry.RING, sword.add(0, 0.1, 0), 2.5F);
                show(CreepiaRegistry.BOLT, sword.add(0, 8, 0), new Vec3(0, -8, 0), 0.35F, 0.14F, 0, 6);
            }
            Fx.sound(level(), at, SoundEvents.ANVIL_LAND, 1.4F, 0.8F);
        } else if (time == 22) {
            Fx.sound(level(), at, CreepiaRegistry.GATHER.get(), 5, 1);
        }
        Vec3 from = ElectrifiedCreepia.hands(at, aim), way = aim.scale(ElectrifiedCreepia.BEAM_LENGTH);
        if (time == ElectrifiedCreepia.BEAM_FROM) {
            origin = at.add(aim.scale(5)).add(0, 1, 0);
            show(CreepiaRegistry.GLOW, origin, Vec3.ZERO, 26, 0, 0, 12);
            show(CreepiaRegistry.RING, onGround(origin).add(0, 0.3, 0), Vec3.ZERO, 30, 0, 0, 18);
            show(CreepiaRegistry.CRACK, onGround(origin), Vec3.ZERO, (float) OVERLOAD_RADIUS, 0, 12, 60);
            Fx.sound(level(), at, CreepiaRegistry.BIG_BLAST.get(), 9, 0.8F);
            Fx.sound(level(), at, CreepiaRegistry.BEAM.get(), 7, 1);
            Fx.sound(level(), at, SoundEvents.TRIDENT_THUNDER, 7, 0.8F);
            breakBlocks(origin, 9);
        }
        int burning = time - ElectrifiedCreepia.BEAM_FROM;
        if (burning < 0 || burning >= JUDGEMENTS / 2) {
            if (time == 204) {
                Fx.sound(level(), at, SoundEvents.TRIDENT_RETURN, 1.6F, 0.8F);
            }
            return;
        }
        if (burning < 7) {
            double r = burning * 2.1;
            int n = burning == 0 ? 1 : 5 + burning * 2;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + burning * 0.5, h = burning == 0 ? 0 : (i % 3) * 1.6;
                Vec3 spot = onGround(origin.add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 1 + h, 0);
                show(CreepiaRegistry.BLAST, spot, burning == 0 ? 7 : 3.6F);
            }
        } else if (burning % 2 == 0) {
            Vec3 spot = from.add(way.scale(0.04 + random.nextDouble() * (random.nextBoolean() ? 0.3 : 0.95)));
            Vec3 below = onGround(spot);
            show(CreepiaRegistry.BLAST, (spot.distanceTo(below) < 6 ? below : spot).add(random.nextGaussian(), 0.6, random.nextGaussian()), 2.6F);
            if (burning % 6 == 0) {
                Fx.sound(level(), spot, SoundEvents.GENERIC_EXPLODE, 3, 0.7F);
            }
            breakBlocks(spot, ElectrifiedCreepia.BEAM_RADIUS);
        }
        List<LivingEntity> judged = along(from, way, ElectrifiedCreepia.BEAM_RADIUS);
        if (burning < 10) {
            around(origin, OVERLOAD_RADIUS, OVERLOAD_RADIUS).forEach(e -> {
                if (!judged.contains(e)) {
                    judged.add(e);
                }
            });
        }
        for (LivingEntity e : judged) {
            boolean absolute = foes.contains(e.getUUID());
            for (int i = 0; i < 2; i++) {
                if (e.isAlive() && explodeAt(self, self, e, OVERLOAD_DAMAGE, absolute)) {
                    push(e, from, 0, 0);
                }
            }
        }
        if (burning == JUDGEMENTS / 2 - 1) {
            unleashed = true;
            show(CreepiaRegistry.RING, onGround(at).add(0, 0.2, 0), 9);
            show(CreepiaRegistry.GLOW, from, 4);
        }
    }

    private void follow(float step) {
        if (prey != null && step > 0) {
            Vec3 want = prey.getBoundingBox().getCenter().subtract(self.position().add(0, 1.2, 0)).normalize();
            double angle = Math.acos(Mth.clamp(aim.dot(want), -1, 1)) * Mth.RAD_TO_DEG;
            if (angle > 175) {
                aim = aim.add(aim.z * 0.1, 0, -aim.x * 0.1).normalize();
            }
            aim = angle <= step ? want : aim.lerp(want, step / angle).normalize();
        }
        self.setAim(aim);
        if (aim.horizontalDistanceSqr() > 1e-4) {
            face(self.position().add(aim));
        }
    }

    private List<LivingEntity> along(Vec3 from, Vec3 way, double radius) {
        Vec3 to = from.add(way);
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius), e -> {
            AABB box = e.getBoundingBox().inflate(radius);
            return e != self && e.isAlive() && EntitySelector.NO_SPECTATORS.test(e) && (box.contains(from) || box.clip(from, to).isPresent());
        });
    }

    private void each(Iterable<LivingEntity> victims, List<Vec3> points, double radius, float damage, Consumer<LivingEntity> then) {
        for (LivingEntity e : victims) {
            boolean any = false;
            for (Vec3 at : points) {
                if (e.isAlive() && e.getBoundingBox().distanceToSqr(at) < radius * radius) {
                    any |= explodeAt(self, self, e, damage);
                }
            }
            if (any) {
                then.accept(e);
            }
        }
    }

    private boolean appear(Vec3 centre, double near, double far, boolean mayFloat) {
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = near + random.nextDouble() * (far - near);
            if (blinkTo(centre.add(Math.cos(a) * r, 0, Math.sin(a) * r), centre.y, mayFloat)) {
                return true;
            }
        }
        return false;
    }
}
