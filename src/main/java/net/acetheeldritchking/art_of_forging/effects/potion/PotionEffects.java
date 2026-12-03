package net.acetheeldritchking.art_of_forging.effects.potion;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组药水状态效果注册类，集中声明并注册所有自定义生物状态效果。
 */
public class PotionEffects {
    // 生物状态效果延迟注册器
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,
                    ArtOfForging.MOD_ID);

    // 唤魔尖牙状态效果
    public static final RegistryObject<MobEffect> EVOKING_MAW =
            MOB_EFFECTS.register("evoking_maw", EvokingMawPotionEffect::new);

    // 解除引爆状态效果（抑制苦力怕自爆）
    public static final RegistryObject<MobEffect> DEFUSE_CREEPER =
            MOB_EFFECTS.register("defuse_creeper", DefuseCreeperPotionEffect::new);

    // 吞噬状态效果
    public static final RegistryObject<MobEffect> DEVOURING =
            MOB_EFFECTS.register("devouring", DevouringPotionEffect::new);

    // 致命创伤状态效果
    public static final RegistryObject<MobEffect> MORTAL_WOUNDS =
            MOB_EFFECTS.register("mortal_wounds", MortalWoundsPotionEffect::new);

    // 锁定标记状态效果
    public static final RegistryObject<MobEffect> TARGETED =
            MOB_EFFECTS.register("targeted", TargetedPotionEffect::new);

    /**
     * 将状态效果延迟注册器挂载到模组事件总线。
     */
    public static void register(IEventBus bus) {
        MOB_EFFECTS.register(bus);
    }
}
