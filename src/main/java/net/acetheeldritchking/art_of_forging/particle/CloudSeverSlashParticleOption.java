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
 * 「截云」月牙像素刀光粒子的同步参数：
 * 包含持续 tick、是否反向（左上→右下）、俯仰角、偏航角、斜斩倾角与尺寸倍率。
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public record CloudSeverSlashParticleOption(
        int duration,
        boolean reverse,
        float pitch,
        float yaw,
        float roll,
        float scale
) implements ParticleOptions {

    public static final Codec<CloudSeverSlashParticleOption> CODEC = RecordCodecBuilder.create(builder ->
            builder.group(
                    Codec.INT.fieldOf("duration").forGetter(CloudSeverSlashParticleOption::duration),
                    Codec.BOOL.fieldOf("reverse").forGetter(CloudSeverSlashParticleOption::reverse),
                    Codec.FLOAT.fieldOf("pitch").forGetter(CloudSeverSlashParticleOption::pitch),
                    Codec.FLOAT.fieldOf("yaw").forGetter(CloudSeverSlashParticleOption::yaw),
                    Codec.FLOAT.fieldOf("roll").forGetter(CloudSeverSlashParticleOption::roll),
                    Codec.FLOAT.fieldOf("scale").forGetter(CloudSeverSlashParticleOption::scale)
            ).apply(builder, CloudSeverSlashParticleOption::new)
    );

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<CloudSeverSlashParticleOption> DESERIALIZER =
            new ParticleOptions.Deserializer<>() {
                @Override
                public CloudSeverSlashParticleOption fromCommand(
                        ParticleType<CloudSeverSlashParticleOption> type,
                        StringReader reader
                ) throws CommandSyntaxException {
                    reader.expect(' ');
                    int duration = reader.readInt();
                    reader.expect(' ');
                    boolean reverse = reader.readBoolean();
                    reader.expect(' ');
                    float pitch = reader.readFloat();
                    reader.expect(' ');
                    float yaw = reader.readFloat();
                    reader.expect(' ');
                    float roll = reader.readFloat();
                    reader.expect(' ');
                    float scale = reader.readFloat();
                    return new CloudSeverSlashParticleOption(duration, reverse, pitch, yaw, roll, scale);
                }

                @Override
                public CloudSeverSlashParticleOption fromNetwork(
                        ParticleType<CloudSeverSlashParticleOption> type,
                        FriendlyByteBuf buffer
                ) {
                    return new CloudSeverSlashParticleOption(
                            buffer.readVarInt(),
                            buffer.readBoolean(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat()
                    );
                }
            };

    @Override
    public ParticleType<CloudSeverSlashParticleOption> getType() {
        return AoFParticles.CLOUD_SEVER_SLASH.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.duration);
        buffer.writeBoolean(this.reverse);
        buffer.writeFloat(this.pitch);
        buffer.writeFloat(this.yaw);
        buffer.writeFloat(this.roll);
        buffer.writeFloat(this.scale);
    }

    @Override
    public String writeToString() {
        return String.format(
                Locale.ROOT,
                "%s %d %b %.2f %.2f %.2f %.2f",
                ForgeRegistries.PARTICLE_TYPES.getKey(this.getType()),
                this.duration,
                this.reverse,
                this.pitch,
                this.yaw,
                this.roll,
                this.scale
        );
    }
}
