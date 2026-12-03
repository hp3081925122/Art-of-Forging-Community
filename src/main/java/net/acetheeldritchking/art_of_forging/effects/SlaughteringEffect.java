package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 屠戮效果处理器：当受击目标当前生命值百分比不低于阈值时，附加百分比额外伤害。
 */
public class SlaughteringEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，对满足高生命值比例条件的目标向基础增伤乘区追加百分比增伤。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        // 额外伤害百分比对应的效果等级
        float level = event.getEffectLevel(slaughteringEffect);
        // 触发增伤所需的目标生命值百分比下限
        float eff = event.getEffectEfficiency(slaughteringEffect);

        if (level > 0) {
            final float maxHealth = target.getMaxHealth();
            if (maxHealth <= 0.0F) {
                return;
            }
            double healthPercentage = (target.getHealth() / maxHealth) * 100.0D;

            // 目标生命值百分比达到或高于阈值时，计入基础增伤乘区
            if (eff <= healthPercentage) {
                event.addDamagePercent(level);
            }
        }
    }
}
