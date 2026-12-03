package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 生命纤维流失效果处理器：击杀生物后为攻击者赋予多项战斗增益与发光状态。
 */
public class LifeFiberLossEffect {
    /**
     * 监听生物死亡事件，击杀者主手持有该效果时授予状态增益。
     */
    @SubscribeEvent
    public void onLivingDeathEvent(LivingDeathEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物造成的击杀，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取生命纤维流失效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 赋予药水效果的等级
                int level = item.getEffectLevel(heldStack, lifeFiberLoss);
                // 药水效果持续秒数
                int eff = (int) item.getEffectEfficiency(heldStack, lifeFiberLoss);

                // 效果等级有效时，在生物死亡时为攻击者添加增益状态
                if (level > 0) {
                    grantEffects(attacker, eff, level);
                }
            }
        }
    }

    /**
     * 为目标生物施加生命恢复、力量、伤害吸收以及发光状态效果（持续秒数按每秒二十游戏刻换算）。
     */
    private void grantEffects(LivingEntity target, int duration, int level) {
        target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration * 20,
                level - 1, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration * 20,
                0, true, true, true));
    }
}
