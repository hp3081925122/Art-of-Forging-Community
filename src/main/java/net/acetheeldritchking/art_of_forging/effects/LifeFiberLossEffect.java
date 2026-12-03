package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 生命纤维流失效果处理器：击杀生物后为攻击者赋予多项战斗增益与发光状态。
 */
public class LifeFiberLossEffect {
    /**
     * 监听 Tetra 武器击杀事件，实际击杀武器带有该效果时授予攻击者状态增益。
     */
    @SubscribeEvent
    public void onTetraWeaponKill(TetraWeaponAttackEvent.Kill event) {
        LivingEntity attacker = event.getAttacker();
        // 赋予药水效果的等级
        int level = event.getEffectLevel(lifeFiberLoss);
        // 药水效果持续秒数
        int eff = (int) event.getEffectEfficiency(lifeFiberLoss);

        // 效果等级有效时，在生物死亡时为攻击者添加增益状态
        if (level > 0) {
            grantEffects(attacker, eff, level);
        }
    }

    /**
     * 为目标生物施加生命恢复、力量、伤害吸收以及发光状态效果（持续秒数按每秒二十游戏刻换算）。
     */
    private void grantEffects(LivingEntity target, int duration, int level) {
        target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration * 20,
                0, true, true, true));
    }
}
