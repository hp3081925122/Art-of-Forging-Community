package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.soulCharge.PlayerSoulChargeProvider;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.SoulChargedParticlesS2CPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.effect.AbilityUseResult;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.items.modular.ModularItem;

import java.util.List;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 灵魂充能蓄力技能效果。
 * 移除对 Soul Fire'd 的硬依赖，改用原版点燃与灵魂火焰粒子表现。
 */
public class SoulChargedEffect extends ChargedAbilityEffect {
    public static final SoulChargedEffect instance = new SoulChargedEffect();

    public SoulChargedEffect() {
        super(20, 0.15D, 50, 8.0D, soulChargedEffect, TargetRequirement.either, UseAnim.BOW, "raised");
    }

    // 击杀生物时积累灵魂充能层数
    @SubscribeEvent
    public void onLivingDeathEvent(LivingDeathEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            if (heldStack.getItem() instanceof ModularItem item) {
                int level = item.getEffectLevel(heldStack, soulChargedEffect);

                if (level >= 2 && attacker instanceof Player player) {
                    player.getCapability(PlayerSoulChargeProvider.PLAYER_SOUL_CHARGE).ifPresent(soulCharge -> {
                        soulCharge.addSoulCharge(1);

                        if (soulCharge.getSoulCharge() >= 5) {
                            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                    SoundEvents.BLAZE_HURT, SoundSource.PLAYERS, 1.0F, 0.8F);
                        }
                    });
                }
            }
        }
    }

    @Override
    public void perform(Player attacker, InteractionHand hand, ItemModularHandheld item, ItemStack itemStack, LivingEntity target, Vec3 hitVec, int chargedTicks) {
        if (!target.level().isClientSide()) {
            attacker.getCapability(PlayerSoulChargeProvider.PLAYER_SOUL_CHARGE).ifPresent(soulCharge -> {
                // 范围攻击半径与高度
                double radius = 5;
                double height = 2;

                double attackerX = attacker.getX();
                double attackerY = attacker.getY(0.5D);
                double attackerZ = attacker.getZ();

                // 燃烧时长与魔法伤害
                int level = item.getEffectLevel(itemStack, soulChargedEffect);
                float eff = item.getEffectEfficiency(itemStack, soulChargedEffect);

                if (soulCharge.getSoulCharge() >= 5) {
                    soulCharge.resetSoulCharge();

                    this.doAoeAttack(radius, height, radius, level * 2, eff,
                            attacker, hand, item, itemStack, target, hitVec);
                    if (attacker instanceof ServerPlayer serverPlayer) {
                        this.playSoundsAndParticles(attackerX, attackerY, attackerZ, serverPlayer);
                    }
                }
            });
        }

        // 挥动武器、进入技能冷却、推进模块磨合进度并消耗耐久
        attacker.swing(hand, false);
        attacker.getCooldowns().addCooldown(item, this.getCooldown(item, itemStack, attacker));
        item.tickProgression(attacker, itemStack, 2);
        item.applyDamage(2, itemStack, attacker);
    }

    // 执行范围灵魂火焰爆发攻击
    private AbilityUseResult doAoeAttack(double x, double y, double z, int seconds, float damage, Player attacker, InteractionHand hand, ItemModularHandheld item, ItemStack itemStack, LivingEntity target, Vec3 hitVec) {
        AbilityUseResult result = item.hitEntity(itemStack, attacker, target, 1, 1, 1, 1);

        if (result != AbilityUseResult.fail) {
            AABB aoeAttack = new AABB(hitVec, hitVec).inflate(x * 2, y, z * 2);
            List<LivingEntity> targets = attacker.level().getEntitiesOfClass(
                    LivingEntity.class, aoeAttack, entity -> entity != attacker
            );

            for (LivingEntity livingTarget : targets) {
                igniteWithSoulFlame(livingTarget, seconds);
                livingTarget.hurt(livingTarget.damageSources().magic(), damage);
            }
        }
        return result;
    }

    // 充能就绪时在服务端为玩家周围生成灵魂火焰粒子
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player.level() instanceof ServerLevel world)) {
            return;
        }

        ItemStack heldStack = event.player.getMainHandItem();

        if (heldStack.getItem() instanceof ModularItem item) {
            int level = item.getEffectLevel(heldStack, soulChargedEffect);

            double posX = event.player.getX();
            double posY = event.player.getY(0.5D);
            double posZ = event.player.getZ();

            if (level >= 2) {
                event.player.getCapability(PlayerSoulChargeProvider.PLAYER_SOUL_CHARGE).ifPresent(soulCharge -> {
                    if (soulCharge.getSoulCharge() >= 5) {
                        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, posX, posY, posZ,
                                1, 0.5D, 0.5D, 0.5D, 0.0D);
                    }
                });
            }
        }
    }

    // 满层灵魂充能状态下攻击目标时附加灵魂火焰燃烧效果
    @SubscribeEvent
    public void onLivingAttackEvent(LivingAttackEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            if (heldStack.getItem() instanceof ModularItem item) {
                float level = item.getEffectLevel(heldStack, soulChargedEffect);
                int seconds = (int) (level * 2);

                if (level >= 2 && attacker instanceof Player player) {
                    player.getCapability(PlayerSoulChargeProvider.PLAYER_SOUL_CHARGE).ifPresent(soulCharge -> {
                        if (soulCharge.getSoulCharge() >= 5) {
                            igniteWithSoulFlame(target, seconds);
                        }
                    });
                }
            }
        }
    }

    // 使用原版点燃并附带灵魂火焰粒子替代外部 Soul Fire'd 前置
    private static void igniteWithSoulFlame(LivingEntity target, int seconds) {
        if (seconds <= 0) {
            return;
        }
        target.setSecondsOnFire(seconds);
        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    target.getX(),
                    target.getY(0.5D),
                    target.getZ(),
                    8,
                    0.35D,
                    0.5D,
                    0.35D,
                    0.02D
            );
        }
    }

    // 播放灵魂充能爆发音效与粒子包
    private void playSoundsAndParticles(double x, double y, double z, ServerPlayer player) {
        AoFPackets.sendToPlayer(new SoulChargedParticlesS2CPacket(x, y, z), player);
        player.level().playSound(null, x, y, z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
