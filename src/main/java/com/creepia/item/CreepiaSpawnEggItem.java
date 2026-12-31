package com.creepia.item;

import com.creepia.client.render.HeadItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeSpawnEggItem;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class CreepiaSpawnEggItem extends ForgeSpawnEggItem {
    private final int from, to;
    public final Look look;

    public enum Look {FIRE, VOLT, VOID}

    public CreepiaSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int from, int to, Look look) {
        super(type, 0xFFFFFF, 0xFFFFFF, new Properties());
        this.from = from;
        this.to = to;
        this.look = look;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return HeadItemRenderer.get();
            }
        });
    }

    public int color(float k) {
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            rgb |= Mth.lerpInt(k, from >> shift & 255, to >> shift & 255) << shift;
        }
        return rgb;
    }

    @Override
    public Component getName(ItemStack stack) {
        int[] letters = super.getName(stack).getString().codePoints().toArray();
        MutableComponent name = Component.empty();
        for (int i = 0; i < letters.length; i++) {
            int rgb = color(i / (float) Math.max(1, letters.length - 1));
            name.append(Component.literal(Character.toString(letters[i])).withStyle(s -> s.withColor(rgb)));
        }
        return name;
    }
}
