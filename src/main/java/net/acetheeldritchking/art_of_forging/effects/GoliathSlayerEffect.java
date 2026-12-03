package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 巨人杀手效果处理器：对首领类实体附加按百分比计算的额外伤害。
 */
public class GoliathSlayerEffect {
    /**
     * 监听生物受到伤害事件，当目标属于首领实体标签时提高本次伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取巨人杀手效果等级
            if (heldStack.getItem() instanceof ModularItem item) {
                // 额外伤害百分比对应的效果等级
                double level = item.getEffectLevel(heldStack, goliathSlayerEffect);

                // 本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按效果等级百分比换算出的额外伤害
                float bonusDamage = getDecimalPercentage((float) level, baseAmount);

                // 效果等级有效且目标属于首领实体标签时，输出伤害日志并应用增伤后的总伤害
                if (level > 0 && isBossEntity(target.getType())) {
                    System.out.println("Base: " + baseAmount);
                    System.out.println("Bonus: " + bonusDamage);
                    System.out.println("Total: " + getExactPercentage(baseAmount, bonusDamage));
                    event.setAmount(getExactPercentage(baseAmount, bonusDamage));
                }
            }
        }
    }
}
