package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.sound.AoFSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.items.modular.IModularItem;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 重锤猛击（art_of_forging:heavy_smash）与风爆小词条（art_of_forging:wind_burst）核心处理器：
 * 完整移植高版本原版重锤（MaceItem）核心战斗机制并融入 Tetra 词条与事件体系：
 * 1. 猛击判定：下落距离大于 1.5 格且未处于鞘翅滑翔时，近战命中触发重锤猛击；
 * 2. 三段下落增伤：沿用原版前 3 格 +4/格、3~8 格 +2/格、8 格以上 +1/格的递增公式，
 *    再按重锤猛击词条等级百分比（基础 + 材质硬度 + 致密打磨）缩放后通过 addFlatDamage 计入统一伤害管线；
 * 3. 冲击波击退与反馈：命中确认后重置下落状态与垂直速度、播放官方重锤音效并生成落地震地尘柱粒子，
 *    同时在词条效率决定的半径内对周边敌对目标施加受击退抗性影响的冲击波击退；
 * 4. 风爆弹射（1~3 级）：猛击命中后在自身脚下引爆无伤风爆（推力倍率 1.2 / 1.75 / 2.2）将自身高高弹起，
 *    并复刻原版 currentImpulseImpactPos 规则，落回起跳高度以上时免除摔落伤害。
 */
public class HeavyMaceEffect {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** 触发重锤猛击所需的最低下落距离（格，与官方原版 MaceItem 一致） */
    public static final float SMASH_FALL_THRESHOLD = 1.5F;
    /** 触发强力落地猛击音效与双倍冲击波击退的下落距离阈值（格） */
    public static final float HEAVY_SMASH_THRESHOLD = 5.0F;
    /** 默认冲击波击退半径（格，词条效率缺省时的回退值） */
    public static final double DEFAULT_SMASH_RADIUS = 3.5D;
    /** 冲击波击退基础系数（与官方原版 MaceItem 一致） */
    public static final double SMASH_KNOCKBACK_POWER = 0.7D;
    /** 风爆影响半径（格，与官方原版 wind_burst.json 一致） */
    public static final double WIND_BURST_RADIUS = 3.5D;
    /** 跃空冷却（刻） */
    public static final int MACE_LEAP_COOLDOWN_TICKS = 20;

    // 暂存 Hurt 阶段已通过猛击判定的攻击上下文，待 Damage 阶段确认未被格挡/取消后再结算击退、音效与风爆
    private static final Map<UUID, PendingSmash> PENDING_SMASHES = new ConcurrentHashMap<>();

    // 记录猛击/风爆弹起后的起跳基准高度，用于复刻原版落回起跳点以上免摔伤规则
    private static final Map<UUID, ImpulseFallState> IMPULSE_FALL_STATES = new ConcurrentHashMap<>();

    private record PendingSmash(
            UUID targetId,
            double fallDistance,
            double smashRadius,
            int windBurstLevel,
            long gameTime
    ) {
    }

    private record ImpulseFallState(
            double impactY,
            long startGameTime
    ) {
    }

    /**
     * 判断攻击者当前是否满足重锤猛击的坠落条件（下落距离 > 1.5 格且未在鞘翅滑翔）。
     */
    public static boolean canSmashAttack(LivingEntity attacker) {
        return attacker != null && attacker.fallDistance > SMASH_FALL_THRESHOLD && !attacker.isFallFlying();
    }

    /**
     * 计算官方原版重锤三段式基础下落额外伤害（格数：0~3 每格+4，3~8 每格+2，8+ 每格+1）。
     */
    public static double computeVanillaFallBonus(double fallDistance) {
        if (fallDistance <= 0.0D) {
            return 0.0D;
        }
        if (fallDistance <= 3.0D) {
            return 4.0D * fallDistance;
        }
        if (fallDistance <= 8.0D) {
            return 12.0D + 2.0D * (fallDistance - 3.0D);
        }
        return 22.0D + (fallDistance - 8.0D);
    }

    /**
     * 根据风爆等级计算官方原版弹射倍率（1~3 级对应 1.2 / 1.75 / 2.2，超出按线性回退公式递增）。
     */
    public static double getWindBurstMultiplier(int level) {
        if (level <= 0) {
            return 0.0D;
        }
        return switch (level) {
            case 1 -> 1.2D;
            case 2 -> 1.75D;
            case 3 -> 2.2D;
            default -> 1.5D + 0.35D * (level - 1);
        };
    }

    @SubscribeEvent
    public void onWeaponHurt(TetraWeaponAttackEvent.Hurt event) {
        if (event.getAttackSource() != TetraWeaponAttackEvent.AttackSource.MELEE) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        LivingEntity target = event.getTarget();
        if (attacker == null || target == null || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int smashLevel = event.getEffectLevel(EffectGuiStats.heavySmashEffect);
        if (smashLevel <= 0 || !canSmashAttack(attacker)) {
            PENDING_SMASHES.remove(attacker.getUUID());
            return;
        }

        double fallDistance = attacker.fallDistance;
        double vanillaBonus = computeVanillaFallBonus(fallDistance);
        double scaledBonus = vanillaBonus * (smashLevel / 100.0D);
        event.addFlatDamage((float) scaledBonus);

        float rawRadius = event.getEffectEfficiency(EffectGuiStats.heavySmashEffect);
        double smashRadius = rawRadius > 0.1F ? Mth.clamp(rawRadius, 1.5D, 8.0D) : DEFAULT_SMASH_RADIUS;
        int windBurstLevel = event.getEffectLevel(EffectGuiStats.windBurstEffect);

        PENDING_SMASHES.put(
                attacker.getUUID(),
                new PendingSmash(target.getUUID(), fallDistance, smashRadius, windBurstLevel, serverLevel.getGameTime())
        );

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug(
                    "Heavy mace smash queued: attacker={}, target={}, fallDistance={}, smashLevel={}%, flatBonus={}, radius={}, windBurst={}",
                    attacker.getScoreboardName(),
                    target.getScoreboardName(),
                    String.format("%.2f", fallDistance),
                    smashLevel,
                    String.format("%.2f", scaledBonus),
                    String.format("%.2f", smashRadius),
                    windBurstLevel
            );
        }
    }

    @SubscribeEvent
    public void onWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        if (event.getAttackSource() != TetraWeaponAttackEvent.AttackSource.MELEE) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        LivingEntity target = event.getTarget();
        if (attacker == null || target == null || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        PendingSmash pending = PENDING_SMASHES.remove(attacker.getUUID());
        if (pending == null
                || !pending.targetId.equals(target.getUUID())
                || serverLevel.getGameTime() - pending.gameTime > 2L) {
            return;
        }

        executeSmashImpact(serverLevel, attacker, target, pending);
    }

    /**
     * 在命中未被格挡/取消并进入实际扣血后，结算重锤猛击的免摔伤、音效、尘柱粒子、冲击波与风爆弹射。
     */
    private static void executeSmashImpact(
            ServerLevel serverLevel,
            LivingEntity attacker,
            LivingEntity target,
            PendingSmash pending
    ) {
        // 1. 记录起跳基准高度（若连砸过程中起跳更高则保留更低基准，与原版 calculateImpactPosition 一致）
        double impactY = attacker.getY();
        ImpulseFallState previousImpulse = IMPULSE_FALL_STATES.get(attacker.getUUID());
        if (previousImpulse != null && previousImpulse.impactY <= impactY) {
            impactY = previousImpulse.impactY;
        }
        IMPULSE_FALL_STATES.put(attacker.getUUID(), new ImpulseFallState(impactY, serverLevel.getGameTime()));

        // 2. 抵消本次下坠惯性并清空当前摔落距离
        Vec3 currentMotion = attacker.getDeltaMovement();
        attacker.setDeltaMovement(currentMotion.x, 0.01D, currentMotion.z);
        attacker.resetFallDistance();

        // 3. 按目标是否落地播放官方原版重锤音效，落地时补充震地尘柱粒子
        if (target.onGround()) {
            SoundEvent smashSound = pending.fallDistance > HEAVY_SMASH_THRESHOLD
                    ? AoFSounds.MACE_SMASH_GROUND_HEAVY.get()
                    : AoFSounds.MACE_SMASH_GROUND.get();
            serverLevel.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    smashSound, attacker.getSoundSource(), 1.0F, 1.0F);
            spawnGroundSmashParticles(serverLevel, target, pending.fallDistance);
        } else {
            serverLevel.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    AoFSounds.MACE_SMASH_AIR.get(), attacker.getSoundSource(), 1.0F, 1.0F);
        }

        // 4. 释放以目标为中心的范围冲击波击退
        applySmashShockwave(serverLevel, attacker, target, pending.fallDistance, pending.smashRadius);

        // 5. 若拥有「风爆」小词条，则在攻击者脚下引爆无伤风爆并将其高高弹起
        if (pending.windBurstLevel > 0) {
            triggerWindBurst(serverLevel, attacker, pending.windBurstLevel);
        }

        // 6. 将最终速度同步至客户端玩家，避免高空弹射或急停出现拉回感
        if (attacker instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug(
                    "Heavy mace smash impact applied: attacker={}, target={}, fallDistance={}, impactY={}, windBurst={}",
                    attacker.getScoreboardName(),
                    target.getScoreboardName(),
                    String.format("%.2f", pending.fallDistance),
                    String.format("%.2f", impactY),
                    pending.windBurstLevel
            );
        }
    }

    /**
     * 复刻高版本重锤落地猛击的方块尘土冲击环粒子效果（1.20.1 使用 BlockParticleOption 呈现）。
     */
    private static void spawnGroundSmashParticles(ServerLevel serverLevel, LivingEntity target, double fallDistance) {
        BlockPos groundPos = target.getOnPos();
        BlockState groundState = serverLevel.getBlockState(groundPos);
        if (groundState.isAir()) {
            return;
        }
        BlockParticleOption blockParticle = new BlockParticleOption(ParticleTypes.BLOCK, groundState);
        RandomSource random = serverLevel.getRandom();
        double centerX = target.getX();
        double centerY = groundPos.getY() + 1.05D;
        double centerZ = target.getZ();

        int ringCount = fallDistance > HEAVY_SMASH_THRESHOLD ? 48 : 28;
        for (int i = 0; i < ringCount; i++) {
            double angle = (Math.PI * 2.0D * i) / ringCount + (random.nextDouble() - 0.5D) * 0.2D;
            double dist = 0.6D + random.nextDouble() * 1.9D;
            double px = centerX + Math.cos(angle) * dist;
            double pz = centerZ + Math.sin(angle) * dist;
            serverLevel.sendParticles(blockParticle, px, centerY, pz, 2, 0.15D, 0.25D, 0.15D, 0.18D);
        }
    }

    /**
     * 对目标周围指定半径内的敌对生物施加冲击波击退（严格受目标 KNOCKBACK_RESISTANCE 减免）。
     */
    private static void applySmashShockwave(
            ServerLevel serverLevel,
            LivingEntity attacker,
            LivingEntity target,
            double fallDistance,
            double radius
    ) {
        AABB box = target.getBoundingBox().inflate(radius);
        double radiusSq = radius * radius;
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                box,
                candidate -> isValidShockwaveTarget(attacker, target, candidate, radiusSq)
        );
        double heightMultiplier = fallDistance > HEAVY_SMASH_THRESHOLD ? 2.0D : 1.0D;
        for (LivingEntity victim : candidates) {
            Vec3 offset = victim.position().subtract(target.position());
            double dist = offset.length();
            double kbResist = victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double power = (radius - dist) * SMASH_KNOCKBACK_POWER * heightMultiplier * Math.max(0.0D, 1.0D - kbResist);
            if (power <= 0.0D) {
                continue;
            }
            Vec3 pushDir = dist > 1.0E-4D ? offset.normalize().scale(power) : Vec3.ZERO;
            victim.push(pushDir.x, SMASH_KNOCKBACK_POWER, pushDir.z);
            if (victim instanceof ServerPlayer serverVictim) {
                serverVictim.connection.send(new ClientboundSetEntityMotionPacket(serverVictim));
            }
        }
    }

    /**
     * 与官方原版 MaceItem.knockbackPredicate 保持一致的冲击波筛选条件。
     */
    private static boolean isValidShockwaveTarget(
            LivingEntity attacker,
            LivingEntity primaryTarget,
            LivingEntity candidate,
            double radiusSq
    ) {
        if (candidate.isSpectator() || candidate == attacker || candidate == primaryTarget) {
            return false;
        }
        if (attacker.isAlliedTo(candidate)) {
            return false;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame() && tamable.isOwnedBy(attacker)) {
            return false;
        }
        if (candidate instanceof ArmorStand armorStand && armorStand.isMarker()) {
            return false;
        }
        if (primaryTarget.distanceToSqr(candidate) > radiusSq) {
            return false;
        }
        if (candidate instanceof Player player && player.isCreative() && player.getAbilities().flying) {
            return false;
        }
        return true;
    }

    /**
     * 触发高版本原版「风爆（Wind Burst）」效果：
     * 在攻击者脚下释放无破坏、无自伤的风爆气流，按 1.2 / 1.75 / 2.2 推力将攻击者弹向空中，
     * 同时向外推开周边实体并播放风爆粒子与官方音效。
     */
    private static void triggerWindBurst(ServerLevel serverLevel, LivingEntity attacker, int windBurstLevel) {
        double windMultiplier = getWindBurstMultiplier(windBurstLevel);
        if (windMultiplier <= 0.0D) {
            return;
        }

        // 向上弹射攻击者（与原版 ServerExplosion 中心位于脚下时对攻击者施加纯 Y 轴 windMultiplier 速度一致）
        attacker.push(0.0D, windMultiplier, 0.0D);
        attacker.hurtMarked = true;

        // 同步将风爆半径内的其他非友方/非飞行创造实体轻微推开
        Vec3 center = attacker.position();
        double doubleRadius = WIND_BURST_RADIUS * 2.0D;
        AABB windBox = new AABB(
                center.x - WIND_BURST_RADIUS, center.y - WIND_BURST_RADIUS, center.z - WIND_BURST_RADIUS,
                center.x + WIND_BURST_RADIUS, center.y + WIND_BURST_RADIUS, center.z + WIND_BURST_RADIUS
        );
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, windBox);
        for (LivingEntity entity : nearby) {
            if (entity == attacker || entity.isSpectator() || attacker.isAlliedTo(entity)) {
                continue;
            }
            if (entity instanceof TamableAnimal tamable && tamable.isTame() && tamable.isOwnedBy(attacker)) {
                continue;
            }
            if (entity instanceof Player player && player.isCreative() && player.getAbilities().flying) {
                continue;
            }
            double dist = entity.position().distanceTo(center);
            if (dist > WIND_BURST_RADIUS) {
                continue;
            }
            Vec3 dir = entity.getEyePosition().subtract(center);
            if (dir.lengthSqr() < 1.0E-5D) {
                dir = new Vec3(0.0D, 1.0D, 0.0D);
            } else {
                dir = dir.normalize();
            }
            double kbResist = entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double strength = (1.0D - dist / doubleRadius) * Math.min(windMultiplier, 1.5D) * 0.55D * Math.max(0.0D, 1.0D - kbResist);
            if (strength > 0.0D) {
                entity.push(dir.x * strength, Math.max(0.35D, dir.y * strength), dir.z * strength);
                if (entity instanceof ServerPlayer serverTarget) {
                    serverTarget.connection.send(new ClientboundSetEntityMotionPacket(serverTarget));
                }
            }
        }

        // 风爆白色气流环粒子与官方风爆音效
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.2D, center.z, 2, 0.25D, 0.1D, 0.25D, 0.0D);
        int cloudCount = 16 + windBurstLevel * 6;
        for (int i = 0; i < cloudCount; i++) {
            double angle = (Math.PI * 2.0D * i) / cloudCount;
            double speed = 0.22D + windBurstLevel * 0.06D;
            serverLevel.sendParticles(
                    ParticleTypes.CLOUD,
                    center.x + Math.cos(angle) * 0.35D,
                    center.y + 0.15D,
                    center.z + Math.sin(angle) * 0.35D,
                    0,
                    Math.cos(angle) * speed,
                    0.12D,
                    Math.sin(angle) * speed,
                    1.0D
            );
        }
        serverLevel.playSound(null, center.x, center.y, center.z,
                AoFSounds.MACE_WIND_BURST.get(), attacker.getSoundSource(), 1.0F, 1.0F);
    }

    /**
     * 复刻高版本原版重锤猛击/风爆后的摔落伤害豁免规则：
     * 落点高于或等于猛击高度时完全免除摔伤；落点更低时仅按低于猛击高度的差值结算摔伤。
     */
    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        ImpulseFallState state = IMPULSE_FALL_STATES.remove(entity.getUUID());
        if (state == null) {
            return;
        }
        if (entity.getY() >= state.impactY - 0.5D) {
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
        } else {
            float excessFall = (float) Math.max(0.0D, state.impactY - entity.getY());
            event.setDistance(Math.min(event.getDistance(), excessFall));
        }
    }

    /**
     * 仅对处于风爆/猛击腾空保护表中的实体检查脱离条件（入水、爬梯、滑翔、死亡或轻落地后清理），空表时零开销。
     */
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (IMPULSE_FALL_STATES.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        ImpulseFallState state = IMPULSE_FALL_STATES.get(entity.getUUID());
        if (state == null) {
            return;
        }
        long elapsed = entity.level().getGameTime() - state.startGameTime;
        if (!entity.isAlive()
                || entity.isInWater()
                || entity.isInLava()
                || entity.onClimbable()
                || entity.isFallFlying()
                || (entity.onGround() && elapsed >= 3L)) {
            IMPULSE_FALL_STATES.remove(entity.getUUID());
        }
    }

    /**
     * 跃空（art_of_forging:mace_leap）：站在地面时右键向上跃起，词条等级即目标跃起高度（格）。
     * 落回起跳高度及以上时免除摔伤，便于衔接下落猛击。
     */
    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof IModularItem modularItem) || modularItem.isBroken(stack)) {
            return;
        }
        int height = modularItem.getEffectLevel(stack, EffectGuiStats.maceLeapEffect);
        if (height <= 0 || !player.onGround() || player.isSpectator()
                || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        // 两端都取消原本的使用动作并挥手，只由服务端施加速度
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, getLeapVelocity(height), motion.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.getCooldowns().addCooldown(stack.getItem(), MACE_LEAP_COOLDOWN_TICKS);
        IMPULSE_FALL_STATES.put(player.getUUID(), new ImpulseFallState(player.getY(), serverLevel.getGameTime()));

        // 脚下一圈向外扩散的气流粒子与风爆音效
        Vec3 center = player.position();
        int cloudCount = 10 + height;
        for (int i = 0; i < cloudCount; i++) {
            double angle = (Math.PI * 2.0D * i) / cloudCount;
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    center.x + Math.cos(angle) * 0.3D, center.y + 0.1D, center.z + Math.sin(angle) * 0.3D,
                    0, Math.cos(angle) * 0.18D, 0.02D, Math.sin(angle) * 0.18D, 1.0D);
        }
        serverLevel.playSound(null, center.x, center.y, center.z,
                AoFSounds.MACE_WIND_BURST.get(), player.getSoundSource(), 0.7F, 1.25F);
    }

    /**
     * 按原版玩家重力（每刻 -0.08，再乘 0.98 空气阻力）二分求出达到指定高度所需的初始竖直速度。
     */
    public static double getLeapVelocity(double height) {
        double lo = 0.0D;
        double hi = 4.0D;
        for (int i = 0; i < 32; i++) {
            double mid = (lo + hi) * 0.5D;
            if (simulateApex(mid) < height) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return hi;
    }

    private static double simulateApex(double velocity) {
        double y = 0.0D;
        for (int i = 0; i < 400 && velocity > 0.0D; i++) {
            y += velocity;
            velocity = (velocity - 0.08D) * 0.98D;
        }
        return y;
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        PENDING_SMASHES.remove(uuid);
        IMPULSE_FALL_STATES.remove(uuid);
    }
}
