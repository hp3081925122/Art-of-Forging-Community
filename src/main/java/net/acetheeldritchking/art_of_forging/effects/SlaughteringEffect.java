package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 屠戮效果处理器：当受击目标当前生命值百分比不低于阈值时，附加百分比额外伤害。
 */
public class SlaughteringEffect {
    /**
     * 监听生物受到伤害事件，对满足高生命值比例条件的目标提高本次伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取屠戮效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 额外伤害百分比对应的效果等级
                float level = item.getEffectLevel(heldStack, slaughteringEffect);

                // 触发增伤所需的目标生命值百分比下限
                float eff = item.getEffectEfficiency(heldStack, slaughteringEffect);

                // 本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按效果等级百分比折算出的额外伤害
                float bonusDamage = getDecimalPercentage(level, baseAmount);

                // 计算目标当前生命值占最大生命值的百分比
                // 目标最大生命值常量
                final float BASE_HEALTH = target.getMaxHealth();
                // 目标当前生命值
                float baseHealth = target.getHealth();
                // 目标当前生命值百分比
                double healthPercentage = (baseHealth / BASE_HEALTH) * 100;

                // 效果等级有效且目标生命值百分比达到或高于阈值时，叠加额外伤害
                if (level > 0 && eff <= healthPercentage) {
                    event.setAmount(getExactPercentage(baseAmount, bonusDamage));
                }
            }
        }
    }
}
