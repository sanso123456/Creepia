package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import com.creepia.fx.Fx;
import com.creepia.fx.FxOptions;
import com.creepia.fx.Tint;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class CreepiaMeteor extends Entity {
    private static final double SPEED = 1.15, RADIUS = 2.2;

    private CreepiaEntity owner;

    public CreepiaMeteor(EntityType<? extends CreepiaMeteor> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    CreepiaMeteor(CreepiaEntity owner, Vec3 from, Vec3 to) {
        this(CreepiaRegistry.METEOR.get(), owner.level());
        this.owner = owner;
        moveTo(from.x, from.y, from.z);
        setDeltaMovement(to.subtract(from).normalize().scale(SPEED));
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel server) {
            HitResult ground = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            boolean struck = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(getDeltaMovement()), e -> e != owner && e.isAlive() && !e.isSpectator()).isEmpty();
            if (ground.getType() != HitResult.Type.MISS || struck || tickCount > 80) {
                explode(server, struck ? to : ground.getLocation());
                return;
            }
        } else {
            level().addParticle(new FxOptions(CreepiaRegistry.GLOW.get(), 0.9F, 0, 0, 9), from.x, from.y + 0.35, from.z, 0, 0.03, 0);
            level().addParticle(new FxOptions(CreepiaRegistry.SPARK.get(), 0.11F, 0, 0, 16), from.x, from.y + 0.35, from.z,
                    random.nextGaussian() * 0.05, 0.05, random.nextGaussian() * 0.05);
        }
        setPos(to);
    }

    private void explode(ServerLevel level, Vec3 at) {
        discard();
        Fx.blast(level, at.add(0, 0.4, 0), (float) RADIUS * 0.8F, Tint.FIRE);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(at.subtract(position())).inflate(RADIUS), e -> e != owner && e.isAlive() && !e.isSpectator())) {
            if (e.getBoundingBox().distanceToSqr(at) < RADIUS * RADIUS) {
                CreepiaMoves.explodeAt(this, owner, e, CreepiaCombat.METEOR_DAMAGE);
            }
        }
        CreepiaMoves.breakBlocks(level, this, at, 1.3);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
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
