package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 裁决效果处理器：当目标剩余生命值百分比不高于阈值时，按概率直接处决目标。
 */
public class JudgementEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，按目标生命值比例与触发概率执行直接斩杀。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        // 可触发处决的目标生命值百分比上限
        float level = event.getEffectLevel(judgementEffect);
        // 效果触发的百分比概率
        float eff = event.getEffectEfficiency(judgementEffect);

        if (level > 0) {
            // 计算目标当前生命值占最大生命值的百分比
            final float BASE_HEALTH = target.getMaxHealth();
            float baseHealth = target.getHealth();
            double healthPercentage = (baseHealth / BASE_HEALTH) * 100;

            // 概率命中且目标生命值百分比不高于阈值时直接处决目标
            if (eff > (target.getRandom().nextFloat() * 100) && level >= healthPercentage) {
                target.kill();
            }
        }
    }
}
