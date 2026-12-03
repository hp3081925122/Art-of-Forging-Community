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
 * 「截云」横扫小词条的动态提示文本生成器：
 * 根据玩家攻击力与当前物品横扫倍率自动计算横扫伤害（攻击力 * 横扫倍率）及刀光伤害（横扫伤害 * 等级 / 100）。
 */
@OnlyIn(Dist.CLIENT)
@ParametersAreNonnullByDefault
public class TooltipGetterCloudSever implements ITooltipGetter {
    private static final IStatGetter ATTACK_DAMAGE_GETTER = new StatGetterAttribute(Attributes.ATTACK_DAMAGE);

    @Override
    public String getTooltipBase(Player player, ItemStack itemStack) {
        int cloudSeverLevel = EffectHelper.getEffectLevel(itemStack, EffectGuiStats.cloudSeverEffect);
        double attackDamage = player != null ? Math.max(0.0D, ATTACK_DAMAGE_GETTER.getValue(player, itemStack)) : 1.0D;
        int sweepingLevel = SweepingEffect.getSweepingLevel(itemStack);
        double sweepMultiplier = sweepingLevel * 0.125D;
        double sweepPercent = sweepMultiplier * 100.0D;

        // 按要求自动展示 玩家攻击力 * 横扫倍率
        double formulaSweepDamage = attackDamage * sweepMultiplier;
        // 实战结算与 Tetra SweepingEffect 保持一致（触发横扫/真实横扫时存在 1.0 保底）
        boolean canSweep = sweepingLevel > 0 || EffectHelper.getEffectLevel(itemStack, ItemEffect.truesweep) > 0;
        double effectiveSweepDamage = canSweep ? Math.max(formulaSweepDamage, 1.0D) : formulaSweepDamage;
        double slashDamage = effectiveSweepDamage * (cloudSeverLevel / 100.0D);

        return I18n.get(
                EffectGuiStats.cloudSeverTooltip,
                cloudSeverLevel,
                formatTwoDecimals(formulaSweepDamage),
                formatTwoDecimals(attackDamage),
                formatOneDecimal(sweepPercent),
                formatTwoDecimals(slashDamage)
        );
    }

    @Override
    public boolean hasExtendedTooltip(Player player, ItemStack itemStack) {
        return true;
    }

    @Override
    public String getTooltipExtension(Player player, ItemStack itemStack) {
        return I18n.get(EffectGuiStats.cloudSeverTooltipExtended);
    }

    private static String formatTwoDecimals(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String formatOneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
