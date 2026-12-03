package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 骑兵效果处理器，在攻击者处于骑乘状态时按效果等级提升攻击伤害。
 */
public class CavalryEffect {

    /**
     * 监听生物受伤事件，若攻击者正骑乘其他实体且持有具备骑兵效果的模块化武器，则按百分比增加伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定骑兵效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取骑兵效果等级（表示骑乘时的额外伤害百分比）
                int level = item.getEffectLevel(heldStack, cavalryEffect);

                float baseAmount = event.getAmount();
                // 按效果等级百分比计算额外伤害增量
                float bonusDamage = getDecimalPercentage(level, baseAmount);

                // 效果生效且攻击者处于骑乘状态时应用加成后的总伤害
                if (level > 0 && attacker.isPassenger()) {
                    event.setAmount(getExactPercentage(baseAmount, bonusDamage));
                }
            }
        }
    }
}
