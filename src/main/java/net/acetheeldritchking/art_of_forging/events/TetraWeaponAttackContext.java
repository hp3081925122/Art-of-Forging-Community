package net.acetheeldritchking.art_of_forging.events;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ThrownModularItemEntity;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tetra 武器攻击上下文管理器：
 * 通过线程局部上下文栈追踪“本次攻击究竟由哪把武器与哪只手发起”，
 * 并支持在弹射物实体上绑定发射时的 Tetra 武器快照，
 * 彻底解决 Forge 伤害/击杀/掉落事件中只能硬编码读取 attacker.getMainHandItem() 的缺陷。
 * 开放静态 push(...) 与 attachToProjectile(...) 方法供本模组、第三方附属及 KubeJS 主动声明自定义攻击武器。
 */
public final class TetraWeaponAttackContext {
    // 单线程允许的最大上下文嵌套深度，防止极端异常导致栈无限增长
    private static final int MAX_STACK_DEPTH = 16;

    // 写入弹射物 PersistentData 的发射武器 NBT 键名
    private static final String PROJECTILE_WEAPON_TAG = "art_of_forging:tetra_attack_weapon";

    // 线程局部攻击上下文栈
    private static final ThreadLocal<Deque<ContextEntry>> CONTEXT_STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private TetraWeaponAttackContext() {
    }

    /**
     * 将发射本次弹射物的 Tetra 模块化武器快照绑定到弹射物实体的持久化 NBT 中，
     * 命中目标时（即使玩家已切换快捷栏或使用副手射击）仍可准确还原原始武器。
     */
    public static void attachToProjectile(@Nullable Entity projectile, @Nullable ItemStack weaponStack) {
        if (projectile == null || weaponStack == null || weaponStack.isEmpty()) {
            return;
        }
        if (!(weaponStack.getItem() instanceof IModularItem)) {
            return;
        }
        CompoundTag saved = new CompoundTag();
        weaponStack.copyWithCount(1).save(saved);
        projectile.getPersistentData().put(PROJECTILE_WEAPON_TAG, saved);
    }

    /**
     * 从弹射物实体的持久化 NBT 中读取绑定的 Tetra 武器快照；未绑定时返回 ItemStack.EMPTY。
     */
    public static ItemStack readFromProjectile(@Nullable Entity projectile) {
        if (projectile == null) {
            return ItemStack.EMPTY;
        }
        CompoundTag data = projectile.getPersistentData();
        if (!data.contains(PROJECTILE_WEAPON_TAG, Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(data.getCompound(PROJECTILE_WEAPON_TAG));
    }

    /**
     * 压入一条显式武器攻击上下文，推荐配合 try-with-resources 使用以确保成对弹出。
     *
     * @param attacker    发起攻击的生物实体
     * @param weaponStack 实际用于本次攻击的武器物品栈（可以是主手、副手、投掷物或快照）
     * @param hand        发起攻击所用的手别（主手 / 副手，若不适用可传 null，系统也会尝试自动匹配）
     * @param source      攻击来源分类
     */
    public static Scope push(
            @Nullable LivingEntity attacker,
            @Nullable ItemStack weaponStack,
            @Nullable InteractionHand hand,
            TetraWeaponAttackEvent.AttackSource source
    ) {
        if (attacker == null || weaponStack == null || weaponStack.isEmpty()) {
            return Scope.NOOP;
        }
        InteractionHand resolvedHand = hand != null ? hand : inferHand(attacker, weaponStack);
        TetraWeaponAttackEvent.AttackSource safeSource = source != null
                ? source
                : TetraWeaponAttackEvent.AttackSource.CUSTOM;

        Deque<ContextEntry> stack = CONTEXT_STACK.get();
        if (stack.size() >= MAX_STACK_DEPTH) {
            stack.removeLast();
        }
        ContextEntry entry = new ContextEntry(attacker, weaponStack, resolvedHand, safeSource);
        stack.push(entry);
        return new ActiveScope(stack, entry);
    }

    /**
     * 根据当前上下文栈、伤害源直击实体（投掷武器/远程弹射物）与攻击者手持物，精准解析本次攻击使用的 Tetra 模块化武器。
     * 解析优先级：
     * 1. 当前线程显式推入且匹配同一攻击者的武器上下文（覆盖双持副手拳套、冲拳、横扫、截云劈山、Tetra 蓄力技等）；
     * 2. 伤害源直接实体为 Tetra 投掷模块化武器（ThrownModularItemEntity），直接取其飞出的武器栈；
     * 3. 伤害源直接实体携带绑定武器快照（如 Tetra 模块弓箭或外部绑定的弹射物），还原发射时的武器；
     * 4. 常规近战回退至攻击者主手武器（非投射物直击时）。
     *
     * @return 解析到的未破损 Tetra 模块化武器信息，若本次攻击并非由有效 Tetra 武器发起则返回 null
     */
    @Nullable
    public static ResolvedWeapon resolve(LivingEntity attacker, DamageSource damageSource) {
        // 1. 优先检查显式攻击上下文栈（自顶向下匹配当前攻击者）
        Deque<ContextEntry> stack = CONTEXT_STACK.get();
        if (!stack.isEmpty()) {
            for (ContextEntry entry : stack) {
                if (entry.attacker == attacker) {
                    return toModularWeapon(entry.weaponStack, entry.hand, entry.source);
                }
            }
        }

        // 2. 检查是否为 Tetra 投掷模块化武器命中（直接取飞出物品栈，无需主手仍持有）
        Entity directEntity = damageSource.getDirectEntity();
        if (directEntity instanceof ThrownModularItemEntity thrown) {
            ItemStack thrownStack = thrown.getThrownStack();
            if (thrownStack != null && !thrownStack.isEmpty()) {
                return toModularWeapon(thrownStack, null, TetraWeaponAttackEvent.AttackSource.THROWN);
            }
        }

        // 3. 检查是否为绑定了 Tetra 武器的弹射物命中（如模块弓箭或自定义法术/技能弹射物）
        if (directEntity != null && directEntity != attacker) {
            ItemStack projectileWeapon = readFromProjectile(directEntity);
            if (!projectileWeapon.isEmpty()) {
                return toModularWeapon(projectileWeapon, null, TetraWeaponAttackEvent.AttackSource.PROJECTILE);
            }
        }

        // 4. 常规近战直击（directEntity == attacker 或为空）回退至主手模块化武器
        if (directEntity == null || directEntity == attacker) {
            ItemStack mainStack = attacker.getMainHandItem();
            if (!mainStack.isEmpty()) {
                return toModularWeapon(mainStack, InteractionHand.MAIN_HAND, TetraWeaponAttackEvent.AttackSource.MELEE);
            }
        }

        return null;
    }

    /**
     * 尝试按引用或物品一致性推断指定武器当前位于攻击者的哪只手。
     */
    @Nullable
    public static InteractionHand inferHand(@Nullable LivingEntity entity, @Nullable ItemStack weaponStack) {
        if (entity == null || weaponStack == null || weaponStack.isEmpty()) {
            return null;
        }
        ItemStack main = entity.getMainHandItem();
        ItemStack off = entity.getOffhandItem();
        if (main == weaponStack) {
            return InteractionHand.MAIN_HAND;
        }
        if (off == weaponStack) {
            return InteractionHand.OFF_HAND;
        }
        if (ItemStack.isSameItemSameTags(main, weaponStack)) {
            return InteractionHand.MAIN_HAND;
        }
        if (ItemStack.isSameItemSameTags(off, weaponStack)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    /**
     * 校验武器是否为未破损的 Tetra IModularItem 并封装解析结果。
     */
    @Nullable
    private static ResolvedWeapon toModularWeapon(
            ItemStack stack,
            @Nullable InteractionHand hand,
            TetraWeaponAttackEvent.AttackSource source
    ) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return null;
        }
        if (modularItem.isBroken(stack)) {
            return null;
        }
        return new ResolvedWeapon(stack, modularItem, hand, source);
    }

    /**
     * 上下文作用域句柄，用于配合 try-with-resources 安全释放。
     */
    public interface Scope extends AutoCloseable {
        Scope NOOP = () -> {
        };

        @Override
        void close();
    }

    private static final class ActiveScope implements Scope {
        private final Deque<ContextEntry> stack;
        private final ContextEntry entry;
        private boolean closed;

        ActiveScope(Deque<ContextEntry> stack, ContextEntry entry) {
            this.stack = stack;
            this.entry = entry;
        }

        @Override
        public void close() {
            if (this.closed) {
                return;
            }
            this.closed = true;
            if (this.stack.peek() == this.entry) {
                this.stack.pop();
            } else {
                this.stack.removeFirstOccurrence(this.entry);
            }
        }
    }

    private record ContextEntry(
            LivingEntity attacker,
            ItemStack weaponStack,
            @Nullable InteractionHand hand,
            TetraWeaponAttackEvent.AttackSource source
    ) {
    }

    /**
     * 已校验完毕的 Tetra 攻击武器解析结果。
     */
    public record ResolvedWeapon(
            ItemStack weaponStack,
            IModularItem modularItem,
            @Nullable InteractionHand hand,
            TetraWeaponAttackEvent.AttackSource source
    ) {
    }
}
