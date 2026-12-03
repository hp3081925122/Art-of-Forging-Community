package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 复仇效果处理器：攻击者自身生命值不高于阈值时，按百分比提高本次攻击伤害。
 */
public class VengeanceEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，当攻击者处于低生命值状态时向基础增伤乘区追加百分比增伤。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        // 额外伤害百分比对应的效果等级
        float level = event.getEffectLevel(vengeanceEffect);
        // 触发增伤所需的攻击者剩余生命值上限
        float eff = event.getEffectEfficiency(vengeanceEffect);

        // 效果等级有效且攻击者生命值不高于阈值时计入基础增伤乘区
        if (level > 0 && eff >= attacker.getHealth()) {
            event.addDamagePercent(level);
        }
    }
}
