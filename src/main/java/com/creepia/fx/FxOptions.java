package com.creepia.fx;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

public record FxOptions(ParticleType<FxOptions> type, float size, float yaw, float roll, int life, boolean charged) implements ParticleOptions {
    public FxOptions(ParticleType<FxOptions> type, float size, float yaw, float roll, int life) {
        this(type, size, yaw, roll, life, false);
    }

    @Override
    public ParticleType<?> getType() {
        return type;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeFloat(size);
        buf.writeFloat(yaw);
        buf.writeFloat(roll);
        buf.writeVarInt(life);
        buf.writeBoolean(charged);
    }

    @Override
    public String writeToString() {
        return String.format(Locale.ROOT, "%s %.2f %.1f %.1f %d %d", ForgeRegistries.PARTICLE_TYPES.getKey(type), size, yaw, roll, life, charged ? 1 : 0);
    }

    public static final class Type extends ParticleType<FxOptions> {
        private final Codec<FxOptions> codec = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("size").forGetter(FxOptions::size),
                Codec.FLOAT.optionalFieldOf("yaw", 0F).forGetter(FxOptions::yaw),
                Codec.FLOAT.optionalFieldOf("roll", 0F).forGetter(FxOptions::roll),
                Codec.INT.optionalFieldOf("life", 0).forGetter(FxOptions::life),
                Codec.BOOL.optionalFieldOf("charged", false).forGetter(FxOptions::charged)
        ).apply(i, (size, yaw, roll, life, charged) -> new FxOptions(this, size, yaw, roll, life, charged)));

        public Type() {
            super(true, new Reader());
        }

        @Override
        public Codec<FxOptions> codec() {
            return codec;
        }
    }

    @SuppressWarnings("deprecation")
    private static final class Reader implements Deserializer<FxOptions> {
        @Override
        public FxOptions fromCommand(ParticleType<FxOptions> type, StringReader in) throws CommandSyntaxException {
            float[] v = {1, 0, 0, 0, 0};
            for (int i = 0; i < v.length && in.canRead(); i++) {
                in.expect(' ');
                v[i] = in.readFloat();
            }
            return new FxOptions(type, v[0], v[1], v[2], (int) v[3], v[4] != 0);
        }

        @Override
        public FxOptions fromNetwork(ParticleType<FxOptions> type, FriendlyByteBuf buf) {
            return new FxOptions(type, buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readBoolean());
        }
    }
}
