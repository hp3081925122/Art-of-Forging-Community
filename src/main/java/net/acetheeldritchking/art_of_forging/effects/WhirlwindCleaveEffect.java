package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.WhirlwindStateS2CPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ItemEffectHandler;
import se.mickelus.tetra.items.modular.IModularItem;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 旋风斩（art_of_forging:whirlwind_cleave）服务端核心处理器：
 * 完整还原长按右键 360° 持续回旋巨斧斩击机制：
 * 1. 每 10 游戏刻（0.5 秒）完成一整圈判定，造成「攻击力 * 词条等级 / 100」伤害并接入 TetraWeaponAttackEvent；
 * 2. 命中时破除格挡盾牌、清理短暂无敌帧并施加受击退抗性减免的轻微击退；
 * 3. 全程采用纯白色风刃/云雾粒子与旋风劈砍音效，松开右键后施加短暂冷却；
 * 4. 每两圈扣除 1 点耐久并推进 Tetra 打磨进度。
 */
public class WhirlwindCleaveEffect {
    private static final Logger LOGGER = LogUtils.getLogger();

    // 单圈旋转周期（10 刻 = 0.5 秒一圈）
    public static final int SPIN_PERIOD_TICKS = 10;
    // 松开右键后的短冷却时长（12 刻）
    private static final int RELEASE_COOLDOWN_TICKS = 12;
    // 默认旋风半径（当效率未配置或过小时回退）
    public static final double DEFAULT_WHIRLWIND_RADIUS = 3.35D;
    // 默认每圈基础攻击力百分比
    private static final int DEFAULT_DAMAGE_PERCENT = 85;

    // 服务端各玩家当前旋风斩运行态
    private static final Map<UUID, ServerSpinState> SERVER_STATES = new ConcurrentHashMap<>();

    /**
     * 判断指定物品栈是否为未破损且携带「旋风斩」词条的 Tetra 模块化武器。
     */
    public static boolean hasWhirlwindCleave(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        return !modularItem.isBroken(stack)
                && modularItem.getEffectLevel(stack, EffectGuiStats.whirlwindCleaveEffect) > 0;
    }

    /**
     * 读取武器上「旋风斩」词条的每圈伤害百分比（等级）。
     */
    public static int getWhirlwindDamagePercent(ItemStack stack) {
        if (!hasWhirlwindCleave(stack)) {
            return 0;
        }
        int level = ((IModularItem) stack.getItem()).getEffectLevel(stack, EffectGuiStats.whirlwindCleaveEffect);
        return level > 0 ? level : DEFAULT_DAMAGE_PERCENT;
    }

    /**
     * 读取武器上「旋风斩」词条的攻击半径（效率值，单位：格）。
     */
    public static double getWhirlwindRadius(ItemStack stack) {
        if (!hasWhirlwindCleave(stack)) {
            return DEFAULT_WHIRLWIND_RADIUS;
        }
        float eff = ((IModularItem) stack.getItem()).getEffectEfficiency(stack, EffectGuiStats.whirlwindCleaveEffect);
        return eff > 0.5F ? Math.min(8.0D, eff) : DEFAULT_WHIRLWIND_RADIUS;
    }

    /**
     * 解析玩家当前可用于触发旋风斩的手别（优先主手，主手为空且副手持旋风武器时支持副手）。
     */
    @Nullable
    public static InteractionHand findWhirlwindHand(Player player) {
        if (hasWhirlwindCleave(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (hasWhirlwindCleave(player.getOffhandItem()) && player.getMainHandItem().isEmpty()) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    /**
     * 处理客户端上报的长按右键状态切换。
     */
    public static void setWhirlwindHolding(ServerPlayer player, boolean holding, InteractionHand requestedHand) {
        if (!holding) {
            stopServerWhirlwind(player, true);
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        InteractionHand resolved = hasWhirlwindCleave(player.getItemInHand(requestedHand))
                ? requestedHand
                : findWhirlwindHand(player);
        if (resolved == null) {
            stopServerWhirlwind(player, false);
            return;
        }
        ItemStack stack = player.getItemInHand(resolved);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }

        ServerSpinState st = SERVER_STATES.computeIfAbsent(player.getUUID(), k -> new ServerSpinState());
        boolean wasActive = st.active;
        st.active = true;
        st.hand = resolved;
        st.radius = (float) getWhirlwindRadius(stack);
        if (!wasActive) {
            st.spinTicks = 0;
            broadcastState(player, true, resolved, st.radius);
            LOGGER.debug("Whirlwind cleave started for player {} on hand {} with radius {}",
                    player.getScoreboardName(), resolved, st.radius);
        }
    }

    /**
     * 停止服务端旋风斩并按需施加收招冷却。
     */
    private static void stopServerWhirlwind(ServerPlayer player, boolean applyCooldown) {
        ServerSpinState st = SERVER_STATES.remove(player.getUUID());
        if (st != null && st.active) {
            broadcastState(player, false, st.hand, st.radius);
            if (applyCooldown) {
                ItemStack held = player.getItemInHand(st.hand);
                if (!held.isEmpty() && held.getItem() instanceof IModularItem) {
                    player.getCooldowns().addCooldown(held.getItem(), RELEASE_COOLDOWN_TICKS);
                }
            }
            LOGGER.debug("Whirlwind cleave stopped for player {} after {} ticks",
                    player.getScoreboardName(), st.spinTicks);
        }
    }

    private static void broadcastState(ServerPlayer player, boolean active, InteractionHand hand, float radius) {
        AoFPackets.sendToTrackingAndSelf(new WhirlwindStateS2CPacket(player.getId(), active, hand, radius), player);
    }

    private static void disableBlockingShield(LivingEntity target, Level level) {
        if (target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
            ItemStack useItem = targetPlayer.getUseItem();
            if (!useItem.isEmpty()) {
                targetPlayer.getCooldowns().addCooldown(useItem.getItem(), 80);
            }
            targetPlayer.stopUsingItem();
            level.broadcastEntityEvent(targetPlayer, (byte) 30);
        }
    }

    private static boolean canSkillHit(Player attacker, LivingEntity candidate) {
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

    /**
     * 执行单圈 360° 旋风斩伤害判定、破盾、击退、纯白粒子与音效，并挂载真实 Tetra 武器攻击上下文。
     */
    private static void performWhirlwindRevolutionPulse(
            ServerLevel serverLevel,
            ServerPlayer player,
            ServerSpinState st,
            ItemStack stack
    ) {
        double baseAttack = GauntletFlurryEffect.computeHandAttackDamage(player, st.hand, stack);
        int damagePercent = getWhirlwindDamagePercent(stack);
        // 风尘粒子颜色跟随斧头模块材料的数据包染色
        DustParticleOptions windDust = new DustParticleOptions(WhirlwindColor.getVfxColor(stack), 1.5F);
        double multiplier = damagePercent / 100.0D;
        int fireAspect = stack.getEnchantmentLevel(Enchantments.FIRE_ASPECT);
        double radius = getWhirlwindRadius(stack);
        st.radius = (float) radius;

        Vec3 center = player.position();
        AABB hitBox = new AABB(
                center.x - radius, player.getY() - 0.45D, center.z - radius,
                center.x + radius, player.getY() + player.getBbHeight() + 0.75D, center.z + radius
        );
        double maxDistSq = (radius + 0.55D) * (radius + 0.55D);

        boolean hitAny = false;
        // 推入真实武器攻击上下文，使旋风斩自动联动暴击/延伸/吸血/凋零等全部 Tetra 词条与基础增伤乘区
        try (TetraWeaponAttackContext.Scope ignored = TetraWeaponAttackContext.push(
                player, stack, st.hand, TetraWeaponAttackEvent.AttackSource.ABILITY_HIT)) {
            for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox, e -> canSkillHit(player, e))) {
                double dx = victim.getX() - player.getX();
                double dz = victim.getZ() - player.getZ();
                if (dx * dx + dz * dz > maxDistSq) {
                    continue;
                }
                disableBlockingShield(victim, serverLevel);
                if (victim.invulnerableTime <= 12) {
                    victim.invulnerableTime = 0;
                }
                float enchantBonus = EnchantmentHelper.getDamageBonus(stack, victim.getMobType());
                float spinDamage = Math.max(2.0F, (float) ((baseAttack + enchantBonus) * multiplier));
                if (victim.hurt(serverLevel.damageSources().playerAttack(player), spinDamage)) {
                    hitAny = true;
                    if (fireAspect > 0) {
                        victim.setSecondsOnFire(fireAspect * 4);
                    }
                    // 触发 Tetra 原生命中效果（穿甲、流血、击晕等）
                    ItemEffectHandler.applyHitEffects(stack, victim, player);
                }
                // 施加温和击退并完整受目标击退抗性减免
                double resist = Math.max(0.0D, 1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                Vec3 flat = new Vec3(dx, 0.0D, dz);
                if (flat.lengthSqr() > 1.0E-4D && resist > 0.01D) {
                    Vec3 dir = flat.normalize();
                    double push = 0.20D * resist;
                    victim.push(dir.x * push, 0.06D * resist, dir.z * push);
                    victim.hurtMarked = true;
                }
                // 命中目标材料色风尘与斩击火花粒子
                serverLevel.sendParticles(windDust,
                        victim.getX(), victim.getY(0.55D), victim.getZ(),
                        6, 0.26D, 0.22D, 0.26D, 0.0D);
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        victim.getX(), victim.getY(0.60D), victim.getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }

        // 播放旋风破风与巨斧横斩音效
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.92F, 0.76F + serverLevel.random.nextFloat() * 0.14F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.55F, 1.25F + serverLevel.random.nextFloat() * 0.15F);
        if (hitAny) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.28F, 1.55F);
        }

        // 玩家周身环形气流粒子：少量白色云雾打底，主体为斧头材料色风尘
        double spread = Math.max(1.2D, radius * 0.52D);
        serverLevel.sendParticles(ParticleTypes.CLOUD,
                player.getX(), player.getY() + 0.95D, player.getZ(),
                2, spread, 0.12D, spread, 0.03D);
        serverLevel.sendParticles(windDust,
                player.getX(), player.getY() + 0.95D, player.getZ(),
                12, spread, 0.14D, spread, 0.0D);

        // 每两圈消耗 1 点耐久并推进 Tetra 打磨进度
        if (st.spinTicks > 0 && st.spinTicks % (SPIN_PERIOD_TICKS * 2) == 3
                && stack.getItem() instanceof IModularItem modularItem) {
            modularItem.tickProgression(player, stack, 1);
            modularItem.applyDamage(1, stack, player);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SERVER_STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            ServerSpinState st = SERVER_STATES.get(target.getUUID());
            if (st != null && st.active) {
                AoFPackets.sendToPlayer(new WhirlwindStateS2CPacket(target.getId(), true, st.hand, st.radius), viewer);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player raw = event.player;
        if (raw.level().isClientSide || !(raw instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerSpinState st = SERVER_STATES.get(sp.getUUID());
        if (st == null || !st.active) {
            return;
        }
        ItemStack stack = sp.getItemInHand(st.hand);
        if (!sp.isAlive() || sp.isSpectator() || !hasWhirlwindCleave(stack)) {
            stopServerWhirlwind(sp, false);
            return;
        }

        if (st.spinTicks % SPIN_PERIOD_TICKS == 3) {
            performWhirlwindRevolutionPulse(serverLevel, sp, st, stack);
        }
        st.spinTicks++;
    }

    private static final class ServerSpinState {
        boolean active;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        float radius = (float) DEFAULT_WHIRLWIND_RADIUS;
        int spinTicks;
    }
}
