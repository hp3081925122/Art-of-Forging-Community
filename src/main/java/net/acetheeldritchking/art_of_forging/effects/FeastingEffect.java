package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 盛宴效果处理器：玩家攻击命中目标时按概率触发饥饿值结算，并在目标为玩家时削减其饥饿值。
 */
public class FeastingEffect {
    /**
     * 监听生物受到伤害事件，按概率触发盛宴效果的饥饿值处理逻辑。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取盛宴效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 饥饿值固定变动量
                int level = item.getEffectLevel(heldStack, feastingEffect);

                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, feastingEffect);

                // 效果等级有效、概率命中且攻击者为玩家时处理饥饿值
                if (level > 0 && eff > (target.getRandom().nextFloat() * 100) && attacker instanceof Player player) {
                    FoodData playerFood = player.getFoodData();

                    // 按原有逻辑设置攻击者饥饿值
                    player.getFoodData().setFoodLevel(Math.min(playerFood.getFoodLevel() + level, playerFood.getFoodLevel()));

                    // 若受击目标同样为玩家，则扣除其饥饿值且不低于零
                    if (target instanceof Player targetPlayer) {
                        FoodData targetFood = targetPlayer.getFoodData();
                        targetPlayer.getFoodData().setFoodLevel(Math.max(targetFood.getFoodLevel() - level, 0));
                    }
                }
            }
        }
    }
}
