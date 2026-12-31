package com.creepia.entity;

import com.creepia.Creepia;
import com.creepia.CreepiaRegistry;
import com.creepia.fx.Fx;
import com.creepia.fx.FxOptions;
import com.creepia.fx.Tint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import static com.creepia.entity.CreepiaAction.*;

abstract class CreepiaMoves<T extends AbstractCreepia> {
    static final float DEATH_DAMAGE = 35;
    static final double DEATH_RADIUS = 16;
    static final int DEATH_BLAST = 72;

    final T self;
    final RandomSource random;
    private final Tint tint;
    int time;
    int pause = 8;
    boolean unleashed;
    final Map<CreepiaAction, Long> ready = new HashMap<>();
    @Nullable
    CreepiaAction last, forced;
    final Set<LivingEntity> hit = new HashSet<>();
    @Nullable
    LivingEntity prey;
    Vec3 aim = Vec3.ZERO, origin = Vec3.ZERO;

    CreepiaMoves(T self, Tint tint) {
        this.self = self;
        this.random = self.getRandom();
        this.tint = tint;
    }

    void begin(CreepiaAction action) {
        self.startAction(action);
        self.getNavigation().stop();
        self.setNoGravity(false);
        time = 0;
        forced = null;
        hit.clear();
        if (action != IDLE) {
            last = action;
        }
    }

    final void finish() {
        begin(IDLE);
        pause = rest();
    }

    abstract int rest();

    abstract void beside();

    abstract void approach(LivingEntity target);

    abstract void perform(CreepiaAction action);

    final void tick() {
        beside();
        CreepiaAction action = self.action();
        LivingEntity target = self.getTarget();
        if (action == IDLE) {
            if (target != null) {
                approach(target);
            }
            return;
        }
        time++;
        if (target != null) {
            prey = target;
        } else if (prey != null && !prey.isAlive()) {
            prey = null;
        }
        Vec3 motion = self.getDeltaMovement();
        self.setDeltaMovement(0, self.isNoGravity() ? 0 : motion.y, 0);
        if (action == DEATH) {
            death();
        } else {
            perform(action);
        }
        if (self.action() == action && time >= (target == null ? action.length : action.free) && action != DOWNED && action != DEATH) {
            if (forced != null) {
                begin(forced);
            } else {
                finish();
            }
        }
    }

    final CreepiaAction draw(Map<CreepiaAction, Integer> bag, ToIntFunction<CreepiaAction> cooldown, CreepiaAction otherwise) {
        long now = self.level().getGameTime();
        int sum = 0;
        for (Map.Entry<CreepiaAction, Integer> e : bag.entrySet()) {
            int weight = ready.getOrDefault(e.getKey(), 0L) > now ? 0 : e.getKey() == last ? Math.max(1, e.getValue() / 4) : e.getValue();
            e.setValue(weight);
            sum += weight;
        }
        int roll = random.nextInt(Math.max(1, sum));
        for (Map.Entry<CreepiaAction, Integer> e : bag.entrySet()) {
            if ((roll -= e.getValue()) < 0) {
                ready.put(e.getKey(), now + cooldown.applyAsInt(e.getKey()));
                return e.getKey();
            }
        }
        return otherwise;
    }

    int deathBlast() {
        return DEATH_BLAST;
    }

    int deathLength() {
        return DEATH.length;
    }

    void death() {
        if (time < 64 && time % 14 == 5) {
            Fx.sound(level(), self.position(), SoundEvents.CREEPER_PRIMED, 1, 0.8F + time / 100F);
        }
        if (time == 40) {
            show(CreepiaRegistry.CRACK, onGround(self.position()), Vec3.ZERO, 9, self.getYRot(), 9, 34);
            Fx.cue(level(), self.position(), CreepiaRegistry.IMPLODE.get(), 3, 1.06F);
        } else if (time >= DEATH_BLAST && time < DEATH_BLAST + 6) {
            int k = time - DEATH_BLAST;
            double r = k * 2.9;
            int n = k == 0 ? 1 : 5 + k * 2;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + k * 0.5;
                burst(onGround(self.position().add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 1, 0), k == 0 ? 7 : 3.4F);
            }
            if (k == 0) {
                show(CreepiaRegistry.RING, self.position().add(0, 0.3, 0), Vec3.ZERO, 26, 0, 0, 16);
                show(CreepiaRegistry.GLOW, self.position().add(0, 2, 0), Vec3.ZERO, 18, 0, 0, 12);
                Fx.sound(level(), self.position(), CreepiaRegistry.BIG_BLAST.get(), 8, 0.85F);
                breakBlocks(self.position(), 8);
                self.setInvisible(true);
                self.dropExperience();
            }
            strike(self.position(), Math.min(DEATH_RADIUS, r + 2.9), 9, DEATH_DAMAGE, 1.6, 0.9, e -> true);
        }
    }

    final ServerLevel level() {
        return (ServerLevel) self.level();
    }

    final void show(Supplier<ParticleType<FxOptions>> type, Vec3 pos, Vec3 motion, float size, float yaw, float roll, int life) {
        Fx.send(level(), type, pos, motion, size, yaw, roll, life, tint);
    }

    final void show(Supplier<ParticleType<FxOptions>> type, Vec3 pos, float size) {
        show(type, pos, Vec3.ZERO, size, 0, 0, 0);
    }

    final void burst(Vec3 pos, float radius) {
        Fx.blast(level(), pos, radius, tint);
    }

    final boolean blast(Vec3 centre, double radius, float damage, double push, double lift) {
        burst(centre, (float) radius);
        return strike(centre, radius, radius, damage, push, lift, e -> true);
    }

    final boolean strike(Vec3 centre, double radius, double height, float damage, double push, double lift, Predicate<LivingEntity> shape) {
        boolean any = false;
        for (LivingEntity e : around(centre, radius, height)) {
            if (shape.test(e) && hit.add(e) && explodeAt(self, self, e, damage)) {
                push(e, centre, push, lift);
                any = true;
            }
        }
        return any;
    }

    final Iterable<LivingEntity> around(Vec3 centre, double radius, double height) {
        AABB box = AABB.ofSize(centre, radius * 2, height * 2, radius * 2);
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != self && Wounds.isThere(e) && EntitySelector.NO_SPECTATORS.test(e)
                && e.position().subtract(centre).horizontalDistance() - e.getBbWidth() / 2 <= radius);
    }

    static boolean explodeAt(Entity direct, @Nullable AbstractCreepia owner, LivingEntity victim, float damage) {
        return explodeAt(direct, owner, victim, damage, false);
    }

    static boolean explodeAt(Entity direct, @Nullable AbstractCreepia owner, LivingEntity victim, float damage, boolean absolute) {
        if (victim instanceof AbstractCreepia || !absolute && victim instanceof Player player && player.getAbilities().invulnerable) {
            return false;
        }
        DamageSource source = new DamageSource(victim.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CreepiaRegistry.EXPLOSION), direct, owner);
        float was = victim.getHealth(), before = Wounds.health(victim), left = Math.max(0, before - damage);
        int totems = totems(victim);
        victim.invulnerableTime = 0;
        boolean hurt = victim.hurt(source, damage);
        float now = victim.getHealth();
        if (totems(victim) < totems || left == 0 && now > was + Wounds.tolerance(was) && Wounds.spare(victim) || hurt && left == 0 && before > 1 && now > 0 && now <= 1) {
            Wounds.forget(victim);
        } else if (!Wounds.isThere(victim)) {
            return true;
        } else if (left == 0 || now > left + Wounds.tolerance(left)) {
            if (!hurt) {
                victim.level().broadcastDamageEvent(victim, source);
                if (owner != null) {
                    victim.setLastHurtByMob(owner);
                }
            }
            victim.getCombatTracker().recordDamage(source, now - left);
            Wounds.hold(victim, source, left);
        } else {
            Wounds.observe(victim, source, before);
        }
        return true;
    }

    private static int totems(LivingEntity e) {
        return (e.getMainHandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0) + (e.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0);
    }

    static void push(LivingEntity e, Vec3 from, double push, double lift) {
        double keep = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (keep <= 0) {
            return;
        }
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.ZERO : away.normalize().scale(push * keep);
        e.setDeltaMovement(away.x, lift * keep, away.z);
        e.setOnGround(false);
        e.hurtMarked = true;
    }

    final void breakBlocks(Vec3 centre, double radius) {
        breakBlocks(level(), self, centre, radius);
    }

    static void breakBlocks(Level level, Entity cause, Vec3 centre, double radius) {
        if (!Creepia.BREAK_BLOCKS.get() || !ForgeEventFactory.getMobGriefingEvent(level, cause)) {
            return;
        }
        int r = Mth.ceil(radius);
        BlockPos middle = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            double d = Math.sqrt(pos.distToCenterSqr(centre)) + level.random.nextDouble() * 0.8;
            BlockState state = level.getBlockState(pos);
            if (d < radius && !state.isAir() && state.getFluidState().isEmpty() && state.getBlock().getExplosionResistance() < 100) {
                level.destroyBlock(pos, level.random.nextInt(4) == 0, cause);
            }
        }
    }

    final Vec3 towards(Entity other) {
        Vec3 way = other.position().subtract(self.position()).multiply(1, 0, 1);
        return way.lengthSqr() < 0.01 ? forward() : way.normalize();
    }

    final Vec3 forward() {
        return Vec3.directionFromRotation(0, self.getYRot());
    }

    final void facePrey(float step) {
        if (prey != null && self.distanceToSqr(prey) > 0.2) {
            Vec3 to = prey.position().subtract(self.position());
            turn(Mth.approachDegrees(self.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, step));
            self.getLookControl().setLookAt(prey, 40, 40);
        }
    }

    final void face(Vec3 point) {
        Vec3 to = point.subtract(self.position());
        if (to.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
            turn(yaw);
            self.setYHeadRot(yaw);
        }
    }

    final void turn(float yaw) {
        self.setYRot(yaw);
        self.yBodyRot = yaw;
    }

    final Vec3 onGround(Vec3 at) {
        double y = surface(at.x, at.y, at.z, 4, 10);
        return Double.isNaN(y) ? at : new Vec3(at.x, y, at.z);
    }

    final double surface(double x, double y, double z, int up, int down) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int base = Mth.floor(y + 1e-3);
        boolean free = false;
        for (int i = up; i >= -down; i--) {
            pos.set(Mth.floor(x), base + i, Mth.floor(z));
            VoxelShape shape = level().getBlockState(pos).getCollisionShape(level(), pos);
            if (shape.isEmpty()) {
                free = true;
            } else if (free) {
                return pos.getY() + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    final boolean blinkTo(Vec3 at, double height, boolean mayFloat) {
        double y = surface(at.x, height, at.z, 2, 4);
        boolean floating = Double.isNaN(y);
        if (floating && !mayFloat) {
            return false;
        }
        Vec3 spot = new Vec3(at.x, floating ? height : y, at.z);
        if (!isFree(spot)) {
            return false;
        }
        blinkInto(spot);
        self.setNoGravity(floating);
        return true;
    }

    final boolean isFree(Vec3 spot) {
        AABB box = self.getDimensions(self.getPose()).makeBoundingBox(spot);
        return level().noCollision(self, box) && !level().containsAnyLiquid(box);
    }

    final void blinkBehind(LivingEntity victim) {
        Vec3 back = Vec3.directionFromRotation(0, victim.getYHeadRot()).scale(-1);
        double gap = victim.getBbWidth() / 2 + 1.1;
        boolean done = false;
        for (int angle : new int[]{0, 35, -35, 70, -70, 120, -120, 180}) {
            if (blinkTo(victim.position().add(back.yRot(angle * Mth.DEG_TO_RAD).scale(gap)), victim.getY(), true)) {
                done = true;
                break;
            }
        }
        if (!done) {
            blinkInto(victim.position());
        }
        face(victim.position());
    }

    final void blinkInto(Vec3 spot) {
        Fx.blink(level(), self.position(), tint);
        self.teleportTo(spot.x, spot.y, spot.z);
        self.setDeltaMovement(Vec3.ZERO);
        Fx.blink(level(), spot, tint);
    }
}
