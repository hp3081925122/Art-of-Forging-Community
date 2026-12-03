package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.effect.EffectHelper;
import se.mickelus.tetra.items.modular.IModularItem;

import javax.annotation.Nullable;

/**
 * 高级横扫（art_of_forging:advanced_sweeping）词条判定工具：
 * 持有该词条且未破损的 Tetra 模块化武器在触发横扫（含普通横扫与真实横扫）时，
 * 解除原版 Tetra 对「必须在地面」与「不可处于疾跑状态」的限制，
 * 使玩家在奔跑时、空中（跳跃/跳劈/飞行）以及水下（漂浮/游泳）均可正常触发横扫。
 */
public final class AdvancedSweepingEffect {
    private AdvancedSweepingEffect() {
    }

    /**
     * 判断指定物品栈是否激活了有效的「高级横扫」词条（未破损且词条等级大于 0）。
     */
    public static boolean hasAdvancedSweeping(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof IModularItem modularItem && modularItem.isBroken(stack)) {
            return false;
        }
        return EffectHelper.getEffectLevel(stack, EffectGuiStats.advancedSweepingEffect) > 0;
    }
}
