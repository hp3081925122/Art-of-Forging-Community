package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 炼狱斥责效果处理器：受击时按概率击退并点燃攻击者，同时播放格挡音效。
 */
public class InfernalRebukeEffect {
    /**
     * 监听生物受伤事件，检查受击者主手模块化物品并按概率触发反击击退与火焰点燃。
     */
    @SubscribeEvent
    public void onLivingHurtEvent(LivingHurtEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅处理由生物发起的攻击，并获取受击者主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = target.getMainHandItem();

            // 检查受击者主手是否为模块化物品并读取炼狱斥责效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 攻击者被点燃的持续秒数
                int level = item.getEffectLevel(heldStack, infernalRebukeEffect);

                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, infernalRebukeEffect);

                // 获取受击者水平整点坐标
                double xTarget = (int) target.getX();
                double zTarget = (int) target.getZ();
                // 获取攻击者水平整点坐标
                int xAttacker = (int) attacker.getX();
                int zAttacker = (int) attacker.getZ();

                // 计算并单位化击退方向向量
                Vec3 vec3 = new Vec3(xTarget, 0, zTarget).subtract(xAttacker, 0, zAttacker).normalize();

                // 效果等级有效且随机概率命中时，击退并点燃攻击者并播放盾牌格挡音效
                if (level > 0 && eff > (attacker.getRandom().nextFloat() * 100)) {
                    attacker.knockback(0.4, vec3.x, vec3.z);
                    attacker.setSecondsOnFire(level);

                    // 在受击者位置播放盾牌格挡音效
                    target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.5F, 1.0F);
                }
            }
        }
    }
}
