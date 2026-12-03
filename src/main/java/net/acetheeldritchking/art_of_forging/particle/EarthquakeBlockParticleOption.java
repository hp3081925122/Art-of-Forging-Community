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
 * 「劈山」震出真实地表方块 3D 粒子的同步参数：
 * 携带方块状态 ID、持续时间、震起峰值高度、三维外翻倾角、偏航角与缩放比例，纯视觉不破坏地形。
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public record EarthquakeBlockParticleOption(
        int blockStateId,
        int duration,
        float riseHeight,
        float tiltX,
        float tiltZ,
        float yaw,
        float scale
) implements ParticleOptions {

    public static final Codec<EarthquakeBlockParticleOption> CODEC = RecordCodecBuilder.create(builder ->
            builder.group(
                    Codec.INT.fieldOf("blockStateId").forGetter(EarthquakeBlockParticleOption::blockStateId),
                    Codec.INT.fieldOf("duration").forGetter(EarthquakeBlockParticleOption::duration),
                    Codec.FLOAT.fieldOf("riseHeight").forGetter(EarthquakeBlockParticleOption::riseHeight),
                    Codec.FLOAT.fieldOf("tiltX").forGetter(EarthquakeBlockParticleOption::tiltX),
                    Codec.FLOAT.fieldOf("tiltZ").forGetter(EarthquakeBlockParticleOption::tiltZ),
                    Codec.FLOAT.fieldOf("yaw").forGetter(EarthquakeBlockParticleOption::yaw),
                    Codec.FLOAT.fieldOf("scale").forGetter(EarthquakeBlockParticleOption::scale)
            ).apply(builder, EarthquakeBlockParticleOption::new)
    );

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<EarthquakeBlockParticleOption> DESERIALIZER =
            new ParticleOptions.Deserializer<>() {
                @Override
                public EarthquakeBlockParticleOption fromCommand(
                        ParticleType<EarthquakeBlockParticleOption> type,
                        StringReader reader
                ) throws CommandSyntaxException {
                    reader.expect(' ');
                    int blockStateId = reader.readInt();
                    reader.expect(' ');
                    int duration = reader.readInt();
                    reader.expect(' ');
                    float riseHeight = reader.readFloat();
                    reader.expect(' ');
                    float tiltX = reader.readFloat();
                    reader.expect(' ');
                    float tiltZ = reader.readFloat();
                    reader.expect(' ');
                    float yaw = reader.readFloat();
                    reader.expect(' ');
                    float scale = reader.readFloat();
                    return new EarthquakeBlockParticleOption(blockStateId, duration, riseHeight, tiltX, tiltZ, yaw, scale);
                }

                @Override
                public EarthquakeBlockParticleOption fromNetwork(
                        ParticleType<EarthquakeBlockParticleOption> type,
                        FriendlyByteBuf buffer
                ) {
                    return new EarthquakeBlockParticleOption(
                            buffer.readVarInt(),
                            buffer.readVarInt(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat()
                    );
                }
            };

    @Override
    public ParticleType<EarthquakeBlockParticleOption> getType() {
        return AoFParticles.EARTHQUAKE_BLOCK.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.blockStateId);
        buffer.writeVarInt(this.duration);
        buffer.writeFloat(this.riseHeight);
        buffer.writeFloat(this.tiltX);
        buffer.writeFloat(this.tiltZ);
        buffer.writeFloat(this.yaw);
        buffer.writeFloat(this.scale);
    }

    @Override
    public String writeToString() {
        return String.format(
                Locale.ROOT,
                "%s %d %d %.2f %.2f %.2f %.2f %.2f",
                ForgeRegistries.PARTICLE_TYPES.getKey(this.getType()),
                this.blockStateId,
                this.duration,
                this.riseHeight,
                this.tiltX,
                this.tiltZ,
                this.yaw,
                this.scale
        );
    }
}
