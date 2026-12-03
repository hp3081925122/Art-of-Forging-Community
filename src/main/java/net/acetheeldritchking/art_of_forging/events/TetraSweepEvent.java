package net.acetheeldritchking.art_of_forging.events;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;

/**
 * Tetra 横扫触发事件，统一覆盖普通横扫（sweeping）与真实横扫（truesweep）两种触发路径，
 * 发布于 MinecraftForge.EVENT_BUS 供本模组及后续横扫小词条复用。
 */
public class TetraSweepEvent extends Event {
    /**
     * 横扫触发来源类型。
     */
    public enum SweepType {
        /** 攻击命中实体时触发的横扫（SweepingEffect.sweepAttack） */
        SWEEP_ATTACK,
        /** 真实横扫词条触发的独立横扫（SweepingEffect.truesweep） */
        TRUESWEEP
    }

    private final SweepType sweepType;
    private final ItemStack itemStack;
    private final LivingEntity attacker;
    @Nullable
    private final LivingEntity primaryTarget;
    private final int sweepingLevel;
    private final float sweepMultiplier;
    private final float rawSweepDamage;
    private final float sweepDamage;
    private final double range;
    private final boolean trueSweep;

    public TetraSweepEvent(
            SweepType sweepType,
            ItemStack itemStack,
            LivingEntity attacker,
            @Nullable LivingEntity primaryTarget,
            int sweepingLevel,
            float sweepMultiplier,
            float rawSweepDamage,
            float sweepDamage,
            double range,
            boolean trueSweep
    ) {
        this.sweepType = sweepType;
        this.itemStack = itemStack;
        this.attacker = attacker;
        this.primaryTarget = primaryTarget;
        this.sweepingLevel = sweepingLevel;
        this.sweepMultiplier = sweepMultiplier;
        this.rawSweepDamage = rawSweepDamage;
        this.sweepDamage = sweepDamage;
        this.range = range;
        this.trueSweep = trueSweep;
    }

    public SweepType getSweepType() {
        return this.sweepType;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }

    public LivingEntity getAttacker() {
        return this.attacker;
    }

    @Nullable
    public LivingEntity getPrimaryTarget() {
        return this.primaryTarget;
    }

    public int getSweepingLevel() {
        return this.sweepingLevel;
    }

    public float getSweepMultiplier() {
        return this.sweepMultiplier;
    }

    /**
     * 未应用 Tetra 1.0 保底前的纯公式横扫伤害（攻击力 * 横扫倍率）。
     */
    public float getRawSweepDamage() {
        return this.rawSweepDamage;
    }

    /**
     * 与 Tetra SweepingEffect 一致的实际横扫结算伤害（含 1.0 下限保底）。
     */
    public float getSweepDamage() {
        return this.sweepDamage;
    }

    public double getRange() {
        return this.range;
    }

    public boolean isTrueSweep() {
        return this.trueSweep;
    }
}
