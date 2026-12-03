package net.acetheeldritchking.art_of_forging.particle;

import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;

/**
 * 「截云」猩红月牙像素刀光粒子类型定义。
 */
public class CloudSeverSlashParticleType extends ParticleType<CloudSeverSlashParticleOption> {
    @SuppressWarnings("deprecation")
    public CloudSeverSlashParticleType() {
        super(true, CloudSeverSlashParticleOption.DESERIALIZER);
    }

    @Override
    public Codec<CloudSeverSlashParticleOption> codec() {
        return CloudSeverSlashParticleOption.CODEC;
    }
}
