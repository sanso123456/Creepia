package com.creepia.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

public abstract class AbstractCreepia extends PathfinderMob implements NeutralMob {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AbstractCreepia.class, EntityDataSerializers.INT);
    private static final double NOWHERE = -1e6;
    private static final UniformInt ANGER_TIME = TimeUtil.rangeOfSeconds(60, 90);

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private int angerTime;
    @Nullable
    private UUID angerTarget;
    protected boolean unstoppable;
    private int actionStart;
    final Ward ward = new Ward(this);
    private boolean finished;

    protected AbstractCreepia(EntityType<? extends AbstractCreepia> type, Level level, int experience) {
        super(type, level);
        xpReward = experience;
        setMaxUpStep(1.25F);
        setPersistenceRequired();
        refreshBossBar();
        if (!level.isClientSide) {
            ward.settle(getHealth());
        }
    }

    abstract CreepiaMoves<?> moves();

    protected abstract String bar();

    protected abstract void surroundings();

    public abstract String idleAnimation();

    public String animation() {
        return action().animation;
    }

    public abstract String hood();

    public abstract String sword();

    public float parryTime(float partial) {
        return Float.MAX_VALUE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
        targetSelector.addGoal(3, new ResetUniversalAngerTargetGoal<>(this, false));
    }

    private final class FightGoal extends Goal {
        FightGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null || action() != CreepiaAction.IDLE;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0);
    }

    public CreepiaAction action() {
        return CreepiaAction.byId(entityData.get(ACTION) & 255);
    }

    public int actionKey() {
        return entityData.get(ACTION);
    }

    void startAction(CreepiaAction action) {
        entityData.set(ACTION, (entityData.get(ACTION) >> 8) + 1 << 8 | action.ordinal());
    }

    public float actionTime(float partial) {
        return tickCount - actionStart + partial;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            noPhysics = isUntouchable();
            refreshHitbox();
        }
        if (level().isClientSide && ACTION.equals(key)) {
            actionStart = tickCount < 2 && action() == CreepiaAction.DOWNED ? tickCount - CreepiaAction.DOWNED.length : tickCount;
        }
    }

    protected static boolean isFate(DamageSource source) {
        return source.getEntity() == null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public void setHealth(float health) {
        if (Float.isNaN(health)) {
            return;
        }
        super.setHealth(health);
        if (ward != null && !level().isClientSide) {
            ward.settle(health);
        }
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            ward.look();
            if (!isDeadOrDying()) {
                deathTime = 0;
            }
        } else {
            float forced = ward.check();
            if (forced >= 0 && forced < ward.told()) {
                setHealth(forced);
            }
            if (ward.holds()) {
                deathTime = 0;
            }
        }
        super.tick();
    }

    public boolean isUntouchable() {
        return false;
    }

    @Override
    protected AABB makeBoundingBox() {
        return isUntouchable() ? new AABB(getX(), NOWHERE, getZ(), getX(), NOWHERE, getZ()) : super.makeBoundingBox();
    }

    protected final void refreshHitbox() {
        setBoundingBox(makeBoundingBox());
    }

    @Override
    public boolean isPickable() {
        return !isUntouchable() && super.isPickable();
    }

    @Override
    public boolean isAttackable() {
        return !isUntouchable() && super.isAttackable();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isUntouchable() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !isUntouchable() && super.canBeHitByProjectile();
    }

    @Override
    public boolean isAffectedByPotions() {
        return !isUntouchable() && super.isAffectedByPotions();
    }

    boolean isFinished() {
        return finished;
    }

    void returned() {
        if (ward.holds()) {
            setHealth(0);
        }
    }

    protected final boolean suffer(DamageSource source, float amount) {
        unstoppable = true;
        boolean hurt = super.hurt(source, amount);
        unstoppable = false;
        return hurt;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isUntouchable() && !isFate(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !unstoppable && ward.holds()) {
            setHealth(0);
            if (ward.holds()) {
                return;
            }
        }
        super.die(source);
        if (dead && !level().isClientSide) {
            moves().begin(CreepiaAction.DEATH);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel) {
            if (action() != CreepiaAction.DEATH) {
                moves().begin(CreepiaAction.DEATH);
                if (deathTime < moves().deathBlast()) {
                    deathTime = 1;
                }
            }
            moves().tick();
            bossBar.setProgress(0);
            if (deathTime >= moves().deathLength() && !isRemoved()) {
                finished = true;
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropExperience() {
        if (deathTime > 0) {
            super.dropExperience();
        }
    }

    @Override
    protected void customServerAiStep() {
        updatePersistentAnger((ServerLevel) level(), true);
        moves().tick();
        bossBar.setProgress(shownHealth());
    }

    protected float shownHealth() {
        return Mth.clamp(getHealth() / getMaxHealth(), 0, 1);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            surroundings();
        }
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (action() == CreepiaAction.IDLE) {
                    super.clientTick();
                } else {
                    yBodyRot = getYRot();
                    yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, 40);
                }
            }
        };
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (distanceToSqr(x, y, z) > 5) {
            vanished();
            lerpSteps = 0;
            moveTo(x, y, z, yaw, pitch);
            yBodyRot = yBodyRotO = yaw;
        } else {
            super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
        }
    }

    protected void vanished() {
    }

    protected final void refreshBossBar() {
        String bar = bar();
        bossBar.setName(getDisplayName().copy().withStyle(s -> s.withInsertion(bar)));
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (bossBar != null) {
            refreshBossBar();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Unleashed", moves().unleashed);
        addPersistentAngerSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        moves().unleashed = tag.getBoolean("Unleashed");
        unstoppable = true;
        super.readAdditionalSaveData(tag);
        unstoppable = false;
        readPersistentAngerSaveData(level(), tag);
        refreshBossBar();
    }

    @Override
    public int getRemainingPersistentAngerTime() {
        return angerTime;
    }

    @Override
    public void setRemainingPersistentAngerTime(int time) {
        angerTime = time;
    }

    @Nullable
    @Override
    public UUID getPersistentAngerTarget() {
        return angerTarget;
    }

    @Override
    public void setPersistentAngerTarget(@Nullable UUID target) {
        angerTarget = target;
    }

    @Override
    public void startPersistentAngerTimer() {
        angerTime = ANGER_TIME.sample(random);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 1.35F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return shape().inflate(3, 2, 3);
    }

    protected final AABB shape() {
        return getDimensions(getPose()).makeBoundingBox(position());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = shape().getSize() * 64 * getViewScale();
        return distance < far * far;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return action() == CreepiaAction.IDLE && !isUntouchable() && super.isPushable();
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CREEPER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CREEPER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.35F;
    }
}
