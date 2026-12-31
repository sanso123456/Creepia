package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.Fx;
import com.creepia.fx.FxOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;

public final class ThrownCreepiaSword extends Entity {
    private static final double SPEED = 1.25, RADIUS = 3;

    private CreepiaEntity owner;
    private int turnBack;
    private final Set<LivingEntity> hit = new HashSet<>();

    public ThrownCreepiaSword(EntityType<? extends ThrownCreepiaSword> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    ThrownCreepiaSword(CreepiaEntity owner, Vec3 from, Vec3 at) {
        this(CreepiaRegistry.THROWN_SWORD.get(), owner.level());
        this.owner = owner;
        moveTo(from.x, from.y - getBbHeight() / 2, from.z, owner.getYRot(), 0);
        setDeltaMovement(at.subtract(from).normalize().scale(SPEED));
        turnBack = (int) Math.min(24, at.distanceTo(from) / SPEED + 5);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            if (tickCount % 2 == 0) {
                level().addParticle(new FxOptions(CreepiaRegistry.SPARK.get(), 0.09F, 0, 0, 12), getX(), getY() + 0.25, getZ(),
                        random.nextGaussian() * 0.08, 0.04, random.nextGaussian() * 0.08);
            }
            return;
        }
        if (owner == null || !owner.isAlive() || owner.action() != CreepiaAction.THROW) {
            discard();
            return;
        }
        if (tickCount % 4 == 1) {
            Fx.sound(server, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.5F);
        }
        Vec3 middle = position().add(0, getBbHeight() / 2, 0);
        if (tickCount < turnBack) {
            HitResult wall = level().clip(new ClipContext(middle, middle.add(getDeltaMovement()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) {
                explode(server, wall.getLocation());
                turnBack = tickCount;
            }
        } else {
            Vec3 home = owner.position().add(0, 1.2, 0).subtract(middle);
            if (home.length() < SPEED * 1.4) {
                discard();
                owner.catchSword();
                return;
            }
            Vec3 want = home.normalize().scale(SPEED * 1.15);
            double bend = Math.min(1, (tickCount - turnBack + 1) * 0.16);
            setDeltaMovement(getDeltaMovement().scale(1 - bend).add(want.scale(bend)));
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.35), e -> e != owner && e.isAlive() && !e.isSpectator())) {
            if (!hit.contains(e)) {
                explode(server, e.position().add(0, e.getBbHeight() / 2, 0));
                break;
            }
        }
        setPos(position().add(getDeltaMovement()));
    }

    private void explode(ServerLevel level, Vec3 at) {
        Fx.blast(level, at, (float) RADIUS, false);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(at.subtract(position())).inflate(RADIUS), e -> e != owner && e.isAlive() && !e.isSpectator())) {
            if (e.getBoundingBox().distanceToSqr(at) < RADIUS * RADIUS && hit.add(e) && CreepiaMoves.explodeAt(this, owner, e, CreepiaCombat.THROW_DAMAGE)) {
                CreepiaMoves.push(e, position(), 0.6, 0.4);
            }
        }
        CreepiaMoves.breakBlocks(level, this, at, 1.8);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
