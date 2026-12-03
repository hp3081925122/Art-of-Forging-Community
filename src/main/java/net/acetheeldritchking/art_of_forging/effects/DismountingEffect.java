package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 落马效果处理器，对处于骑乘状态的目标造成额外伤害，并有概率迫使骑手下马或使坐骑甩落乘客。
 */
public class DismountingEffect {

    /**
     * 监听生物受伤事件，攻击骑乘中的目标或坐骑时施加伤害加成并按概率触发强制下马。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定落马效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取落马效果等级（表示对骑乘目标的额外伤害百分比）
                int level = item.getEffectLevel(heldStack, dismountingEffect);

                float baseAmount = event.getAmount();
                // 按效果等级百分比计算额外伤害增量
                float bonusDamage = getDecimalPercentage(level, baseAmount);

                // 获取落马效果效率（表示强制下马的百分概率）
                double eff = item.getEffectEfficiency(heldStack, dismountingEffect);

                // 效果生效时分别处理骑手与坐骑两种情况
                if (level > 0) {
                    // 目标正在骑乘其他实体时提高伤害并按概率强制其脱离坐骑
                    if (target.isPassenger()) {
                        event.setAmount(getExactPercentage(baseAmount, bonusDamage));

                        if (eff > (target.getRandom().nextFloat() * 100)) {
                            target.stopRiding();
                        }
                    }

                    // 目标本身作为坐骑载有乘客时按概率甩落全部乘客
                    if (target.isVehicle()) {
                        if (eff > (target.getRandom().nextFloat() * 100)) {
                            target.ejectPassengers();
                        }
                    }
                }
            }
        }
    }
}
