package com.creepia.entity;

import com.creepia.Creepia;
import com.creepia.CreepiaRegistry;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Creepia.MODID)
final class VoidGrip {
    private static final String HANDLER = "creepia_grip";

    private static final class Captive {
        final LivingEntity victim;
        final Vec3 at;
        int left;

        Captive(LivingEntity victim, int left) {
            this.victim = victim;
            this.at = victim.position();
            this.left = left;
        }
    }

    private static final Map<LivingEntity, Captive> CAPTIVES = new HashMap<>();

    private VoidGrip() {
    }

    static DamageSource source(SingularityCreepia by) {
        return new DamageSource(by.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CreepiaRegistry.SINGULARITY), by, by);
    }

    static void rend(SingularityCreepia by, LivingEntity victim, float amount) {
        Wounds.cut(by, victim, source(by), amount);
    }

    static void doom(SingularityCreepia by, LivingEntity victim) {
        victim.setLastHurtByMob(by);
        Wounds.doom(victim, source(by));
    }

    static boolean holds(@Nullable Entity entity) {
        return entity instanceof LivingEntity && CAPTIVES.containsKey(entity);
    }

    static void seize(SingularityCreepia by, LivingEntity victim, int ticks) {
        release(victim);
        victim.stopRiding();
        victim.ejectPassengers();
        victim.stopUsingItem();
        Captive captive = new Captive(victim, ticks);
        CAPTIVES.put(victim, captive);
        bind(captive);
        if (victim instanceof ServerPlayer player) {
            player.closeContainer();
            ChannelPipeline pipeline = player.connection.connection.channel().pipeline();
            if (pipeline.get(HANDLER) == null && pipeline.get("packet_handler") != null) {
                pipeline.addBefore("packet_handler", HANDLER, new Deaf());
            }
            player.connection.teleport(captive.at.x, captive.at.y, captive.at.z, player.getYRot(), player.getXRot());
        }
    }

    private static void bind(Captive captive) {
        captive.victim.forceAddEffect(new MobEffectInstance(CreepiaRegistry.BIND.get(), captive.left + 5, 0, false, false, true), null);
    }

    static void release(LivingEntity victim) {
        if (CAPTIVES.remove(victim) == null) {
            return;
        }
        victim.removeEffect(CreepiaRegistry.BIND.get());
        if (victim instanceof ServerPlayer player) {
            ChannelPipeline pipeline = player.connection.connection.channel().pipeline();
            if (pipeline.get(HANDLER) != null) {
                pipeline.remove(HANDLER);
            }
        } else if (victim.level() instanceof ServerLevel level && !victim.isRemoved() && !level.entityTickList.contains(victim)) {
            level.entityTickList.add(victim);
        }
    }

    private static final class Deaf extends ChannelInboundHandlerAdapter {
        @Override
        public void channelRead(ChannelHandlerContext context, Object packet) throws Exception {
            if (packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundPlayerActionPacket || packet instanceof ServerboundUseItemPacket
                    || packet instanceof ServerboundUseItemOnPacket || packet instanceof ServerboundInteractPacket || packet instanceof ServerboundSwingPacket
                    || packet instanceof ServerboundPlayerCommandPacket || packet instanceof ServerboundPlayerInputPacket || packet instanceof ServerboundMoveVehiclePacket
                    || packet instanceof ServerboundPlayerAbilitiesPacket || packet instanceof ServerboundTeleportToEntityPacket
                    || packet instanceof ServerboundCustomPayloadPacket payload && isAbility(payload.getIdentifier())) {
                ReferenceCountUtil.release(packet);
            } else {
                super.channelRead(context, packet);
            }
        }

        private static boolean isAbility(ResourceLocation channel) {
            return !channel.getNamespace().equals("minecraft") && !channel.getNamespace().equals("forge") && !channel.getNamespace().equals("fml");
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        for (Captive captive : List.copyOf(CAPTIVES.values())) {
            hold(captive, event.phase == TickEvent.Phase.END);
        }
    }

    private static void hold(Captive captive, boolean count) {
        LivingEntity victim = captive.victim;
        if (victim.isRemoved() || victim.isDeadOrDying() || count && --captive.left <= 0) {
            release(victim);
            return;
        }
        if (!victim.hasEffect(CreepiaRegistry.BIND.get())) {
            bind(captive);
        }
        victim.setDeltaMovement(Vec3.ZERO);
        boolean strayed = victim.position().distanceToSqr(captive.at) > 1e-4;
        if (victim instanceof ServerPlayer player) {
            if (strayed || count && captive.left % 10 == 0) {
                player.connection.teleport(captive.at.x, captive.at.y, captive.at.z, player.getYRot(), player.getXRot());
            }
        } else {
            if (strayed) {
                victim.moveTo(captive.at.x, captive.at.y, captive.at.z, victim.getYRot(), victim.getXRot());
            }
            if (victim.level() instanceof ServerLevel level) {
                level.entityTickList.active.remove(victim.getId());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (holds(event.getSource().getEntity()) || holds(event.getSource().getDirectEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof AbstractCreepia she && she.isUntouchable()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTeleport(EntityTeleportEvent event) {
        if (holds(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (holds(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCure(MobEffectEvent.Remove event) {
        if (event.getEffect() == CreepiaRegistry.BIND.get() && holds(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        release(event.getEntity());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        List.copyOf(CAPTIVES.keySet()).forEach(VoidGrip::release);
    }
}
