package com.creepia;

import com.creepia.effect.BindEffect;
import com.creepia.entity.CreepiaEntity;
import com.creepia.entity.CreepiaMeteor;
import com.creepia.entity.ElectrifiedCreepia;
import com.creepia.entity.SingularityCreepia;
import com.creepia.entity.ThrownCreepiaSword;
import com.creepia.entity.VoidEntity;
import com.creepia.fx.FxOptions;
import com.creepia.item.CreepiaSpawnEggItem;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CreepiaRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Creepia.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Creepia.MODID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Creepia.MODID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Creepia.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Creepia.MODID);

    public static final RegistryObject<EntityType<CreepiaEntity>> CREEPIA = entity("creepia",
            EntityType.Builder.of(CreepiaEntity::new, MobCategory.MONSTER).sized(0.6F, 1.9F).fireImmune().clientTrackingRange(8).updateInterval(1));
    public static final RegistryObject<EntityType<ElectrifiedCreepia>> CREEPIA_ELECTRIFICATION = entity("creepia_electrification",
            EntityType.Builder.of(ElectrifiedCreepia::new, MobCategory.MONSTER).sized(0.6F, 1.9F).fireImmune().clientTrackingRange(8).updateInterval(1));
    public static final RegistryObject<EntityType<SingularityCreepia>> CREEPIA_SINGULARITY = entity("creepia_singularity",
            EntityType.Builder.of(SingularityCreepia::new, MobCategory.MONSTER).sized(0.6F, 1.9F).fireImmune().clientTrackingRange(10).updateInterval(1));
    public static final RegistryObject<EntityType<ThrownCreepiaSword>> THROWN_SWORD = entity("thrown_sword",
            EntityType.Builder.<ThrownCreepiaSword>of(ThrownCreepiaSword::new, MobCategory.MISC).sized(1.4F, 0.5F).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(1));
    public static final RegistryObject<EntityType<CreepiaMeteor>> METEOR = entity("meteor",
            EntityType.Builder.<CreepiaMeteor>of(CreepiaMeteor::new, MobCategory.MISC).sized(0.7F, 0.7F).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(10));
    public static final RegistryObject<EntityType<VoidEntity>> VOID = entity("void",
            EntityType.Builder.<VoidEntity>of(VoidEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).fireImmune().noSave().noSummon().clientTrackingRange(16).updateInterval(1));

    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("creepia_spawn_egg", () -> new CreepiaSpawnEggItem(CREEPIA, 0xC8F53C, 0x0F7A30, CreepiaSpawnEggItem.Look.FIRE));
    public static final RegistryObject<Item> ELECTRIFICATION_SPAWN_EGG = ITEMS.register("creepia_electrification_spawn_egg",
            () -> new CreepiaSpawnEggItem(CREEPIA_ELECTRIFICATION, 0xB4FFFF, 0x2A78FF, CreepiaSpawnEggItem.Look.VOLT));
    public static final RegistryObject<Item> SINGULARITY_SPAWN_EGG = ITEMS.register("creepia_singularity_spawn_egg",
            () -> new CreepiaSpawnEggItem(CREEPIA_SINGULARITY, 0xE3B8FF, 0x6A1FE0, CreepiaSpawnEggItem.Look.VOID));
    public static final RegistryObject<MobEffect> BIND = EFFECTS.register("bind", BindEffect::new);

    public static final RegistryObject<ParticleType<FxOptions>> BLAST = particle("blast");
    public static final RegistryObject<ParticleType<FxOptions>> GLOW = particle("glow");
    public static final RegistryObject<ParticleType<FxOptions>> RING = particle("ring");
    public static final RegistryObject<ParticleType<FxOptions>> SPARK = particle("spark");
    public static final RegistryObject<ParticleType<FxOptions>> STREAK = particle("streak");
    public static final RegistryObject<ParticleType<FxOptions>> SLASH = particle("slash");
    public static final RegistryObject<ParticleType<FxOptions>> CROSS = particle("cross");
    public static final RegistryObject<ParticleType<FxOptions>> CRACK = particle("crack");
    public static final RegistryObject<ParticleType<FxOptions>> HEART = particle("heart");
    public static final RegistryObject<ParticleType<FxOptions>> BOLT = particle("bolt");
    public static final RegistryObject<ParticleType<FxOptions>> LINE = particle("line");

    public static final RegistryObject<SoundEvent> BREATH = sound("breath");
    public static final RegistryObject<SoundEvent> SNAP = sound("snap");
    public static final RegistryObject<SoundEvent> CHARGE = sound("charge");
    public static final RegistryObject<SoundEvent> BIG_BLAST = sound("big_blast");
    public static final RegistryObject<SoundEvent> ZAP = sound("zap");
    public static final RegistryObject<SoundEvent> GATHER = sound("gather");
    public static final RegistryObject<SoundEvent> BEAM = sound("beam");
    public static final RegistryObject<SoundEvent> GLINT = sound("glint");
    public static final RegistryObject<SoundEvent> RIFT = sound("rift");
    public static final RegistryObject<SoundEvent> IMPLODE = sound("implode");
    public static final RegistryObject<SoundEvent> PULSE = sound("pulse");
    public static final RegistryObject<SoundEvent> SMALL_BLAST = sound("blast");
    public static final RegistryObject<SoundEvent> CATACLYSM = sound("cataclysm");
    public static final RegistryObject<SoundEvent> OMEN = sound("omen");
    public static final RegistryObject<SoundEvent> WHITEHOLE = sound("whitehole");
    public static final RegistryObject<SoundEvent> SWALLOW = sound("swallow");
    public static final RegistryObject<SoundEvent> BLADE = sound("blade");
    public static final RegistryObject<SoundEvent> KICK = sound("kick");
    public static final RegistryObject<SoundEvent> PALM = sound("palm");
    public static final RegistryObject<SoundEvent> LOCK = sound("lock");
    public static final RegistryObject<SoundEvent> WARP = sound("warp");
    public static final RegistryObject<SoundEvent> CUT = sound("slash");
    public static final RegistryObject<SoundEvent> SLAM = sound("slam");
    public static final RegistryObject<SoundEvent> CLANG = sound("clang");
    public static final RegistryObject<SoundEvent> HURL = sound("throw");
    public static final RegistryObject<SoundEvent> THUNDER = sound("thunder");
    public static final RegistryObject<SoundEvent> AWAKEN = sound("awaken");

    public static final ResourceKey<DamageType> EXPLOSION = ResourceKey.create(Registries.DAMAGE_TYPE, Creepia.id("explosion"));
    public static final ResourceKey<DamageType> SINGULARITY = ResourceKey.create(Registries.DAMAGE_TYPE, Creepia.id("singularity"));

    private CreepiaRegistry() {
    }

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.Builder<T> builder) {
        return ENTITIES.register(name, () -> builder.build(Creepia.MODID + ":" + name));
    }

    private static RegistryObject<ParticleType<FxOptions>> particle(String name) {
        return PARTICLES.register(name, FxOptions.Type::new);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Creepia.id(name)));
    }
}
