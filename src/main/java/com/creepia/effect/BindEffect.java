package com.creepia.effect;

import com.creepia.Creepia;
import com.creepia.CreepiaRegistry;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Creepia.MODID)
public final class BindEffect extends MobEffect {
    public BindEffect() {
        super(MobEffectCategory.HARMFUL, 0x5FD14A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "7c1f4b9e-6d3a-4f0e-9a55-1d2c8e70b341", -1, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.FLYING_SPEED, "b0a7c6d2-20f4-4b8c-8c19-5e6f3a914d07", -1, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(0, Math.min(motion.y, 0), 0);
    }

    public static boolean isBound(Entity entity) {
        return entity instanceof LivingEntity living && living.hasEffect(CreepiaRegistry.BIND.get());
    }

    public static boolean holdsBack(DamageSource source) {
        Entity attacker = source.getDirectEntity();
        return attacker != null && attacker == source.getEntity() && isBound(attacker);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (holdsBack(event.getSource())) {
            event.setCanceled(true);
        }
    }
}
