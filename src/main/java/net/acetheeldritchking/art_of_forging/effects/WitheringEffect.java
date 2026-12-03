package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 凋零效果处理器：攻击命中尚未携带凋零状态的目标时，为其施加凋零状态效果。
 */
public class WitheringEffect {
    /**
     * 监听生物受到伤害事件，为未处于凋零状态的受击目标施加凋零效果。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity eAttacker = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (eAttacker instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取衰败效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 凋零状态效果的放大倍率
                int level = item.getEffectLevel(heldStack, decaying);
                // 凋零状态效果的持续秒数
                int efficiency = (int) item.getEffectEfficiency(heldStack, decaying);

                // 效果等级有效且目标当前不具有凋零状态时，施加对应时长与等级的凋零效果
                if (level > 0 && !target.hasEffect(MobEffects.WITHER)) {
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, efficiency * 20,
                            level, true, true, true));
                }
            }
        }
    }
}
