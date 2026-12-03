package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;
import se.mickelus.tetra.gui.stats.bar.StrikingStatIndicatorGui;

/**
 * 读取 Tetra 复合敲击/横扫指示器当前实际激活的子指示器，确保独立标签复制正确的图标与染色。
 */
@Mixin(value = StrikingStatIndicatorGui.class, remap = false)
public interface StrikingStatIndicatorGuiAccessor {
    @Accessor("current")
    GuiStatIndicator artOfForging$getCurrent();
}
