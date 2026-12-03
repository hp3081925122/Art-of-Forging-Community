package net.acetheeldritchking.art_of_forging.client.holo;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiStringSmall;
import se.mickelus.mutil.gui.GuiTexture;

import java.util.List;

/**
 * 全息球部件详情页中用于独立展示单个挂靠小词条（GuiStatIndicator）的紧凑标签控件。
 * 左侧绘制原指示器的 8x8 图标与差异染色，右侧显示半尺寸本地化名称，悬停时展示完整说明与关联主词条。
 */
public class HoloIndicatorChipGui extends GuiElement {
    // 标签固定高度（像素）
    public static final int CHIP_HEIGHT = 11;
    // 单个标签允许的最大宽度，避免极端超长译文撑爆整行
    private static final int MAX_CHIP_WIDTH = 160;
    // 文本左右与图标间距常量
    private static final int ICON_X = 2;
    private static final int ICON_Y = 1;
    private static final int TEXT_X = 12;
    private static final int TEXT_Y = 3;
    private static final int RIGHT_PADDING = 3;

    // 原版指示器差异色常量（与 Tetra GuiStatIndicator.getDiffColor 对应）
    private static final int DIFF_ADDED = 0x55FF55;
    private static final int DIFF_REMOVED = 0xFF5555;
    private static final int DIFF_UNCHANGED = 0xFFFFFF;

    private final GuiStringSmall labelWidget;
    private final int normalTextColor;
    private final int hoverTextColor;
    private final int accentColor;
    private final int hoverBorderColor;
    private final List<Component> tooltip;
    private final List<Component> extendedTooltip;

    public HoloIndicatorChipGui(
            String labelText,
            ResourceLocation textureLocation,
            int textureWidth,
            int textureHeight,
            int textureX,
            int textureY,
            int diffColor,
            List<Component> tooltip,
            List<Component> extendedTooltip
    ) {
        super(0, 0, computeChipWidth(labelText), CHIP_HEIGHT);
        this.tooltip = tooltip;
        this.extendedTooltip = extendedTooltip;

        // 按差异状态设置文字与底边强调色，兼顾可读性与增减对比提示
        int maskedDiff = diffColor & 0xFFFFFF;
        if (maskedDiff == DIFF_ADDED) {
            this.normalTextColor = 0xAAFFAA;
            this.hoverTextColor = 0xCCFFCC;
            this.accentColor = DIFF_ADDED;
            this.hoverBorderColor = 0xAAFFAA;
        } else if (maskedDiff == DIFF_REMOVED) {
            this.normalTextColor = 0xFFAAAA;
            this.hoverTextColor = 0xFFCCCC;
            this.accentColor = DIFF_REMOVED;
            this.hoverBorderColor = 0xFFAAAA;
        } else if (maskedDiff == DIFF_UNCHANGED) {
            this.normalTextColor = 0xE0E0E0;
            this.hoverTextColor = 0xFFFFAA;
            this.accentColor = 0x555555;
            this.hoverBorderColor = 0xFFFFAA;
        } else {
            this.normalTextColor = maskedDiff;
            this.hoverTextColor = 0xFFFFAA;
            this.accentColor = maskedDiff;
            this.hoverBorderColor = maskedDiff;
        }

        // 复制独立图标纹理控件，避免与主属性条上的静态指示器实例互相干扰坐标
        if (textureLocation != null) {
            GuiTexture icon = new GuiTexture(ICON_X, ICON_Y, 8, 8, textureX, textureY, textureLocation);
            if (textureWidth > 0 && textureHeight > 0) {
                icon.setSpriteSize(textureWidth, textureHeight);
            }
            icon.setColor(maskedDiff);
            addChild(icon);
        }

        String fitted = fitLabel(labelText, this.width - TEXT_X - RIGHT_PADDING);
        this.labelWidget = new GuiStringSmall(TEXT_X, TEXT_Y, fitted, this.normalTextColor);
        addChild(this.labelWidget);
    }

    @Override
    protected void onFocus() {
        this.labelWidget.setColor(this.hoverTextColor);
    }

    @Override
    protected void onBlur() {
        this.labelWidget.setColor(this.normalTextColor);
    }

    @Override
    public void draw(GuiGraphics graphics, int refX, int refY, int screenWidth, int screenHeight, int mouseX, int mouseY, float opacity) {
        float effectiveOpacity = clampOpacity(opacity * getOpacity());
        if (effectiveOpacity <= 0.01f) {
            return;
        }

        int left = refX + this.x;
        int top = refY + this.y;
        int right = left + this.width;
        int bottom = top + this.height;
        boolean focused = hasFocus();

        // 绘制半透明暗底，与全息球整体视觉风格保持一致
        int bgColor = withScaledAlpha(focused ? 0x262626 : 0x000000, focused ? 0.62f : 0.36f, effectiveOpacity);
        graphics.fill(left, top, right, bottom, bgColor);

        if (focused) {
            // 悬停时绘制完整 1px 高亮边框
            int border = withScaledAlpha(this.hoverBorderColor, 0.90f, effectiveOpacity);
            graphics.fill(left, top, right, top + 1, border);
            graphics.fill(left, bottom - 1, right, bottom, border);
            graphics.fill(left, top + 1, left + 1, bottom - 1, border);
            graphics.fill(right - 1, top + 1, right, bottom - 1, border);
        } else {
            // 默认仅绘制底部 1px 强调线，视觉紧凑不杂乱
            int bottomLine = withScaledAlpha(this.accentColor, 0.85f, effectiveOpacity);
            graphics.fill(left, bottom - 1, right, bottom, bottomLine);
        }

        super.draw(graphics, refX, refY, screenWidth, screenHeight, mouseX, mouseY, opacity);
    }

    @Override
    public List<Component> getTooltipLines() {
        if (hasFocus()) {
            return Screen.hasShiftDown() ? this.extendedTooltip : this.tooltip;
        }
        return null;
    }

    /**
     * 按半尺寸字体宽度向上取整计算标签宽度，避免右侧像素贴边裁剪。
     */
    private static int computeChipWidth(String labelText) {
        Font font = Minecraft.getInstance().font;
        String safe = labelText == null ? "" : labelText;
        int halfWidth = (int) Math.ceil(font.width(safe) / 2.0);
        return Math.min(MAX_CHIP_WIDTH, TEXT_X + Math.max(8, halfWidth) + RIGHT_PADDING);
    }

    /**
     * 若词条名超过最大可用宽度，则在半尺寸像素空间内裁剪并追加省略号。
     */
    private static String fitLabel(String labelText, int maxHalfWidth) {
        if (labelText == null || labelText.isEmpty()) {
            return "";
        }
        Font font = Minecraft.getInstance().font;
        int maxFullWidth = Math.max(8, maxHalfWidth * 2);
        if (font.width(labelText) <= maxFullWidth) {
            return labelText;
        }
        String stripped = ChatFormatting.stripFormatting(labelText);
        if (stripped == null) {
            stripped = labelText;
        }
        String ellipsis = "...";
        int ellipsisWidth = font.width(ellipsis);
        String trimmed = font.plainSubstrByWidth(stripped, Math.max(0, maxFullWidth - ellipsisWidth));
        return trimmed + ellipsis;
    }

    private static float clampOpacity(float value) {
        if (value < 0f) {
            return 0f;
        }
        return Math.min(value, 1f);
    }

    private static int withScaledAlpha(int rgb, float baseAlpha, float opacity) {
        int alpha = Math.max(0, Math.min(255, Math.round(255f * baseAlpha * opacity)));
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }
}
