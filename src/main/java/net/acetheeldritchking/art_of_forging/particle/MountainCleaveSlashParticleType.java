package net.acetheeldritchking.art_of_forging.particle;

import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;

/**
 * 「劈山」垂直纵斩像素刀光粒子类型定义。
 */
public class MountainCleaveSlashParticleType extends ParticleType<MountainCleaveSlashParticleOption> {
    @SuppressWarnings("deprecation")
    public MountainCleaveSlashParticleType() {
        super(true, MountainCleaveSlashParticleOption.DESERIALIZER);
    }

    @Override
    public Codec<MountainCleaveSlashParticleOption> codec() {
        return MountainCleaveSlashParticleOption.CODEC;
    }
}
