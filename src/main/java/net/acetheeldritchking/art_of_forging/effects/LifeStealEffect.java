package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.LifeStealParticlesS2CPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 生命窃取效果处理器：攻击命中目标时按概率回复攻击者生命值，并播放音效与同步粒子效果。
 */
public class LifeStealEffect {
    /**
     * 监听生物受到伤害事件，按概率触发生命窃取治疗与特效表现。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取生命窃取效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 每次触发回复的固定生命值
                float level = item.getEffectLevel(heldStack, lifeSteal);
                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, lifeSteal);

                // 效果等级有效且随机概率命中时，治疗攻击者、播放音效并发送吸血粒子数据包
                if (level > 0 && eff > (target.getRandom().nextFloat() * 100)) {
                    attacker.heal(level);
                    target.playSound(SoundEvents.WITHER_HURT, 0.2F, 1.0F);

                    // 向追踪该目标的客户端发送生命窃取粒子生成数据包
                    AoFPackets.sendToEntity(new LifeStealParticlesS2CPacket(target.getX(), target.getY(0.5), target.getZ()), target);
                }
            }
        }
    }
}
