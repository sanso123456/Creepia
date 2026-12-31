package com.creepia.entity;

import com.creepia.Creepia;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = Creepia.MODID)
final class Anchor {
    private static final int MISSING = 3;

    private static final class Place {
        Vec3 at;
        int missing;

        Place(Vec3 at) {
            this.at = at;
        }
    }

    private static final Map<AbstractCreepia, Place> PRESENT = new IdentityHashMap<>();

    private Anchor() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && !event.isCanceled() && event.getEntity() instanceof AbstractCreepia she) {
            PRESENT.put(she, new Place(she.position()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (Map.Entry<AbstractCreepia, Place> entry : List.copyOf(PRESENT.entrySet())) {
            AbstractCreepia she = entry.getKey();
            Place place = entry.getValue();
            ServerLevel level = (ServerLevel) she.level();
            Entity.RemovalReason reason = she.getRemovalReason();
            if (she.isFinished() || reason != null && reason != Entity.RemovalReason.KILLED) {
                PRESENT.remove(she);
            } else if (reason == null && level.getEntity(she.getId()) == she) {
                place.at = she.position();
                place.missing = 0;
            } else if (level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(place.at)) && (reason != null || ++place.missing >= MISSING)) {
                bring(level, she, place);
            }
        }
    }

    private static void bring(ServerLevel level, AbstractCreepia she, Place place) {
        place.missing = 0;
        she.revive();
        Entity fresh = EntityType.MARKER.create(level);
        if (fresh != null) {
            she.setId(fresh.getId());
        }
        she.setUUID(UUID.randomUUID());
        she.setPos(place.at);
        if (level.addFreshEntity(she)) {
            she.returned();
        } else {
            PRESENT.remove(she);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        PRESENT.clear();
    }
}
