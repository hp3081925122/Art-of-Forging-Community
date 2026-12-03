package net.acetheeldritchking.art_of_forging.effects.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;

/**
 * 拆除苦力怕状态效果，用于在持续期间压制苦力怕的膨胀引爆倒计时。
 */
public class DefuseCreeperPotionEffect extends MobEffect {
    /**
     * 构造负面状态效果并设置药水颜色。
     */
    protected DefuseCreeperPotionEffect() {
        super(MobEffectCategory.HARMFUL, 12403465);
    }

    /**
     * 每刻执行状态效果逻辑，若受影响实体为苦力怕则将其膨胀方向设为回退以阻止自爆。
     */
    @Override
    public void applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        // 强制打断苦力怕的引爆蓄力状态
        if (pLivingEntity instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }

        super.applyEffectTick(pLivingEntity, pAmplifier);
    }

    /**
     * 控制效果触发频率，返回真以保证每一游戏刻均执行压制逻辑。
     */
    @Override
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return true;
    }
}
