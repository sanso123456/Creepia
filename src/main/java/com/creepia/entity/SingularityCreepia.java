package com.creepia.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;

import javax.annotation.Nullable;

public final class SingularityCreepia extends AbstractCreepia {
    public static final int HEALTH = Integer.MAX_VALUE;
    public static final float MOST = 32767;
    public static final String BAR = "creepia:singularity";
    public static final double HOLE_BACK = 3.6, HOLE_UP = 2.4;
    public static final float HOLE_RADIUS = 2.6F;
    public static final int PULSE = 40;
    public static final int FLASH = 12, BITE = 25, SPIT = 30, DEVOURED = 36;
    public static final int GRAVE = 12;
    public static final int LETS_GO = 7, RISEN = 21, REGAINS = 304, REGAINED = 318;
    private static final byte DEVOUR_EVENT = 101;

    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(SingularityCreepia.class, EntityDataSerializers.BOOLEAN);

    private final SingularityCombat combat = new SingularityCombat(this);
    private double life = HEALTH;
    private int devourStart = -1000;

    public SingularityCreepia(EntityType<? extends SingularityCreepia> type, Level level) {
        super(type, level, 5000);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1024)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, SingularityCombat.SENSE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    public double getAttributeValue(Attribute attribute) {
        return attribute == Attributes.MAX_HEALTH ? HEALTH : super.getAttributeValue(attribute);
    }

    @Override
    SingularityCombat moves() {
        return combat;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ASLEEP, true);
    }

    public boolean isAsleep() {
        return entityData.get(ASLEEP);
    }

    void setAsleep(boolean asleep) {
        entityData.set(ASLEEP, asleep);
    }

    void showDevouring() {
        level().broadcastEntityEvent(this, DEVOUR_EVENT);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == DEVOUR_EVENT) {
            devourStart = tickCount;
        } else {
            super.handleEntityEvent(event);
        }
    }

    public float devourTime(float partial) {
        return tickCount - devourStart + partial;
    }

    public boolean isAway() {
        return isInvisible() && !isDeadOrDying();
    }

    public float holePresence(float partial) {
        if (action() != CreepiaAction.COLLAPSE) {
            return 1;
        }
        float t = actionTime(partial);
        return t < LETS_GO ? 1 : t < REGAINS ? 0 : Math.min(1, (t - REGAINS) / (REGAINED - REGAINS));
    }

    public static Vec3 hole(Vec3 feet, float yaw) {
        return feet.add(Vec3.directionFromRotation(0, yaw).scale(-HOLE_BACK)).add(0, HOLE_UP, 0);
    }

    public Vec3 hole() {
        return hole(position(), yBodyRot);
    }

    @Override
    protected String bar() {
        return BAR;
    }

    @Override
    public String animation() {
        return action() == CreepiaAction.DEATH ? "death_singularity" : super.animation();
    }

    @Override
    public String idleAnimation() {
        return isAsleep() ? "sleep_singularity" : "idle_singularity";
    }

    @Override
    public String hood() {
        return "up";
    }

    @Override
    public String sword() {
        return "none";
    }

    @Override
    protected void surroundings() {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return shape().inflate(26);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
                yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, 50);
            }
        };
    }

    private float shown() {
        return life <= 0 ? 0 : (float) life;
    }

    private void publish() {
        super.setHealth(shown());
    }

    private void wound(double amount) {
        if (amount > 0 && !isUntouchable()) {
            life = Math.max(0, life - Math.min(amount, MOST));
            publish();
        }
    }

    @Override
    public void setHealth(float health) {
        if (combat == null || level().isClientSide) {
            super.setHealth(health);
        } else if (unstoppable) {
            life = Mth.clamp(health, 0, HEALTH);
            publish();
        } else if (health < ward.told()) {
            if (isUntouchable()) {
                publish();
            } else {
                wound((double) ward.told() - health);
                combat.struck(null);
            }
        } else if (health > ward.told()) {
            life = Math.min(HEALTH, life + ((double) health - ward.told()));
            publish();
        }
    }

    @Override
    public boolean isUntouchable() {
        return action() == CreepiaAction.COLLAPSE;
    }

    @Override
    void returned() {
        if (life > 0) {
            wound(MOST);
            combat.struck(null);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isDeadOrDying() || Float.isNaN(amount)) {
            return false;
        }
        if (isFate(source) && amount >= 1E30F) {
            return suffer(source, amount);
        }
        if (source.getEntity() == this || isAway() || isUntouchable() || VoidGrip.holds(source.getEntity()) || isInvulnerableTo(source)) {
            return false;
        }
        boolean hurt = super.hurt(source, Math.min(amount, MOST));
        if (hurt) {
            combat.struck(source.is(DamageTypes.THORNS) ? null : source.getEntity());
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (unstoppable) {
            super.actuallyHurt(source, amount);
            return;
        }
        amount = ForgeHooks.onLivingHurt(this, source, amount);
        amount = amount <= 0 ? 0 : ForgeHooks.onLivingDamage(this, source, amount);
        if (amount > 0) {
            getCombatTracker().recordDamage(source, Math.min(amount, MOST));
            wound(amount);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (life > 0 && !level().isClientSide && !unstoppable) {
            if (isUntouchable()) {
                publish();
                return;
            }
            wound(MOST);
            combat.struck(source.getEntity());
            if (life > 0) {
                return;
            }
        }
        super.die(source);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        return effect.getEffect().getCategory() != MobEffectCategory.HARMFUL && super.addEffect(effect, source);
    }

    public double life() {
        return life;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return combat.isEnemy(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Life") && !level().isClientSide) {
            life = Mth.clamp(tag.getDouble("Life"), 0, HEALTH);
            publish();
        }
        setNoGravity(false);
    }
}
