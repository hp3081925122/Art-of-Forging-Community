package net.acetheeldritchking.art_of_forging.effects.potion;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * 吞噬状态效果，持续对目标造成魔法伤害并在服务端生成红色渐变尘埃粒子。
 */
public class DevouringPotionEffect extends MobEffect {
    /**
     * 构造负面状态效果并设置药水颜色。
     */
    public DevouringPotionEffect() {
        super(MobEffectCategory.HARMFUL, 13041721);
    }

    /**
     * 周期性对受影响实体造成等同于效果倍率的魔法伤害，并在服务端播撒粒子特效。
     */
    @Override
    public void applyEffectTick(LivingEntity pLivingEntity, int pAmplifier) {
        pLivingEntity.hurt(pLivingEntity.damageSources().magic(), pAmplifier);

        // 在服务端世界向周围发送红色渐变尘埃粒子
        if (!pLivingEntity.level().isClientSide) {
            ServerLevel world = (ServerLevel) pLivingEntity.level();

            world.sendParticles(new DustColorTransitionOptions
                            (new Vector3f(0.5F, 0.18F, 0.18F), new Vector3f(0.95F, 0.1F, 0.1F), 1.5F),
                    pLivingEntity.getX(), pLivingEntity.getY(0.5), pLivingEntity.getZ(), 25, 0.5D, 0.3D, 0.5D, 0.0D);
        }
    }

    /**
     * 控制效果触发频率，每隔 10 游戏刻（0.5 秒）触发一次伤害与粒子效果。
     */
    @Override
    public boolean isDurationEffectTick(int pDuration, int pAmplifier) {
        return pDuration % 10 == 0;
    }
}
