package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import se.mickelus.tetra.effect.AbilityUseResult;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 音爆冲击蓄力技能效果。
 * 蓄力释放后向目标方向发射类似监守者的音爆射线，造成音爆伤害与击退。
 */
public class SonicShockEffect extends ChargedAbilityEffect {
    public static final SonicShockEffect instance = new SonicShockEffect();

    // 初始化蓄力时长、冷却、射程、效果键及动作姿势
    public SonicShockEffect() {
        super(60, 0.15D, 450, 1.0D, sonicShockEffect, TargetRequirement.either, UseAnim.SPEAR, "raised");
    }

    // 蓄力完成触发技能释放：仅在服务端执行攻击与结算冷却耐久
    @Override
    public void perform(Player attacker, InteractionHand hand, ItemModularHandheld item, ItemStack itemStack, LivingEntity target, Vec3 hitVec, int chargedTicks) {
        if (!target.level().isClientSide) {
            // 读取音爆效果等级作为技能伤害
            int level = item.getEffectLevel(itemStack, sonicShockEffect);

            this.doSonicBoomAttack(level, attacker, item, itemStack, target);

            // 结算动作、冷却（适配 Tetra 6.14+ 三参签名）、磨合进度与耐久消耗
            attacker.swing(hand, false);
            attacker.getCooldowns().addCooldown(item, this.getCooldown(item, itemStack, attacker));
            item.tickProgression(attacker, itemStack, 1);
            item.applyDamage(10, itemStack, attacker);
        }
    }

    // 执行音爆粒子射线、音效播放、音爆伤害与抗性折算击退
    private AbilityUseResult doSonicBoomAttack(float damage, Player attacker, ItemModularHandheld item, ItemStack itemStack, LivingEntity target) {
        AbilityUseResult result = item.hitEntity(itemStack, attacker, target, 0, 1, 1, 1);

        if (result != AbilityUseResult.fail && attacker.level() instanceof ServerLevel world) {
            // 计算玩家胸口到目标眼部的方向向量并沿路径生成音爆粒子
            Vec3 origin = attacker.position().add(0.0D, 1.6F, 0.0D);
            Vec3 delta = target.getEyePosition().subtract(origin);
            Vec3 direction = delta.normalize();

            for (int i = 1; i < Mth.floor(delta.length()) + 7; i++) {
                Vec3 point = origin.add(direction.scale(i));
                world.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            // 播放监守者音爆音效并对目标造成音爆伤害
            attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.0F);
            target.hurt(target.damageSources().sonicBoom(attacker), damage);

            // 按目标击退抗性折算水平与竖直推力
            double verticalPush = 0.5 * (1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            double horizontalPush = 2.5 * (1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            target.push(direction.x() * horizontalPush, direction.y() * verticalPush, direction.z() * horizontalPush);
        }
        return result;
    }
}
