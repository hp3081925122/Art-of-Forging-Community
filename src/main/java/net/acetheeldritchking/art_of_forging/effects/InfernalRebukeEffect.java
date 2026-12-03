package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.IModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 炼狱斥责效果处理器：受击时按概率击退并点燃攻击者，同时播放格挡音效。
 */
public class InfernalRebukeEffect {
    /**
     * 监听生物受伤事件，检查受击者主手与副手模块化物品（取较高等级）并按概率触发反击击退与火焰点燃。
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
                    int candidateLevel = item.getEffectLevel(candidate, infernalRebukeEffect);
                    if (candidateLevel > bestLevel) {
                        bestLevel = candidateLevel;
                        bestEff = item.getEffectEfficiency(candidate, infernalRebukeEffect);
                    }
                }
            }

            // 效果等级有效且随机概率命中时，击退并点燃攻击者并播放盾牌格挡音效
            if (bestLevel > 0 && bestEff > (attacker.getRandom().nextFloat() * 100)) {
                double xTarget = (int) target.getX();
                double zTarget = (int) target.getZ();
                int xAttacker = (int) attacker.getX();
                int zAttacker = (int) attacker.getZ();

                // 计算并单位化击退方向向量
                Vec3 vec3 = new Vec3(xTarget, 0, zTarget).subtract(xAttacker, 0, zAttacker).normalize();

                attacker.knockback(0.4, vec3.x, vec3.z);
                attacker.setSecondsOnFire(bestLevel);

                // 在受击者位置播放盾牌格挡音效
                target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.5F, 1.0F);
            }
        }
    }
}
