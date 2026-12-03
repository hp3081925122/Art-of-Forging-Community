package net.acetheeldritchking.art_of_forging.client.holo;

import net.acetheeldritchking.art_of_forging.mixins.tetra.client.GuiStatBarAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.GuiStatBarToolAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.GuiStringAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.GuiTextureAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StrikingStatIndicatorGuiAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.mutil.gui.impl.GuiHorizontalLayoutGroup;
import se.mickelus.tetra.Tooltips;
import se.mickelus.tetra.blocks.workbench.gui.GuiTool;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.bar.GuiStatBarTool;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;
import se.mickelus.tetra.gui.stats.bar.StrikingStatIndicatorGui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 从全息球当前可见的所有主属性条中收集激活的挂靠小词条（GuiStatIndicator），
 * 执行自动去重、关联主词条汇总与悬停提示构建，兼容原版硬编码、数据包 stat_indicators 与第三方附属。
 */
public final class HoloIndicatorCollector {
    private static final int DIFF_ADDED = 0x55FF55;
    private static final int DIFF_REMOVED = 0xFF5555;
    private static final int DIFF_UNCHANGED = 0xFFFFFF;

    private HoloIndicatorCollector() {
    }

    /**
     * 遍历主属性条容器，生成去重后的独立小词条标签列表。
     */
    public static List<HoloIndicatorChipGui> collect(
            GuiElement barGroup,
            Player player,
            ItemStack itemStack,
            ItemStack previewStack
    ) {
        if (barGroup == null) {
            return List.of();
        }

        Map<String, IndicatorEntry> entries = new LinkedHashMap<>();
        int childCount = barGroup.getNumChildren();
        for (int i = 0; i < childCount; i++) {
            GuiElement child = barGroup.getChild(i);
            if (!(child instanceof GuiStatBar statBar)) {
                continue;
            }
            GuiHorizontalLayoutGroup indicatorGroup = ((GuiStatBarAccessor) statBar).artOfForging$getIndicatorGroup();
            if (indicatorGroup == null) {
                continue;
            }

            List<GuiStatIndicator> activeIndicators = indicatorGroup.getChildren(GuiStatIndicator.class);
            if (activeIndicators.isEmpty()) {
                continue;
            }

            String parentName = resolveParentBarName(statBar);
            for (GuiStatIndicator indicator : activeIndicators) {
                if (indicator == null) {
                    continue;
                }
                String label = indicator.getLabel();
                if (label == null || label.isBlank()) {
                    continue;
                }

                // 若悬停预览移除了该小词条，则回退使用原物品栈构建有效的说明文本
                ItemStack tooltipStack = (!previewStack.isEmpty() && indicator.isActive(player, previewStack))
                        ? previewStack
                        : itemStack;
                String tooltipBase = safeString(indicator.getTooltipBase(player, tooltipStack));
                boolean hasExtended = indicator.hasExtendedTooltip(player, tooltipStack);
                String tooltipExtension = hasExtended
                        ? safeString(indicator.getTooltipExtension(player, tooltipStack))
                        : "";

                // 对复合指示器解包当前实际生效的子指示器，确保图标 UV 与差异染色正确
                GuiStatIndicator visual = unwrapVisualIndicator(indicator);
                GuiTextureAccessor tex = (GuiTextureAccessor) visual;
                int diffColor = tex.artOfForging$getColor() & 0xFFFFFF;

                // 按“名称 + 基础说明”去重：同一词条挂靠到多个工具栏时合并来源；不同技能下的同名异义词条保留各自条目
                String dedupeKey = label + "\0" + tooltipBase;
                IndicatorEntry existing = entries.get(dedupeKey);
                if (existing == null) {
                    IndicatorEntry created = new IndicatorEntry(
                            label,
                            tooltipBase,
                            hasExtended,
                            tooltipExtension,
                            tex.artOfForging$getTextureLocation(),
                            tex.artOfForging$getTextureWidth(),
                            tex.artOfForging$getTextureHeight(),
                            tex.artOfForging$getTextureX(),
                            tex.artOfForging$getTextureY(),
                            diffColor
                    );
                    if (!parentName.isEmpty()) {
                        created.parentNames.add(parentName);
                    }
                    entries.put(dedupeKey, created);
                } else {
                    if (!parentName.isEmpty()) {
                        existing.parentNames.add(parentName);
                    }
                    // 若其中一个主属性条存在增删/变化染色，优先采用更显著的差异色
                    if (diffPriority(diffColor) > diffPriority(existing.diffColor)) {
                        existing.diffColor = diffColor;
                    }
                    if (!existing.hasExtended && hasExtended && !tooltipExtension.isEmpty()) {
                        existing.hasExtended = true;
                        existing.tooltipExtension = tooltipExtension;
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            return List.of();
        }

        List<HoloIndicatorChipGui> chips = new ArrayList<>(entries.size());
        for (IndicatorEntry entry : entries.values()) {
            List<Component> tooltip = buildTooltip(entry, false);
            List<Component> extendedTooltip = entry.hasExtended ? buildTooltip(entry, true) : tooltip;
            chips.add(new HoloIndicatorChipGui(
                    entry.label,
                    entry.textureLocation,
                    entry.textureWidth,
                    entry.textureHeight,
                    entry.textureX,
                    entry.textureY,
                    entry.diffColor,
                    tooltip,
                    extendedTooltip
            ));
        }
        return chips;
    }

    /**
     * 解包复合型指示器（如 StrikingStatIndicatorGui）以获取实际负责绘制的贴图对象。
     */
    private static GuiStatIndicator unwrapVisualIndicator(GuiStatIndicator indicator) {
        if (indicator instanceof StrikingStatIndicatorGui striking) {
            GuiStatIndicator current = ((StrikingStatIndicatorGuiAccessor) striking).artOfForging$getCurrent();
            if (current != null) {
                return current;
            }
        }
        return indicator;
    }

    /**
     * 解析主属性条用于提示显示的本地化名称。
     */
    private static String resolveParentBarName(GuiStatBar statBar) {
        if (statBar instanceof GuiStatBarTool toolBar) {
            GuiTool icon = ((GuiStatBarToolAccessor) toolBar).artOfForging$getIcon();
            if (icon != null && icon.getToolAction() != null) {
                ToolAction action = icon.getToolAction();
                String toolKey = "tetra.tool." + action.name();
                return I18n.exists(toolKey) ? I18n.get(toolKey) : action.name();
            }
        }
        GuiStatBarAccessor accessor = (GuiStatBarAccessor) statBar;
        GuiString labelWidget = accessor.artOfForging$getLabelString();
        if (labelWidget != null) {
            String rendered = ((GuiStringAccessor) labelWidget).artOfForging$getString();
            if (rendered != null && !rendered.isBlank()) {
                return rendered.trim();
            }
        }
        String labelKey = accessor.artOfForging$getLabelKey();
        if (labelKey != null && !labelKey.isBlank()) {
            return I18n.get(labelKey);
        }
        return "";
    }

    /**
     * 构建与 Tetra 原版风格一致的小词条悬停提示（黄色标题 + 灰色说明 + 关联主词条 + 可选 Shift 扩展说明）。
     */
    private static List<Component> buildTooltip(IndicatorEntry entry, boolean expanded) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(entry.label).withStyle(ChatFormatting.YELLOW));

        if (!entry.tooltipBase.isEmpty()) {
            appendGrayLines(lines, entry.tooltipBase);
        }

        if (!entry.parentNames.isEmpty()) {
            String joined = String.join(" / ", entry.parentNames);
            lines.add(Component.literal(""));
            lines.add(Component.translatable("art_of_forging.holo.indicator.parent", joined)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        if (entry.hasExtended) {
            lines.add(Component.literal(""));
            if (expanded) {
                lines.add(Tooltips.expanded);
                if (!entry.tooltipExtension.isEmpty()) {
                    appendGrayLines(lines, entry.tooltipExtension);
                }
            } else {
                lines.add(Tooltips.expand);
            }
        }
        return lines;
    }

    /**
     * 将含真实换行或字面 "\n" 的本地化文本按行拆分，并将重置符后的文字保持为灰色。
     */
    private static void appendGrayLines(List<Component> target, String raw) {
        String reset = ChatFormatting.RESET.toString();
        String grayReset = reset + ChatFormatting.GRAY;
        String normalized = raw.replace(reset, grayReset);
        for (String part : normalized.split("\\r?\\n|\\\\n")) {
            target.add(Component.literal(part).withStyle(ChatFormatting.GRAY));
        }
    }

    private static int diffPriority(int color) {
        int masked = color & 0xFFFFFF;
        if (masked == DIFF_ADDED) {
            return 3;
        }
        if (masked == DIFF_REMOVED) {
            return 2;
        }
        if (masked != DIFF_UNCHANGED) {
            return 1;
        }
        return 0;
    }

    private static String safeString(String value) {
        return value == null ? "" : value;
    }

    private static final class IndicatorEntry {
        final String label;
        final String tooltipBase;
        boolean hasExtended;
        String tooltipExtension;
        final ResourceLocation textureLocation;
        final int textureWidth;
        final int textureHeight;
        final int textureX;
        final int textureY;
        int diffColor;
        final Set<String> parentNames = new LinkedHashSet<>();

        IndicatorEntry(
                String label,
                String tooltipBase,
                boolean hasExtended,
                String tooltipExtension,
                ResourceLocation textureLocation,
                int textureWidth,
                int textureHeight,
                int textureX,
                int textureY,
                int diffColor
        ) {
            this.label = label;
            this.tooltipBase = tooltipBase;
            this.hasExtended = hasExtended;
            this.tooltipExtension = tooltipExtension;
            this.textureLocation = textureLocation;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
            this.textureX = textureX;
            this.textureY = textureY;
            this.diffColor = diffColor;
        }
    }
}
