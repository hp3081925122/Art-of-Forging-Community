package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.AutoReagentClientHelper;
import net.acetheeldritchking.art_of_forging.data.BrewingReagentAutoGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.material.HoloMaterialDetailGui;
import se.mickelus.tetra.module.data.MaterialData;

/**
 * 拦截 Tetra 全息球材料详情页标题刷新逻辑：
 * 当查看自动生成的酿造反应核心且无手写 tetra.material.<key> 翻译键时，
 * 自动使用对应酿造原材料的本地化物品名替代原始材料键显示。
 */
@Mixin(value = HoloMaterialDetailGui.class, remap = false)
public abstract class HoloMaterialDetailGuiMixin {
    @Shadow
    @Final
    private GuiString label;

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$resolveAutoReagentMaterialLabel(MaterialData selected, MaterialData hovered, CallbackInfo ci) {
        MaterialData preview = hovered != null ? hovered : selected;
        if (preview == null || preview.key == null || !BrewingReagentAutoGenerator.isAutoReagentKey(preview.key)) {
            return;
        }
        if (I18n.exists("tetra.material." + preview.key)) {
            return;
        }

        String resolvedName = AutoReagentClientHelper.resolveMaterialDisplayName(preview);
        if (resolvedName != null && !resolvedName.isEmpty()) {
            this.label.setString(Minecraft.getInstance().font.plainSubstrByWidth(resolvedName, 70));
        }
    }
}
