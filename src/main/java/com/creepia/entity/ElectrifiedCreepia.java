package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.FxOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

public final class ElectrifiedCreepia extends AbstractCreepia {
    public static final float HEALTH = 1000;
    public static final String BAR = "creepia:electrified", BAR_OVERLOAD = "creepia:overload";
    public static final int BEAM_FROM = 86, BEAM_TO = 186;
    public static final float BEAM_LENGTH = 72, BEAM_RADIUS = 3;
    public static final int GHOST_TICKS = 9;

    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(ElectrifiedCreepia.class, EntityDataSerializers.VECTOR3);

    public record Ghost(Vec3 at, float yaw, int since) {
    }

    private final ElectrifiedCombat combat = new ElectrifiedCombat(this);
    private boolean landing;
    private float known;
    private Vec3 aim = Vec3.ZERO, aimBefore = Vec3.ZERO;
    private final Deque<Ghost> ghosts = new ArrayDeque<>();

    public ElectrifiedCreepia(EntityType<? extends ElectrifiedCreepia> type, Level level) {
        super(type, level, 1000);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    ElectrifiedCombat moves() {
        return combat;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AIM, new Vector3f());
    }

    void setAim(Vec3 direction) {
        entityData.set(AIM, direction.toVector3f());
    }

    public Vec3 aim(float partial) {
        return aimBefore.lerp(aim, partial).normalize();
    }

    public static Vec3 hands(Vec3 feet, Vec3 aim) {
        return feet.add(0, 1.2, 0).add(aim.scale(0.75));
    }

    public Iterable<Ghost> ghosts() {
        return ghosts;
    }

    @Override
    protected String bar() {
        return action() == CreepiaAction.OVERLOAD ? BAR_OVERLOAD : BAR;
    }

    @Override
    public String idleAnimation() {
        return "idle_electrified";
    }

    @Override
    public String hood() {
        return "deep";
    }

    @Override
    public String sword() {
        return "dual";
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_LIGHTNING) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isDeadOrDying()) {
            return false;
        }
        if (isFate(source)) {
            return suffer(source, amount);
        }
        if (source.getEntity() == this || isInvulnerableTo(source) || combat.evade(source.getEntity(), !source.is(DamageTypes.THORNS))) {
            return false;
        }
        landing = true;
        boolean hurt = super.hurt(source, amount);
        landing = false;
        return hurt;
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        return (level().isClientSide || effect.getEffect().getCategory() != MobEffectCategory.HARMFUL || !combat.evade(source, true)) && super.addEffect(effect, source);
    }

    @Override
    public void setHealth(float health) {
        if (combat != null && !level().isClientSide && !unstoppable && health < getHealth()) {
            if (!landing && combat.evade(null, true)) {
                return;
            }
            if (health <= 0 && !combat.unleashed) {
                health = 1;
                combat.lastStand();
            }
        }
        super.setHealth(health);
        known = getHealth();
    }

    @Override
    public void tick() {
        float now = getHealth();
        if (!level().isClientSide && now < known) {
            super.setHealth(known);
            setHealth(now);
        }
        super.tick();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = getBoundingBox();
        return action() == CreepiaAction.OVERLOAD ? box.inflate(BEAM_LENGTH) : ghosts.isEmpty() ? box.inflate(5) : box.inflate(16);
    }

    @Override
    protected void vanished() {
        ghosts.add(new Ghost(position(), yBodyRot, tickCount));
    }

    @Override
    protected void surroundings() {
        ghosts.removeIf(g -> tickCount - g.since > GHOST_TICKS);
        aimBefore = aim;
        aim = new Vec3(entityData.get(AIM));
        if (isInvisible()) {
            return;
        }
        float t = actionTime(0);
        if (tickCount % 2 == 0) {
            Vec3 from = onBody();
            show(CreepiaRegistry.BOLT, from, onBody().subtract(from), 0.075F, 0.34F, 4);
        }
        switch (action()) {
            case OVERLOAD -> {
                if (t > 26 && t < BEAM_FROM) {
                    gather((t - 26) / (BEAM_FROM - 26));
                } else if (t >= BEAM_FROM && t < BEAM_TO) {
                    along(aim);
                }
            }
            case DEATH -> {
                if (t > 30 && t < 72) {
                    Vec3 from = onBody(), out = from.subtract(position().add(0, 0.9, 0)).normalize().scale(1 + t / 24);
                    show(CreepiaRegistry.BOLT, from, out, 0.12F, 0.3F, 4);
                }
            }
            default -> {
            }
        }
    }

    private void gather(float k) {
        double yaw = Math.toRadians(getYRot());
        Vec3 ball = position().add(-Math.cos(yaw) * 0.35 - Math.sin(yaw) * 0.25, 0.75, -Math.sin(yaw) * 0.35 + Math.cos(yaw) * 0.25);
        for (int i = 0; i < 1 + k * 3; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6 + 0.3, random.nextGaussian()).normalize().scale(2.5 + 3 * random.nextDouble());
            show(CreepiaRegistry.GLOW, ball.add(out), out.scale(-0.085), 0.16F + 0.14F * random.nextFloat(), 0, 11);
        }
        if (random.nextFloat() < 0.25F + k * 0.6F) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian()).normalize().scale(1.5 + 3 * k * random.nextDouble());
            show(CreepiaRegistry.BOLT, ball.add(out), out.scale(-1), 0.08F + 0.08F * k, 0.25F, 4);
        }
    }

    private void along(Vec3 aim) {
        Vec3 from = hands(position(), aim);
        for (int i = 0; i < 5; i++) {
            Vec3 at = from.add(aim.scale(2 + random.nextDouble() * (i == 0 ? 60 : 26)));
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).cross(aim).normalize();
            show(CreepiaRegistry.BOLT, at.add(out.scale(BEAM_RADIUS * 0.6)), out.scale(1.5 + random.nextDouble() * 2.5).add(aim.scale(2)), 0.16F, 0.3F, 3);
        }
    }

    private Vec3 onBody() {
        double a = random.nextDouble() * Math.PI * 2, h = random.nextDouble();
        double r = h > 0.6 ? 0.52 : 0.36;
        return position().add(Math.cos(a) * r, 0.1 + h * 1.75, Math.sin(a) * r);
    }

    private void show(Supplier<ParticleType<FxOptions>> type, Vec3 at, Vec3 motion, float size, float yaw, int life) {
        level().addParticle(new FxOptions(type.get(), size, yaw, 0, life, true), at.x, at.y, at.z, motion.x, motion.y, motion.z);
    }
}
