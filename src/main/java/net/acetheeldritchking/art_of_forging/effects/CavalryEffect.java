package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 骑兵效果处理器，在攻击者处于骑乘状态时按效果等级提升攻击伤害。
 */
public class CavalryEffect {

    /**
     * 监听 Tetra 武器伤害事件，若攻击者正骑乘其他实体且攻击武器具备骑兵效果，则向基础增伤乘区追加百分比增伤。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        int level = event.getEffectLevel(cavalryEffect);

        if (level > 0 && attacker.isPassenger()) {
            event.addDamagePercent(level);
        }
    }
}
