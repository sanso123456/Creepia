package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.FxOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CreepiaEntity extends AbstractCreepia {
    public static final float FIRST_HEALTH = 750, SECOND_HEALTH = 1500;
    static final byte PARRY_EVENT = 100;
    public static final String BAR_FIRST = "creepia:first_form", BAR_SECOND = "creepia:second_form";

    private static final EntityDataAccessor<Byte> FORM = SynchedEntityData.defineId(CreepiaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(CreepiaEntity.class, EntityDataSerializers.BOOLEAN);

    public enum Form {FIRST, DOWNED, SECOND}

    private final CreepiaCombat combat = new CreepiaCombat(this);
    private int parryStart = -100;

    public CreepiaEntity(EntityType<? extends CreepiaEntity> type, Level level) {
        super(type, level, 500);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, FIRST_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    CreepiaCombat moves() {
        return combat;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FORM, (byte) 0);
        entityData.define(ARMED, false);
    }

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    public boolean isArmed() {
        return entityData.get(ARMED);
    }

    void setArmed() {
        entityData.set(ARMED, true);
    }

    void setForm(Form form) {
        entityData.set(FORM, (byte) form.ordinal());
        refreshBossBar();
    }

    @Override
    protected String bar() {
        return form() == Form.SECOND ? BAR_SECOND : BAR_FIRST;
    }

    @Override
    public String idleAnimation() {
        return isArmed() ? "idle_armed" : "idle";
    }

    @Override
    public String hood() {
        return form() == Form.SECOND ? "down" : "up";
    }

    @Override
    public String sword() {
        return isArmed() ? "back" : "none";
    }

    @Override
    public float parryTime(float partial) {
        return tickCount - parryStart + partial;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == PARRY_EVENT) {
            parryStart = tickCount;
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    public double getAttributeValue(Attribute attribute) {
        double value = super.getAttributeValue(attribute);
        return attribute == Attributes.MAX_HEALTH && form() == Form.SECOND ? value * (SECOND_HEALTH / FIRST_HEALTH) : value;
    }

    @Override
    public void setHealth(float health) {
        if (health > 0 || unstoppable || level().isClientSide || form() == Form.SECOND && combat.unleashed) {
            super.setHealth(health);
            return;
        }
        super.setHealth(1);
        if (combat.isBetween()) {
            combat.roused();
            return;
        }
        if (form() == Form.SECOND) {
            combat.lastStand();
        } else {
            setForm(Form.DOWNED);
            combat.begin(CreepiaAction.DOWNED);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isDeadOrDying()) {
            return false;
        }
        if (isFate(source)) {
            return suffer(source, amount);
        }
        if (source.getEntity() == this || combat.deflect(source) || isInvulnerableTo(source)) {
            return false;
        }
        boolean parried = combat.parry(source), hurt = !parried && super.hurt(source, amount);
        if ((parried || hurt) && source.getEntity() != null && !source.is(DamageTypes.THORNS)) {
            combat.struckBy(source.getEntity());
        }
        return hurt;
    }

    @Override
    protected float shownHealth() {
        return form() == Form.DOWNED ? 0 : super.shownHealth();
    }

    @Override
    protected void surroundings() {
        float t = actionTime(0);
        switch (action()) {
            case COUNTER -> {
                for (int i = 0; i < 4; i++) {
                    spark(0.95, 0.13, 0.3F + random.nextFloat() * 0.35F);
                }
                if (tickCount % 8 == 0) {
                    level().addParticle(new FxOptions(CreepiaRegistry.RING.get(), 1.5F, 0, 0, 14), getX(), getY() + 0.1, getZ(), 0, 0.06, 0);
                }
            }
            case AWAKEN -> {
                if (t < 62) {
                    wind(t);
                }
            }
            case SWORD_CALL -> {
                if (t >= 8 && t < 20) {
                    Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.65));
                    for (int i = 0; i < 7; i++) {
                        double height = 1.5 + 22 * (20 - t - i / 7.0) / 12;
                        level().addParticle(new FxOptions(CreepiaRegistry.SPARK.get(), 0.11F, 0, 0, 14), at.x + random.nextGaussian() * 0.12, at.y + height, at.z + random.nextGaussian() * 0.12, 0, 0.1, 0);
                    }
                    level().addParticle(new FxOptions(CreepiaRegistry.STREAK.get(), 1.8F, 0, 0, 12), at.x, at.y + 2 + 22 * (20 - t) / 12, at.z, 0, 0, 0);
                }
            }
            case ULTIMATE -> {
                if (t > 6 && t < 54 || t > 82 && t < 140) {
                    spark(2.2, 0.09, 0.22F);
                }
                if (t > 24 && t < 50) {
                    double a = random.nextDouble() * Math.PI * 2;
                    Vec3 in = new Vec3(Math.cos(a), random.nextDouble() - 0.4, Math.sin(a)).scale(3);
                    level().addParticle(new FxOptions(CreepiaRegistry.GLOW.get(), 0.25F, 0, 0, 12), getX() + in.x, getEyeY() + in.y, getZ() + in.z, in.x * -0.1, in.y * -0.1, in.z * -0.1);
                }
            }
            case DEATH -> {
                if (t > 36 && t < 72) {
                    spark(1.6, 0.12, 0.3F);
                }
            }
            default -> {
            }
        }
    }

    private void spark(double radius, double rise, float size) {
        double a = random.nextDouble() * Math.PI * 2, r = radius * (0.5 + random.nextDouble() * 0.5);
        level().addParticle(new FxOptions(CreepiaRegistry.STREAK.get(), size, 0, 0, 14), getX() + Math.cos(a) * r, getY() + random.nextDouble(), getZ() + Math.sin(a) * r, 0, rise, 0);
    }

    private void wind(float t) {
        for (int i = 0; i < 2; i++) {
            float size = 0.9F + random.nextFloat() * (0.5F + t * 0.025F), turn = t * 47 + i * 180;
            level().addParticle(new FxOptions(CreepiaRegistry.SLASH.get(), size, turn, (random.nextFloat() - 0.5F) * 30, 9),
                    getX(), getY() + 0.1 + random.nextDouble() * 1.9, getZ(), 0, 0.05, 0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Form", (byte) form().ordinal());
        tag.putBoolean("Armed", isArmed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(FORM, (byte) Mth.clamp(tag.getByte("Form"), 0, 2));
        entityData.set(ARMED, tag.getBoolean("Armed"));
        super.readAdditionalSaveData(tag);
        if (form() == Form.DOWNED && !level().isClientSide) {
            combat.begin(CreepiaAction.DOWNED);
        }
    }

    void catchSword() {
        combat.catchSword();
    }
}
