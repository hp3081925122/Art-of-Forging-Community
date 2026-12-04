package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceHitFeedbackS2CPacket;
import net.acetheeldritchking.art_of_forging.sound.AoFSounds;
import net.acetheeldritchking.art_of_forging.util.LanceLivingEntityAccess;
import net.acetheeldritchking.art_of_forging.util.LanceMotionAccess;
import net.acetheeldritchking.art_of_forging.util.LanceServerPlayerAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ItemEffectHandler;
import se.mickelus.tetra.items.modular.IModularItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * 骑枪突刺（art_of_forging:lance_charge）核心战斗处理器：
 * 完整融合高版本长矛左键穿透突刺与右键动量架枪冲锋机制，并接入 Tetra 武器攻击事件与相对速度动量公式：
 * 1. 左键突刺：满冷却触发沿视线多目标穿透刺击（不穿墙、可偏转火球），伤害 = (攻击力 + 附魔) * (词条等级 / 100)；
 * 2. 右键冲锋：长按右键举枪蓄势并持续架枪冲锋，按沿视线方向的相对速度（格/秒）与词条效率结算伤害：
 *    伤害 = (攻击力 + 附魔) * 词条效率 * (相对速度 / 5.6)，高速时可强制击落坐骑且冲锋击退不打断自身疾跑；
 * 3. 「奔袭」小词条（art_of_forging:lance_sprint）：长按右键架枪冲锋并处于奔跑过程中每秒增加 level% 移速，停止奔跑每秒减少 level% 加成，停止冲锋则立即移除加成；
 * 4. 全程包裹于 TetraWeaponAttackContext 中，自动联动暴击、延伸、穿甲、吸血、骑兵、落马等全部 Tetra 词条。
 */
public class LanceChargeEffect {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** 骑枪突刺/冲锋基础保底最大攻击距离（格） */
    public static final double DEFAULT_MAX_REACH = 4.5D;
    /** 骑枪命中碰撞箱外扩容差（与高版本原版长矛一致） */
    public static final float HITBOX_MARGIN = 0.125F;
    /** 骑枪架枪前探位移量（供第三人称动画共享） */
    public static final float FORWARD_MOVEMENT = 0.38F;
    /** 骑枪右键抬枪准备延迟（10 刻 = 0.5 秒） */
    public static final int CHARGE_DELAY_TICKS = 10;
    /** 冲锋可击落骑手的持续窗口（60 刻 = 3.0 秒） */
    public static final int DISMOUNT_MAX_TICKS = 60;
    /** 冲锋可击退目标的持续窗口（140 刻 = 7.0 秒） */
    public static final int KNOCKBACK_MAX_TICKS = 140;
    /** 冲锋可造成伤害的持续窗口（200 刻 = 10.0 秒） */
    public static final int DAMAGE_MAX_TICKS = 200;
    /** 击落骑手所需最低自身沿视线速度（格/秒，与高版本原版长矛一致） */
    public static final double DISMOUNT_MIN_SPEED = 9.5D;
    /** 触发冲锋伤害与击退所需最低相对速度（格/秒；步行约 4.3 不触发，疾跑约 5.6 立即触发） */
    public static final double DAMAGE_MIN_SPEED = 4.6D;
    /** 相对速度动量基准（标准疾跑速度 5.6 格/秒对应 1.0 倍动量系数） */
    public static final double REFERENCE_SPRINT_SPEED = 5.6D;
    /** 冲锋命中同一实体的接触冷却（10 刻 = 0.5 秒） */
    public static final int CONTACT_COOLDOWN_TICKS = 10;
    /** 默认左键突刺伤害百分比（词条等级缺省回退） */
    public static final int DEFAULT_JAB_PERCENT = 100;
    /** 默认右键冲锋倍率（词条效率缺省回退） */
    public static final float DEFAULT_CHARGE_EFFICIENCY = 1.0F;
    /** 右键持续使用上限刻数（与原版长矛一致） */
    public static final int MAX_USE_DURATION = 72000;
    /** 突进每级水平推力系数（与高版本原版 lunge.json linear base/per_level=0.458 完全一致） */
    public static final double LUNGE_IMPULSE_PER_LEVEL = 0.458D;
    /** 突进每次触发固定饥饿消耗疲劳值（4.0 = 固定消耗 1 点饱食度） */
    public static final float LUNGE_FIXED_EXHAUSTION = 4.0F;
    /** 触发突进所需最低饥饿值（至少 7 点，对应原版允许疾跑阈值） */
    public static final int LUNGE_MIN_FOOD_LEVEL = 7;
    /** 「奔袭」小词条临时移速属性修饰符唯一 UUID */
    private static final UUID LANCE_SPRINT_SPEED_MODIFIER_UUID = UUID.fromString("e6c8f3a1-4b29-4d7c-9a51-8f2e61d34c90");
    /** 「奔袭」小词条临时移速属性修饰符名称 */
    private static final String LANCE_SPRINT_SPEED_MODIFIER_NAME = "art_of_forging.lance_sprint_speed";

    // 线程局部标记：骑枪结算 hurt 时抑制原版 LivingEntity.hurt 固定 0.4 击退，改由骑枪统一可控击退接管
    private static final ThreadLocal<Boolean> SUPPRESS_DEFAULT_KNOCKBACK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    // 服务端各实体右键冲锋期间的命中冷却缓存
    private static final Map<UUID, Object2LongMap<Entity>> RECENT_KINETIC_ENEMIES = new ConcurrentHashMap<>();

    // 服务端各实体「奔袭」动态移速叠加与衰减状态缓存
    private static final Map<UUID, ChargeSprintState> CHARGE_SPRINT_STATES = new ConcurrentHashMap<>();

    /**
     * 单个实体的「奔袭」动态移速状态：记录当前叠加倍率与停下时的衰减速率。
     */
    private static final class ChargeSprintState {
        /** 当前累积的额外移速倍率（例如 0.12 表示 +12%） */
        double bonusRatio;
        /** 最近一次生效的「奔袭」词条等级（每秒增减的百分比数值） */
        int decayRateLevel;
        /** 上一刻是否处于加速阶段，用于减少调试日志刷屏 */
        boolean wasAccelerating;
        /** 调试日志节流计数 */
        int debugTickCounter;
    }

    /**
     * 判断当前线程是否正在执行骑枪攻击且应跳过 LivingEntity.hurt 默认通用击退。
     */
    public static boolean isSuppressingDefaultKnockback() {
        return Boolean.TRUE.equals(SUPPRESS_DEFAULT_KNOCKBACK.get());
    }

    /**
     * 判断指定物品栈是否为未破损且携带「骑枪突刺」词条的 Tetra 模块化武器。
     */
    public static boolean hasLanceCharge(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        return !modularItem.isBroken(stack)
                && modularItem.getEffectLevel(stack, EffectGuiStats.lanceChargeEffect) > 0;
    }

    /**
     * 判断实体主手或副手是否持有有效骑枪武器。
     */
    public static boolean isHoldingLance(@Nullable LivingEntity entity) {
        return entity != null && (hasLanceCharge(entity.getMainHandItem()) || hasLanceCharge(entity.getOffhandItem()));
    }

    /**
     * 读取武器上「骑枪突刺」词条的左键伤害百分比（词条等级）。
     */
    public static int getJabDamagePercent(ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 0;
        }
        int level = ((IModularItem) stack.getItem()).getEffectLevel(stack, EffectGuiStats.lanceChargeEffect);
        return level > 0 ? level : DEFAULT_JAB_PERCENT;
    }

    /**
     * 读取武器上「骑枪突刺」词条的右键冲锋伤害倍率（词条效率）。
     */
    public static float getChargeDamageMultiplier(ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 0.0F;
        }
        float eff = ((IModularItem) stack.getItem()).getEffectEfficiency(stack, EffectGuiStats.lanceChargeEffect);
        return eff > 0.01F ? eff : DEFAULT_CHARGE_EFFICIENCY;
    }

    /**
     * 读取武器上「骑枪突进」词条等级（移植自高版本 Lunge 附魔，1~3 级，决定突进推力）。
     */
    public static int getLungeLevel(ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 0;
        }
        return Math.max(0, ((IModularItem) stack.getItem()).getEffectLevel(stack, EffectGuiStats.lanceLungeEffect));
    }

    /**
     * 读取武器上「骑枪突进」词条效率（每次突进消耗的耐久点数）。
     */
    public static int getLungeDurabilityCost(ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 0;
        }
        float eff = ((IModularItem) stack.getItem()).getEffectEfficiency(stack, EffectGuiStats.lanceLungeEffect);
        return Math.max(0, Math.round(eff));
    }

    /**
     * 读取武器上「奔袭」小词条等级（长按右键冲锋并奔跑过程中每秒叠加与停下后每秒衰减的移速百分比）。
     */
    public static int getSprintSpeedBonusLevel(ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 0;
        }
        return Math.max(0, ((IModularItem) stack.getItem()).getEffectLevel(stack, EffectGuiStats.lanceSprintEffect));
    }

    /**
     * 计算骑枪挥刺动画持续时长（随武器攻速自适应，保持 8 ~ 22 刻的干脆刺击手感）。
     */
    public static int getSwingDuration(LivingEntity entity, ItemStack stack) {
        if (!hasLanceCharge(stack)) {
            return 6;
        }
        if (entity instanceof Player player) {
            float delay = player.getCurrentItemAttackStrengthDelay();
            return Mth.clamp(Math.round(delay * 0.9F), 8, 22);
        }
        return 14;
    }

    /**
     * 判断玩家当前是否处于骑枪左键冷却未满而不可发动突刺的状态（与高版本长矛一致，满冷却才可突刺）。
     */
    public static boolean cannotAttackWithLance(Player player, ItemStack stack, int toleranceTicks) {
        if (!hasLanceCharge(stack)) {
            return false;
        }
        if (!(player instanceof LanceLivingEntityAccess access)) {
            return false;
        }
        float delay = Math.max(1.0F, player.getCurrentItemAttackStrengthDelay());
        float optimisticStrength = (access.artOfForging$getAttackStrengthTicker() + toleranceTicks) / delay;
        return optimisticStrength < 1.0F;
    }

    /**
     * 计算骑枪当前生效的最大攻击距离（自动兼容 forge:entity_reach、长握把与饰品加成，生存保底 4.5 格）。
     */
    public static double getEffectiveMaxReach(LivingEntity attacker) {
        if (attacker instanceof Player player) {
            double reach = player.getEntityReach();
            double floor = player.isCreative() ? 6.5D : DEFAULT_MAX_REACH;
            return Math.max(floor, reach);
        }
        AttributeInstance attr = attacker.getAttribute(ForgeMod.ENTITY_REACH.get());
        double reach = attr != null ? attr.getValue() : 3.0D;
        return Math.max(2.25D, reach * 0.5D);
    }

    /**
     * 获取实体当前处于活跃状态的骑枪（使用中取正在使用的物品，否则取主手）。
     */
    public static ItemStack getActiveItem(LivingEntity entity) {
        if (entity.isSpectator()) {
            return ItemStack.EMPTY;
        }
        return entity.isUsingItem() ? entity.getUseItem() : entity.getMainHandItem();
    }

    /**
     * 读取实体的服务端已知移动向量（格/刻）；受控载具自动读取驾驶玩家的已知移动。
     */
    public static Vec3 getKnownMovement(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            Entity vehicle = player.getVehicle();
            if (vehicle != null && vehicle.getControllingPassenger() != player) {
                return getKnownMovement(vehicle);
            }
            return ((LanceServerPlayerAccess) player).artOfForging$getKnownMovement();
        }
        if (entity.getControllingPassenger() instanceof Player controller && entity.isAlive()) {
            return getKnownMovement(controller);
        }
        return entity.getDeltaMovement();
    }

    /**
     * 读取实体上一刻测得的真实速度（格/刻），用于相对速度冲锋伤害计算。
     */
    public static Vec3 getKnownSpeed(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            Entity vehicle = player.getVehicle();
            if (vehicle != null && vehicle.getControllingPassenger() != player) {
                return getKnownSpeed(vehicle);
            }
            return ((LanceServerPlayerAccess) player).artOfForging$getKnownMovement();
        }
        if (entity.getControllingPassenger() instanceof Player controller && entity.isAlive()) {
            return getKnownSpeed(controller);
        }
        if (entity instanceof LanceMotionAccess motionAccess) {
            return motionAccess.artOfForging$getLastKnownSpeed();
        }
        return entity.getDeltaMovement();
    }

    /**
     * 计算实体动量速度向量（单位：格/秒）。
     */
    public static Vec3 getMotionBlocksPerSecond(Entity entity) {
        if (!(entity instanceof Player) && entity.isPassenger()) {
            entity = entity.getRootVehicle();
        }
        return getKnownSpeed(entity).scale(20.0D);
    }

    /**
     * 根据俯仰角与头部偏航角计算视线方向单位向量。
     */
    public static Vec3 getHeadLookAngle(Entity entity) {
        float pitch = entity.getXRot() * (float) (Math.PI / 180.0D);
        float yaw = -entity.getYHeadRot() * (float) (Math.PI / 180.0D);
        float yawCos = Mth.cos(yaw);
        float yawSin = Mth.sin(yaw);
        float pitchCos = Mth.cos(pitch);
        float pitchSin = Mth.sin(pitch);
        return new Vec3(yawSin * pitchCos, -pitchSin, yawCos * pitchCos);
    }

    /**
     * 含世界边界裁切的射线方块碰撞检测。
     */
    public static BlockHitResult clipIncludingBorder(Level level, ClipContext context) {
        BlockHitResult hitResult = level.clip(context);
        WorldBorder worldBorder = level.getWorldBorder();
        Vec3 from = context.getFrom();
        Vec3 loc = hitResult.getLocation();
        if (worldBorder.isWithinBounds(from.x, from.z) && !worldBorder.isWithinBounds(loc.x, loc.z)) {
            Vec3 delta = loc.subtract(from);
            Direction dir = Direction.getNearest(delta.x, delta.y, delta.z);
            Vec3 clamped = new Vec3(
                    Mth.clamp(loc.x, worldBorder.getMinX(), worldBorder.getMaxX() - 1.0E-5D),
                    loc.y,
                    Mth.clamp(loc.z, worldBorder.getMinZ(), worldBorder.getMaxZ() - 1.0E-5D)
            );
            return new BlockHitResult(clamped, dir, BlockPos.containing(clamped), false);
        }
        return hitResult;
    }

    /**
     * 沿攻击者视线收集射程内全部未穿墙的命中实体（支持多目标穿透）。
     */
    public static Either<BlockHitResult, Collection<EntityHitResult>> getHitEntitiesAlong(
            LivingEntity attacker,
            double maxReach,
            Predicate<Entity> matching,
            ClipContext.Block clipType
    ) {
        Vec3 look = getHeadLookAngle(attacker);
        Vec3 eye = attacker.getEyePosition();
        double movementComp = getKnownMovement(attacker).dot(look);
        Vec3 to = eye.add(look.scale(maxReach + Math.max(0.0D, movementComp)));
        return getHitEntitiesAlong(attacker, eye, eye, matching, to, HITBOX_MARGIN, clipType);
    }

    private static Either<BlockHitResult, Collection<EntityHitResult>> getHitEntitiesAlong(
            Entity source,
            Vec3 origin,
            Vec3 from,
            Predicate<Entity> matching,
            Vec3 to,
            float entityMargin,
            ClipContext.Block clipType
    ) {
        Level level = source.level();
        BlockHitResult blockHit = clipIncludingBorder(level, new ClipContext(origin, to, clipType, ClipContext.Fluid.NONE, source));
        if (blockHit.getType() != HitResult.Type.MISS) {
            to = blockHit.getLocation();
            if (origin.distanceToSqr(to) < origin.distanceToSqr(from)) {
                return Either.left(blockHit);
            }
        }
        AABB searchArea = AABB.ofSize(from, entityMargin, entityMargin, entityMargin)
                .expandTowards(to.subtract(from))
                .inflate(1.0D);
        Collection<EntityHitResult> hits = getManyEntityHitResults(level, source, from, to, searchArea, matching, entityMargin, clipType);
        return !hits.isEmpty() ? Either.right(hits) : Either.left(blockHit);
    }

    private static Collection<EntityHitResult> getManyEntityHitResults(
            Level level,
            Entity source,
            Vec3 from,
            Vec3 to,
            AABB searchArea,
            Predicate<Entity> matching,
            float entityMargin,
            ClipContext.Block clipType
    ) {
        List<EntityHitResult> collector = new ArrayList<>();
        for (Entity entity : level.getEntities(source, searchArea, matching)) {
            AABB bb = entity.getBoundingBox();
            if (bb.contains(from)) {
                collector.add(new EntityHitResult(entity, from));
                continue;
            }
            Optional<Vec3> exact = bb.clip(from, to);
            if (exact.isPresent()) {
                collector.add(new EntityHitResult(entity, exact.get()));
            } else if (entityMargin > 0.0F) {
                Optional<Vec3> outside = bb.inflate(entityMargin).clip(from, to);
                if (outside.isPresent()) {
                    Vec3 outsidePos = outside.get();
                    Vec3 center = bb.getCenter();
                    BlockHitResult wallCheck = clipIncludingBorder(
                            level, new ClipContext(outsidePos, center, clipType, ClipContext.Fluid.NONE, source));
                    if (wallCheck.getType() != HitResult.Type.MISS) {
                        center = wallCheck.getLocation();
                    }
                    Optional<Vec3> surface = bb.clip(outsidePos, center);
                    if (surface.isPresent()) {
                        collector.add(new EntityHitResult(entity, surface.get()));
                    }
                }
            }
        }
        return collector;
    }

    /**
     * 客户端准星拾取辅助：沿骑枪穿刺视线返回最近的可命中实体或方块。
     */
    @Nullable
    public static HitResult getClosestPickHit(LivingEntity attacker, float partialTick, double blockReach, Predicate<Entity> matching) {
        double maxReach = getEffectiveMaxReach(attacker);
        Either<BlockHitResult, Collection<EntityHitResult>> result = getHitEntitiesAlong(
                attacker, maxReach, matching, ClipContext.Block.OUTLINE);
        if (result.left().isPresent()) {
            BlockHitResult blockHit = result.left().get();
            Vec3 eye = attacker.getEyePosition(partialTick);
            if (!blockHit.getLocation().closerThan(eye, blockReach)) {
                Vec3 loc = blockHit.getLocation();
                Direction dir = Direction.getNearest(loc.x - eye.x, loc.y - eye.y, loc.z - eye.z);
                return BlockHitResult.miss(loc, dir, BlockPos.containing(loc));
            }
            return blockHit;
        }

        Collection<EntityHitResult> targets = result.right().get();
        EntityHitResult closest = null;
        Vec3 eye = attacker.getEyePosition(partialTick);
        double bestDistSq = Double.MAX_VALUE;
        for (EntityHitResult candidate : targets) {
            double distSq = eye.distanceToSqr(candidate.getLocation());
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                closest = candidate;
            }
        }
        return closest;
    }

    /**
     * 判断候选实体是否可被骑枪突刺或冲锋命中。
     */
    public static boolean canPiercingHit(Entity attacker, Entity target) {
        if (target == attacker || target.isInvulnerable() || !target.isAlive()) {
            return false;
        }
        if (target instanceof Interaction) {
            return true;
        }
        if (!target.canBeHitByProjectile()) {
            return false;
        }
        if (target instanceof ArmorStand) {
            return false;
        }
        if (attacker.isPassengerOfSameVehicle(target)) {
            return false;
        }
        if (attacker instanceof LivingEntity livingAttacker && livingAttacker.isAlliedTo(target)) {
            return false;
        }
        if (target instanceof Player targetPlayer && attacker instanceof Player attackerPlayer) {
            if (targetPlayer.isCreative() || targetPlayer.isSpectator() || !attackerPlayer.canHarmPlayer(targetPlayer)) {
                return false;
            }
        }
        if (target instanceof OwnableEntity ownable && attacker instanceof Player attackerPlayer
                && attackerPlayer.getUUID().equals(ownable.getOwnerUUID())) {
            return false;
        }
        return true;
    }

    /**
     * 处理客户端发来的骑枪左键穿透突刺请求（与高版本长矛左键一致，伤害 = 攻击力 * 词条等级%）。
     */
    public static void handleClientJabPacket(ServerPlayer player) {
        player.resetLastActionTime();
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!hasLanceCharge(stack)) {
            return;
        }
        // 服务端容忍 5 刻网络延迟，避免满冷却瞬间点击被误判吞输入
        if (cannotAttackWithLance(player, stack, 5)) {
            return;
        }
        performJabAttack(player, stack);
    }

    /**
     * 执行服务端骑枪左键穿透突刺：穿透视线上全部目标，按「玩家攻击力 * 词条等级%」结算伤害。
     */
    private static void performJabAttack(ServerPlayer player, ItemStack stack) {
        ServerLevel serverLevel = player.serverLevel();
        double maxReach = getEffectiveMaxReach(player);
        double baseAttack = GauntletFlurryEffect.computeHandAttackDamage(player, InteractionHand.MAIN_HAND, stack);
        int jabPercent = getJabDamagePercent(stack);
        double jabMultiplier = jabPercent / 100.0D;

        Collection<EntityHitResult> hits = getHitEntitiesAlong(
                player, maxReach, target -> canPiercingHit(player, target), ClipContext.Block.COLLIDER)
                .map(blockHit -> List.<EntityHitResult>of(), entityHits -> entityHits);

        Set<Entity> processedTargets = new HashSet<>();
        boolean hitAny = false;
        try (TetraWeaponAttackContext.Scope ignored = TetraWeaponAttackContext.push(
                player, stack, InteractionHand.MAIN_HAND, TetraWeaponAttackEvent.AttackSource.LANCE_JAB)) {
            for (EntityHitResult hitResult : hits) {
                Entity target = unwrapPartEntity(hitResult.getEntity());
                if (!processedTargets.add(target)) {
                    continue;
                }
                if (tryDeflectFireball(player, target)) {
                    hitAny = true;
                    continue;
                }
                if (!target.isAttackable() || target.skipAttackInteraction(player)) {
                    continue;
                }
                float enchantBonus = computeEnchantDamageBonus(stack, target);
                float damage = Math.max(1.0F, (float) ((baseAttack + enchantBonus) * jabMultiplier));
                if (applyLanceHit(serverLevel, player, InteractionHand.MAIN_HAND, stack, target, damage,
                        true, true, false, false)) {
                    hitAny = true;
                }
            }
        }

        // 重置左键攻击冷却、触发高版本突进后置效果、挥动主手并播放突刺/命中音效
        if (player instanceof LanceLivingEntityAccess access) {
            access.artOfForging$setAttackStrengthTicker(0);
        }
        tryApplyLanceLunge(serverLevel, player, stack);
        serverLevel.playSound(player, player.getX(), player.getY(), player.getZ(),
                AoFSounds.LANCE_ATTACK.get(), player.getSoundSource(), 1.0F, 1.0F);
        if (hitAny) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    AoFSounds.LANCE_HIT.get(), player.getSoundSource(), 1.0F, 1.0F);
            consumeLanceUsage(player, stack);
        }
        player.swing(InteractionHand.MAIN_HAND, false);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Lance jab executed: player={}, baseAttack={}, jabPercent={}, maxReach={}, hitAny={}",
                    player.getScoreboardName(), baseAttack, jabPercent, maxReach, hitAny);
        }
    }

    /**
     * 骑枪「突进（Lunge）」小词条后置触发逻辑：
     * 非骑乘、非鞘翅滑翔、非水中，且处于创造模式或饥饿值 >= 7 时，沿视线水平方向施加 0.458 * level 推力，
     * 固定消耗 1 点饱食度（4.0 疲劳值）以及由词条效率决定的耐久点数，并播放对应等级的官方突进破风音效。
     */
    private static void tryApplyLanceLunge(ServerLevel serverLevel, ServerPlayer player, ItemStack stack) {
        int lungeLevel = getLungeLevel(stack);
        if (lungeLevel <= 0) {
            return;
        }
        if (player.isPassenger() || player.isFallFlying() || player.isInWater()) {
            return;
        }
        if (!player.isCreative() && player.getFoodData().getFoodLevel() < LUNGE_MIN_FOOD_LEVEL) {
            return;
        }

        // 与高版本 ApplyEntityImpulse(direction=(0,0,1), coordinate_scale=(1,0,1), magnitude=0.458*level) 完全一致
        Vec3 look = player.getLookAngle();
        Vec3 impulse = new Vec3(look.x, 0.0D, look.z).scale(LUNGE_IMPULSE_PER_LEVEL * lungeLevel);
        player.push(impulse.x, 0.0D, impulse.z);
        player.hurtMarked = true;

        // 固定消耗 1 点饱食度与随词条效率变化的耐久点数（创造模式由原版/Tetra 内部自动豁免）
        player.causeFoodExhaustion(LUNGE_FIXED_EXHAUSTION);
        int durabilityCost = getLungeDurabilityCost(stack);
        if (durabilityCost > 0 && stack.getItem() instanceof IModularItem modularItem) {
            modularItem.applyDamage(durabilityCost, stack, player);
        }

        SoundEvent lungeSound = lungeLevel >= 3
                ? AoFSounds.LANCE_LUNGE_3.get()
                : (lungeLevel == 2 ? AoFSounds.LANCE_LUNGE_2.get() : AoFSounds.LANCE_LUNGE_1.get());
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                lungeSound, player.getSoundSource(), 1.0F, 1.0F);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Lance lunge triggered: player={}, level={}, durabilityCost={}, impulse=({}, {})",
                    player.getScoreboardName(), lungeLevel, durabilityCost,
                    String.format("%.3f", impulse.x), String.format("%.3f", impulse.z));
        }
    }

    /**
     * 服务端每 tick 驱动右键架枪冲锋判定：
     * 使用攻击者与受击目标沿攻击者视线方向的相对速度（格/秒）结合词条效率决定冲锋伤害倍率与击退判定，
     * 落马判定则依据攻击者自身沿视线方向速度（与高版本原版长矛一致）。
     */
    private static void tickKineticCharge(ServerLevel serverLevel, LivingEntity living, ItemStack stack, int remainingTicks) {
        int ticksUsed = MAX_USE_DURATION - remainingTicks;
        if (ticksUsed < CHARGE_DELAY_TICKS) {
            return;
        }
        int activeTicks = ticksUsed - CHARGE_DELAY_TICKS;
        if (activeTicks > DAMAGE_MAX_TICKS) {
            return;
        }

        InteractionHand hand = living.getUsedItemHand();
        Vec3 look = living.getLookAngle();
        double attackerSpeedProjection = look.dot(getMotionBlocksPerSecond(living));
        float actionFactor = living instanceof Player ? 1.0F : 0.2F;
        boolean canDismount = activeTicks <= DISMOUNT_MAX_TICKS
                && attackerSpeedProjection >= DISMOUNT_MIN_SPEED * actionFactor;

        double maxReach = getEffectiveMaxReach(living);
        double baseAttack = living instanceof Player player
                ? GauntletFlurryEffect.computeHandAttackDamage(player, hand, stack)
                : living.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float chargeEfficiency = getChargeDamageMultiplier(stack);

        Object2LongMap<Entity> recentMap = RECENT_KINETIC_ENEMIES.computeIfAbsent(
                living.getUUID(), k -> new Object2LongOpenHashMap<>());
        long gameTime = serverLevel.getGameTime();

        Collection<EntityHitResult> hits = getHitEntitiesAlong(
                living, maxReach, target -> canPiercingHit(living, target), ClipContext.Block.COLLIDER)
                .map(blockHit -> List.<EntityHitResult>of(), entityHits -> entityHits);

        Set<Entity> processedThisTick = new HashSet<>();
        boolean affectedAny = false;
        try (TetraWeaponAttackContext.Scope ignored = TetraWeaponAttackContext.push(
                living, stack, hand, TetraWeaponAttackEvent.AttackSource.LANCE_CHARGE)) {
            for (EntityHitResult hitResult : hits) {
                Entity target = unwrapPartEntity(hitResult.getEntity());
                if (!processedThisTick.add(target)) {
                    continue;
                }
                if (recentMap.containsKey(target) && gameTime - recentMap.getLong(target) < CONTACT_COOLDOWN_TICKS) {
                    continue;
                }

                // 按相对速度（攻击者沿视线投影速度 - 目标沿同一视线投影速度）结算伤害与击退
                double targetSpeedProjection = look.dot(getMotionBlocksPerSecond(target));
                double relativeSpeed = Math.max(0.0D, attackerSpeedProjection - targetSpeedProjection);
                boolean dealsDismount = canDismount;
                boolean dealsDamage = activeTicks <= DAMAGE_MAX_TICKS
                        && relativeSpeed >= DAMAGE_MIN_SPEED * actionFactor;
                boolean dealsKnockback = dealsDamage
                        || (activeTicks <= KNOCKBACK_MAX_TICKS && relativeSpeed >= DAMAGE_MIN_SPEED * actionFactor);
                if (!dealsDismount && !dealsDamage && !dealsKnockback) {
                    continue;
                }

                if (living instanceof Player player && dealsKnockback && tryDeflectFireball(player, target)) {
                    recentMap.put(target, gameTime);
                    affectedAny = true;
                    continue;
                }
                if (living instanceof Player player && (!target.isAttackable() || target.skipAttackInteraction(player))) {
                    continue;
                }

                double momentumScale = relativeSpeed / REFERENCE_SPRINT_SPEED;
                float enchantBonus = computeEnchantDamageBonus(stack, target);
                float chargeDamage = dealsDamage
                        ? Math.max(1.0F, (float) ((baseAttack + enchantBonus) * chargeEfficiency * momentumScale))
                        : 0.0F;

                boolean hit = applyLanceHit(serverLevel, living, hand, stack, target, chargeDamage,
                        dealsDamage, dealsKnockback, dealsDismount, true);
                if (hit) {
                    // 仅在实际产生伤害、击退或落马效果后记录接触冷却（避免擦碰无效目标吃冷却）
                    recentMap.put(target, gameTime);
                    affectedAny = true;
                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug(
                                "Lance kinetic charge hit: attacker={}, target={}, attackerSpeed={}, targetSpeed={}, relSpeed={}, eff={}, momentumScale={}, baseAttack={}",
                                living.getScoreboardName(),
                                target.getScoreboardName(),
                                String.format("%.2f", attackerSpeedProjection),
                                String.format("%.2f", targetSpeedProjection),
                                String.format("%.2f", relativeSpeed),
                                chargeEfficiency,
                                String.format("%.2f", momentumScale),
                                baseAttack
                        );
                    }
                }
            }
        }

        if (affectedAny) {
            if (living instanceof Player player) {
                consumeLanceUsage(player, stack);
            }
            AoFPackets.sendToTrackingAndSelf(new LanceHitFeedbackS2CPacket(living.getId()), living);
        }
    }

    /**
     * 统一执行骑枪单次目标命中结算（支持伤害、可控击退、挑落坐骑、火焰附加、附魔回调、Tetra 原生词条与冲锋保疾跑）。
     */
    private static boolean applyLanceHit(
            ServerLevel serverLevel,
            LivingEntity attacker,
            InteractionHand hand,
            ItemStack weaponStack,
            Entity target,
            float damage,
            boolean dealsDamage,
            boolean dealsKnockback,
            boolean dismounts,
            boolean keepChargeMomentum
    ) {
        DamageSource source = attacker instanceof Player player
                ? serverLevel.damageSources().playerAttack(player)
                : serverLevel.damageSources().mobAttack(attacker);

        float oldHealth = target instanceof LivingEntity livingTarget ? livingTarget.getHealth() : 0.0F;
        Vec3 oldTargetMotion = target.getDeltaMovement();

        boolean dealtDamage = false;
        if (dealsDamage && damage > 0.0F) {
            SUPPRESS_DEFAULT_KNOCKBACK.set(Boolean.TRUE);
            try {
                dealtDamage = target.hurt(source, damage);
            } finally {
                SUPPRESS_DEFAULT_KNOCKBACK.set(Boolean.FALSE);
            }
        }

        if (dealsKnockback) {
            float knockbackStrength = 0.4F + computeKnockbackBonus(attacker, weaponStack);
            applyControlledKnockback(attacker, target, knockbackStrength, oldTargetMotion, keepChargeMomentum);
        }

        boolean dismounted = false;
        if (dismounts && target.isPassenger()) {
            dismounted = true;
            target.stopRiding();
        }

        if (!dealtDamage && !dealsKnockback && !dismounted) {
            return false;
        }

        attacker.setLastHurtMob(target);

        if (dealtDamage) {
            if (target instanceof LivingEntity livingTarget) {
                EnchantmentHelper.doPostHurtEffects(livingTarget, attacker);
                // 触发 Tetra 原生命中词条（穿甲、流血、击晕等）
                ItemEffectHandler.applyHitEffects(weaponStack, livingTarget, attacker);
            }
            for (Map.Entry<Enchantment, Integer> entry : weaponStack.getAllEnchantments().entrySet()) {
                entry.getKey().doPostAttack(attacker, target, entry.getValue());
            }
            int fireAspect = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, weaponStack);
            if (fireAspect > 0) {
                target.setSecondsOnFire(fireAspect * 4);
            }
            if (attacker instanceof Player player) {
                if (computeEnchantDamageBonus(weaponStack, target) > 0.0F) {
                    player.magicCrit(target);
                }
                player.awardStat(Stats.ITEM_USED.get(weaponStack.getItem()));
                if (target instanceof LivingEntity livingTarget) {
                    float actualDamage = oldHealth - livingTarget.getHealth();
                    if (actualDamage > 0.0F) {
                        player.awardStat(Stats.DAMAGE_DEALT, Math.round(actualDamage * 10.0F));
                        if (actualDamage > 2.0F) {
                            int hearts = (int) (actualDamage * 0.5F);
                            serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                    target.getX(), target.getY(0.5D), target.getZ(),
                                    hearts, 0.1D, 0.0D, 0.1D, 0.2D);
                        }
                    }
                }
                player.causeFoodExhaustion(0.1F);
            }
        }
        return true;
    }

    /**
     * 施加受击退抗性影响的可控击退；右键冲锋期间保持攻击者疾跑与前进动量不中断。
     */
    private static void applyControlledKnockback(
            LivingEntity attacker,
            Entity target,
            float knockbackStrength,
            Vec3 oldTargetMotion,
            boolean keepChargeMomentum
    ) {
        if (knockbackStrength > 0.0F) {
            double sinYaw = Mth.sin(attacker.getYRot() * (float) (Math.PI / 180.0D));
            double cosYaw = Mth.cos(attacker.getYRot() * (float) (Math.PI / 180.0D));
            if (target instanceof LivingEntity livingTarget) {
                // LivingEntity.knockback 原生完整受 Attributes.KNOCKBACK_RESISTANCE 减免
                livingTarget.knockback(knockbackStrength, sinYaw, -cosYaw);
            } else {
                target.push(-sinYaw * knockbackStrength, 0.1D, cosYaw * knockbackStrength);
            }
            if (!keepChargeMomentum) {
                attacker.setDeltaMovement(attacker.getDeltaMovement().multiply(0.6D, 1.0D, 0.6D));
                attacker.setSprinting(false);
            }
        }
        if (target instanceof ServerPlayer serverTarget && target.hurtMarked) {
            serverTarget.connection.send(new ClientboundSetEntityMotionPacket(target));
            target.hurtMarked = false;
            target.setDeltaMovement(oldTargetMotion);
        }
    }

    private static float computeKnockbackBonus(LivingEntity attacker, ItemStack weaponStack) {
        float knockback = (float) attacker.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        knockback += EnchantmentHelper.getItemEnchantmentLevel(Enchantments.KNOCKBACK, weaponStack);
        return knockback * 0.5F;
    }

    private static float computeEnchantDamageBonus(ItemStack weaponStack, Entity target) {
        MobType mobType = target instanceof LivingEntity livingTarget ? livingTarget.getMobType() : MobType.UNDEFINED;
        return EnchantmentHelper.getDamageBonus(weaponStack, mobType);
    }

    private static Entity unwrapPartEntity(Entity entity) {
        if (entity instanceof EnderDragonPart dragonPart) {
            return dragonPart.parentMob;
        }
        if (entity instanceof PartEntity<?> partEntity && partEntity.getParent() != null) {
            return partEntity.getParent();
        }
        return entity;
    }

    /**
     * 偏转可反弹火球（对应高版本长矛的弹射物偏转特性）。
     */
    private static boolean tryDeflectFireball(Player player, Entity entity) {
        if (!(entity instanceof Fireball fireball)) {
            return false;
        }
        if (!fireball.level().isClientSide) {
            Vec3 look = player.getLookAngle().normalize();
            fireball.setDeltaMovement(look);
            fireball.hasImpulse = true;
            fireball.xPower = look.x * 0.1D;
            fireball.yPower = look.y * 0.1D;
            fireball.zPower = look.z * 0.1D;
            fireball.setOwner(player);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_NODAMAGE, player.getSoundSource(), 1.0F, 1.0F);
        return true;
    }

    /**
     * 命中时消耗 1 点 Tetra 武器耐久并推进打磨进度与使用效果。
     */
    private static void consumeLanceUsage(Player player, ItemStack stack) {
        if (stack.getItem() instanceof IModularItem modularItem) {
            modularItem.tickProgression(player, stack, 1);
            modularItem.applyDamage(1, stack, player);
            modularItem.applyPositiveUsageEffects(player, stack, 1.0D);
            modularItem.applyNegativeUsageEffects(player, stack, 1.0D);
        }
    }

    // ==================== 「奔袭」冲锋奔跑移速加成与 Forge 生命周期事件 ====================

    /**
     * 服务端每 tick 同步「奔袭」小词条动态移速属性修饰符：
     * 1. 停止冲锋（松开右键、切换武器、超出 10.5 秒有效冲锋窗口或死亡）时立即清空并移除加成；
     * 2. 处于有效冲锋窗口且奔跑时，每秒叠加 +level%（每 tick +level/2000，MULTIPLY_TOTAL）；
     * 3. 处于有效冲锋窗口但停止奔跑时，每秒减少 level% 加成直至归零。
     */
    private static void updateChargeSprintSpeedModifier(LivingEntity entity) {
        AttributeInstance speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr == null) {
            return;
        }
        if (!entity.isAlive()) {
            clearChargeSprintState(entity, "entity not alive");
            return;
        }

        int chargingSprintLevel = 0;
        if (entity.isUsingItem()) {
            ItemStack useStack = entity.getUseItem();
            if (hasLanceCharge(useStack)) {
                int ticksUsed = MAX_USE_DURATION - entity.getUseItemRemainingTicks();
                if (ticksUsed >= 0 && ticksUsed <= CHARGE_DELAY_TICKS + DAMAGE_MAX_TICKS) {
                    chargingSprintLevel = getSprintSpeedBonusLevel(useStack);
                }
            }
        }

        // 停止冲锋（松开右键、超出有效冲锋窗口或无奔袭词条）立即移除加成
        if (chargingSprintLevel <= 0) {
            clearChargeSprintState(entity, "charge stopped");
            return;
        }

        UUID entityId = entity.getUUID();
        ChargeSprintState state = CHARGE_SPRINT_STATES.get(entityId);
        double stepPerTick = (chargingSprintLevel / 100.0D) / 20.0D;

        if (entity.isSprinting()) {
            if (state == null) {
                state = new ChargeSprintState();
                CHARGE_SPRINT_STATES.put(entityId, state);
            }
            state.decayRateLevel = chargingSprintLevel;
            state.bonusRatio += stepPerTick;
            applySprintSpeedModifier(speedAttr, state.bonusRatio);
            if (LOGGER.isDebugEnabled() && (!state.wasAccelerating || state.debugTickCounter % 20 == 0)) {
                LOGGER.debug("Lance sprint ramp-up: entity={}, ratePerSec=+{}%, currentBonus=+{}%",
                        entity.getScoreboardName(), chargingSprintLevel, String.format("%.2f", state.bonusRatio * 100.0D));
            }
            state.wasAccelerating = true;
            state.debugTickCounter++;
            return;
        }

        // 仍处于冲锋状态但停止奔跑：按同速率每秒衰减加成
        if (state == null) {
            if (speedAttr.getModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID) != null) {
                speedAttr.removeModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID);
            }
            return;
        }

        state.decayRateLevel = chargingSprintLevel;
        state.bonusRatio = Math.max(0.0D, state.bonusRatio - stepPerTick);
        if (state.bonusRatio <= 1.0E-6D) {
            CHARGE_SPRINT_STATES.remove(entityId);
            if (speedAttr.getModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID) != null) {
                speedAttr.removeModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID);
            }
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Lance sprint bonus decayed to 0 while not sprinting: entity={}", entity.getScoreboardName());
            }
            return;
        }

        applySprintSpeedModifier(speedAttr, state.bonusRatio);
        if (LOGGER.isDebugEnabled() && (state.wasAccelerating || state.debugTickCounter % 20 == 0)) {
            LOGGER.debug("Lance sprint decay (not sprinting): entity={}, ratePerSec=-{}%, currentBonus=+{}%",
                    entity.getScoreboardName(), chargingSprintLevel, String.format("%.2f", state.bonusRatio * 100.0D));
        }
        state.wasAccelerating = false;
        state.debugTickCounter++;
    }

    /**
     * 将当前「奔袭」累积移速倍率同步写入实体的 MOVEMENT_SPEED 临时修饰符。
     */
    private static void applySprintSpeedModifier(AttributeInstance speedAttr, double desiredAmount) {
        AttributeModifier existing = speedAttr.getModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID);
        if (existing != null && Math.abs(existing.getAmount() - desiredAmount) < 1.0E-6D) {
            return;
        }
        if (existing != null) {
            speedAttr.removeModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID);
        }
        speedAttr.addTransientModifier(new AttributeModifier(
                LANCE_SPRINT_SPEED_MODIFIER_UUID,
                LANCE_SPRINT_SPEED_MODIFIER_NAME,
                desiredAmount,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        ));
    }

    /**
     * 立即清空实体上的「奔袭」动态状态与临时移速修饰符（停止冲锋、死亡或离线时调用）。
     */
    private static void clearChargeSprintState(LivingEntity entity, String reason) {
        ChargeSprintState removed = CHARGE_SPRINT_STATES.remove(entity.getUUID());
        AttributeInstance speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean hadModifier = speedAttr != null && speedAttr.getModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID) != null;
        if (hadModifier) {
            speedAttr.removeModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID);
        }
        if ((removed != null || hadModifier) && LOGGER.isDebugEnabled()) {
            LOGGER.debug("Cleared lance sprint speed bonus: entity={}, reason={}", entity.getScoreboardName(), reason);
        }
    }

    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        // 非玩家实体仅在使用物品、存在动态奔袭状态或曾挂过奔袭修饰符时才执行属性同步，避免遍历开销
        if (!(entity instanceof Player) && !entity.isUsingItem() && !CHARGE_SPRINT_STATES.containsKey(entity.getUUID())) {
            AttributeInstance speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speedAttr == null || speedAttr.getModifier(LANCE_SPRINT_SPEED_MODIFIER_UUID) == null) {
                return;
            }
        }
        updateChargeSprintSpeedModifier(entity);
    }

    @SubscribeEvent
    public void onStartUseItem(LivingEntityUseItemEvent.Start event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && hasLanceCharge(event.getItem())) {
            RECENT_KINETIC_ENEMIES.put(entity.getUUID(), new Object2LongOpenHashMap<>());
        }
    }

    @SubscribeEvent
    public void onUseItemTick(LivingEntityUseItemEvent.Tick event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack stack = event.getItem();
        if (!hasLanceCharge(stack)) {
            return;
        }
        tickKineticCharge(serverLevel, entity, stack, event.getDuration());
    }

    @SubscribeEvent
    public void onStopUseItem(LivingEntityUseItemEvent.Stop event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide) {
            RECENT_KINETIC_ENEMIES.remove(entity.getUUID());
            clearChargeSprintState(entity, "stop use item");
        }
    }

    @SubscribeEvent
    public void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide) {
            RECENT_KINETIC_ENEMIES.remove(entity.getUUID());
            clearChargeSprintState(entity, "finish use item");
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        RECENT_KINETIC_ENEMIES.remove(player.getUUID());
        clearChargeSprintState(player, "player logout");
    }
}
