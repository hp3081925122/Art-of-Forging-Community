package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.effect.ItemEffectHandler;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.sonicShockEffect;

/**
 * 音波尖啸（art_of_forging:sonic_shock）蓄力技能效果：
 * 1. 无需瞄准实体或方块（TargetRequirement.none），蓄力完成后即可沿视线方向释放穿透音爆射线；
 * 2. 伤害按「攻击力 * 词条等级%」结算，并自动接入 TetraWeaponAttackEvent 与基础增伤乘区；
 * 3. 命中沿途全部合法敌人，施加受击退抗性折算的温和击退并触发 Tetra 原生命中特效。
 */
public class SonicShockEffect extends ChargedAbilityEffect {
    public static final SonicShockEffect instance = new SonicShockEffect();

    private static final Logger LOGGER = LogUtils.getLogger();
    // 音爆射线穿透射程（格）与沿途命中半径（格）
    private static final double BEAM_RANGE = 16.0D;
    private static final double BEAM_HIT_RADIUS = 1.15D;

    // 初始化蓄力时长、冷却、目标要求（none：无需瞄准目标即可释放）与动作姿势
    public SonicShockEffect() {
        super(60, 0.15D, 450, 1.0D, sonicShockEffect, TargetRequirement.none, UseAnim.SPEAR, "raised");
    }

    /**
     * 统一拦截八参主释放入口：无论准星指向实体、方块还是空气，蓄力达标后均可直接发射音爆。
     */
    @Override
    public void perform(
            Player attacker,
            InteractionHand hand,
            ItemModularHandheld item,
            ItemStack itemStack,
            @Nullable LivingEntity target,
            @Nullable BlockPos targetPos,
            @Nullable Vec3 hitVec,
            int chargedTicks
    ) {
        if (!attacker.level().isClientSide && attacker.level() instanceof ServerLevel serverLevel) {
            int level = item.getEffectLevel(itemStack, sonicShockEffect);
            if (level > 0) {
                double baseAttack = GauntletFlurryEffect.computeHandAttackDamage(attacker, hand, itemStack);
                float damage = Math.max(1.0F, (float) (baseAttack * (level / 100.0D)));
                this.doSonicBoomAttack(serverLevel, damage, attacker, hand, itemStack, target);
            }
            item.tickProgression(attacker, itemStack, 1);
            item.applyDamage(10, itemStack, attacker);
        }

        // 结算挥动动画与冷却（客户端与服务端保持一致）
        attacker.swing(hand, false);
        attacker.getCooldowns().addCooldown(item, this.getCooldown(item, itemStack, attacker));
    }

    /**
     * 沿玩家视线（若准星正对实体则精准对齐该目标眼部）发射穿透音爆粒子射线，
     * 对沿途全部合法目标结算音爆伤害与受击退抗性折算的推力。
     */
    private void doSonicBoomAttack(
            ServerLevel world,
            float damage,
            Player attacker,
            InteractionHand hand,
            ItemStack itemStack,
            @Nullable LivingEntity aimedTarget
    ) {
        Vec3 origin = attacker.getEyePosition().subtract(0.0D, 0.2D, 0.0D);
        Vec3 direction;
        if (aimedTarget != null && aimedTarget.isAlive()) {
            Vec3 toTarget = aimedTarget.getEyePosition().subtract(origin);
            direction = toTarget.lengthSqr() > 1.0E-5D ? toTarget.normalize() : attacker.getLookAngle().normalize();
        } else {
            Vec3 look = attacker.getLookAngle();
            direction = look.lengthSqr() > 1.0E-5D
                    ? look.normalize()
                    : Vec3.directionFromRotation(attacker.getXRot(), attacker.getYRot()).normalize();
        }

        Vec3 end = origin.add(direction.scale(BEAM_RANGE));

        // 沿 16 格直线路径生成监守者音爆环粒子
        int steps = Mth.floor(BEAM_RANGE);
        for (int i = 1; i <= steps; i++) {
            Vec3 point = origin.add(direction.scale(i));
            world.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        // 播放监守者音爆音效
        world.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.0F);

        // 扫描射线胶囊范围内的所有合法目标（保留去重且顺序稳定）
        AABB searchBox = new AABB(origin, end).inflate(BEAM_HIT_RADIUS + 0.5D);
        List<LivingEntity> candidates = world.getEntitiesOfClass(
                LivingEntity.class, searchBox, entity -> canHit(attacker, entity));

        Set<LivingEntity> victims = new LinkedHashSet<>();
        if (aimedTarget != null && canHit(attacker, aimedTarget)
                && aimedTarget.distanceToSqr(attacker) <= (BEAM_RANGE + 1.5D) * (BEAM_RANGE + 1.5D)) {
            victims.add(aimedTarget);
        }
        for (LivingEntity candidate : candidates) {
            AABB targetBox = candidate.getBoundingBox().inflate(BEAM_HIT_RADIUS);
            if (targetBox.contains(origin) || targetBox.contains(end) || targetBox.clip(origin, end).isPresent()) {
                victims.add(candidate);
            }
        }

        // 推入真实武器攻击上下文，使音爆完整联动 TetraWeaponAttackEvent 与基础增伤乘区
        int hitCount = 0;
        try (TetraWeaponAttackContext.Scope ignored = TetraWeaponAttackContext.push(
                attacker, itemStack, hand, TetraWeaponAttackEvent.AttackSource.ABILITY_HIT)) {
            for (LivingEntity victim : victims) {
                if (victim.hurt(victim.damageSources().sonicBoom(attacker), damage)) {
                    hitCount++;
                    ItemEffectHandler.applyHitEffects(itemStack, victim, attacker);
                }
                // 按目标击退抗性折算温和推力并同步速度标记
                double resist = Math.max(0.0D, 1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                if (resist > 0.01D) {
                    double horizontalPush = 1.15D * resist;
                    double verticalPush = 0.35D * resist;
                    victim.push(direction.x * horizontalPush,
                            Math.max(0.12D * resist, direction.y * verticalPush),
                            direction.z * horizontalPush);
                    victim.hurtMarked = true;
                }
            }
        }

        LOGGER.debug("Sonic shock fired by {} on {}: damage={}, hits={}",
                attacker.getScoreboardName(), hand, damage, hitCount);
    }

    private static boolean canHit(Player attacker, LivingEntity candidate) {
        if (candidate == attacker || !candidate.isAlive() || candidate instanceof ArmorStand || attacker.isAlliedTo(candidate)) {
            return false;
        }
        if (candidate instanceof Player other && (other.isCreative() || other.isSpectator() || !attacker.canHarmPlayer(other))) {
            return false;
        }
        if (candidate instanceof OwnableEntity ownable && attacker.getUUID().equals(ownable.getOwnerUUID())) {
            return false;
        }
        return true;
    }
}
