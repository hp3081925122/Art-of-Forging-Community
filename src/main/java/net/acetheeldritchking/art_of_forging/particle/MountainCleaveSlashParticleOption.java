package net.acetheeldritchking.art_of_forging.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Locale;

/**
 * 「劈山」玄夜寒钢垂直纵斩像素刀光粒子同步参数。
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public record MountainCleaveSlashParticleOption(
        int duration,
        float yaw,
        float scale
) implements ParticleOptions {

    public static final Codec<MountainCleaveSlashParticleOption> CODEC = RecordCodecBuilder.create(builder ->
            builder.group(
                    Codec.INT.fieldOf("duration").forGetter(MountainCleaveSlashParticleOption::duration),
                    Codec.FLOAT.fieldOf("yaw").forGetter(MountainCleaveSlashParticleOption::yaw),
                    Codec.FLOAT.fieldOf("scale").forGetter(MountainCleaveSlashParticleOption::scale)
            ).apply(builder, MountainCleaveSlashParticleOption::new)
    );

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<MountainCleaveSlashParticleOption> DESERIALIZER =
            new ParticleOptions.Deserializer<>() {
                @Override
                public MountainCleaveSlashParticleOption fromCommand(
                        ParticleType<MountainCleaveSlashParticleOption> type,
                        StringReader reader
                ) throws CommandSyntaxException {
                    reader.expect(' ');
                    int duration = reader.readInt();
                    reader.expect(' ');
                    float yaw = reader.readFloat();
                    reader.expect(' ');
                    float scale = reader.readFloat();
                    return new MountainCleaveSlashParticleOption(duration, yaw, scale);
                }

                @Override
                public MountainCleaveSlashParticleOption fromNetwork(
                        ParticleType<MountainCleaveSlashParticleOption> type,
                        FriendlyByteBuf buffer
                ) {
                    return new MountainCleaveSlashParticleOption(
                            buffer.readVarInt(),
                            buffer.readFloat(),
                            buffer.readFloat()
                    );
                }
            };

    @Override
    public ParticleType<MountainCleaveSlashParticleOption> getType() {
        return AoFParticles.MOUNTAIN_CLEAVE_SLASH.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.duration);
        buffer.writeFloat(this.yaw);
        buffer.writeFloat(this.scale);
    }

    @Override
    public String writeToString() {
        return String.format(
                Locale.ROOT,
                "%s %d %.2f %.2f",
                ForgeRegistries.PARTICLE_TYPES.getKey(this.getType()),
                this.duration,
                this.yaw,
                this.scale
        );
    }
}
