package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.subjugation.PlayerSubjugationProvider;
import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.effect.AbilityUseResult;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 镇压蓄力技能效果。
 * 命中目标累计镇压层数并在满层时施加“锁定”状态，随后可通过蓄力对锁定目标造成魔法伤害与多重减益。
 */
public class SubjugationEffect extends ChargedAbilityEffect {
    public static final SubjugationEffect instance = new SubjugationEffect();

    // 初始化蓄力时长、冷却、距离与目标要求（仅对实体生效）
    public SubjugationEffect() {
        super(20, 0.15D, 100, 1.0D, subjugationEffect, TargetRequirement.entity, UseAnim.SPEAR, "raised");
    }

    // 攻击命中生物时累加镇压层数，叠满 10 层时给目标施加锁定状态
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取镇压等级与状态持续秒数
                int level = item.getEffectLevel(heldStack, subjugationEffect);
                int eff = (int) item.getEffectEfficiency(heldStack, subjugationEffect);

                if (level > 0 && !attacker.level().isClientSide() && attacker instanceof Player player) {
                    player.getCapability(PlayerSubjugationProvider.PLAYER_SUBJUGATION).ifPresent(subjugation -> {
                        subjugation.addSubjugation(1);

                        if (subjugation.getSubjugation() == 10) {
                            target.addEffect(new MobEffectInstance(PotionEffects.TARGETED.get(), eff * 20, 0,
                                    false, false, true));
                        }
                    });
                }
            }
        }
    }

    // 蓄力释放镇压技能：若满层且目标已被锁定，则清空层数并触发终结打击
    @Override
    public void perform(Player attacker, InteractionHand hand, ItemModularHandheld item, ItemStack itemStack, LivingEntity target, Vec3 hitVec, int chargedTicks) {
        if (!target.level().isClientSide()) {
            attacker.getCapability(PlayerSubjugationProvider.PLAYER_SUBJUGATION).ifPresent(subjugation -> {
                double attackerX = attacker.getX();
                double attackerY = attacker.getY(0.5D);
                double attackerZ = attacker.getZ();

                // 读取伤害与减益持续时长
                int level = item.getEffectLevel(itemStack, subjugationEffect);
                int eff = (int) item.getEffectEfficiency(itemStack, subjugationEffect);

                if (subjugation.getSubjugation() == 10 && target.hasEffect(PotionEffects.TARGETED.get())) {
                    subjugation.resetSubjugation();

                    this.performAttack(attacker, item, itemStack, target, eff, level);
                    if (attacker instanceof ServerPlayer serverPlayer) {
                        this.playSounds(attackerX, attackerY, attackerZ, serverPlayer);
                    }
                }
            });
        }

        // 结算挥动、冷却（适配 Tetra 6.14+ 三参签名）、磨合进度与耐久消耗
        attacker.swing(hand, false);
        attacker.getCooldowns().addCooldown(item, this.getCooldown(item, itemStack, attacker));
        item.tickProgression(attacker, itemStack, 2);
        item.applyDamage(2, itemStack, attacker);
    }

    // 对锁定目标施加虚弱、缓慢、失明与魔法伤害，并回复攻击者生命
    private AbilityUseResult performAttack(Player attacker, ItemModularHandheld item, ItemStack itemStack, LivingEntity target, int duration, float damage) {
        AbilityUseResult result = item.hitEntity(itemStack, attacker, target, 0, 0F, 0F);

        if (result != AbilityUseResult.fail) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration * 20, 1,
                    true, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration * 20, 1,
                    true, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration * 20, 1,
                    true, true, true));

            target.hurt(target.damageSources().magic(), damage);
            attacker.heal(5);
        }

        return result;
    }

    // 镇压层数叠满时在服务端为玩家周围生成绯红孢子提示粒子
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player.level() instanceof ServerLevel world)) {
            return;
        }

        ItemStack heldStack = event.player.getMainHandItem();

        if (heldStack.getItem() instanceof ModularItem item) {
            int level = item.getEffectLevel(heldStack, subjugationEffect);

            double posX = event.player.getX();
            double posY = event.player.getY(0.5D);
            double posZ = event.player.getZ();

            if (level >= 2) {
                event.player.getCapability(PlayerSubjugationProvider.PLAYER_SUBJUGATION).ifPresent(subjugation -> {
                    if (subjugation.getSubjugation() >= 10) {
                        world.sendParticles(ParticleTypes.CRIMSON_SPORE, posX, posY, posZ,
                                1, 0.1D, 0.1D, 0.1D, 0.0D);
                    }
                });
            }
        }
    }

    // 播放镇压技能触发音效
    private void playSounds(double x, double y, double z, ServerPlayer player) {
        player.level().playSound(null, x, y, z, SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 1.0F, 0.5F);
    }
}
