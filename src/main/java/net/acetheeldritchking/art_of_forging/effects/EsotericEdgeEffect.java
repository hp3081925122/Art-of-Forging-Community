package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 奥秘锋刃效果处理器：在攻击阶段附加百分比魔法伤害，并在伤害结算阶段保留基础伤害。
 */
public class EsotericEdgeEffect {
    /**
     * 监听生物被攻击事件，按奥秘锋刃效果等级施加额外魔法伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingAttackEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并计算附加魔法伤害
            if (heldStack.getItem() instanceof ModularItem item) {
                // 魔法伤害加成百分比对应的效果等级
                float level = item.getEffectLevel(heldStack, esotericEdgeEffect);

                // 本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按百分比折算出的附加魔法伤害
                float magicBonusDamage = getDecimalPercentage(level, baseAmount);

                // 效果等级有效时，对目标造成额外魔法伤害
                if (level > 0) {
                    target.hurt(target.damageSources().magic(), magicBonusDamage);
                }
            }
        }
    }

    /**
     * 监听生物受到伤害事件，持有奥秘锋刃效果时保持常规基础伤害结算。
     */
    @SubscribeEvent
    public void onLivingDamageEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取奥秘锋刃效果等级
            if (heldStack.getItem() instanceof ModularItem item) {
                // 奥秘锋刃效果等级
                float level = item.getEffectLevel(heldStack, esotericEdgeEffect);

                // 本次伤害事件的基础伤害值
                float baseAmount = event.getAmount();

                // 效果等级有效时写回基础伤害值
                if (level > 0) {
                    event.setAmount(baseAmount);
                }
            }
        }
    }
}
