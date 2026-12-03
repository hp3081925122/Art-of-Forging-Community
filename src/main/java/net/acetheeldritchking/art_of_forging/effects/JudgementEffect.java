package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 裁决效果处理器：当目标剩余生命值百分比不高于阈值时，按概率直接处决目标。
 */
public class JudgementEffect {
    /**
     * 监听生物受到伤害事件，按目标生命值比例与触发概率执行直接斩杀。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取裁决效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 可触发处决的目标生命值百分比上限
                float level = item.getEffectLevel(heldStack, judgementEffect);

                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, judgementEffect);

                // 计算目标当前生命值占最大生命值的百分比
                // 目标最大生命值常量
                final float BASE_HEALTH = target.getMaxHealth();
                // 目标当前生命值
                float baseHealth = target.getHealth();
                // 目标当前生命值百分比
                double healthPercentage = (baseHealth / BASE_HEALTH) * 100;

                // 效果等级有效、概率命中且目标生命值百分比不高于阈值时直接处决目标
                if (level > 0 && eff > (target.getRandom().nextFloat() * 100) && level >= healthPercentage) {
                    target.kill();
                }
            }
        }
    }
}
