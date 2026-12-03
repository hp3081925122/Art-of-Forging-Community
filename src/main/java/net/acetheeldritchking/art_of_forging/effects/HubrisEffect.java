package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 傲慢效果处理器：根据攻击者当前生命值百分比分段降低或提升攻击伤害。
 */
public class HubrisEffect {
    /**
     * 监听生物受到伤害事件，按攻击者生命值百分比区间重新计算本次伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取傲慢效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 额外伤害百分比对应的效果等级
                float level = item.getEffectLevel(heldStack, hubrisEffect);

                // 本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按效果等级百分比折算出的额外伤害
                float bonusDamage = getDecimalPercentage(level, baseAmount);

                // 攻击者最大生命值常量
                final float BASE_HEALTH = attacker.getMaxHealth();
                // 攻击者当前生命值
                float baseHealth = attacker.getHealth();
                // 攻击者当前生命值百分比
                double percent = (baseHealth / BASE_HEALTH) * 100;

                // 效果等级有效时，按生命值百分比区间执行减伤、保底或增伤结算
                if (level > 0) {
                    if (percent <= 30) {
                        // 生命值不高于三成时，将基础伤害折半并在结果异常时回退为基础伤害
                        double totalDamage = calculateReducedDamageAmount(baseAmount, 2);
                        if (Double.isInfinite(totalDamage) || Double.isNaN(totalDamage) || totalDamage <= 0) {
                            event.setAmount(baseAmount);
                        } else {
                            event.setAmount((float) totalDamage);
                        }
                    } else if (percent <= 40) {
                        // 生命值位于三成以上至四成区间时，按一点五倍除数降低伤害并在结果异常时回退
                        double totalDamage = calculateReducedDamageAmount(baseAmount, 1.5);
                        if (Double.isInfinite(totalDamage) || Double.isNaN(totalDamage) || totalDamage <= 0) {
                            event.setAmount(baseAmount);
                        } else {
                            event.setAmount((float) totalDamage);
                        }
                    } else if (percent <= 60) {
                        // 生命值位于四成以上至六成区间时，保持基础伤害不变
                        event.setAmount(baseAmount);
                    } else if (percent <= 70) {
                        // 生命值位于六成以上至七成区间时，按一点五倍除数折算部分增伤并在结果异常时回退
                        double totalDamage = calculateBonusDamageAmount(baseAmount, bonusDamage, 1.5);
                        if (Double.isInfinite(totalDamage) || Double.isNaN(totalDamage) || totalDamage <= 0) {
                            event.setAmount(baseAmount);
                        } else {
                            event.setAmount((float) totalDamage);
                        }
                    } else if (percent <= 80) {
                        // 生命值位于七成以上至八成区间时，施加全额额外伤害
                        double totalDamage = calculateBonusDamageAmount(baseAmount, bonusDamage, 1);
                        event.setAmount((float) totalDamage);
                    } else {
                        // 生命值高于八成时，施加全额额外伤害
                        double totalDamage = calculateBonusDamageAmount(baseAmount, bonusDamage, 1);

                        event.setAmount((float) totalDamage);
                    }
                }
            }
        }
    }

    /**
     * 计算叠加额外伤害后的总伤害并向下取整；除数因子为 1 时表示全额叠加额外伤害。
     */
    private double calculateBonusDamageAmount(float baseAmount, float bonus, double factor) {
        float totalDamage = (float) (baseAmount + (bonus / factor));

        return Math.floor(totalDamage);
    }

    /**
     * 计算按除数因子缩减后的伤害并向下取整。
     */
    private double calculateReducedDamageAmount(float baseAmount, double factor) {
        float totalDamage = (float) (baseAmount / factor);

        return Math.floor(totalDamage);
    }
}
