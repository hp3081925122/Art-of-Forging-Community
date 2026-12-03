package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.LifeStealParticlesS2CPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 生命窃取效果处理器：攻击命中目标时按概率回复攻击者生命值，并播放音效与同步粒子效果。
 */
public class LifeStealEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，按实际攻击武器参数触发生命窃取治疗与特效表现。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        // 每次触发回复的固定生命值
        float level = event.getEffectLevel(lifeSteal);
        // 效果触发的百分比概率
        float eff = event.getEffectEfficiency(lifeSteal);

        // 效果等级有效且随机概率命中时，治疗攻击者、播放音效并发送吸血粒子数据包
        if (level > 0 && eff > (target.getRandom().nextFloat() * 100)) {
            attacker.heal(level);
            target.playSound(SoundEvents.WITHER_HURT, 0.2F, 1.0F);

            // 向追踪该目标的客户端发送生命窃取粒子生成数据包
            AoFPackets.sendToEntity(new LifeStealParticlesS2CPacket(target.getX(), target.getY(0.5), target.getZ()), target);
        }
    }
}
