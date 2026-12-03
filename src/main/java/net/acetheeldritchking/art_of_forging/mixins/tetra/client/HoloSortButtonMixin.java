package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloModuleExtractSorterHelper;
import net.acetheeldritchking.art_of_forging.client.holo.HoloSortButtonAccess;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.gui.stats.sorting.IStatSorter;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSortButton;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSortPopover;
import se.mickelus.tetra.module.schematic.OutcomePreview;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;

/**
 * 在全息球排序按钮刷新候选排序器时，自动合并当前模块/原理图由硬度、密度、韧性映射出的 attribute 与 effect 排序项。
 */
@Mixin(value = HoloSortButton.class, remap = false)
public abstract class HoloSortButtonMixin implements HoloSortButtonAccess {
    @Unique
    @Nullable
    private UpgradeSchematic artOfForging$schematic;

    @Unique
    @Nullable
    private String artOfForging$slot;

    @Unique
    @Nullable
    private OutcomePreview[] artOfForging$currentPreviews;

    @Override
    public void artOfForging$setSchematicContext(@Nullable UpgradeSchematic schematic, @Nullable String slot) {
        this.artOfForging$schematic = schematic;
        this.artOfForging$slot = slot;
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void artOfForging$capturePreviews(OutcomePreview[] previews, CallbackInfo ci) {
        this.artOfForging$currentPreviews = previews;
    }

    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/schematic/HoloSortPopover;update([Lse/mickelus/tetra/gui/stats/sorting/IStatSorter;)V"
            )
    )
    private void artOfForging$appendExtractedSorters(HoloSortPopover popover, IStatSorter[] existing) {
        HoloModuleExtractSorterHelper.SortMergeResult merged = HoloModuleExtractSorterHelper.mergeWithExtractedSorters(
                existing,
                this.artOfForging$currentPreviews,
                this.artOfForging$slot,
                this.artOfForging$schematic,
                Minecraft.getInstance().player);
        HoloModuleExtractSorterHelper.beginPopoverUpdate(merged.highlightedSorters());
        try {
            popover.update(merged.sorters());
        } finally {
            HoloModuleExtractSorterHelper.endPopoverUpdate();
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$releasePreviews(OutcomePreview[] previews, CallbackInfo ci) {
        this.artOfForging$currentPreviews = null;
    }
}
