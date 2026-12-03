package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 奥秘锋刃效果处理器：在攻击命中前按实际攻击武器上的词条等级附加百分比魔法伤害。
 */
public class EsotericEdgeEffect {
    /**
     * 监听 Tetra 武器攻击命中前事件，按实际攻击武器上的奥秘锋刃效果等级施加额外魔法伤害。
     */
    @SubscribeEvent
    public void onTetraWeaponAttack(TetraWeaponAttackEvent.Attack event) {
        LivingEntity target = event.getTarget();
        // 魔法伤害加成百分比对应的效果等级
        float level = event.getEffectLevel(esotericEdgeEffect);

        if (level > 0) {
            // 本次攻击的基础伤害值
            float baseAmount = event.getAmount();
            // 按百分比折算出的附加魔法伤害
            float magicBonusDamage = getDecimalPercentage(level, baseAmount);
            // 对目标造成额外魔法伤害
            target.hurt(target.damageSources().magic(), magicBonusDamage);
        }
    }
}
