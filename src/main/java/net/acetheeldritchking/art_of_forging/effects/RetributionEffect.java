package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 报应效果处理器：受击时按概率对攻击者反弹伤害并播放荆棘音效。
 */
public class RetributionEffect {
    /**
     * 监听生物受伤事件，检查受击者主手模块化物品并按概率反伤攻击者。
     */
    @SubscribeEvent
    public void onLivingHurtEvent(LivingHurtEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并获取受击者主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = target.getMainHandItem();

            // 检查受击者主手是否为模块化物品并读取报应效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 反弹给攻击者的伤害数值
                int level = item.getEffectLevel(heldStack, retributionEffect);

                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, retributionEffect);

                // 效果等级有效且随机概率命中时，对攻击者造成通用伤害并播放荆棘命中音效
                if (level > 0 && eff > (attacker.getRandom().nextFloat() * 100)) {
                    attacker.hurt(attacker.damageSources().generic(), level);
                    target.level().playSound(null, attacker.getY(), attacker.getY(), attacker.getZ(),
                            SoundEvents.THORNS_HIT, SoundSource.PLAYERS, 0.5F, 1.0F);
                }
            }
        }
    }
}
