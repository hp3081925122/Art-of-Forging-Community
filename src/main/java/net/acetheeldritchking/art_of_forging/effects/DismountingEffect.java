package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 落马效果处理器，对处于骑乘状态的目标造成额外伤害，并有概率迫使骑手下马或使坐骑甩落乘客。
 */
public class DismountingEffect {

    /**
     * 监听 Tetra 武器伤害事件，攻击骑乘中的目标或坐骑时施加伤害加成并按概率触发强制下马。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        int level = event.getEffectLevel(dismountingEffect);
        if (level <= 0) {
            return;
        }

        double eff = event.getEffectEfficiency(dismountingEffect);

        // 目标正在骑乘其他实体时向基础增伤乘区追加百分比增伤，并按概率强制其脱离坐骑
        if (target.isPassenger()) {
            event.addDamagePercent(level);
            if (eff > (target.getRandom().nextFloat() * 100)) {
                target.stopRiding();
            }
        }

        // 目标本身作为坐骑载有乘客时按概率甩落全部乘客
        if (target.isVehicle() && eff > (target.getRandom().nextFloat() * 100)) {
            target.ejectPassengers();
        }
    }
}
