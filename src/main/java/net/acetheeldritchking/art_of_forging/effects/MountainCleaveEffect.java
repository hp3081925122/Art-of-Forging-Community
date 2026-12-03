package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraSweepEvent;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.particle.EarthquakeBlockParticleOption;
import net.acetheeldritchking.art_of_forging.particle.MountainCleaveSlashParticleOption;
import net.acetheeldritchking.art_of_forging.util.AoFDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;
import se.mickelus.tetra.ServerScheduler;
import se.mickelus.tetra.effect.EffectHelper;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「劈山」横扫小词条效果处理器：
 * 监听 TetraSweepEvent（包含横扫与真实横扫），按 词条等级% 的概率触发开山裂地纵劈，
 * 在玩家正前方路径上波浪式“震出”地表方块（纯视觉不破坏地形），并对沿途敌人造成
 * 横扫伤害 * 词条效率% 的统一横扫伤害与受击退抗性影响的震地浮空冲击。
 */
public class MountainCleaveEffect {
    /** 防止第三方伤害监听二次回调造成递归 */
    private static final ThreadLocal<Boolean> DISPATCHING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 裂地冲击波总推进段数（每 tick 推进 1.45 格，12 波配合 ±3.2 格宽度总覆盖约 20 格长 × 6.4 格宽） */
    private static final int WAVE_STEPS = 12;
    private static final double START_DISTANCE = 1.6D;
    private static final double STEP_DISTANCE = 1.45D;
    private static final double WAVE_HALF_WIDTH = 3.2D;

    /** 寒夜裂谷剑气配色粒子 */
    private static final DustParticleOptions FROST_MIST =
            new DustParticleOptions(new Vector3f(0.769F, 0.918F, 1.0F), 0.95F);
    private static final DustParticleOptions ABYSS_MIST =
            new DustParticleOptions(new Vector3f(0.282F, 0.431F, 0.608F), 1.15F);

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
        int chanceLevel = EffectHelper.getEffectLevel(itemStack, EffectGuiStats.mountainCleaveEffect);
        if (chanceLevel <= 0) {
            return;
        }
        float damagePercent = EffectHelper.getEffectEfficiency(itemStack, EffectGuiStats.mountainCleaveEffect);
        if (damagePercent <= 0.0F) {
            return;
        }

        // 词条等级决定触发概率（如 30 -> 30%）
        double triggerChance = Mth.clamp(chanceLevel / 100.0D, 0.0D, 1.0D);
        if (attacker.getRandom().nextDouble() >= triggerChance) {
            return;
        }

        // 词条效率决定横扫伤害倍率（如 150 -> 150% 横扫伤害）
        float cleaveDamage = event.getSweepDamage() * (damagePercent / 100.0F);
        if (cleaveDamage <= 0.0F) {
            return;
        }

        DISPATCHING.set(Boolean.TRUE);
        try {
            triggerMountainCleave(serverLevel, attacker, itemStack.copy(), event.getRange(), cleaveDamage);
        } finally {
            DISPATCHING.set(Boolean.FALSE);
        }
    }

    private static void triggerMountainCleave(
            ServerLevel serverLevel,
            LivingEntity attacker,
            ItemStack weaponSnapshot,
            double sweepRange,
            float cleaveDamage
    ) {
        float yaw = attacker.getYRot();
        float yawRad = yaw * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad)).normalize();
        Vec3 right = new Vec3(-Mth.cos(yawRad), 0.0D, -Mth.sin(yawRad)).normalize();
        Vec3 originPos = attacker.position();

        // 1. 起手巨型垂直纵劈像素刀光（从头顶劈入正前方大地，配合翻倍裂谷尺度放大）
        float slashScale = Mth.clamp((float) (5.8D + Math.max(0.0D, sweepRange - 1.0D) * 0.55D), 5.8F, 7.8F);
        Vec3 slashPos = attacker.getEyePosition()
                .add(0.0D, -0.15D, 0.0D)
                .add(forward.scale(3.2D));
        serverLevel.sendParticles(
                new MountainCleaveSlashParticleOption(8, yaw, slashScale),
                slashPos.x,
                slashPos.y,
                slashPos.z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        // 起手重斩 + 浑厚大地裂鸣复合音效
        serverLevel.playSound(
                null,
                attacker.getX(),
                attacker.getY(),
                attacker.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS,
                1.0F,
                0.72F
        );
        serverLevel.playSound(
                null,
                slashPos.x,
                originPos.y,
                slashPos.z,
                SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS,
                0.42F,
                0.65F
        );

        // 2. 沿前方路径分 12 波逐 tick 向前撕开翻倍裂地冲击波，同一次劈山对每个目标最多结算 1 次伤害
        Set<Integer> hitEntityIds = Collections.newSetFromMap(new ConcurrentHashMap<>());
        for (int step = 0; step < WAVE_STEPS; step++) {
            final int waveIndex = step;
            Runnable waveTask = () -> {
                if (attacker.isRemoved() || attacker.level() != serverLevel) {
                    return;
                }
                executeWaveStep(serverLevel, attacker, weaponSnapshot, originPos, forward, right, yaw, waveIndex, cleaveDamage, hitEntityIds);
            };
            if (step == 0) {
                waveTask.run();
            } else {
                ServerScheduler.schedule(step, waveTask);
            }
        }
    }

    private static void executeWaveStep(
            ServerLevel serverLevel,
            LivingEntity attacker,
            ItemStack weaponSnapshot,
            Vec3 originPos,
            Vec3 forward,
            Vec3 right,
            float yaw,
            int waveIndex,
            float cleaveDamage,
            Set<Integer> hitEntityIds
    ) {
        RandomSource random = serverLevel.getRandom();
        double dist = START_DISTANCE + waveIndex * STEP_DISTANCE;
        double cx = originPos.x + forward.x * dist;
        double cz = originPos.z + forward.z * dist;

        // 寻地定位当前波次所在处的真实地表高度与材质
        BlockPos centerGround = findSurfaceBlock(serverLevel, cx, originPos.y, cz);
        double surfaceY = centerGround != null ? centerGround.getY() + 1.0D : originPos.y;
        BlockState centerState = centerGround != null ? serverLevel.getBlockState(centerGround) : Blocks.STONE.defaultBlockState();

        // A. 左右两侧呈宽阔 V 形外翻“震出”实体感 3D 地表方块（匹配翻倍后的 ±3.2 格裂谷宽度，纯视觉不破坏地形）
        float waveIntensity = 0.85F + 0.35F * Mth.sin((waveIndex + 1) / (float) WAVE_STEPS * Mth.PI);
        for (int sideSign : new int[]{-1, 1}) {
            // 内排：靠近裂隙边缘的高耸翻涌岩块
            spawnQuakeBlock(
                    serverLevel,
                    cx + right.x * sideSign * (1.15D + random.nextDouble() * 0.40D) + forward.x * (random.nextDouble() - 0.5D) * 0.65D,
                    surfaceY,
                    cz + right.z * sideSign * (1.15D + random.nextDouble() * 0.40D) + forward.z * (random.nextDouble() - 0.5D) * 0.65D,
                    centerState,
                    yaw,
                    sideSign,
                    (0.85F + random.nextFloat() * 0.50F) * waveIntensity,
                    0.95F + random.nextFloat() * 0.30F,
                    20 + random.nextInt(6),
                    random
            );
            // 外排：外侧更宽阔、倾角更大的飞翻碎岩块，形成震撼的“劈山裂谷”层次感
            spawnQuakeBlock(
                    serverLevel,
                    cx + right.x * sideSign * (2.35D + random.nextDouble() * 0.60D) + forward.x * (random.nextDouble() - 0.5D) * 0.75D,
                    surfaceY,
                    cz + right.z * sideSign * (2.35D + random.nextDouble() * 0.60D) + forward.z * (random.nextDouble() - 0.5D) * 0.75D,
                    centerState,
                    yaw,
                    sideSign,
                    (0.48F + random.nextFloat() * 0.36F) * waveIntensity,
                    0.78F + random.nextFloat() * 0.26F,
                    16 + random.nextInt(6),
                    random
            );
        }

        // 裂隙中轴每波震出一块碎裂隆起岩块，避免宽阔裂谷中央显得空旷
        spawnQuakeBlock(
                serverLevel,
                cx + right.x * (random.nextDouble() - 0.5D) * 0.90D + forward.x * (random.nextDouble() - 0.5D) * 0.55D,
                surfaceY,
                cz + right.z * (random.nextDouble() - 0.5D) * 0.90D + forward.z * (random.nextDouble() - 0.5D) * 0.55D,
                centerState,
                yaw + (random.nextFloat() - 0.5F) * 50.0F,
                random.nextBoolean() ? 1 : -1,
                (0.50F + random.nextFloat() * 0.30F) * waveIntensity,
                0.68F + random.nextFloat() * 0.20F,
                15 + random.nextInt(5),
                random
        );

        // B. 裂隙中轴与两侧迸射真实地表碎渣 + 千夜寒玄蓝霜雾粒子
        serverLevel.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, centerState),
                cx,
                surfaceY + 0.20D,
                cz,
                14,
                1.25D,
                0.35D,
                1.25D,
                0.22D
        );
        serverLevel.sendParticles(FROST_MIST, cx, surfaceY + 0.40D, cz, 7, 0.95D, 0.42D, 0.95D, 0.05D);
        serverLevel.sendParticles(ABYSS_MIST, cx, surfaceY + 0.30D, cz, 6, 1.15D, 0.28D, 1.15D, 0.04D);

        // 依据地表真实材质播放崩裂音效（每 3 波触发一次避免音轨过载）
        if (waveIndex % 3 == 0) {
            serverLevel.playSound(
                    null,
                    cx,
                    surfaceY,
                    cz,
                    centerState.getSoundType().getBreakSound(),
                    SoundSource.BLOCKS,
                    0.90F,
                    0.62F + random.nextFloat() * 0.20F
            );
        }

        // C. 对该波次覆盖范围内的敌方生物造成劈山伤害（统一横扫伤害类型）与适度震地浮空
        AABB waveBox = new AABB(
                cx - WAVE_HALF_WIDTH,
                surfaceY - 1.5D,
                cz - WAVE_HALF_WIDTH,
                cx + WAVE_HALF_WIDTH,
                surfaceY + 3.4D,
                cz + WAVE_HALF_WIDTH
        );
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                waveBox,
                target -> isValidTarget(attacker, target, hitEntityIds)
        );
        if (targets.isEmpty()) {
            return;
        }

        DamageSource damageSource = AoFDamageTypes.sweeping(attacker);
        try (TetraWeaponAttackContext.Scope attackScope = TetraWeaponAttackContext.push(
                attacker, weaponSnapshot, null, TetraWeaponAttackEvent.AttackSource.SWEEP_ABILITY)) {
            for (LivingEntity target : targets) {
                hitEntityIds.add(target.getId());

                // 暂存并绕开同 tick 横扫无敌帧，防止近处目标被主横扫无敌帧吞掉劈山伤害
                int prevInvul = target.invulnerableTime;
                target.invulnerableTime = 0;
                boolean damaged = target.hurt(damageSource, cleaveDamage);
                target.invulnerableTime = Math.max(prevInvul, target.invulnerableTime);

                if (damaged) {
                    // 受击退抗性约束的轻微震地浮空（不超高击飞）
                    double kbResist = Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
                    double lift = 0.30D * (1.0D - kbResist);
                    if (lift > 0.02D) {
                        Vec3 curVel = target.getDeltaMovement();
                        target.setDeltaMovement(curVel.x, Math.max(curVel.y, lift), curVel.z);
                        target.hurtMarked = true;
                    }
                    serverLevel.sendParticles(
                            FROST_MIST,
                            target.getX(),
                            target.getY(0.55D),
                            target.getZ(),
                            5,
                            0.28D,
                            0.25D,
                            0.28D,
                            0.03D
                    );
                }
            }
        }
    }

    private static void spawnQuakeBlock(
            ServerLevel serverLevel,
            double x,
            double fallbackSurfaceY,
            double z,
            BlockState fallbackState,
            float yaw,
            int sideSign,
            float riseHeight,
            float scale,
            int duration,
            RandomSource random
    ) {
        BlockPos localGround = findSurfaceBlock(serverLevel, x, fallbackSurfaceY, z);
        double spawnY = localGround != null ? localGround.getY() + 0.5D : fallbackSurfaceY - 0.5D;
        BlockState state = localGround != null ? serverLevel.getBlockState(localGround) : fallbackState;
        if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) {
            state = fallbackState;
        }

        // 左侧(sideSign=-1)向左外翻(负Z倾角)，右侧(sideSign=+1)向右外翻(正Z倾角)，自然呈现劈山外掀姿态
        float tiltZ = sideSign * (18.0F + random.nextFloat() * 26.0F);
        float tiltX = (random.nextFloat() - 0.35F) * 28.0F;
        float blockYaw = yaw + (random.nextFloat() - 0.5F) * 22.0F;

        serverLevel.sendParticles(
                new EarthquakeBlockParticleOption(Block.getId(state), duration, riseHeight, tiltX, tiltZ, blockYaw, scale),
                x,
                spawnY,
                z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );
    }

    /**
     * 在给定平面坐标附近上下 3 格内寻找最顶层可视化实体地表方块，自然兼容坡地与台阶。
     */
    @Nullable
    private static BlockPos findSurfaceBlock(ServerLevel level, double x, double refY, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.floor(refY) + 2;
        int minY = Math.max(level.getMinBuildHeight(), Mth.floor(refY) - 4);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= minY; y--) {
            cursor.set(bx, y, bz);
            BlockState state = level.getBlockState(cursor);
            if (!state.isAir()
                    && state.getRenderShape() == RenderShape.MODEL
                    && !state.getCollisionShape(level, cursor).isEmpty()) {
                BlockPos above = cursor.above();
                BlockState aboveState = level.getBlockState(above);
                if (aboveState.getCollisionShape(level, above).isEmpty()) {
                    return cursor.immutable();
                }
            }
        }
        return null;
    }

    private static boolean isValidTarget(LivingEntity attacker, LivingEntity target, Set<Integer> hitEntityIds) {
        return target.isAlive()
                && !target.isSpectator()
                && target.isPickable()
                && target != attacker
                && !attacker.isAlliedTo(target)
                && !hitEntityIds.contains(target.getId());
    }
}
