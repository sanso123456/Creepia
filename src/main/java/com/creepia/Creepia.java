package com.creepia;

import com.creepia.entity.CreepiaEntity;
import com.creepia.entity.ElectrifiedCreepia;
import com.creepia.entity.SingularityCreepia;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Creepia.MODID)
public final class Creepia {
    public static final String MODID = "creepia";

    public static final ForgeConfigSpec.BooleanValue BREAK_BLOCKS;
    private static final ForgeConfigSpec CONFIG;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        BREAK_BLOCKS = builder
                .comment("Whether Creepia's explosions destroy blocks (the mobGriefing game rule has to allow it as well).",
                        "Creepiaの爆発で地形を破壊するか(ゲームルール mobGriefing も有効な場合のみ)")
                .define("explosionsBreakBlocks", false);
        CONFIG = builder.build();
    }

    public Creepia() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        CreepiaRegistry.register(bus);
        bus.addListener(Creepia::createAttributes);
        bus.addListener(Creepia::fillCreativeTabs);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CONFIG);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(CreepiaRegistry.CREEPIA.get(), CreepiaEntity.createAttributes().build());
        event.put(CreepiaRegistry.CREEPIA_ELECTRIFICATION.get(), ElectrifiedCreepia.createAttributes().build());
        event.put(CreepiaRegistry.CREEPIA_SINGULARITY.get(), SingularityCreepia.createAttributes().build());
    }

    private static void fillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(CreepiaRegistry.SPAWN_EGG);
            event.accept(CreepiaRegistry.ELECTRIFICATION_SPAWN_EGG);
            event.accept(CreepiaRegistry.SINGULARITY_SPAWN_EGG);
        }
    }
}
