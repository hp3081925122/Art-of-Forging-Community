package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 巨人杀手效果处理器：对首领类实体附加按百分比计算的额外伤害。
 */
public class GoliathSlayerEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，当目标属于首领实体标签时向基础增伤乘区追加百分比增伤。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        // 额外伤害百分比对应的效果等级
        float level = event.getEffectLevel(goliathSlayerEffect);

        // 效果等级有效且目标属于首领实体标签时，计入基础增伤乘区
        if (level > 0 && isBossEntity(target.getType())) {
            event.addDamagePercent(level);
        }
    }
}
