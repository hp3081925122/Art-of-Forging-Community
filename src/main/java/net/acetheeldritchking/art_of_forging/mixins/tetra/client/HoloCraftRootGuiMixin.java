package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloCraftRootGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HolosphereCraftState;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

/**
 * 预览非部件替换类（如 improvement）原理图时提供带主模块的物品副本：
 * 从工作台跳转优先沿用工作台物品副本；目标槽位无主模块（含直接浏览全息球）时自动装入虚拟空白主模块。
 */
@Mixin(value = HoloCraftRootGui.class, remap = false)
public abstract class HoloCraftRootGuiMixin {
    @Shadow
    @Final
    private HolosphereCraftState state;

    @Unique
    private UpgradeSchematic artOfForging$workbenchSchematic;

    @Unique
    private ItemStack artOfForging$workbenchStack;

    @Inject(method = "openFromWorkbench", at = @At("HEAD"))
    private void artOfForging$captureWorkbenchStack(
            IModularItem item,
            ItemStack itemStack,
            String slot,
            UpgradeSchematic schematic,
            CallbackInfo ci) {
        if (schematic != null
                && itemStack != null
                && !itemStack.isEmpty()
                && HoloBlankPreviewHelper.isImprovementLike(schematic)) {
            this.artOfForging$workbenchSchematic = schematic;
            this.artOfForging$workbenchStack = itemStack.copy();
        } else {
            this.artOfForging$workbenchSchematic = null;
            this.artOfForging$workbenchStack = null;
        }
    }

    @Redirect(
            method = "onNavigationChanged",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/HolosphereCraftState$ItemState;workingStack()Lnet/minecraft/world/item/ItemStack;"
            )
    )
    private ItemStack artOfForging$useWorkbenchStackForPreview(HolosphereCraftState.ItemState itemState) {
        UpgradeSchematic selected = this.state.getSelectedSchematic();
        String selectedSlot = this.state.getSelectedSlot();
        if (this.artOfForging$workbenchStack != null && selected == this.artOfForging$workbenchSchematic) {
            return HoloBlankPreviewHelper.withBlankModuleIfMissing(this.artOfForging$workbenchStack, selectedSlot);
        }
        if (selected != null && HoloBlankPreviewHelper.isImprovementLike(selected)) {
            return HoloBlankPreviewHelper.withBlankModuleIfMissing(itemState.workingStack(), selectedSlot);
        }
        return itemState.workingStack();
    }

    @Inject(method = "onNavigationChanged", at = @At("TAIL"))
    private void artOfForging$clearStaleWorkbenchStack(CallbackInfo ci) {
        if (this.artOfForging$workbenchSchematic != null
                && this.state.getSelectedSchematic() != this.artOfForging$workbenchSchematic) {
            this.artOfForging$workbenchSchematic = null;
            this.artOfForging$workbenchStack = null;
        }
    }
}
