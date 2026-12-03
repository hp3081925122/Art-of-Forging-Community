package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.blocks.workbench.WorkbenchTile;
import se.mickelus.tetra.blocks.workbench.gui.SchemaSlotGui;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

/**
 * 拦截 Tetra 工作台材料槽数量标签渲染逻辑，
 * 在创造模式下将数量不足的样本材料需求数字显示为满足状态的绿色而非红色。
 */
@Mixin(value = SchemaSlotGui.class, remap = false)
public abstract class SchemaSlotGuiMixin {
    @Shadow
    private GuiString quantity;

    // 创造模式下不限制材料数量，将数量标签统一高亮为绿色
    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$highlightMaterialQuantityInCreative(
            UpgradeSchematic schematic,
            Player player,
            Level level,
            BlockPos pos,
            WorkbenchTile blockEntity,
            ItemStack targetStack,
            String slot,
            ItemStack[] materials,
            CallbackInfo ci
    ) {
        if (this.quantity != null && this.quantity.isVisible() && CreativeWorkbenchHelper.isCreative(player)) {
            this.quantity.setColor(0xAAFFAA);
        }
    }
}
