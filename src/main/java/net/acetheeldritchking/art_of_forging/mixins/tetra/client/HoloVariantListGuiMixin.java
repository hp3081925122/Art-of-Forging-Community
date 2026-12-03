package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloVariantListAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloVariantListGui;

/**
 * 允许零材料槽位原理图（如无需材料的 improvement）在非开发模式下显示空材料预览项，
 * 同时继续隐藏带材料槽位原理图中因未安装联动模组而无可用材料的条目。
 */
@Mixin(value = HoloVariantListGui.class, remap = false)
public abstract class HoloVariantListGuiMixin implements HoloVariantListAccess {
    @Unique
    private boolean artOfForging$allowEmptyMaterials;

    @Override
    public void artOfForging$setAllowEmptyMaterials(boolean allowEmptyMaterials) {
        this.artOfForging$allowEmptyMaterials = allowEmptyMaterials;
    }

    @Redirect(
            method = "update()V",
            at = @At(value = "INVOKE", target = "Ljava/lang/Boolean;booleanValue()Z")
    )
    private boolean artOfForging$allowZeroMaterialPreviews(Boolean developmentFlag) {
        return developmentFlag.booleanValue() || this.artOfForging$allowEmptyMaterials;
    }
}
