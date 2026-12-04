package net.acetheeldritchking.art_of_forging.sound;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组自定义音效事件注册类（集中管理骑枪与重锤战斗音效）。
 */
public final class AoFSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ArtOfForging.MOD_ID);

    /** 骑枪左键突刺破风音效 */
    public static final RegistryObject<SoundEvent> LANCE_ATTACK = register("item.lance.attack");
    /** 骑枪突刺或冲锋命中音效 */
    public static final RegistryObject<SoundEvent> LANCE_HIT = register("item.lance.hit");
    /** 骑枪右键抬枪架势音效 */
    public static final RegistryObject<SoundEvent> LANCE_USE = register("item.lance.use");
    /** 骑枪突进 I 级破风音效 */
    public static final RegistryObject<SoundEvent> LANCE_LUNGE_1 = register("item.lance.lunge_1");
    /** 骑枪突进 II 级破风音效 */
    public static final RegistryObject<SoundEvent> LANCE_LUNGE_2 = register("item.lance.lunge_2");
    /** 骑枪突进 III 级破风音效 */
    public static final RegistryObject<SoundEvent> LANCE_LUNGE_3 = register("item.lance.lunge_3");

    /** 重锤空中猛击音效 */
    public static final RegistryObject<SoundEvent> MACE_SMASH_AIR = register("item.mace.smash_air");
    /** 重锤落地猛击音效 */
    public static final RegistryObject<SoundEvent> MACE_SMASH_GROUND = register("item.mace.smash_ground");
    /** 重锤高空强力落地猛击音效 */
    public static final RegistryObject<SoundEvent> MACE_SMASH_GROUND_HEAVY = register("item.mace.smash_ground_heavy");
    /** 重锤风爆弹射音效 */
    public static final RegistryObject<SoundEvent> MACE_WIND_BURST = register("item.mace.wind_burst");

    private AoFSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ArtOfForging.MOD_ID, name)));
    }

    /**
     * 将音效延迟注册器挂接到模组事件总线。
     */
    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
