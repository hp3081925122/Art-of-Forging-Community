package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.schematic.RepairSchematic;

/**
 * 拦截 Tetra 修复图纸的应用逻辑，
 * 使创造模式玩家无需放入修复材料、也不消耗已有修复材料即可直接修复模块化物品。
 */
@Mixin(value = RepairSchematic.class, remap = false)
public abstract class RepairSchematicMixin {
    // 创造模式下直接执行修复且不消耗材料槽物品
    @Inject(method = "applyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$repairWithoutMaterialInCreative(
            ItemStack itemStack,
            ItemStack[] materials,
            boolean consumeMaterials,
            String slot,
            Player player,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player) && itemStack.getItem() instanceof IModularItem modularItem) {
            ItemStack upgradedStack = itemStack.copy();
            modularItem.repair(upgradedStack);
            cir.setReturnValue(upgradedStack);
        }
    }
}
