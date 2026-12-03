package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import se.mickelus.tetra.effect.EffectHelper;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.effect.SweepingEffect;
import se.mickelus.tetra.gui.stats.getter.IStatGetter;
import se.mickelus.tetra.gui.stats.getter.ITooltipGetter;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttribute;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Locale;

/**
 * 「劈山」横扫小词条的动态提示文本生成器：
 * 根据词条等级（触发概率）、词条效率（横扫伤害倍率）与当前武器横扫伤害自动计算实时劈山伤害。
 */
@OnlyIn(Dist.CLIENT)
@ParametersAreNonnullByDefault
public class TooltipGetterMountainCleave implements ITooltipGetter {
    private static final IStatGetter ATTACK_DAMAGE_GETTER = new StatGetterAttribute(Attributes.ATTACK_DAMAGE);

    @Override
    public String getTooltipBase(Player player, ItemStack itemStack) {
        int chanceLevel = EffectHelper.getEffectLevel(itemStack, EffectGuiStats.mountainCleaveEffect);
        double damagePercent = EffectHelper.getEffectEfficiency(itemStack, EffectGuiStats.mountainCleaveEffect);
        double attackDamage = player != null ? Math.max(0.0D, ATTACK_DAMAGE_GETTER.getValue(player, itemStack)) : 1.0D;
        int sweepingLevel = SweepingEffect.getSweepingLevel(itemStack);
        double sweepMultiplier = sweepingLevel * 0.125D;
        double sweepPercent = sweepMultiplier * 100.0D;

        double formulaSweepDamage = attackDamage * sweepMultiplier;
        boolean canSweep = sweepingLevel > 0 || EffectHelper.getEffectLevel(itemStack, ItemEffect.truesweep) > 0;
        double effectiveSweepDamage = canSweep ? Math.max(formulaSweepDamage, 1.0D) : formulaSweepDamage;
        double cleaveDamage = effectiveSweepDamage * (damagePercent / 100.0D);

        return I18n.get(
                EffectGuiStats.mountainCleaveTooltip,
                chanceLevel,
                formatPercent(damagePercent),
                formatTwoDecimals(formulaSweepDamage),
                formatTwoDecimals(attackDamage),
                formatOneDecimal(sweepPercent),
                formatTwoDecimals(cleaveDamage)
        );
    }

    @Override
    public boolean hasExtendedTooltip(Player player, ItemStack itemStack) {
        return true;
    }

    @Override
    public String getTooltipExtension(Player player, ItemStack itemStack) {
        return I18n.get(EffectGuiStats.mountainCleaveTooltipExtended);
    }

    private static String formatPercent(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-4D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatTwoDecimals(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String formatOneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
