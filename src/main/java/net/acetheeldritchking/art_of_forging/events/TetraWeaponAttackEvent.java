package net.acetheeldritchking.art_of_forging.events;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

import javax.annotation.Nullable;
import java.util.Collection;

/**
 * 统一的 Tetra 模块化武器攻击事件体系（发布于 MinecraftForge.EVENT_BUS）：
 * 自动携带本次攻击实际使用的 Tetra 武器 ItemStack、IModularItem 与手别 InteractionHand，
 * 彻底摆脱固定读取主手（getMainHandItem）的局限，全面支持双持拳套、副手技能、横扫、截云/劈山、投掷武器及第三方模组与 KubeJS 订阅。
 */
public abstract class TetraWeaponAttackEvent extends Event {
    /**
     * 触发本次 Tetra 武器攻击的来源类型。
     */
    public enum AttackSource {
        /** 普通近战攻击 */
        MELEE,
        /** Tetra 原生横扫 / 真实横扫 */
        SWEEP,
        /** 横扫派生技能（如截云、劈山） */
        SWEEP_ABILITY,
        /** 拳风连击蓄力出拳（支持主手与副手交替） */
        GAUNTLET_FLURRY,
        /** 拳套右键冲拳沿途撞击 */
        GAUNTLET_DASH,
        /** 骑枪左键穿透突刺 */
        LANCE_JAB,
        /** 骑枪右键绝对速度动量冲锋 */
        LANCE_CHARGE,
        /** Tetra 手持武器技能命中（ItemModularHandheld.hitEntity，如刺击/处决/音爆/镇压等） */
        ABILITY_HIT,
        /** Tetra 投掷模块化武器命中（ThrownModularItemEntity） */
        THROWN,
        /** Tetra 远程武器射出的弹射物命中（如模块弓箭，自动绑定发射时的真实武器） */
        PROJECTILE,
        /** 外部模组或脚本通过 TetraWeaponAttackContext 主动声明的自定义攻击 */
        CUSTOM
    }

    private final LivingEntity attacker;
    private final LivingEntity target;
    private final ItemStack weaponStack;
    private final IModularItem modularItem;
    @Nullable
    private final InteractionHand hand;
    private final DamageSource damageSource;
    private final AttackSource attackSource;

    protected TetraWeaponAttackEvent(
            LivingEntity attacker,
            LivingEntity target,
            ItemStack weaponStack,
            IModularItem modularItem,
            @Nullable InteractionHand hand,
            DamageSource damageSource,
            AttackSource attackSource
    ) {
        this.attacker = attacker;
        this.target = target;
        this.weaponStack = weaponStack;
        this.modularItem = modularItem;
        this.hand = hand;
        this.damageSource = damageSource;
        this.attackSource = attackSource;
    }

    /** 获取实际发起本次攻击的生物实体。 */
    public LivingEntity getAttacker() {
        return this.attacker;
    }

    /** 获取本次攻击命中的受击目标。 */
    public LivingEntity getTarget() {
        return this.target;
    }

    /** 获取本次攻击真实使用的 Tetra 模块化武器（可能是主手、副手或投掷飞出的武器）。 */
    public ItemStack getWeaponStack() {
        return this.weaponStack;
    }

    /** 获取本次攻击武器对应的 Tetra 模块化物品接口实例。 */
    public IModularItem getModularItem() {
        return this.modularItem;
    }

    /** 获取发起攻击所用的手别（MAIN_HAND / OFF_HAND；投掷物或脱离手持的延迟技能可能为 null）。 */
    @Nullable
    public InteractionHand getHand() {
        return this.hand;
    }

    /** 判断本次攻击是否由副手武器发起。 */
    public boolean isOffhand() {
        return this.hand == InteractionHand.OFF_HAND;
    }

    /** 获取本次攻击对应的伤害源。 */
    public DamageSource getDamageSource() {
        return this.damageSource;
    }

    /** 获取本次攻击的来源类型。 */
    public AttackSource getAttackSource() {
        return this.attackSource;
    }

    /** 便捷查询本次攻击武器上指定 Tetra 词条的等级（不存在或破损时返回 0）。 */
    public int getEffectLevel(ItemEffect effect) {
        int level = this.modularItem.getEffectLevel(this.weaponStack, effect);
        return Math.max(0, level);
    }

    /** 便捷查询本次攻击武器上指定 Tetra 词条的效率值。 */
    public float getEffectEfficiency(ItemEffect effect) {
        return this.modularItem.getEffectEfficiency(this.weaponStack, effect);
    }

    /**
     * 攻击命中前阶段（桥接 Forge LivingAttackEvent）：可取消本次攻击。
     */
    @Cancelable
    public static class Attack extends TetraWeaponAttackEvent {
        private final float amount;

        public Attack(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource,
                float amount
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource);
            this.amount = amount;
        }

        public float getAmount() {
            return this.amount;
        }
    }

    /**
     * 可修改伤害的通用基类（由 Hurt 与 Damage 阶段共享）：
     * 默认提供统一“基础增伤乘区（加算区）”，所有调用 addDamageMultiplier / addDamagePercent 的词条与脚本
     * 将先累加倍率再统一乘以基础伤害，避免各自独立乘区叠乘导致数值失控。
     * 最终伤害公式：
     * max(0, (baseAmount + flatBonus) * max(0, 1 + additiveMultiplier) * finalMultiplier + directSetOffset)
     */
    public abstract static class ModifiableDamage extends TetraWeaponAttackEvent {
        private final float baseAmount;
        private float flatBonus;
        private float additiveMultiplier;
        private float finalMultiplier = 1.0F;
        private float directSetOffset;
        private boolean criticalStrike;

        protected ModifiableDamage(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource,
                float baseAmount
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource);
            this.baseAmount = baseAmount;
        }

        /** 获取进入当前阶段时未经任何监听者修改的初始基础伤害。 */
        public float getBaseAmount() {
            return this.baseAmount;
        }

        /** 获取通过 addFlatDamage 累加的基础固定伤害增量。 */
        public float getFlatBonus() {
            return this.flatBonus;
        }

        /** 获取基础增伤乘区的累计倍率增量（初始为 0，实际倍率为 max(0, 1 + additiveMultiplier)）。 */
        public float getAdditiveMultiplier() {
            return this.additiveMultiplier;
        }

        /** 获取独立终伤乘区的累计倍率（默认 1.0）。 */
        public float getFinalMultiplier() {
            return this.finalMultiplier;
        }

        /**
         * 向基础增伤乘区（加算区）追加倍率增量。
         * 例如传入 0.25F 表示 +25% 伤害，传入 -0.30F 表示 -30% 伤害；多处调用会先相加再统一乘算。
         */
        public void addDamageMultiplier(float bonusRatio) {
            if (Float.isFinite(bonusRatio)) {
                this.additiveMultiplier += bonusRatio;
            }
        }

        /**
         * 百分比形式的便捷增伤方法（同样计入基础增伤乘区）。
         * 例如传入 25.0F 表示 +25% 伤害，等价于 addDamageMultiplier(0.25F)。
         */
        public void addDamagePercent(float percent) {
            if (Float.isFinite(percent)) {
                this.additiveMultiplier += (percent / 100.0F);
            }
        }

        /**
         * 追加基础固定伤害（参与基础增伤乘区缩放）。
         */
        public void addFlatDamage(float flatDamage) {
            if (Float.isFinite(flatDamage)) {
                this.flatBonus += flatDamage;
            }
        }

        /**
         * 独立终伤乘区缩放（默认不建议使用，仅在明确需要独立乘区或独立减伤时调用）。
         */
        public void multiplyFinalDamage(float factor) {
            if (Float.isFinite(factor)) {
                this.finalMultiplier *= Math.max(0.0F, factor);
            }
        }

        /** 标记本次攻击触发了 Tetra 暴击词条。 */
        public void markCriticalStrike() {
            this.criticalStrike = true;
        }

        /** 查询本次攻击是否已触发 Tetra 暴击词条。 */
        public boolean isCriticalStrike() {
            return this.criticalStrike;
        }

        /** 计算并返回当前所有基础乘区、固定加成与覆盖值合并后的最终伤害。 */
        public float getAmount() {
            float scaled = (this.baseAmount + this.flatBonus)
                    * Math.max(0.0F, 1.0F + this.additiveMultiplier)
                    * this.finalMultiplier;
            float total = scaled + this.directSetOffset;
            if (!Float.isFinite(total)) {
                return Math.max(0.0F, this.baseAmount);
            }
            return Math.max(0.0F, total);
        }

        /**
         * 直接设定当前伤害数值（兼容旧写法与外部监听者；以增量偏移方式保留，不破坏其他监听者的基础乘区累加）。
         */
        public void setAmount(float amount) {
            if (!Float.isFinite(amount)) {
                return;
            }
            float targetAmount = Math.max(0.0F, amount);
            float scaled = (this.baseAmount + this.flatBonus)
                    * Math.max(0.0F, 1.0F + this.additiveMultiplier)
                    * this.finalMultiplier;
            this.directSetOffset = targetAmount - scaled;
        }
    }

    /**
     * 减伤前阶段（桥接 Forge LivingHurtEvent）：可取消或通过基础增伤乘区修改护甲/抗性计算前的伤害数值。
     */
    @Cancelable
    public static class Hurt extends ModifiableDamage {
        public Hurt(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource,
                float amount
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource, amount);
        }
    }

    /**
     * 最终扣血结算阶段（桥接 Forge LivingDamageEvent）：可取消或通过基础增伤乘区修改最终实际扣血数值。
     */
    @Cancelable
    public static class Damage extends ModifiableDamage {
        public Damage(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource,
                float amount
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource, amount);
        }
    }

    /**
     * 击杀目标阶段（桥接 Forge LivingDeathEvent）：携带真正完成最后一击的 Tetra 武器，可取消。
     */
    @Cancelable
    public static class Kill extends TetraWeaponAttackEvent {
        public Kill(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource);
        }
    }

    /**
     * 击杀掉落生成阶段（桥接 Forge LivingDropsEvent）：携带真正击杀目标的 Tetra 武器及可编辑掉落物列表。
     */
    @Cancelable
    public static class Drops extends TetraWeaponAttackEvent {
        private final Collection<ItemEntity> drops;
        private final int lootingLevel;
        private final boolean recentlyHit;

        public Drops(
                LivingEntity attacker,
                LivingEntity target,
                ItemStack weaponStack,
                IModularItem modularItem,
                @Nullable InteractionHand hand,
                DamageSource damageSource,
                AttackSource attackSource,
                Collection<ItemEntity> drops,
                int lootingLevel,
                boolean recentlyHit
        ) {
            super(attacker, target, weaponStack, modularItem, hand, damageSource, attackSource);
            this.drops = drops;
            this.lootingLevel = lootingLevel;
            this.recentlyHit = recentlyHit;
        }

        public Collection<ItemEntity> getDrops() {
            return this.drops;
        }

        public int getLootingLevel() {
            return this.lootingLevel;
        }

        public boolean isRecentlyHit() {
            return this.recentlyHit;
        }
    }
}
