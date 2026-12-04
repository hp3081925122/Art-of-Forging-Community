package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.mixins.tetra.ModularCrossbowItemImplInvoker;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.slf4j.Logger;
import se.mickelus.tetra.event.ModularLooseProjectilesEvent;
import se.mickelus.tetra.event.ModularProjectileSpawnEvent;
import se.mickelus.tetra.items.modular.impl.crossbow.ModularCrossbowItemImpl;

import javax.annotation.Nullable;

/**
 * 储矢（art_of_forging:bolt_reserve）：挂在无畏弩身上，等级由材料密度决定。机制照搬潮光之弩：
 * 1. 按住右键连续上弦：每拉满一次（本弩拉弓耗时）立即装填 1 发并自动重新拉弦，直到装满或没有弹药；
 *    总容量 = 1 + 词条等级，第 1 发放入 Tetra 原版已装填槽，其余进入储备列表；
 * 2. 松开右键不触发原版上弦，装满后右键无反应，右键不再发射；
 * 3. 左键每次发射当前一发（4 刻物品冷却），复用 Tetra 弩原生发射流程，再从储备顶上下一发；
 * 4. 箭与烟花火箭均可装填，药箭与光灵箭原样保留，创造模式不消耗弹药。
 */
public class BoltReserveEffect {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** 储备弹药列表 NBT 键（不含已装填槽中的那一发） */
    public static final String RESERVE_KEY = "art_of_forging:bolt_reserve";
    /** 左键发射后的物品冷却（刻） */
    public static final int FIRE_COOLDOWN_TICKS = 4;
    /** 自动装填间隔（刻），与潮光之弩的潮冠触手一致 */
    public static final int AUTOLOAD_INTERVAL_TICKS = 60;
    // Tetra 原版弩已装填弹药列表 NBT 键
    private static final String CHARGED_PROJECTILES = "ChargedProjectiles";
    /** 箭上记录发射时已装填数量的持久数据键 */
    public static final String VOLLEY_LOADED_KEY = "art_of_forging:volley_loaded";

    // 左键发射期间（服务端主线程内同步调用）的射手与已装填数量
    @Nullable
    private static Player pendingVolleyShooter;
    private static int pendingVolleyLoaded;

    /** 词条等级（额外容量），没有词条或已损坏时为 0 */
    public static int getExtraCapacity(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularCrossbowItemImpl crossbow) || crossbow.isBroken(stack)) {
            return 0;
        }
        return Math.max(0, crossbow.getEffectLevel(stack, EffectGuiStats.boltReserveEffect));
    }

    /** 总容量 = 1（原版已装填槽）+ 词条等级 */
    public static int getCapacity(ItemStack stack) {
        int extra = getExtraCapacity(stack);
        return extra > 0 ? extra + 1 : 0;
    }

    public static boolean hasBoltReserve(ItemStack stack) {
        return getExtraCapacity(stack) > 0;
    }

    public static int getLoadedRounds(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularCrossbowItemImpl crossbow)) {
            return 0;
        }
        CompoundTag tag = stack.getTag();
        int reserve = tag == null ? 0 : tag.getList(RESERVE_KEY, Tag.TAG_COMPOUND).size();
        return (crossbow.isLoaded(stack) ? 1 : 0) + reserve;
    }

    /** 优先主手，返回手持带储矢弩的手，没有则返回 null */
    @Nullable
    public static InteractionHand findBoltReserveHand(Player player) {
        if (hasBoltReserve(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (hasBoltReserve(player.getOffhandItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    /**
     * 右键：只负责开始连续上弦，取代原版「已装填则发射」的行为。
     */
    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!hasBoltReserve(stack)) {
            return;
        }
        Player player = event.getEntity();
        event.setCanceled(true);
        if (!player.level().isClientSide) {
            promoteReserve(stack);
        }
        if (getLoadedRounds(stack) >= getCapacity(stack)) {
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (findAmmo(player).isEmpty() && !player.getAbilities().instabuild) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        player.startUsingItem(event.getHand());
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    /**
     * 持续按住：每拉满一次装填 1 发，并把拉弦进度重置为 0 继续下一发。
     */
    @SubscribeEvent
    public void onUseTick(LivingEntityUseItemEvent.Tick event) {
        ItemStack stack = event.getItem();
        if (!(event.getEntity() instanceof Player player) || !hasBoltReserve(stack)
                || !(stack.getItem() instanceof ModularCrossbowItemImpl crossbow)) {
            return;
        }
        boolean creative = player.getAbilities().instabuild;
        if (getLoadedRounds(stack) >= getCapacity(stack) || (findAmmo(player).isEmpty() && !creative)) {
            event.setDuration(0);
            player.stopUsingItem();
            return;
        }
        int useDuration = crossbow.getUseDuration(stack);
        int usedTicks = useDuration - event.getDuration();
        if (usedTicks < crossbow.getReloadDuration(stack, player)) {
            return;
        }
        if (!player.level().isClientSide) {
            boolean loaded = loadRound(player, stack, crossbow);
            if (!loaded || getLoadedRounds(stack) >= getCapacity(stack) || (findAmmo(player).isEmpty() && !creative)) {
                event.setDuration(0);
                player.stopUsingItem();
                return;
            }
        }
        // 重新开始拉弦（等价于潮光之弩的 stopUsingItem + startUsingItem）
        event.setDuration(useDuration);
    }

    /**
     * 松开右键：带储矢的弩不走原版松开上弦逻辑。
     */
    @SubscribeEvent
    public void onUseStop(LivingEntityUseItemEvent.Stop event) {
        if (hasBoltReserve(event.getItem())) {
            event.setCanceled(true);
        }
    }

    /**
     * 自动装填（art_of_forging:bolt_autoload，无畏弩身打磨小词条）：只给带此词条的弩自己装填；
     * 背包里有多把时，每 3 秒只给箭矢储存最多的那一把装填 1 发（已装满或正在拉弦则本轮跳过）。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide
                || !player.isAlive() || player.isSpectator()
                || player.tickCount % AUTOLOAD_INTERVAL_TICKS != 0) {
            return;
        }
        ItemStack selected = ItemStack.EMPTY;
        int maximum = -1;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (!hasBoltReserve(candidate)
                    || ((ModularCrossbowItemImpl) candidate.getItem()).getEffectLevel(candidate, EffectGuiStats.boltAutoloadEffect) <= 0) {
                continue;
            }
            // 只认箭矢储存最多的那一把；它已装满或正在拉弦时本轮不装填，也不改给其他弩
            int loaded = getLoadedRounds(candidate);
            if (loaded > maximum) {
                maximum = loaded;
                selected = candidate;
            }
        }
        if (selected.isEmpty() || maximum >= getCapacity(selected)
                || (player.isUsingItem() && player.getUseItem() == selected)) {
            return;
        }
        promoteReserve(selected);
        loadRound(player, selected, (ModularCrossbowItemImpl) selected.getItem());
    }

    private static ItemStack findAmmo(LivingEntity entity) {
        // 按原版弩的弹药规则查找：箭（含药箭、光灵箭）与烟花火箭
        return entity.getProjectile(new ItemStack(Items.CROSSBOW));
    }

    private static boolean loadRound(Player player, ItemStack stack, ModularCrossbowItemImpl crossbow) {
        if (getLoadedRounds(stack) >= getCapacity(stack)) {
            return false;
        }
        boolean creative = player.getAbilities().instabuild;
        ItemStack ammo = findAmmo(player);
        if (ammo.isEmpty()) {
            if (!creative) {
                return false;
            }
            ammo = new ItemStack(Items.ARROW);
        }
        ItemStack round;
        if (creative) {
            round = ammo.copyWithCount(1);
        } else {
            round = ammo.split(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag roundTag = round.save(new CompoundTag());
        if (!crossbow.isLoaded(stack)) {
            ListTag charged = new ListTag();
            charged.add(roundTag);
            tag.put(CHARGED_PROJECTILES, charged);
            crossbow.setLoaded(stack, true);
        } else {
            ListTag reserve = tag.getList(RESERVE_KEY, Tag.TAG_COMPOUND);
            reserve.add(roundTag);
            tag.put(RESERVE_KEY, reserve);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0F,
                1.0F / (player.getRandom().nextFloat() * 0.5F + 1.0F) + 0.2F);
        showAmmo(player, stack);
        return true;
    }

    /**
     * 未装填但储备里还有弹药时（如旧版本存档），把储备第一发顶进已装填槽。
     */
    private static void promoteReserve(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularCrossbowItemImpl crossbow) || crossbow.isLoaded(stack)) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        ListTag reserve = tag.getList(RESERVE_KEY, Tag.TAG_COMPOUND);
        if (reserve.isEmpty()) {
            return;
        }
        ListTag charged = new ListTag();
        charged.add(reserve.getCompound(0));
        reserve.remove(0);
        if (reserve.isEmpty()) {
            tag.remove(RESERVE_KEY);
        } else {
            tag.put(RESERVE_KEY, reserve);
        }
        tag.put(CHARGED_PROJECTILES, charged);
        crossbow.setLoaded(stack, true);
    }

    /**
     * 左键发射当前一发，再从储备顶上下一发。
     */
    public static void fireLoaded(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem()) {
            return;
        }
        InteractionHand hand = findBoltReserveHand(player);
        if (hand == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        ModularCrossbowItemImpl crossbow = (ModularCrossbowItemImpl) stack.getItem();
        if (player.getCooldowns().isOnCooldown(crossbow)) {
            return;
        }
        promoteReserve(stack);
        if (!crossbow.isLoaded(stack)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        // 满载射击：记录发射这一刻的已装填数量（含本发），由弹射物生成事件写到箭上
        pendingVolleyShooter = player;
        pendingVolleyLoaded = getLoadedRounds(stack);
        try {
            ((ModularCrossbowItemImplInvoker) crossbow).artOfForging$fireProjectiles(stack, level, player);
        } finally {
            pendingVolleyShooter = null;
            pendingVolleyLoaded = 0;
        }
        if (!stack.isEmpty()) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.remove(CHARGED_PROJECTILES);
            crossbow.setLoaded(stack, false);
            promoteReserve(stack);
        }
        player.getCooldowns().addCooldown(crossbow, FIRE_COOLDOWN_TICKS);
        LOGGER.debug("Bolt reserve fired: player={}, remaining={}", player.getScoreboardName(), getLoadedRounds(stack));
        if (!stack.isEmpty()) {
            showAmmo(player, stack);
        }
    }

    /**
     * 分裂箭：左键发射时额外射出 floor(已装填数量 × 等级 / 100) 支箭，并入 Tetra 多重射击（额外的箭不可拾取）。
     */
    @SubscribeEvent
    public void onLooseProjectiles(ModularLooseProjectilesEvent event) {
        if (pendingVolleyShooter == null || event.getShooter() != pendingVolleyShooter || pendingVolleyLoaded <= 0
                || !(event.getFiringStack().getItem() instanceof ModularCrossbowItemImpl crossbow)) {
            return;
        }
        int level = crossbow.getEffectLevel(event.getFiringStack(), EffectGuiStats.boltSplitEffect);
        int extra = pendingVolleyLoaded * level / 100;
        if (extra <= 0) {
            return;
        }
        event.setCount(event.getCount() + extra);
        if (event.getMultishotSpread() <= 0.0D) {
            event.setMultishotSpread(ModularCrossbowItemImpl.multishotDefaultSpread);
        }
    }

    /**
     * 满载射击：左键发射生成的每支箭（含多重射击副本）记下发射时的已装填数量。
     */
    @SubscribeEvent
    public void onProjectileSpawn(ModularProjectileSpawnEvent event) {
        if (pendingVolleyShooter == null || event.getShooter() != pendingVolleyShooter || pendingVolleyLoaded <= 0) {
            return;
        }
        AbstractArrow arrow = event.getProjectileEntity();
        if (arrow != null) {
            arrow.getPersistentData().putInt(VOLLEY_LOADED_KEY, pendingVolleyLoaded);
        }
    }

    /**
     * 满载射击：命中时按「已装填数量 × 词条等级 %」计入基础增伤乘区。
     */
    @SubscribeEvent
    public void onWeaponHurt(TetraWeaponAttackEvent.Hurt event) {
        if (!(event.getDamageSource().getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        int loaded = arrow.getPersistentData().getInt(VOLLEY_LOADED_KEY);
        int level = event.getEffectLevel(EffectGuiStats.boltVolleyEffect);
        if (loaded > 0 && level > 0) {
            event.addDamagePercent(loaded * level);
        }
    }

    private static void showAmmo(Player player, ItemStack stack) {
        player.displayClientMessage(Component.translatable("art_of_forging.bolt_reserve.ammo",
                getLoadedRounds(stack), getCapacity(stack)).withStyle(ChatFormatting.GOLD), true);
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!hasBoltReserve(stack)) {
            return;
        }
        int index = Math.min(1, event.getToolTip().size());
        event.getToolTip().add(index, Component.translatable("art_of_forging.bolt_reserve.controls")
                .withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(index, Component.translatable("art_of_forging.bolt_reserve.stored",
                getLoadedRounds(stack), getCapacity(stack)).withStyle(ChatFormatting.GOLD));
    }
}
