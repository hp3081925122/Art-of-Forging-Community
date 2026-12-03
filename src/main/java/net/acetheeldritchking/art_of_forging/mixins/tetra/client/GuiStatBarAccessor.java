package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.mutil.gui.impl.GuiHorizontalLayoutGroup;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;

/**
 * 读取或更新 Tetra 主属性条的标题键、标题控件、子指示器数组与当前激活的子指示器容器。
 */
@Mixin(value = GuiStatBar.class, remap = false)
public interface GuiStatBarAccessor {
    @Accessor("labelKey")
    String artOfForging$getLabelKey();

    @Accessor("labelString")
    GuiString artOfForging$getLabelString();

    @Accessor("indicatorGroup")
    GuiHorizontalLayoutGroup artOfForging$getIndicatorGroup();

    @Accessor("indicators")
    GuiStatIndicator[] artOfForging$getIndicators();

    @Accessor("indicators")
    void artOfForging$setIndicators(GuiStatIndicator[] indicators);
}
