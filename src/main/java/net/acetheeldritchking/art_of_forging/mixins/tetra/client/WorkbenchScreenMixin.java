package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchScreen;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

/**
 * 拦截 Tetra 工作台界面的实时预览物品构建逻辑：
 * 在创造模式下允许空槽唯一产出改进（或数量不足的合法样本材料）立即生成正确的属性与完整度预览。
 */
@Mixin(value = WorkbenchScreen.class, remap = false)
public abstract class WorkbenchScreenMixin {
    @Shadow
    private Player viewingPlayer;

    // 创造模式下按创造材料规则放行预览生成
    @Redirect(
            method = "buildPreviewStack",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/module/schematic/UpgradeSchematic;isMaterialsValid(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;[Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    private boolean artOfForging$allowCreativePreviewWithoutMaterials(
            UpgradeSchematic schematic,
            ItemStack targetStack,
            String slot,
            ItemStack[] materials
    ) {
        if (CreativeWorkbenchHelper.isCreative(this.viewingPlayer)) {
            return CreativeWorkbenchHelper.isMaterialsValidInCreative(schematic, targetStack, slot, materials);
        }
        return schematic.isMaterialsValid(targetStack, slot, materials);
    }

    // 预览调用 applyUpgrade 时原版传入 null 玩家，创造模式下透传当前查看玩家以启用创造产出解析
    @Redirect(
            method = "buildPreviewStack",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/module/schematic/UpgradeSchematic;applyUpgrade(Lnet/minecraft/world/item/ItemStack;[Lnet/minecraft/world/item/ItemStack;ZLjava/lang/String;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;"
            )
    )
    private ItemStack artOfForging$passCreativePlayerToPreviewApply(
            UpgradeSchematic schematic,
            ItemStack targetStack,
            ItemStack[] materials,
            boolean consumeMaterials,
            String slot,
            Player player
    ) {
        Player effectivePlayer = player != null ? player : (CreativeWorkbenchHelper.isCreative(this.viewingPlayer) ? this.viewingPlayer : null);
        return schematic.applyUpgrade(targetStack, materials, consumeMaterials, slot, effectivePlayer);
    }
}
