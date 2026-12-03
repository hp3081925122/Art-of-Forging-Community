package net.acetheeldritchking.art_of_forging.effects.potion;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;

/**
 * 唤魔之颚状态效果，在持续期间周期性地于目标脚下召唤唤魔者尖牙。
 */
public class EvokingMawPotionEffect extends MobEffect {
    /**
     * 构造负面状态效果并设置药水颜色。
     */
    public EvokingMawPotionEffect() {
        super(MobEffectCategory.HARMFUL, 12403465);
    }

    /**
     * 周期性在服务端于目标当前位置按效果倍率生成对应数量的唤魔者尖牙实体。
     */
    @Override
    public void applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        // 仅在服务端生成尖牙实体
        if (!pLivingEntity.level().isClientSide()) {
            ServerLevel world = (ServerLevel) pLivingEntity.level();

            double x = pLivingEntity.getX();
            double y = pLivingEntity.getY();
            double z = pLivingEntity.getZ();
            float yRot = pLivingEntity.getYRot();

            // 按效果倍率循环生成对应数量的唤魔者尖牙
            for (int i = 0; i < pAmplifier; i++) {
                world.addFreshEntity(new EvokerFangs
                        (world, x, y, z, yRot, 0, null));
            }
        }

        super.applyEffectTick(pLivingEntity, pAmplifier);
    }

    /**
     * 控制效果触发频率，每隔 8 游戏刻触发一次尖牙召唤。
     */
    @Override
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return pDuration % 8 == 0;
    }
}
