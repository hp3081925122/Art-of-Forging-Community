package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloModuleExtractSorterHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.gui.stats.sorting.IStatSorter;

import java.util.function.Consumer;

/**
 * 为全息球排序下拉框中属于当前模块/改进三围映射的置顶排序项赋予常驻亮青色高亮，
 * 并在鼠标悬停/移出时保持专属配色，防止被原生 onBlur 刷回白色。
 */
@Mixin(targets = "se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSortPopover$Item", remap = false)
public abstract class HoloSortPopoverItemMixin {
    @Shadow
    GuiString label;

    @Unique
    private boolean artOfForging$extractHighlighted;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void artOfForging$applyExtractHighlightColor(
            int x,
            int y,
            int index,
            IStatSorter statSorter,
            Consumer<IStatSorter> onClick,
            CallbackInfo ci) {
        if (HoloModuleExtractSorterHelper.isCurrentlyHighlighted(statSorter)) {
            this.artOfForging$extractHighlighted = true;
            if (this.label != null) {
                this.label.setColor(HoloModuleExtractSorterHelper.EXTRACT_HIGHLIGHT_COLOR);
            }
        }
    }

    @Inject(method = "onFocus", at = @At("TAIL"))
    private void artOfForging$applyExtractHoverColor(CallbackInfo ci) {
        if (this.artOfForging$extractHighlighted && this.label != null) {
            this.label.setColor(HoloModuleExtractSorterHelper.EXTRACT_HIGHLIGHT_HOVER_COLOR);
        }
    }

    @Inject(method = "onBlur", at = @At("TAIL"))
    private void artOfForging$restoreExtractHighlightColor(CallbackInfo ci) {
        if (this.artOfForging$extractHighlighted && this.label != null) {
            this.label.setColor(HoloModuleExtractSorterHelper.EXTRACT_HIGHLIGHT_COLOR);
        }
    }
}
