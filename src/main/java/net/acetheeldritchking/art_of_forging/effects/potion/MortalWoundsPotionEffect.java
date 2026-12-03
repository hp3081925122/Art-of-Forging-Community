package net.acetheeldritchking.art_of_forging.effects.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 致命创伤状态效果，通过属性修饰符按百分比削减目标的最大生命值。
 */
public class MortalWoundsPotionEffect extends MobEffect {
    /**
     * 构造负面状态效果，设置药水颜色并绑定按总值乘法降低最大生命值的属性修饰符。
     */
    protected MortalWoundsPotionEffect() {
        super(MobEffectCategory.HARMFUL, 11607582);
        // 每级按总值比例削减 10% 最大生命值
        this.addAttributeModifier(Attributes.MAX_HEALTH, "840880e6-93d8-11ee-b9d1-0242ac120002",
                -0.1D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /**
     * 执行周期性状态效果回调，此处仅委托父类默认逻辑。
     */
    @Override
    public void applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        super.applyEffectTick(pLivingEntity, pAmplifier);
    }

    /**
     * 控制效果触发频率，每隔 20 游戏刻（1 秒）触发一次状态检查。
     */
    @Override
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return pDuration % 20 == 0;
    }
}
