package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.IModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 报应效果处理器：受击时按概率对攻击者反弹伤害并播放荆棘音效。
 */
public class RetributionEffect {
    /**
     * 监听生物受伤事件，检查受击者主手与副手模块化物品（取较高等级）并按概率反伤攻击者。
     */
    @SubscribeEvent
    public void onLivingHurtEvent(LivingHurtEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并检查受击者双手的模块化物品
        if (attackingEntity instanceof LivingEntity attacker) {
            int bestLevel = 0;
            float bestEff = 0.0F;
            for (ItemStack candidate : new ItemStack[]{target.getMainHandItem(), target.getOffhandItem()}) {
                if (candidate.getItem() instanceof IModularItem item && !item.isBroken(candidate)) {
                    int candidateLevel = item.getEffectLevel(candidate, retributionEffect);
                    if (candidateLevel > bestLevel) {
                        bestLevel = candidateLevel;
                        bestEff = item.getEffectEfficiency(candidate, retributionEffect);
                    }
                }
            }

            // 效果等级有效且随机概率命中时，对攻击者造成通用伤害并播放荆棘命中音效
            if (bestLevel > 0 && bestEff > (attacker.getRandom().nextFloat() * 100)) {
                attacker.hurt(attacker.damageSources().generic(), bestLevel);
                target.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                        SoundEvents.THORNS_HIT, SoundSource.PLAYERS, 0.5F, 1.0F);
            }
        }
    }
}
