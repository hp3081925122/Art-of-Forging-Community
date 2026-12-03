package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.effect.ReachingEffect;

/**
 * Tetra 原生增伤词条统一接入处理器：
 * 将 Tetra 原生的「暴击（criticalStrike）」与「延伸/长臂（reaching）」接入 TetraWeaponAttackEvent.Damage，
 * 自动读取实际攻击武器（主手、副手拳套、冲拳、横扫、投掷武器、模块弓箭）并统一计入基础增伤乘区（加算区），
 * 避免各自作为独立乘区叠乘导致数值爆炸。
 */
public class TetraNativeDamageEffectsHandler {

    /**
     * 以高优先级结算 Tetra 原生暴击与延伸增伤，便于普通优先级监听者查询 isCriticalStrike() 并共享同一基础增伤乘区。
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        LivingEntity target = event.getTarget();

        // 1. 暴击（ItemEffect.criticalStrike）：等级为百分数触发概率，效率为暴击总倍率（增量 = 倍率 - 1，计入基础增伤乘区）
        int critLevel = event.getEffectLevel(ItemEffect.criticalStrike);
        if (critLevel > 0 && attacker.getRandom().nextFloat() < critLevel * 0.01D) {
            float critEfficiency = event.getEffectEfficiency(ItemEffect.criticalStrike);
            // 若数据包未配置有效暴击倍率（<= 1.0），按原版暴击保底 1.5 倍（+50% 基础乘区）
            float effectiveCritMultiplier = critEfficiency > 1.0F ? critEfficiency : 1.5F;
            event.addDamageMultiplier(effectiveCritMultiplier - 1.0F);
            event.markCriticalStrike();
            spawnCritFeedback(attacker, target, event.getAttackSource());
        }

        // 2. 延伸/长臂（ItemEffect.reaching）：沿用 Tetra 原版距离对数公式 getOffset(level, distSq)，增量计入基础增伤乘区
        int reachingLevel = event.getEffectLevel(ItemEffect.reaching);
        if (reachingLevel > 0) {
            double distSq = attacker.distanceToSqr(target);
            if (distSq > 1.0D) {
                float projScale = event.getDamageSource().is(DamageTypeTags.IS_PROJECTILE)
                        ? event.getEffectEfficiency(ItemEffect.reaching)
                        : 1.0F;
                float bonusRatio = ReachingEffect.getOffset(reachingLevel, distSq) * projScale;
                if (bonusRatio > 0.0F) {
                    event.addDamageMultiplier(bonusRatio);
                }
            }
        }
    }

    /**
     * 暴击触发时在服务端播放暴击粒子与音效反馈（覆盖拳套连击、冲拳、投掷、远程与常规近战）。
     */
    private static void spawnCritFeedback(
            LivingEntity attacker,
            LivingEntity target,
            TetraWeaponAttackEvent.AttackSource attackSource
    ) {
        if (attacker.level().isClientSide()) {
            return;
        }
        if (attackSource == TetraWeaponAttackEvent.AttackSource.THROWN
                || attackSource == TetraWeaponAttackEvent.AttackSource.PROJECTILE) {
            if (target.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.ENCHANTED_HIT,
                        target.getX(),
                        target.getY(0.5D),
                        target.getZ(),
                        15,
                        0.2D,
                        0.2D,
                        0.2D,
                        0.0D
                );
            }
        } else if (attacker instanceof Player player) {
            player.crit(target);
        } else if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.CRIT,
                    target.getX(),
                    target.getY(0.5D),
                    target.getZ(),
                    10,
                    0.25D,
                    0.25D,
                    0.25D,
                    0.05D
            );
        }
        attacker.level().playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT,
                attacker.getSoundSource(),
                1.0F,
                1.1F
        );
    }
}
