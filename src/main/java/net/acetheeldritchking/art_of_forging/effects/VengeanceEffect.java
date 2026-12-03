package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 复仇效果处理器：攻击者自身生命值不高于阈值时，按百分比提高本次攻击伤害。
 */
public class VengeanceEffect {
    /**
     * 监听生物受到伤害事件，当攻击者处于低生命值状态时附加额外百分比伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取复仇效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 额外伤害百分比对应的效果等级
                double level = item.getEffectLevel(heldStack, vengeanceEffect);

                // 触发增伤所需的攻击者剩余生命值上限
                float eff = item.getEffectEfficiency(heldStack, vengeanceEffect);

                // 本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按效果等级百分比折算出的额外伤害
                float bonusDamage = baseAmount * ((float) level / 100);
                // 攻击者当前生命值
                float health = attacker.getHealth();

                // 效果等级有效且攻击者生命值不高于阈值时叠加额外伤害
                if (level > 0 && eff >= health) {
                    event.setAmount(baseAmount + bonusDamage);
                }
            }
        }
    }
}
