package net.acetheeldritchking.art_of_forging.particle;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组自定义粒子类型注册表。
 */
public final class AoFParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ArtOfForging.MOD_ID);

    /** 「截云」猩红月牙像素刀光粒子 */
    public static final RegistryObject<CloudSeverSlashParticleType> CLOUD_SEVER_SLASH =
            PARTICLE_TYPES.register("cloud_sever_slash", CloudSeverSlashParticleType::new);

    /** 「劈山」玄夜寒钢垂直纵斩像素刀光粒子 */
    public static final RegistryObject<MountainCleaveSlashParticleType> MOUNTAIN_CLEAVE_SLASH =
            PARTICLE_TYPES.register("mountain_cleave_slash", MountainCleaveSlashParticleType::new);

    /** 「劈山」震出真实地表方块 3D 粒子 */
    public static final RegistryObject<EarthquakeBlockParticleType> EARTHQUAKE_BLOCK =
            PARTICLE_TYPES.register("earthquake_block", EarthquakeBlockParticleType::new);

    private AoFParticles() {
    }

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
