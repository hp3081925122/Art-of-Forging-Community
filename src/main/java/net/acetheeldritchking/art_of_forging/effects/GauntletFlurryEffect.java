package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.GauntletActionS2CPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ItemEffectHandler;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 拳套核心词条战斗处理器：
 * 1. 拳风连击（art_of_forging:gauntlet_flurry）：长按左键自动蓄力连续出拳，双持交替加速，伤害 = 出拳手攻击力 * 词条等级 / 100，效率控制射程。
 * 2. 冲拳（art_of_forging:gauntlet_dash，挂靠于拳风连击的小词条）：右键向前高速冲拳一段距离，
 *    词条等级决定冲拳伤害（出拳手攻击力 * 词条等级 / 100），词条效率决定冲锋距离（格）。
 */
public class GauntletFlurryEffect {
    // 单持与双持蓄力帧数及收拳间隔
    public static final int SINGLE_CHARGE_TICKS = 8;
    public static final int DUAL_CHARGE_TICKS = 5;
    private static final int POST_PUNCH_RECOVERY_TICKS = 1;

    // 默认连拳射程与胶囊判定半径
    public static final double DEFAULT_REACH = 4.5D;
    private static final double PUNCH_HIT_RADIUS = 1.35D;

    // 冲拳冷却、默认距离与路径扫荡半径
    public static final int DASH_COOLDOWN_TICKS = 35;
    public static final double DEFAULT_DASH_DISTANCE = 6.0D;
    private static final double DASH_HIT_RADIUS = 1.45D;
    private static final int DEFAULT_VFX_TINT = 0xDCEBFF;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, ChargeState> SERVER_STATES = new ConcurrentHashMap<>();

    /**
     * 判断指定物品栈是否携带有效（未破损且等级大于 0）的拳风连击词条。
     */
    public static boolean hasGauntletFlurry(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        return !modularItem.isBroken(stack)
                && modularItem.getEffectLevel(stack, EffectGuiStats.gauntletFlurryEffect) > 0;
    }

    /**
     * 判断指定物品栈是否携带有效（未破损且等级大于 0）的冲拳小词条。
     */
    public static boolean hasGauntletDash(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        return !modularItem.isBroken(stack)
                && modularItem.getEffectLevel(stack, EffectGuiStats.gauntletDashEffect) > 0;
    }

    /**
     * 判断玩家当前是否可通过长按左键触发蓄力连拳（主手持有，或主手为空且副手持有）。
     */
    public static boolean canHoldPunch(Player player) {
        boolean main = hasGauntletFlurry(player.getMainHandItem());
        boolean off = hasGauntletFlurry(player.getOffhandItem());
        return main || (off && player.getMainHandItem().isEmpty());
    }

    /**
     * 判断玩家是否双持带有拳风连击词条的武器。
     */
    public static boolean isDualWielding(Player player) {
        return hasGauntletFlurry(player.getMainHandItem()) && hasGauntletFlurry(player.getOffhandItem());
    }

    /**
     * 接收客户端同步的长按左键状态，松手时立即取消未完成的蓄力。
     */
    public static void setHoldingAttack(ServerPlayer player, boolean holding) {
        ChargeState state = SERVER_STATES.computeIfAbsent(player.getUUID(), k -> new ChargeState());
        state.holding = holding;
        if (!holding && state.charging) {
            cancelCharge(player, state);
        }
    }

    /**
     * 尝试触发右键「冲拳」技能：
     * 词条等级决定冲拳伤害倍率（攻击力 * 等级 / 100），词条效率决定冲锋目标距离（格）。
     */
    public static boolean tryTriggerDash(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (player.isSpectator() || !hasGauntletDash(stack) || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return false;
        }

        int dashLevel = modularItem.getEffectLevel(stack, EffectGuiStats.gauntletDashEffect);
        if (dashLevel <= 0) {
            return false;
        }
        float rawEfficiency = modularItem.getEffectEfficiency(stack, EffectGuiStats.gauntletDashEffect);
        double targetDistance = rawEfficiency > 0.0F ? Mth.clamp(rawEfficiency, 3.0D, 24.0D) : DEFAULT_DASH_DISTANCE;
        int dashTicks = Mth.clamp((int) Math.round(targetDistance * 0.85D), 5, 14);
        double stepSpeed = targetDistance / (double) dashTicks;

        Vec3 rawLook = player.getLookAngle();
        Vec3 dir = rawLook.lengthSqr() > 1.0E-5D
                ? rawLook.normalize()
                : Vec3.directionFromRotation(player.getXRot(), player.getYRot());
        // 限制极端的上下俯仰角，保留合理水平突进与小幅升空穿越台阶的手感
        Vec3 dashVec = new Vec3(dir.x, Mth.clamp(dir.y, -0.35D, 0.50D), dir.z);
        dashVec = dashVec.lengthSqr() > 1.0E-5D ? dashVec.normalize() : Vec3.directionFromRotation(0.0F, player.getYRot());

        // 客户端先给一帧即时起手速度，消除网络往返延迟带来的滞涩感
        double launchY = Math.max(dashVec.y * stepSpeed + 0.08D, 0.12D);
        player.setDeltaMovement(dashVec.x * stepSpeed, launchY, dashVec.z * stepSpeed);
        player.getCooldowns().addCooldown(stack.getItem(), DASH_COOLDOWN_TICKS);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            ChargeState state = SERVER_STATES.computeIfAbsent(sp.getUUID(), k -> new ChargeState());
            if (state.charging) {
                cancelCharge(sp, state);
            }

            // 写入多 tick 冲锋状态，每帧持续推进并扫描沿途敌对实体
            state.dashing = true;
            state.dashHand = hand;
            state.dashTotalTicks = dashTicks;
            state.dashTicksRemaining = dashTicks;
            state.dashDir = dashVec;
            state.dashStepSpeed = stepSpeed;
            state.dashBaseAttack = computeHandAttackDamage(sp, hand, stack);
            state.dashEffectLevel = dashLevel;
            state.dashFireAspect = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, stack);
            state.dashTintRgb = resolveVfxTintRgb(stack);
            state.dashHitIds.clear();

            sp.hurtMarked = true;

            // 播放爆发起手破空声效与云团粒子
            serverLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.05F, 0.78F);
            serverLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.90F, 1.15F);
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    sp.getX(), sp.getY() + 0.8D, sp.getZ(),
                    8, 0.35D, 0.25D, 0.35D, 0.05D);

            broadcastAction(sp, GauntletActionS2CPacket.ACTION_DASH_LAUNCH, hand, dashTicks,
                    sp.position(), dashVec, state.dashTintRgb);

            // 消耗 2 点 Tetra 耐久并推进打磨进度
            modularItem.applyDamage(2, stack, sp);
            modularItem.applyPositiveUsageEffects(sp, stack, 2.0D);
            modularItem.applyNegativeUsageEffects(sp, stack, 1.0D);

            // 起手首帧立即执行一次贴脸碰撞判定，避免起手重叠在身前的敌人漏伤
            scanDashHits(serverLevel, sp, state, stack, sp.position(), sp.position().add(dashVec.scale(stepSpeed)));

            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Gauntlet dash launched: player={}, hand={}, level={}, distance={}, ticks={}",
                        sp.getScoreboardName(), hand, dashLevel, targetDistance, dashTicks);
            }
        }
        return true;
    }

    /**
     * 兜底拦截非 ModularGauntletItem 但被数据包赋予了冲拳词条的其它模块化武器右键事件。
     */
    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof ModularGauntletItem) {
            return;
        }
        if (tryTriggerDash(event.getLevel(), event.getEntity(), event.getHand(), stack)) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            event.setCanceled(true);
        }
    }

    /**
     * 玩家离线时清理其服务端状态，避免内存泄漏。
     */
    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SERVER_STATES.remove(event.getEntity().getUUID());
    }

    /**
     * 服务端每 tick 驱动冲拳位移扫描与长按左键蓄力连拳循环。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player rawPlayer = event.player;
        if (rawPlayer.level().isClientSide || !(rawPlayer instanceof ServerPlayer sp)
                || !(sp.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ChargeState state = SERVER_STATES.get(sp.getUUID());
        if (state == null) {
            return;
        }

        // 优先步进正在进行中的右键冲拳位移与路径伤害结算
        if (state.dashing) {
            tickActiveDash(serverLevel, sp, state);
        }

        if (state.recoveryTicks > 0) {
            state.recoveryTicks--;
        }

        if (!sp.isAlive() || sp.isSpectator() || sp.isUsingItem() || !canHoldPunch(sp)) {
            if (state.charging) {
                cancelCharge(sp, state);
            }
            state.holding = false;
            return;
        }

        if (!state.holding) {
            if (state.charging) {
                cancelCharge(sp, state);
            }
            return;
        }

        boolean mainHas = hasGauntletFlurry(sp.getMainHandItem());
        boolean offHas = hasGauntletFlurry(sp.getOffhandItem());

        if (!state.charging) {
            if (state.recoveryTicks <= 0) {
                startCharge(serverLevel, sp, state, mainHas, offHas);
            }
            return;
        }

        if (!hasGauntletFlurry(sp.getItemInHand(state.activeHand))) {
            cancelCharge(sp, state);
            return;
        }

        state.chargeTicks++;
        if (state.chargeTicks >= state.maxTicks) {
            InteractionHand firedHand = state.activeHand;
            boolean dualNow = mainHas && offHas;
            state.charging = false;
            state.chargeTicks = 0;
            state.recoveryTicks = POST_PUNCH_RECOVERY_TICKS;
            state.nextOffhand = dualNow && (firedHand == InteractionHand.MAIN_HAND);
            performChargedPunch(serverLevel, sp, firedHand, dualNow);
        }
    }

    /**
     * 步进服务端冲拳位移、撞墙收势与沿途范围撞击伤害结算。
     */
    private static void tickActiveDash(ServerLevel serverLevel, ServerPlayer sp, ChargeState state) {
        if (!sp.isAlive() || sp.isSpectator()) {
            state.dashing = false;
            state.dashHitIds.clear();
            return;
        }

        ItemStack stack = sp.getItemInHand(state.dashHand);
        Vec3 curPos = sp.position();
        Vec3 nextPos = curPos.add(state.dashDir.scale(state.dashStepSpeed));

        // 沿当前冲锋路径扫荡未命中过的敌对实体
        scanDashHits(serverLevel, sp, state, stack, curPos, nextPos);

        // 冲锋尾迹粒子
        serverLevel.sendParticles(ParticleTypes.CLOUD,
                sp.getX(), sp.getY() + 0.85D, sp.getZ(),
                2, 0.22D, 0.18D, 0.22D, 0.02D);

        state.dashTicksRemaining--;

        // 撞到实心墙面或冲锋帧耗尽时平滑收势（防卡墙、防失控滑坠）
        if (sp.horizontalCollision || state.dashTicksRemaining <= 0) {
            if (sp.horizontalCollision) {
                // 撞墙时触发小范围收尾震荡音效与尘云
                serverLevel.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.85F, 0.72F);
                serverLevel.sendParticles(ParticleTypes.CLOUD,
                        sp.getX(), sp.getY() + 0.9D, sp.getZ(),
                        6, 0.35D, 0.30D, 0.35D, 0.06D);
            }
            Vec3 curVel = sp.getDeltaMovement();
            sp.setDeltaMovement(curVel.x * 0.32D, Math.min(curVel.y, 0.12D), curVel.z * 0.32D);
            sp.fallDistance = 0.0F;
            sp.hurtMarked = true;
            state.dashing = false;
            state.dashHitIds.clear();
            return;
        }

        // 维持精准冲锋步速并抵消本帧冲刺重力拖拽，确保距离与词条效率一致
        double vy = state.dashDir.y * state.dashStepSpeed + (sp.onGround() ? 0.08D : 0.04D);
        sp.setDeltaMovement(
                state.dashDir.x * state.dashStepSpeed,
                Mth.clamp(vy, -0.45D, 0.75D),
                state.dashDir.z * state.dashStepSpeed
        );
        sp.fallDistance = 0.0F;
        sp.hurtMarked = true;
    }

    /**
     * 扫描冲拳单帧路径上的所有合法目标，确保单次冲拳对每个目标精准命中一次。
     */
    private static void scanDashHits(ServerLevel serverLevel, ServerPlayer player, ChargeState state,
                                     ItemStack stack, Vec3 segStart, Vec3 segEnd) {
        Vec3 chestStart = segStart.add(0.0D, 0.9D, 0.0D);
        Vec3 chestEnd = segEnd.add(0.0D, 0.9D, 0.0D);
        AABB searchBox = new AABB(chestStart, chestEnd).inflate(DASH_HIT_RADIUS + 0.6D);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class, searchBox, e -> canPlayerSkillHit(player, e));

        if (candidates.isEmpty()) {
            return;
        }

        Vec3 horiz = new Vec3(state.dashDir.x, 0.0D, state.dashDir.z);
        horiz = horiz.lengthSqr() > 1.0E-5D ? horiz.normalize() : Vec3.directionFromRotation(0.0F, player.getYRot());
        double multiplier = state.dashEffectLevel / 100.0D;

        boolean hitAny = false;
        try (TetraWeaponAttackContext.Scope attackScope = TetraWeaponAttackContext.push(
                player, stack, state.dashHand, TetraWeaponAttackEvent.AttackSource.GAUNTLET_DASH)) {
            for (LivingEntity victim : candidates) {
                if (!state.dashHitIds.add(victim.getId())) {
                    continue;
                }
                AABB targetBox = victim.getBoundingBox().inflate(DASH_HIT_RADIUS);
                if (!targetBox.contains(chestStart) && !targetBox.contains(chestEnd)
                        && targetBox.clip(chestStart, chestEnd).isEmpty()) {
                    state.dashHitIds.remove(victim.getId());
                    continue;
                }

                float enchantBonus = stack.isEmpty() ? 0.0F : EnchantmentHelper.getDamageBonus(stack, victim.getMobType());
                float finalDamage = Math.max(1.0F, (float) ((state.dashBaseAttack + enchantBonus) * multiplier));

                if (victim.invulnerableTime <= 12) {
                    victim.invulnerableTime = 0;
                }

                boolean damaged = victim.hurt(player.damageSources().playerAttack(player), finalDamage);
                if (damaged) {
                    hitAny = true;
                    if (state.dashFireAspect > 0) {
                        victim.setSecondsOnFire(state.dashFireAspect * 4);
                    }
                    if (!stack.isEmpty() && stack.getItem() instanceof IModularItem) {
                        ItemEffectHandler.applyHitEffects(stack, victim, player);
                    }
                }

                // 冲拳强劲撞飞，严格受击退抗性折算
                double resist = Math.max(0.0D, 1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                double push = 0.72D * resist;
                double lift = 0.26D * resist;
                if (push > 0.01D || lift > 0.01D) {
                    victim.push(horiz.x * push, lift, horiz.z * push);
                    victim.hurtMarked = true;
                }

                serverLevel.sendParticles(ParticleTypes.CRIT,
                        victim.getX(), victim.getY(0.55D), victim.getZ(),
                        8, 0.30D, 0.30D, 0.30D, 0.12D);
                serverLevel.sendParticles(ParticleTypes.CLOUD,
                        victim.getX(), victim.getY(0.55D), victim.getZ(),
                        5, 0.25D, 0.25D, 0.25D, 0.05D);
            }
        }

        if (hitAny) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.10F, 0.90F);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.05F, 0.85F);
        }
    }

    /**
     * 取消当前蓄力并广播给追踪客户端。
     */
    private static void cancelCharge(ServerPlayer player, ChargeState state) {
        InteractionHand prevHand = state.activeHand;
        state.charging = false;
        state.chargeTicks = 0;
        broadcastAction(player, GauntletActionS2CPacket.ACTION_CHARGE_STOP, prevHand, 0,
                player.position(), Vec3.ZERO, DEFAULT_VFX_TINT);
    }

    /**
     * 开启新一轮蓄力并决定本次出拳的手别与蓄力时长。
     */
    private static void startCharge(ServerLevel serverLevel, ServerPlayer player, ChargeState state,
                                    boolean mainHas, boolean offHas) {
        boolean dual = mainHas && offHas;
        InteractionHand hand;
        if (dual) {
            hand = state.nextOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        } else {
            hand = mainHas ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            state.nextOffhand = false;
        }

        int maxTicks = dual ? DUAL_CHARGE_TICKS : SINGLE_CHARGE_TICKS;
        state.charging = true;
        state.activeHand = hand;
        state.chargeTicks = 0;
        state.maxTicks = maxTicks;

        ItemStack stack = player.getItemInHand(hand);
        int tintRgb = resolveVfxTintRgb(stack);

        float pitch = dual ? (hand == InteractionHand.OFF_HAND ? 1.45F : 1.32F) : 1.18F;
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, pitch);

        broadcastAction(player, GauntletActionS2CPacket.ACTION_CHARGE_START, hand, maxTicks,
                player.position(), player.getLookAngle(), tintRgb);
    }

    /**
     * 释放蓄力拳击：执行轻度前冲步法、射线胶囊体范围判定、词条倍率伤害结算与击退音效同步。
     */
    private static void performChargedPunch(ServerLevel serverLevel, ServerPlayer player,
                                            InteractionHand hand, boolean dualWield) {
        ItemStack stack = player.getItemInHand(hand);
        if (!hasGauntletFlurry(stack) || !(stack.getItem() instanceof IModularItem modularItem)) {
            return;
        }

        int effectLevel = modularItem.getEffectLevel(stack, EffectGuiStats.gauntletFlurryEffect);
        if (effectLevel <= 0) {
            return;
        }
        float rawEfficiency = modularItem.getEffectEfficiency(stack, EffectGuiStats.gauntletFlurryEffect);
        double reach = rawEfficiency > 0.0F ? Mth.clamp(rawEfficiency, 2.0D, 12.0D) : DEFAULT_REACH;

        Vec3 rawLook = player.getLookAngle();
        Vec3 dir = rawLook.lengthSqr() > 1.0E-5D
                ? rawLook.normalize()
                : Vec3.directionFromRotation(player.getXRot(), player.getYRot());
        Vec3 horiz = new Vec3(dir.x, 0.0D, dir.z);
        horiz = horiz.lengthSqr() > 1.0E-5D
                ? horiz.normalize()
                : Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 rightVec = new Vec3(-horiz.z, 0.0D, horiz.x);

        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        double sideSign = arm == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        Vec3 fistOrigin = player.getEyePosition()
                .add(0.0D, -0.26D, 0.0D)
                .add(rightVec.scale(0.40D * sideSign))
                .add(dir.scale(0.52D));

        Vec3 rayStart = player.getEyePosition().add(0.0D, -0.25D, 0.0D);
        Vec3 rayEnd = rayStart.add(dir.scale(reach));
        AABB searchBox = new AABB(rayStart, rayEnd).inflate(PUNCH_HIT_RADIUS + 0.85D);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class, searchBox, e -> canPlayerSkillHit(player, e));

        // 面前近身已有目标时缩短前冲步幅，防止冲过敌人身位
        boolean closeTargetAhead = false;
        for (LivingEntity candidate : candidates) {
            if (player.distanceToSqr(candidate) <= 5.6D) {
                Vec3 to = candidate.getBoundingBox().getCenter().subtract(rayStart);
                if (to.lengthSqr() < 1.0E-4D || to.normalize().dot(dir) > 0.15D) {
                    closeTargetAhead = true;
                    break;
                }
            }
        }

        // 若未处于冲拳状态则施加轻度踏步前冲（不清空 fallDistance，保留正常摔落伤害）
        ChargeState state = SERVER_STATES.get(player.getUUID());
        if (state == null || !state.dashing) {
            double lungeSpeed = closeTargetAhead ? 0.22D : 0.68D;
            double lungeY = Math.max(player.getDeltaMovement().y * 0.35D,
                    0.09D + Mth.clamp(dir.y * 0.26D, -0.04D, 0.22D));
            player.setDeltaMovement(horiz.x * lungeSpeed, lungeY, horiz.z * lungeSpeed);
            player.hurtMarked = true;
        }

        // 按实际出拳手计算攻击力并严格乘以「词条等级 / 100」
        double baseAttack = computeHandAttackDamage(player, hand, stack);
        double multiplier = effectLevel / 100.0D;
        int fireAspect = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, stack);

        boolean hitAny = false;
        try (TetraWeaponAttackContext.Scope attackScope = TetraWeaponAttackContext.push(
                player, stack, hand, TetraWeaponAttackEvent.AttackSource.GAUNTLET_FLURRY)) {
            for (LivingEntity victim : candidates) {
                AABB targetBox = victim.getBoundingBox().inflate(PUNCH_HIT_RADIUS);
                if (!targetBox.contains(rayStart) && targetBox.clip(rayStart, rayEnd).isEmpty()) {
                    continue;
                }

                float enchantBonus = EnchantmentHelper.getDamageBonus(stack, victim.getMobType());
                float finalDamage = Math.max(1.0F, (float) ((baseAttack + enchantBonus) * multiplier));

                // 清除短暂无敌帧，保证高速连拳不丢伤害
                if (victim.invulnerableTime <= 12) {
                    victim.invulnerableTime = 0;
                }

                boolean damaged = victim.hurt(player.damageSources().playerAttack(player), finalDamage);
                if (damaged) {
                    hitAny = true;
                    if (fireAspect > 0) {
                        victim.setSecondsOnFire(fireAspect * 4);
                    }
                    // 触发 Tetra 原生命中效果（穿甲、流血、击晕等）
                    ItemEffectHandler.applyHitEffects(stack, victim, player);
                }

                // 适度击退，严格受目标击退抗性属性影响
                double resist = Math.max(0.0D, 1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                double push = (dualWield ? 0.38D : 0.48D) * resist;
                double lift = (dualWield ? 0.13D : 0.16D) * resist;
                if (push > 0.01D || lift > 0.01D) {
                    victim.push(horiz.x * push, lift, horiz.z * push);
                    victim.hurtMarked = true;
                }

                serverLevel.sendParticles(ParticleTypes.CLOUD,
                        victim.getX(), victim.getY(0.55D), victim.getZ(),
                        4, 0.22D, 0.22D, 0.22D, 0.03D);
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        victim.getX(), victim.getY(0.55D), victim.getZ(),
                        3, 0.25D, 0.25D, 0.25D, 0.08D);
            }
        }

        // 分层原版出拳与命中音效
        float swingPitch = dualWield ? (hand == InteractionHand.OFF_HAND ? 1.24F : 1.10F) : 1.00F;
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.78F, swingPitch);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.52F, swingPitch * 1.15F);
        if (hitAny) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.92F, swingPitch * 0.95F);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85F, swingPitch * 1.05F);
        }

        int tintRgb = resolveVfxTintRgb(stack);
        broadcastAction(player, GauntletActionS2CPacket.ACTION_PUNCH_FIRE, hand, 0, fistOrigin, dir, tintRgb);
        // 元气弹：每次出拳从拳头位置沿视线射出一道元气弹
        KiBlastEffect.launch(serverLevel, player, hand, stack, fistOrigin, dir, tintRgb);

        // 命中目标时消耗 Tetra 耐久并推进打磨进度
        if (hitAny) {
            modularItem.applyDamage(1, stack, player);
            modularItem.applyPositiveUsageEffects(player, stack, 1.0D);
            modularItem.applyNegativeUsageEffects(player, stack, 1.0D);
        }

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Gauntlet flurry punch: player={}, hand={}, baseAttack={}, effectLevel={}, reach={}, hitAny={}",
                    player.getScoreboardName(), hand, baseAttack, effectLevel, reach, hitAny);
        }
    }

    /**
     * 精准计算实际出拳手对应的面板攻击力：
     * 主手出拳直接读取玩家 ATTACK_DAMAGE 属性值；
     * 副手出拳时在不修改实体属性实例的前提下，剔除主手装备修饰符并换入副手武器的主手槽修饰符，
     * 确保双持不同材质拳套或单副手出拳均按真实武器攻击力结算，同时完整保留力量药水与饰品加成。
     */
    public static double computeHandAttackDamage(Player player, InteractionHand hand, ItemStack punchingStack) {
        if (hand == InteractionHand.MAIN_HAND) {
            return player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }
        AttributeInstance attackAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr == null) {
            return 1.0D;
        }

        ItemStack mainStack = player.getMainHandItem();
        Set<UUID> mainModifierIds = new HashSet<>();
        if (!mainStack.isEmpty()) {
            for (AttributeModifier mod : mainStack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
                mainModifierIds.add(mod.getId());
            }
        }

        List<AttributeModifier> effectiveModifiers = new ArrayList<>();
        for (AttributeModifier mod : attackAttr.getModifiers()) {
            if (!mainModifierIds.contains(mod.getId())) {
                effectiveModifiers.add(mod);
            }
        }
        Collection<AttributeModifier> offMods =
                punchingStack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE);
        effectiveModifiers.addAll(offMods);

        double base = attackAttr.getBaseValue();
        for (AttributeModifier mod : effectiveModifiers) {
            if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                base += mod.getAmount();
            }
        }
        double value = base;
        for (AttributeModifier mod : effectiveModifiers) {
            if (mod.getOperation() == AttributeModifier.Operation.MULTIPLY_BASE) {
                value += base * mod.getAmount();
            }
        }
        for (AttributeModifier mod : effectiveModifiers) {
            if (mod.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
                value *= 1.0D + mod.getAmount();
            }
        }
        return Attributes.ATTACK_DAMAGE.sanitizeValue(value);
    }

    /**
     * 解析出拳武器对应的冲击波主色 RGB（优先取模块化拳套的拳面材质色）。
     */
    private static int resolveVfxTintRgb(ItemStack stack) {
        if (stack.getItem() instanceof ModularGauntletItem) {
            return ModularGauntletItem.getModuleTintRgb(stack, ModularGauntletItem.knuckleKey, DEFAULT_VFX_TINT);
        }
        if (stack.getItem() instanceof IModularItem modularItem) {
            for (ItemModule module : modularItem.getAllModules(stack)) {
                int tint = ModularGauntletItem.extractModelTintRgb(module.getModels(stack), -1);
                if (tint != -1) {
                    return tint;
                }
            }
        }
        return DEFAULT_VFX_TINT;
    }

    /**
     * 过滤不可命中的实体（自身、已死亡实体、盔甲架、友方/同队生物、创造/旁观玩家及自有宠物）。
     */
    private static boolean canPlayerSkillHit(Player player, LivingEntity candidate) {
        if (candidate == player || !candidate.isAlive() || candidate instanceof ArmorStand || player.isAlliedTo(candidate)) {
            return false;
        }
        if (candidate instanceof Player other && (other.isCreative() || other.isSpectator() || !player.canHarmPlayer(other))) {
            return false;
        }
        if (candidate instanceof OwnableEntity ownable && player.getUUID().equals(ownable.getOwnerUUID())) {
            return false;
        }
        return true;
    }

    /**
     * 向追踪目标实体的所有客户端及自身广播拳套动作状态。
     */
    private static void broadcastAction(ServerPlayer player, byte action, InteractionHand hand, int maxChargeTicks,
                                        Vec3 pos, Vec3 dir, int tintRgb) {
        byte handOrd = (byte) (hand == InteractionHand.OFF_HAND ? 1 : 0);
        GauntletActionS2CPacket packet = new GauntletActionS2CPacket(
                player.getId(), action, handOrd, maxChargeTicks,
                pos.x, pos.y, pos.z,
                (float) dir.x, (float) dir.y, (float) dir.z,
                tintRgb
        );
        AoFPackets.sendToTrackingAndSelf(packet, player);
    }

    /**
     * 单名玩家的服务端蓄力连拳与冲拳状态对象。
     */
    private static final class ChargeState {
        // 左键连拳蓄力状态
        boolean holding;
        boolean charging;
        InteractionHand activeHand = InteractionHand.MAIN_HAND;
        int chargeTicks;
        int maxTicks = SINGLE_CHARGE_TICKS;
        int recoveryTicks;
        boolean nextOffhand;

        // 右键冲拳多帧位移状态
        boolean dashing;
        InteractionHand dashHand = InteractionHand.MAIN_HAND;
        int dashTotalTicks;
        int dashTicksRemaining;
        Vec3 dashDir = new Vec3(0.0D, 0.0D, 1.0D);
        double dashStepSpeed;
        double dashBaseAttack;
        int dashEffectLevel;
        int dashFireAspect;
        int dashTintRgb = DEFAULT_VFX_TINT;
        final Set<Integer> dashHitIds = new HashSet<>();
    }
}
