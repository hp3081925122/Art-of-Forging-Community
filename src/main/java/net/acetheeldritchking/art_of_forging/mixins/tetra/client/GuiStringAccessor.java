package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.mutil.gui.GuiString;

/**
 * 读取 mutil 文本控件当前已解析的显示字符串。
 */
@Mixin(value = GuiString.class, remap = false)
public interface GuiStringAccessor {
    @Accessor("string")
    String artOfForging$getString();
}
