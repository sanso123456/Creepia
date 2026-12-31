package com.creepia.entity;

import com.creepia.CreepiaRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

public final class VoidEntity extends Entity {
    public enum Kind {
        COLLAPSE(290),
        GRAVE(160),
        WELL(26),
        RIFT(214),
        GATE(104);

        public final int life;

        Kind(int life) {
            this.life = life;
        }
    }

    public static final int SKY = 40, SKY_END = 196, TURN = 204, BURST = 240, SCENE_END = 276;
    public static final int GRAVE_TURN = 74, GRAVE_BURST = 108;
    public static final int RIFT_OPEN = 60, BLADE = 80, DRAWN = 176, STRUCK = 184, RIFT_BURST = 196;
    public static final int CRUSHED = 18;
    public static final float RADIUS = 18;
    public static final double HEIGHT = 48;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(VoidEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(VoidEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(VoidEntity.class, EntityDataSerializers.INT);

    public VoidEntity(EntityType<? extends VoidEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static VoidEntity open(Level level, Kind kind, Vec3 at, float yaw, float size, @Nullable Entity victim) {
        VoidEntity e = new VoidEntity(CreepiaRegistry.VOID.get(), level);
        e.entityData.set(KIND, (byte) kind.ordinal());
        e.entityData.set(SIZE, size);
        e.entityData.set(VICTIM, victim == null ? -1 : victim.getId());
        e.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(e);
        return e;
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int victim() {
        return entityData.get(VICTIM);
    }

    public float age(float partial) {
        return tickCount + partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= kind().life) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, (byte) 0);
        entityData.define(SIZE, 1F);
        entityData.define(VICTIM, -1);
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
