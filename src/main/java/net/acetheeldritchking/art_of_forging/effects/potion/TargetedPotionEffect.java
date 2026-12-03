package net.acetheeldritchking.art_of_forging.effects.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 锁定标记状态效果，本身不产生主动数值逻辑，仅作为其他效果判定的负面状态标记。
 */
public class TargetedPotionEffect extends MobEffect {
    /**
     * 构造负面标记状态效果并设置药水颜色。
     */
    protected TargetedPotionEffect() {
        super(MobEffectCategory.HARMFUL, 14737632);
    }
}
