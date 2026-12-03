package net.acetheeldritchking.art_of_forging.client;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchStatsGui;
import se.mickelus.tetra.gui.GuiColors;
import se.mickelus.tetra.gui.stats.StatsHelper;
import se.mickelus.tetra.gui.stats.bar.GuiBar;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.getter.ILabelGetter;
import se.mickelus.tetra.gui.stats.getter.IStatGetter;
import se.mickelus.tetra.gui.stats.getter.ITooltipGetter;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.EffectData;
import se.mickelus.tetra.module.data.ImprovementData;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * 全属性自动饰品词条的客户端 Tetra 界面显示注册类。
 * 在客户端初始化阶段为每个已注册的饰品属性词条分别向工作台与全息球注册独立统计栏：
 * 默认采用总刻度长度为 100（-50 至 +50）、0 基准线居中的自定义双向属性条，
 * 负值向左延伸并呈红色，正值向右延伸并随增幅渐进变色，同时兼容小于 0 的词条显示与差值预览。
 */
@OnlyIn(Dist.CLIENT)
public final class CurioAttributeClientStats {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 默认双向统计条的总数值刻度跨度（100）与单侧半量程（50，即 -50 ~ +50，0 位于正中央）
    private static final double TOTAL_BAR_RANGE = 100.0D;
    private static final double HALF_BAR_RANGE = TOTAL_BAR_RANGE / 2.0D;

    // 数值归零判定阈值，过滤浮点微小误差
    private static final double ZERO_EPSILON = 1.0E-6D;

    // 防止客户端初始化重复注册统计栏的标记
    private static boolean registered = false;

    // 私有构造方法，防止实例化工具类
    private CurioAttributeClientStats() {
    }

    /**
     * 向 Tetra 全息球与工作台统计界面批量注册全部自动生成的饰品属性词条显示栏。
     */
    public static void registerStatBars() {
        if (registered) {
            return;
        }
        registered = true;

        CurioAttributeEffectRegistry.ensureInitialized();
        List<CurioAttributeEffectRegistry.Entry> entries = CurioAttributeEffectRegistry.getAllEntries();

        // 按规范为全息球与工作台分别构造独立统计栏实例，避免同一 UI 控件被多父容器共享
        for (CurioAttributeEffectRegistry.Entry entry : entries) {
            HoloStatsGui.addBar(createStatBar(entry));
            WorkbenchStatsGui.addBar(createStatBar(entry));
        }

        LOGGER.info("Registered {} Tetra stat bars for auto-generated curio attribute effects", entries.size());
    }

    /**
     * 为单个饰品属性词条构建自定义居中双向变色统计栏，固定总刻度长度 100（-50 ~ +50，0 居中）。
     */
    private static GuiStatBar createStatBar(CurioAttributeEffectRegistry.Entry entry) {
        boolean isPercentage = entry.isPercentageOperation();
        IStatGetter statGetter = new StatGetterCurioAttributeEffect(entry);
        ILabelGetter labelGetter = new LabelGetterCurioAttribute(isPercentage);
        ITooltipGetter tooltipGetter = new TooltipGetterCurioAttribute(entry, statGetter);

        return new GuiStatBarCurioAttribute(
                0,
                0,
                StatsHelper.barLength,
                "tetra.stats." + entry.effectId(),
                HALF_BAR_RANGE,
                statGetter,
                labelGetter,
                tooltipGetter
        );
    }

    /**
     * 计算指定饰品属性词条在界面展示时的缩放系数，与原版及 Curios Tooltip 显示口径完全一致。
     * 百分比运算乘以 100 显示为百分数；击退抗性固定加值乘以 10 与原版/Curios 一致。
     */
    private static double getDisplayScale(CurioAttributeEffectRegistry.Entry entry) {
        if (entry.isPercentageOperation()) {
            return 100.0D;
        }
        if (entry.operation() == AttributeModifier.Operation.ADDITION
                && Attributes.KNOCKBACK_RESISTANCE.equals(entry.attribute())) {
            return 10.0D;
        }
        return 1.0D;
    }

    /**
     * 格式化带正负号的紧凑数值字符串（如 +4、+0.05、-2、+10%、-5.5%）。
     */
    private static String formatSignedNumber(double value, boolean isPercentage) {
        double normalized = Math.abs(value) < ZERO_EPSILON ? 0.0D : value;
        DecimalFormat formatter = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
        String sign = normalized > 0.0D ? "+" : "";
        String suffix = isPercentage ? "%" : "";
        return sign + formatter.format(normalized) + suffix;
    }

    /**
     * 饰品属性词条专用 Tetra 统计栏，将父类默认的纯白进度条替换为居中零基线双向变色进度条。
     */
    private static final class GuiStatBarCurioAttribute extends GuiStatBar {
        private GuiStatBarCurioAttribute(
                int x,
                int y,
                int barLength,
                String labelKey,
                double halfRange,
                IStatGetter statGetter,
                ILabelGetter labelGetter,
                ITooltipGetter tooltipGetter
        ) {
            super(x, y, barLength, labelKey, -halfRange, halfRange, false, true, false,
                    statGetter, labelGetter, tooltipGetter);

            // 清理父类默认添加的子控件列表，替换为自定义双向变色条后按原顺序重新挂载
            this.clearChildren();
            this.bar = new GuiBarCurioAttributeSplit(0, 0, barLength, halfRange);
            this.addChild(this.labelString);
            this.addChild(this.valueString);
            this.addChild(this.bar);
            this.addChild(this.indicatorGroup);
        }
    }

    /**
     * 居中零基线双向变色进度条。
     * 刻度总长度为 2 * halfRange（默认 100，即 -50 ~ +50），0 基准竖线位于进度条正中央：
     * - 负值从中间向左延伸，呈浅红至深红渐进变红；
     * - 正值从中间向右延伸，随数值增加呈柔绿至亮绿渐进变绿；
     * - 改装预览产生变化时，增益段以浅亮绿高亮，减益段以亮红高亮，跨 0 变化同样清晰可辨。
     */
    private static final class GuiBarCurioAttributeSplit extends GuiBar {
        // 中央 0 基准线左右两侧的总留白像素（与 Tetra 原版 GuiBarSplit 保持 5px 一致）
        private static final int CENTER_GAP = 5;

        // 负值向左的红色渐进锚点（近零浅红 -> 鲜红 -> 满格深红）
        private static final int NEGATIVE_START_COLOR = 0xFF7070;
        private static final int NEGATIVE_MID_COLOR = 0xFF3B3B;
        private static final int NEGATIVE_END_COLOR = 0xCC1E1E;

        // 正值向右的绿色渐进锚点（近零柔绿 -> 翠绿 -> 满格亮绿）
        private static final int POSITIVE_START_COLOR = 0x3CB856;
        private static final int POSITIVE_MID_COLOR = 0x4CE05A;
        private static final int POSITIVE_END_COLOR = 0x74FF74;

        // 预览对比差值高亮色（增益浅亮绿 / 减益亮红，与基础绿条保持清晰对比度）
        private static final int DIFF_INCREASE_COLOR = GuiColors.add;
        private static final int DIFF_DECREASE_COLOR = GuiColors.negative;

        // 中央 0 基准竖线颜色与轨道底色
        private static final int ZERO_LINE_COLOR = GuiColors.muted;
        private static final int TRACK_COLOR = GuiColors.normal;
        private static final float TRACK_OPACITY = 0.14F;

        private final double halfRange;

        private GuiBarCurioAttributeSplit(int x, int y, int barLength, double halfRange) {
            super(x, y, barLength, -halfRange, halfRange, false);
            this.halfRange = halfRange;
        }

        /**
         * 直接在 draw 中实时绘制左右双轨与中央零基线，无需维护父类的单向 barLength 字段。
         */
        @Override
        protected void calculateBarLengths() {
            // 留空以覆盖父类单向长度计算，双向像素在 draw 中按精确 value 与 diffValue 实时计算
        }

        /**
         * 绘制居中零基线、左右半区轨道、负值红色条、正值渐进变色条以及改装预览差值高亮段。
         */
        @Override
        public void draw(GuiGraphics graphics, int refX, int refY, int screenWidth, int screenHeight,
                         int mouseX, int mouseY, float opacity) {
            int barLeft = refX + this.x;
            int barTop = refY + this.y + 6;
            int barBottom = barTop + this.height;
            int halfWidth = Math.max(1, (this.width - CENTER_GAP) / 2);

            // 计算左半区（负属性，向右对齐至中心）与右半区（正属性，向左对齐至中心）像素坐标
            int leftTrackStart = barLeft;
            int leftTrackEnd = barLeft + halfWidth;
            int rightTrackStart = barLeft + this.width - halfWidth;
            int rightTrackEnd = barLeft + this.width;
            int centerLineX = barLeft + this.width / 2;

            // 绘制左右半区半透明底轨及正中央 1x3 像素的 0 基准竖线
            float trackAlpha = TRACK_OPACITY * opacity;
            drawRect(graphics, leftTrackStart, barTop, leftTrackEnd, barBottom, TRACK_COLOR, trackAlpha);
            drawRect(graphics, rightTrackStart, barTop, rightTrackEnd, barBottom, TRACK_COLOR, trackAlpha);
            drawRect(graphics, centerLineX, barTop - 1, centerLineX + 1, barTop + 2, ZERO_LINE_COLOR, opacity);

            // 将当前值与预览值分别拆分为负半区与正半区像素长度（非零极小值至少保留 1 像素可见）
            int curNegPx = this.value < -ZERO_EPSILON ? toHalfPixels(-this.value, halfWidth) : 0;
            int diffNegPx = this.diffValue < -ZERO_EPSILON ? toHalfPixels(-this.diffValue, halfWidth) : 0;
            int curPosPx = this.value > ZERO_EPSILON ? toHalfPixels(this.value, halfWidth) : 0;
            int diffPosPx = this.diffValue > ZERO_EPSILON ? toHalfPixels(this.diffValue, halfWidth) : 0;

            // ==================== 绘制左半区（减属性：向左延伸变红） ====================
            int baseNegPx = Math.min(curNegPx, diffNegPx);
            for (int i = 0; i < baseNegPx; i++) {
                double ratio = halfWidth <= 1 ? 1.0D : (double) i / (double) (halfWidth - 1);
                int pixelColor = sampleThreePointColor(NEGATIVE_START_COLOR, NEGATIVE_MID_COLOR, NEGATIVE_END_COLOR, ratio);
                int pxRight = leftTrackEnd - i;
                drawRect(graphics, pxRight - 1, barTop, pxRight, barBottom, pixelColor, opacity);
            }
            // 预览负值加深（属性变差）：向左追加亮红差值段
            if (diffNegPx > curNegPx) {
                drawRect(graphics, leftTrackEnd - diffNegPx, barTop, leftTrackEnd - curNegPx, barBottom,
                        DIFF_DECREASE_COLOR, opacity);
            } else if (curNegPx > diffNegPx) {
                // 预览负值减轻或转正（属性变好）：原负值缩减段高亮为亮绿
                drawRect(graphics, leftTrackEnd - curNegPx, barTop, leftTrackEnd - diffNegPx, barBottom,
                        DIFF_INCREASE_COLOR, opacity);
            }

            // ==================== 绘制右半区（增属性：向右延伸渐进变色） ====================
            int basePosPx = Math.min(curPosPx, diffPosPx);
            for (int i = 0; i < basePosPx; i++) {
                double ratio = halfWidth <= 1 ? 1.0D : (double) i / (double) (halfWidth - 1);
                int pixelColor = sampleThreePointColor(POSITIVE_START_COLOR, POSITIVE_MID_COLOR, POSITIVE_END_COLOR, ratio);
                int pxLeft = rightTrackStart + i;
                drawRect(graphics, pxLeft, barTop, pxLeft + 1, barBottom, pixelColor, opacity);
            }
            // 预览正值提升（属性变好）：向右追加亮绿差值段
            if (diffPosPx > curPosPx) {
                drawRect(graphics, rightTrackStart + curPosPx, barTop, rightTrackStart + diffPosPx, barBottom,
                        DIFF_INCREASE_COLOR, opacity);
            } else if (curPosPx > diffPosPx) {
                // 预览正值减少或转负（属性变差）：原正值损失段高亮为亮红
                drawRect(graphics, rightTrackStart + diffPosPx, barTop, rightTrackStart + curPosPx, barBottom,
                        DIFF_DECREASE_COLOR, opacity);
            }
        }

        /**
         * 将单侧绝对值映射为半条像素宽度，确保任何非零小数值至少显示 1 像素。
         */
        private int toHalfPixels(double magnitude, int halfWidth) {
            double clamped = Math.max(0.0D, Math.min(this.halfRange, magnitude));
            if (clamped <= ZERO_EPSILON) {
                return 0;
            }
            int pixels = (int) Math.round((clamped / this.halfRange) * halfWidth);
            return Math.max(1, Math.min(halfWidth, pixels));
        }

        /**
         * 按 [0.0, 1.0] 比例在三段 RGB 颜色锚点间执行平滑线性插值。
         */
        private static int sampleThreePointColor(int startColor, int midColor, int endColor, double ratio) {
            double clamped = Math.max(0.0D, Math.min(1.0D, ratio));
            if (clamped <= 0.5D) {
                return lerpColor(startColor, midColor, clamped * 2.0D);
            }
            return lerpColor(midColor, endColor, (clamped - 0.5D) * 2.0D);
        }

        /**
         * 对两个 24 位 RGB 颜色值按比例做线性插值。
         */
        private static int lerpColor(int fromColor, int toColor, double t) {
            int r1 = (fromColor >> 16) & 0xFF;
            int g1 = (fromColor >> 8) & 0xFF;
            int b1 = fromColor & 0xFF;

            int r2 = (toColor >> 16) & 0xFF;
            int g2 = (toColor >> 8) & 0xFF;
            int b2 = toColor & 0xFF;

            int r = (int) Math.round(r1 + (r2 - r1) * t);
            int g = (int) Math.round(g1 + (g2 - g1) * t);
            int b = (int) Math.round(b1 + (b2 - b1) * t);
            return (r << 16) | (g << 8) | b;
        }
    }

    /**
     * 自动饰品属性词条专用的 Tetra 数值读取器。
     * 直接读取 EffectData 原始浮点数值，完整支持小数、负值（小于 0 同样显示）、槽位预览与改良预览。
     */
    private static final class StatGetterCurioAttributeEffect implements IStatGetter {
        private final CurioAttributeEffectRegistry.Entry entry;
        private final double displayScale;

        private StatGetterCurioAttributeEffect(CurioAttributeEffectRegistry.Entry entry) {
            this.entry = entry;
            this.displayScale = getDisplayScale(entry);
        }

        /**
         * 当当前物品或预览物品上该词条数值非零（包括负值）时显示对应统计栏。
         */
        @Override
        public boolean shouldShow(Player player, ItemStack currentStack, ItemStack previewStack) {
            return Math.abs(getValue(player, currentStack)) > ZERO_EPSILON
                    || Math.abs(getValue(player, previewStack)) > ZERO_EPSILON;
        }

        /**
         * 读取模块化物品整体的饰品属性词条展示值。
         */
        @Override
        public double getValue(Player player, ItemStack itemStack) {
            if (itemStack == null || itemStack.isEmpty() || !(itemStack.getItem() instanceof IModularItem modularItem)) {
                return 0.0D;
            }
            if (modularItem.isBroken(itemStack)) {
                return 0.0D;
            }
            return CurioAttributeEffectRegistry.getEffectAmount(modularItem.getEffectDataCached(itemStack), entry.effect()) * displayScale;
        }

        /**
         * 读取指定模块槽位所提供的饰品属性词条展示值。
         */
        @Override
        public double getValue(Player player, ItemStack itemStack, String slot) {
            if (itemStack == null || itemStack.isEmpty() || !(itemStack.getItem() instanceof IModularItem modularItem)) {
                return 0.0D;
            }
            ItemModule module = modularItem.getModuleFromSlot(itemStack, slot);
            if (module == null) {
                return 0.0D;
            }
            return CurioAttributeEffectRegistry.getEffectAmount(module.getEffectData(itemStack), entry.effect()) * displayScale;
        }

        /**
         * 读取指定槽位改良条目所提供的饰品属性词条展示值。
         */
        @Override
        public double getValue(Player player, ItemStack itemStack, String slot, String improvement) {
            if (itemStack == null || itemStack.isEmpty() || !(itemStack.getItem() instanceof IModularItem modularItem)) {
                return 0.0D;
            }
            ItemModule module = modularItem.getModuleFromSlot(itemStack, slot);
            if (!(module instanceof ItemModuleMajor majorModule)) {
                return 0.0D;
            }
            ImprovementData improvementData = majorModule.getImprovement(itemStack, improvement);
            if (improvementData == null) {
                return 0.0D;
            }
            EffectData effectData = improvementData.effects;
            return CurioAttributeEffectRegistry.getEffectAmount(effectData, entry.effect()) * displayScale;
        }
    }

    /**
     * 自动饰品属性词条专用的数值标签格式化器，支持负值红字、正值绿字、紧凑小数/百分比与绿/红差值高亮。
     */
    private static final class LabelGetterCurioAttribute implements ILabelGetter {
        private static final String INCREASE_COLOR = ChatFormatting.GREEN.toString();
        private static final String DECREASE_COLOR = ChatFormatting.RED.toString();
        private static final String POSITIVE_VALUE_COLOR = ChatFormatting.GREEN.toString();
        private static final String RESET_COLOR = ChatFormatting.RESET.toString();

        private final boolean isPercentage;

        private LabelGetterCurioAttribute(boolean isPercentage) {
            this.isPercentage = isPercentage;
        }

        /**
         * 格式化单值或对比差值标签，负值以红色标示，正值以绿色标示，差值按增减以绿/红色高亮。
         */
        @Override
        public String getLabel(double value, double diffValue, boolean flipped) {
            String targetText = colorizeBaseValue(diffValue, formatSignedNumber(diffValue, isPercentage));
            double delta = diffValue - value;
            if (Math.abs(delta) <= ZERO_EPSILON) {
                return targetText;
            }

            String color = delta > 0.0D ? INCREASE_COLOR : DECREASE_COLOR;
            String deltaText = color + "(" + formatSignedNumber(delta, isPercentage) + ")" + RESET_COLOR;
            return flipped ? targetText + " " + deltaText : deltaText + " " + targetText;
        }

        /**
         * 格式化合并对比标签，直接以绿/红色高亮变化后的目标数值。
         */
        @Override
        public String getLabelMerged(double value, double diffValue) {
            String formatted = formatSignedNumber(diffValue, isPercentage);
            double delta = diffValue - value;
            if (Math.abs(delta) <= ZERO_EPSILON) {
                return colorizeBaseValue(diffValue, formatted);
            }
            String color = delta > 0.0D ? INCREASE_COLOR : DECREASE_COLOR;
            return color + formatted + RESET_COLOR;
        }

        /**
         * 按数值正负为主数值文本着色：负值红字、正值绿字、零值保持默认。
         */
        private static String colorizeBaseValue(double value, String formatted) {
            if (value < -ZERO_EPSILON) {
                return DECREASE_COLOR + formatted + RESET_COLOR;
            }
            if (value > ZERO_EPSILON) {
                return POSITIVE_VALUE_COLOR + formatted + RESET_COLOR;
            }
            return formatted;
        }
    }

    /**
     * 自动饰品属性词条专用的悬停提示生成器，动态拼装属性本地化名称、当前数值与运算方式说明。
     */
    private static final class TooltipGetterCurioAttribute implements ITooltipGetter {
        private final CurioAttributeEffectRegistry.Entry entry;
        private final IStatGetter statGetter;

        private TooltipGetterCurioAttribute(CurioAttributeEffectRegistry.Entry entry, IStatGetter statGetter) {
            this.entry = entry;
            this.statGetter = statGetter;
        }

        /**
         * 返回工作台与全息球统计栏悬停时的基础提示正文。
         */
        @Override
        public String getTooltipBase(Player player, ItemStack itemStack) {
            String formattedValue = formatSignedNumber(statGetter.getValue(player, itemStack), entry.isPercentageOperation());
            String attributeName = I18n.get(entry.attribute().getDescriptionId());
            return I18n.get(CurioEffectDisplayHelper.getOperationTooltipKey(entry.operation()), formattedValue, attributeName);
        }
    }
}
