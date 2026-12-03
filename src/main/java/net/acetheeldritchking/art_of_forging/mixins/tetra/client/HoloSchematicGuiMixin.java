package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.acetheeldritchking.art_of_forging.client.holo.HoloSortButtonAccess;
import net.acetheeldritchking.art_of_forging.client.holo.HoloVariantDetailAccess;
import net.acetheeldritchking.art_of_forging.client.holo.HoloVariantListAccess;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloDescription;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSchematicGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSortButton;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloVariantDetailGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloVariantListGui;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

/**
 * 同步原理图的零材料标记、排序上下文、改进对比基线堆与描述文本到子控件。
 */
@Mixin(value = HoloSchematicGui.class, remap = false)
public abstract class HoloSchematicGuiMixin {
    @Shadow
    @Final
    private HoloVariantListGui list;

    @Shadow
    @Final
    private HoloVariantDetailGui detail;

    @Shadow
    @Final
    private HoloSortButton sortbutton;

    @Shadow
    @Final
    private HoloDescription description;

    @Inject(method = "update", at = @At("HEAD"))
    private void artOfForging$prepareSchematicPreview(ItemStack itemStack, String slot, UpgradeSchematic schematic, CallbackInfo ci) {
        if (this.list instanceof HoloVariantListAccess listAccess) {
            listAccess.artOfForging$setAllowEmptyMaterials(schematic != null && schematic.getNumMaterialSlots() == 0);
        }
        if (this.sortbutton instanceof HoloSortButtonAccess sortAccess) {
            sortAccess.artOfForging$setSchematicContext(schematic, slot);
        }
        if (this.detail instanceof HoloVariantDetailAccess detailAccess) {
            ItemStack base = (schematic != null
                    && HoloBlankPreviewHelper.isImprovementLike(schematic)
                    && itemStack != null
                    && !itemStack.isEmpty())
                    ? itemStack.copy()
                    : null;
            detailAccess.artOfForging$setPreviewBaseStack(base);
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$updateImprovementDescription(ItemStack itemStack, String slot, UpgradeSchematic schematic, CallbackInfo ci) {
        if (schematic != null && HoloBlankPreviewHelper.isImprovementLike(schematic)) {
            String desc = schematic.getDescription(itemStack);
            if (desc != null && !desc.isEmpty()) {
                this.description.update(schematic, itemStack);
            }
        }
    }
}
