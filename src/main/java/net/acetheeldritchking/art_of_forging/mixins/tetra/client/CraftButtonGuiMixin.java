package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.blocks.workbench.gui.CraftButtonGui;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.List;
import java.util.Map;

/**
 * 拦截 Tetra 工作台打造按钮状态与悬停提示逻辑：
 * 1. 创造模式下避免禁用提示追加“缺少工具”错误；
 * 2. 创造模式下若本次打造无视了完整度或改造材料需求，在打造按钮悬停提示中追加清晰的绿色说明。
 */
@Mixin(value = CraftButtonGui.class, remap = false)
public abstract class CraftButtonGuiMixin {
    @Shadow
    private boolean enabled;

    @Shadow
    private List<Component> tooltip;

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

    // 创造模式下启用打造按钮时，若绕过了材料或完整度限制则追加绿色提示说明
    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$appendCreativeBypassTooltips(
            UpgradeSchematic schematic,
            Player player,
            ItemStack itemStack,
            ItemStack previewStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfo ci
    ) {
        if (!this.enabled || this.tooltip == null || !CreativeWorkbenchHelper.isCreative(player)) {
            return;
        }

        boolean bypassedMaterial = !schematic.isMaterialsValid(itemStack, slot, materials);
        boolean bypassedIntegrity = CreativeWorkbenchHelper.hasIntegrityDeficit(previewStack);
        if (!bypassedMaterial && !bypassedIntegrity) {
            return;
        }

        if (!this.tooltip.isEmpty()) {
            this.tooltip.add(Component.literal(" "));
        }
        if (bypassedMaterial) {
            this.tooltip.add(Component.translatable("art_of_forging.workbench.creative.material_bypass")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (bypassedIntegrity) {
            this.tooltip.add(Component.translatable("art_of_forging.workbench.creative.integrity_bypass")
                    .withStyle(ChatFormatting.GREEN));
        }
    }
}
