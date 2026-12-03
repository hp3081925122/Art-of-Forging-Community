package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import se.mickelus.tetra.blocks.workbench.gui.CraftButtonGui;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.Map;

/**
 * 拦截 Tetra 工作台打造按钮禁用时的工具提示校验，
 * 避免创造模式下因完整度等其他原因无法打造时额外显示“缺少工具”错误提示。
 */
@Mixin(value = CraftButtonGui.class, remap = false)
public abstract class CraftButtonGuiMixin {
    // 创造模式下工具等级限制已免除，禁用按钮的提示不再追加工具不足警告
    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/module/schematic/UpgradeSchematic;checkTools(Lnet/minecraft/world/item/ItemStack;[Lnet/minecraft/world/item/ItemStack;Ljava/util/Map;)Z"
            )
    )
    private boolean artOfForging$skipToolWarningTooltipInCreative(
            UpgradeSchematic schematic,
            ItemStack targetStack,
            ItemStack[] materials,
            Map<ToolAction, Integer> availableTools
    ) {
        if (CreativeWorkbenchHelper.isCreative(Minecraft.getInstance().player)) {
            return true;
        }
        return schematic.checkTools(targetStack, materials, availableTools);
    }
}
