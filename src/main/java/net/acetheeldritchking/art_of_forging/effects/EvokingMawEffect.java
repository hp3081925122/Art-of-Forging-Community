package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 唤魔尖牙效果处理器：攻击命中目标时为目标施加唤魔尖牙状态效果。
 */
public class EvokingMawEffect {
    /**
     * 监听生物受到伤害事件，在服务端对受击目标施加唤魔尖牙状态效果。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity eAttacker = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (eAttacker instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取唤魔尖牙效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 生成尖牙数量对应的状态效果倍率
                int level = item.getEffectLevel(heldStack, evokingMaw);
                // 尖牙状态效果持续秒数
                int eff = (int) item.getEffectEfficiency(heldStack, evokingMaw);

                // 仅在服务端且效果等级有效时，向目标施加隐藏粒子与图标的唤魔尖牙状态
                if (level > 0 && !attacker.level().isClientSide()) {
                    target.addEffect(new MobEffectInstance
                            (PotionEffects.EVOKING_MAW.get(), eff * 20, level,
                                    false, false, false));
                }
            }
        }
    }
}
