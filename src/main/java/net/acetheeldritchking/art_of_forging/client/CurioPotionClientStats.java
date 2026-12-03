package net.acetheeldritchking.art_of_forging.client;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioPotionEffectHandler;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioPotionEffectRegistry;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchStatsGui;
import se.mickelus.tetra.gui.stats.StatsHelper;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.getter.ITooltipGetter;
import se.mickelus.tetra.gui.stats.getter.LabelGetterBasic;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectLevel;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * 全状态效果与复合药水自动灌注词条的客户端 Tetra 界面显示注册类。
 * 在客户端初始化阶段为每个单效果药水灌注词条与复合药水灌注词条分别向全息球与工作台注册独立统计栏：
 * - 单效果词条：动态拼接当前总等级、效果译名与按等级加权平均后的持续秒数；
 * - 复合药水词条：固定展示原药水内各状态效果及固有等级（不随 Tetra 词条等级增加），并结合持续秒数拼接说明。
 */
@OnlyIn(Dist.CLIENT)
public final class CurioPotionClientStats {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 防止客户端初始化重复注册统计栏的标记
    private static boolean registered = false;

    // 私有构造方法，防止实例化工具类
    private CurioPotionClientStats() {
    }

    /**
     * 向 Tetra 全息球与工作台统计界面批量注册全部单效果与复合药水灌注词条显示栏。
     */
    public static void registerStatBars() {
        if (registered) {
            return;
        }
        registered = true;

        CurioPotionEffectRegistry.ensureInitialized();
        List<CurioPotionEffectRegistry.SingleEntry> singles = CurioPotionEffectRegistry.getAllSingleEntries();
        List<CurioPotionEffectRegistry.CompositeEntry> composites = CurioPotionEffectRegistry.getAllCompositeEntries();

        // 为全息球与工作台分别构造独立 GuiStatBar 实例，避免多父容器共享同一 UI 控件
        for (CurioPotionEffectRegistry.SingleEntry entry : singles) {
            HoloStatsGui.addBar(createSingleStatBar(entry));
            WorkbenchStatsGui.addBar(createSingleStatBar(entry));
        }
        for (CurioPotionEffectRegistry.CompositeEntry entry : composites) {
            HoloStatsGui.addBar(createCompositeStatBar(entry));
            WorkbenchStatsGui.addBar(createCompositeStatBar(entry));
        }

        LOGGER.info("Registered {} single and {} composite Tetra stat bars for curio potion effects",
                singles.size(), composites.size());
    }

    /**
     * 为单状态效果药水灌注词条构建独立统计栏（量程 0~5 级，支持多来源加权平均时长提示）。
     */
    private static GuiStatBar createSingleStatBar(CurioPotionEffectRegistry.SingleEntry entry) {
        StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(entry.effect(), 1.0D);
        ITooltipGetter tooltipGetter = new TooltipGetterSingleCurioPotion(entry, levelGetter);

        return new GuiStatBar(
                0,
                0,
                StatsHelper.barLength,
                "tetra.stats." + entry.effectId(),
                0,
                5,
                false,
                false,
                false,
                levelGetter,
                LabelGetterBasic.integerLabel,
                tooltipGetter
        );
    }

    /**
     * 为复合药水灌注词条构建独立统计栏（固定量程 0~1，悬停提示固定显示原药水固有等级清单）。
     */
    private static GuiStatBar createCompositeStatBar(CurioPotionEffectRegistry.CompositeEntry entry) {
        StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(entry.effect(), 1.0D);
        ITooltipGetter tooltipGetter = new TooltipGetterCompositeCurioPotion(entry);

        return new GuiStatBar(
                0,
                0,
                StatsHelper.barLength,
                "tetra.stats." + entry.effectId(),
                0,
                1,
                false,
                false,
                false,
                levelGetter,
                LabelGetterBasic.integerLabel,
                tooltipGetter
        );
    }

    /**
     * 格式化紧凑数字文本（整数不带小数位，小数最多保留两位），避免提示中出现多余的 .0 后缀。
     */
    private static String formatCompactNumber(double value) {
        DecimalFormat formatter = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
        return formatter.format(value);
    }

    /**
     * 单效果药水灌注词条悬停提示生成器：
     * 直接复用运行时的逐来源加权平均时长算法，动态拼接总等级（%1$s）、效果名（%2$s）与持续秒数（%3$s）。
     */
    private static final class TooltipGetterSingleCurioPotion implements ITooltipGetter {
        private final CurioPotionEffectRegistry.SingleEntry entry;
        private final StatGetterEffectLevel levelGetter;

        private TooltipGetterSingleCurioPotion(
                CurioPotionEffectRegistry.SingleEntry entry,
                StatGetterEffectLevel levelGetter
        ) {
            this.entry = entry;
            this.levelGetter = levelGetter;
        }

        @Override
        public String getTooltipBase(Player player, ItemStack itemStack) {
            CurioPotionEffectHandler.ItemEffectSummary summary = CurioPotionEffectHandler.resolveItemEffectSummary(
                    itemStack,
                    entry.effect(),
                    CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS
            );
            int level = summary.level() > 0
                    ? summary.level()
                    : Math.max(0, (int) Math.round(levelGetter.getValue(player, itemStack)));
            double duration = summary.level() > 0 ? summary.weightedDurationSeconds() : 0.0D;

            String levelText = Integer.toString(level);
            String effectName = I18n.get(entry.mobEffect().getDescriptionId());
            String durationText = formatCompactNumber(duration);

            String overrideKey = "tetra.stats." + entry.effectId() + ".tooltip";
            if (I18n.exists(overrideKey)) {
                return I18n.get(overrideKey, levelText, effectName, durationText);
            }

            return I18n.get(
                    CurioEffectDisplayHelper.getSinglePotionTooltipKey(entry.isHarmful()),
                    levelText,
                    effectName,
                    durationText
            );
        }
    }

    /**
     * 复合药水灌注词条悬停提示生成器：
     * 固定输出原药水的组成状态效果及固有等级（不随 Tetra 词条等级增加），仅持续秒数按词条效率读取。
     */
    private static final class TooltipGetterCompositeCurioPotion implements ITooltipGetter {
        private final CurioPotionEffectRegistry.CompositeEntry entry;

        private TooltipGetterCompositeCurioPotion(CurioPotionEffectRegistry.CompositeEntry entry) {
            this.entry = entry;
        }

        @Override
        public String getTooltipBase(Player player, ItemStack itemStack) {
            CurioPotionEffectHandler.ItemEffectSummary summary = CurioPotionEffectHandler.resolveItemEffectSummary(
                    itemStack,
                    entry.effect(),
                    CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS
            );
            double duration = summary.level() > 0
                    ? summary.weightedDurationSeconds()
                    : CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS;

            String fixedEffectsSummary = CurioEffectDisplayHelper.formatCompositeEffectsSummary(entry, true);
            String durationText = formatCompactNumber(duration);

            String overrideKey = "tetra.stats." + entry.effectId() + ".tooltip";
            if (I18n.exists(overrideKey)) {
                return I18n.get(overrideKey, fixedEffectsSummary, durationText);
            }

            return I18n.get(
                    CurioEffectDisplayHelper.getCompositePotionTooltipKey(entry.isHarmful()),
                    fixedEffectsSummary,
                    durationText
            );
        }
    }
}
