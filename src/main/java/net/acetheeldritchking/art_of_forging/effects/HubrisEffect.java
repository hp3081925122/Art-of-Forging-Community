package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 傲慢效果处理器：根据攻击者当前生命值百分比分段降低或提升攻击伤害。
 */
public class HubrisEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，按攻击者生命值百分比区间向基础增伤乘区追加减伤或增伤倍率。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        // 额外伤害百分比对应的效果等级
        float level = event.getEffectLevel(hubrisEffect);

        // 效果等级有效时，按生命值百分比区间向基础增伤乘区结算
        if (level > 0) {
            final float maxHealth = attacker.getMaxHealth();
            if (maxHealth <= 0.0F) {
                return;
            }
            double percent = (attacker.getHealth() / maxHealth) * 100.0D;

            if (percent <= 30.0D) {
                // 生命值不高于三成时，基础增伤乘区 -50%
                event.addDamageMultiplier(-0.50F);
            } else if (percent <= 40.0D) {
                // 生命值位于三成以上至四成区间时，基础增伤乘区 -33.33%（对应 1 / 1.5 倍）
                event.addDamageMultiplier(-1.0F / 3.0F);
            } else if (percent <= 60.0D) {
                // 生命值位于四成以上至六成区间时，保持基础倍率不变
            } else if (percent <= 70.0D) {
                // 生命值位于六成以上至七成区间时，按 1.5 除数折算部分百分比增伤加入基础增伤乘区
                event.addDamagePercent(level / 1.5F);
            } else {
                // 生命值高于七成时，按全额等级百分比加入基础增伤乘区
                event.addDamagePercent(level);
            }
        }
    }
}
