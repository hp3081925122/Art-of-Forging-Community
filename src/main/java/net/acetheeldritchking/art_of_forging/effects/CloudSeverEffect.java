package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraSweepEvent;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.particle.CloudSeverSlashParticleOption;
import net.acetheeldritchking.art_of_forging.util.AoFDamageTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;
import se.mickelus.tetra.effect.EffectHelper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「截云」横扫小词条效果处理器：
 * 监听 TetraSweepEvent（包含普通横扫与真实横扫），每次横扫在身前触发交替斜斩
 * （右上→左下 / 左上→右下）的猩红月牙像素粒子刀光，并立即对刀光覆盖范围内的敌方目标
 * 造成 横扫伤害 * 词条等级 / 100 的斩击伤害。
 */
public class CloudSeverEffect {
    /** 防止第三方伤害监听二次回调造成递归 */
    private static final ThreadLocal<Boolean> DISPATCHING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 默认斜砍倾角（度）：-28° 为右上砍向左下，+28° 为左上砍向右下 */
    private static final float SLASH_TILT_DEGREES = 28.0F;

    /** 刀光粒子持续时长（tick），与原版横扫粒子相近的干脆挥斩节奏 */
    private static final int SLASH_PARTICLE_DURATION = 6;

    /** 超过该时间（tick）未再次触发横扫后重置起手方向 */
    private static final long DIRECTION_RESET_TICKS = 160L;

    /** 命中目标时迸发的猩红电弧火星 */
    private static final DustParticleOptions HIT_SPARK =
            new DustParticleOptions(new Vector3f(0.988F, 0.490F, 0.490F), 0.58F);

    private static final Map<UUID, SlashDirectionState> DIRECTION_STATES = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onTetraSweep(TetraSweepEvent event) {
        if (Boolean.TRUE.equals(DISPATCHING.get())) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        Level level = attacker.level();
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack itemStack = event.getItemStack();
        int levelVal = EffectHelper.getEffectLevel(itemStack, EffectGuiStats.cloudSeverEffect);
        if (levelVal <= 0) {
            return;
        }

        float slashDamage = event.getSweepDamage() * (levelVal / 100.0F);
        if (slashDamage <= 0.0F) {
            return;
        }

        DISPATCHING.set(Boolean.TRUE);
        try {
            boolean leftToRight = nextSlashDirection(attacker.getUUID(), level.getGameTime());
            // leftToRight == false -> 右上砍向左下(-28°)；leftToRight == true -> 左上砍向右下(+28°)
            float roll = leftToRight ? SLASH_TILT_DEGREES : -SLASH_TILT_DEGREES;

            float yaw = attacker.getYRot();
            float pitch = attacker.getXRot();
            Vec3 look = Vec3.directionFromRotation(pitch, yaw).normalize();
            Vec3 slashCenter = attacker.getEyePosition()
                    .add(0.0D, -0.30D, 0.0D)
                    .add(look.scale(1.45D));

            // 根据横扫范围缩放月牙刀光尺寸，保持贴身视觉冲击与判定一致
            float scale = Mth.clamp((float) (2.9D + Math.max(0.0D, event.getRange() - 1.0D) * 0.40D), 2.9F, 4.6F);

            // 发送原生定制像素刀光粒子（非弹射物）
            serverLevel.sendParticles(
                    new CloudSeverSlashParticleOption(SLASH_PARTICLE_DURATION, leftToRight, pitch, yaw, roll, scale),
                    slashCenter.x,
                    slashCenter.y,
                    slashCenter.z,
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );

            // 立即对面前月牙刀光覆盖范围内的敌方生物结算斩击伤害（附带真实挥砍武器上下文）
            applySlashDamage(serverLevel, attacker, itemStack, event.getPrimaryTarget(), slashCenter, look, scale, slashDamage);

            // 附加高频清脆剑气破风声
            level.playSound(
                    null,
                    attacker.getX(),
                    attacker.getY(),
                    attacker.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS,
                    0.75F,
                    leftToRight ? 1.42F : 1.28F
            );
        } finally {
            DISPATCHING.set(Boolean.FALSE);
        }
    }

    private static void applySlashDamage(
            ServerLevel serverLevel,
            LivingEntity attacker,
            ItemStack weaponStack,
            LivingEntity primaryTarget,
            Vec3 slashCenter,
            Vec3 look,
            float scale,
            float slashDamage
    ) {
        double slashRadius = Math.max(2.2D, scale * 0.62D + 0.45D);
        AABB slashBox = new AABB(slashCenter, slashCenter).inflate(slashRadius, 1.35D, slashRadius);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                slashBox,
                target -> isValidTarget(attacker, target)
        );
        if (targets.isEmpty()) {
            return;
        }

        DamageSource damageSource = AoFDamageTypes.sweeping(attacker);
        Vec3 attackerPos = attacker.position();
        Vec3 horizLook = new Vec3(look.x, 0.0D, look.z);
        double horizLookLen = horizLook.length();
        Vec3 horizForward = horizLookLen > 1.0E-4D ? horizLook.scale(1.0D / horizLookLen) : Vec3.ZERO;

        try (TetraWeaponAttackContext.Scope attackScope = TetraWeaponAttackContext.push(
                attacker, weaponStack, null, TetraWeaponAttackEvent.AttackSource.SWEEP_ABILITY)) {
            for (LivingEntity target : targets) {
                if (target != primaryTarget && !isInsideSlashArc(target, attackerPos, slashCenter, horizForward, slashRadius)) {
                    continue;
                }

                // 截云使用统一的横扫伤害类型，并清零后恢复原无敌帧，实现穿透无敌帧且不新增无敌帧阻挡连击
                int previousInvul = target.invulnerableTime;
                target.invulnerableTime = 0;
                boolean damaged = target.hurt(damageSource, slashDamage);
                target.invulnerableTime = previousInvul;

                if (damaged) {
                    serverLevel.sendParticles(
                            HIT_SPARK,
                            target.getX(),
                            target.getY(0.55D),
                            target.getZ(),
                            4,
                            0.25D,
                            0.20D,
                            0.25D,
                            0.02D
                    );
                }
            }
        }
    }

    private static boolean isValidTarget(LivingEntity attacker, LivingEntity target) {
        return target.isAlive()
                && !target.isSpectator()
                && target.isPickable()
                && target != attacker
                && !attacker.isAlliedTo(target);
    }

    private static boolean isInsideSlashArc(
            LivingEntity target,
            Vec3 attackerPos,
            Vec3 slashCenter,
            Vec3 horizForward,
            double slashRadius
    ) {
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        double dx = targetCenter.x - slashCenter.x;
        double dz = targetCenter.z - slashCenter.z;
        double maxHoriz = slashRadius + target.getBbWidth() * 0.5D;
        if (dx * dx + dz * dz > maxHoriz * maxHoriz) {
            return false;
        }
        // 贴身目标或处于攻击者前方宽月牙弧内的目标均命中
        Vec3 fromAttacker = new Vec3(targetCenter.x - attackerPos.x, 0.0D, targetCenter.z - attackerPos.z);
        double distSq = fromAttacker.lengthSqr();
        if (distSq <= 1.8D * 1.8D || horizForward.lengthSqr() < 1.0E-4D) {
            return true;
        }
        double cosAngle = fromAttacker.normalize().dot(horizForward);
        return cosAngle >= -0.20D;
    }

    /**
     * 为指定攻击者返回本次挥砍方向（false = 右上→左下，true = 左上→右下），并交替翻转。
     */
    private static boolean nextSlashDirection(UUID attackerId, long gameTime) {
        SlashDirectionState state = DIRECTION_STATES.compute(attackerId, (id, prev) -> {
            if (prev == null || gameTime - prev.lastTick > DIRECTION_RESET_TICKS) {
                return new SlashDirectionState(false, gameTime);
            }
            return new SlashDirectionState(!prev.leftToRight, gameTime);
        });
        if (DIRECTION_STATES.size() > 256) {
            DIRECTION_STATES.entrySet().removeIf(entry -> gameTime - entry.getValue().lastTick > DIRECTION_RESET_TICKS * 4L);
        }
        return state.leftToRight;
    }

    private record SlashDirectionState(boolean leftToRight, long lastTick) {
    }
}
