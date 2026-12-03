package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 盛宴效果处理器：玩家攻击命中目标时按概率触发饥饿值结算，并在目标为玩家时削减其饥饿值。
 */
public class FeastingEffect {
    /**
     * 监听 Tetra 武器伤害事件，按概率触发盛宴效果的饥饿值处理逻辑。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        int level = event.getEffectLevel(feastingEffect);
        float eff = event.getEffectEfficiency(feastingEffect);

        if (level > 0 && eff > (target.getRandom().nextFloat() * 100) && attacker instanceof Player player) {
            FoodData playerFood = player.getFoodData();
            player.getFoodData().setFoodLevel(Math.min(playerFood.getFoodLevel() + level, playerFood.getFoodLevel()));

            if (target instanceof Player targetPlayer) {
                FoodData targetFood = targetPlayer.getFoodData();
                targetPlayer.getFoodData().setFoodLevel(Math.max(targetFood.getFoodLevel() - level, 0));
            }
        }
    }
}
