package net.acetheeldritchking.art_of_forging.particle;

import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;

/**
 * 「劈山」震出真实地表方块 3D 粒子类型定义。
 */
public class EarthquakeBlockParticleType extends ParticleType<EarthquakeBlockParticleOption> {
    @SuppressWarnings("deprecation")
    public EarthquakeBlockParticleType() {
        super(true, EarthquakeBlockParticleOption.DESERIALIZER);
    }

    @Override
    public Codec<EarthquakeBlockParticleOption> codec() {
        return EarthquakeBlockParticleOption.CODEC;
    }
}
