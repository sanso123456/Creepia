package com.creepia.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

final class Ward {
    private static final int DEPTH = 4;

    private final AbstractCreepia self;
    private float told = Float.NaN;

    Ward(AbstractCreepia self) {
        this.self = self;
    }

    float told() {
        return told;
    }

    boolean holds() {
        return told > 0;
    }

    void settle(float health) {
        told = Mth.clamp(health, 0, self.getMaxHealth());
        if (differs(told)) {
            free(told);
        }
    }

    private boolean differs(float health) {
        float now = self.getHealth();
        return now != health || health > 0 && self.isDeadOrDying();
    }

    void free(float health) {
        Vault.writeRaw(self, health);
        if (differs(health)) {
            strip(self.getPersistentData(), health, 0);
        }
    }

    private void strip(CompoundTag tag, float health, int depth) {
        for (String key : List.copyOf(tag.getAllKeys())) {
            Tag value = tag.get(key);
            if (value instanceof CompoundTag inner) {
                if (depth < DEPTH) {
                    strip(inner, health, depth + 1);
                }
            } else if (value instanceof NumericTag) {
                float before = self.getHealth();
                boolean dying = self.isDeadOrDying();
                tag.remove(key);
                Vault.writeRaw(self, health);
                float now = self.getHealth();
                if (!(Math.abs(now - health) < Math.abs(before - health)) && !(Float.isNaN(before) && !Float.isNaN(now)) && dying == self.isDeadOrDying()) {
                    tag.put(key, value);
                }
            }
            if (!differs(health)) {
                return;
            }
        }
    }

    void look() {
        float sent = self.getEntityData().get(LivingEntity.DATA_HEALTH_ID);
        if (differs(sent)) {
            free(sent);
        }
    }

    float check() {
        if (Float.isNaN(told) || !differs(told)) {
            return -1;
        }
        float now = self.getHealth();
        free(told);
        return Float.isNaN(now) ? told : Math.max(0, now);
    }
}
