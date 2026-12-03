package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import com.google.common.collect.ImmutableList;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.blocks.workbench.gui.ToolRequirementGui;

import java.util.List;

/**
 * 拦截 Tetra 工作台工具等级需求图标与提示文本，
 * 在创造模式下将未满足的工具图标显示为绿色，并给出清晰的本地化免除提示（不伪造超大工具等级数值）。
 */
@Mixin(value = ToolRequirementGui.class, remap = false)
public abstract class ToolRequirementGuiMixin {
    @Shadow
    private int requiredLevel;

    @Shadow
    private int availableLevel;

    @Shadow
    private boolean showTooltip;

    @Shadow
    private boolean showTooltipRequirement;

    @Shadow
    String requirementTooltip;

    // 创造模式下即使当前可用工具等级不足，也将需求等级数字渲染为满足状态的绿色
    @Inject(method = "updateRequirement", at = @At("TAIL"))
    private void artOfForging$highlightRequirementInCreative(
            int requiredLevel,
            int availableLevel,
            CallbackInfoReturnable<ToolRequirementGui> cir
    ) {
        ToolRequirementGui self = (ToolRequirementGui) (Object) this;
        if (self.isVisible()
                && this.requiredLevel > this.availableLevel
                && CreativeWorkbenchHelper.isCreative(Minecraft.getInstance().player)) {
            self.update(this.requiredLevel, 0xAAFFAA);
        }
    }

    // 创造模式下悬停未满足的工具需求图标时，用绿色免除提示替代红色的可用等级不足提示
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void artOfForging$showCreativeBypassTooltip(CallbackInfoReturnable<List<Component>> cir) {
        ToolRequirementGui self = (ToolRequirementGui) (Object) this;
        if (self.hasFocus()
                && this.showTooltip
                && this.showTooltipRequirement
                && this.requiredLevel > this.availableLevel
                && CreativeWorkbenchHelper.isCreative(Minecraft.getInstance().player)) {
            cir.setReturnValue(ImmutableList.of(
                    Component.translatable(this.requirementTooltip, this.requiredLevel),
                    Component.literal(""),
                    Component.translatable("art_of_forging.workbench.creative.tool_bypass")
                            .withStyle(ChatFormatting.GREEN)
            ));
        }
    }
}
