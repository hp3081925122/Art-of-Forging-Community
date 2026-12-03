package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.effects.GauntletFlurryEffect;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import se.mickelus.tetra.effect.EffectHelper;
import se.mickelus.tetra.gui.stats.getter.IStatGetter;
import se.mickelus.tetra.gui.stats.getter.ITooltipGetter;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttribute;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Locale;

/**
 * 「冲拳」小词条的动态提示文本生成器：
 * 根据词条等级（攻击力倍率）、词条效率（冲锋距离）与玩家当前面板攻击力自动计算实时冲拳伤害与冲锋距离。
 */
@OnlyIn(Dist.CLIENT)
@ParametersAreNonnullByDefault
public class TooltipGetterGauntletDash implements ITooltipGetter {
    private static final IStatGetter ATTACK_DAMAGE_GETTER = new StatGetterAttribute(Attributes.ATTACK_DAMAGE);

    @Override
    public String getTooltipBase(Player player, ItemStack itemStack) {
        int dashLevel = EffectHelper.getEffectLevel(itemStack, EffectGuiStats.gauntletDashEffect);
        float rawEfficiency = EffectHelper.getEffectEfficiency(itemStack, EffectGuiStats.gauntletDashEffect);
        double distance = rawEfficiency > 0.0F
                ? Mth.clamp(rawEfficiency, 3.0D, 24.0D)
                : GauntletFlurryEffect.DEFAULT_DASH_DISTANCE;
        double attackDamage = player != null
                ? Math.max(0.0D, ATTACK_DAMAGE_GETTER.getValue(player, itemStack))
                : 1.0D;
        double dashDamage = Math.max(1.0D, attackDamage * (dashLevel / 100.0D));

        return I18n.get(
                EffectGuiStats.gauntletDashTooltip,
                formatDistance(distance),
                dashLevel,
                formatTwoDecimals(dashDamage),
                formatTwoDecimals(attackDamage)
        );
    }

    @Override
    public boolean hasExtendedTooltip(Player player, ItemStack itemStack) {
        return true;
    }

    @Override
    public String getTooltipExtension(Player player, ItemStack itemStack) {
        return I18n.get(EffectGuiStats.gauntletDashTooltipExtended);
    }

    private static String formatDistance(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-4D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatTwoDecimals(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
