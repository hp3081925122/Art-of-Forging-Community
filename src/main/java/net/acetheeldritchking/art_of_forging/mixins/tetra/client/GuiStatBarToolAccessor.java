package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.blocks.workbench.gui.GuiTool;
import se.mickelus.tetra.gui.stats.bar.GuiStatBarTool;

/**
 * 读取 Tetra 工具属性条上的工具图标控件，以便在独立小词条提示中解析对应的工具名称。
 */
@Mixin(value = GuiStatBarTool.class, remap = false)
public interface GuiStatBarToolAccessor {
    @Accessor("icon")
    GuiTool artOfForging$getIcon();
}
