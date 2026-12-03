package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.blocks.workbench.gui.GuiExperience;

import java.util.ArrayList;
import java.util.List;

/**
 * 拦截 Tetra 工作台经验需求图标的悬停提示，
 * 在创造模式下附加“无视经验要求（不消耗经验）”的绿色提示行。
 */
@Mixin(value = GuiExperience.class, remap = false)
public abstract class GuiExperienceMixin {
    @Shadow
    private List<Component> formattedTooltip;

    // 在原版经验等级提示后追加创造模式免消耗说明
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void artOfForging$appendCreativeXpBypassTooltip(CallbackInfoReturnable<List<Component>> cir) {
        GuiExperience self = (GuiExperience) (Object) this;
        List<Component> lines = cir.getReturnValue();
        if (self.hasFocus()
                && this.formattedTooltip != null
                && lines != null
                && CreativeWorkbenchHelper.isCreative(Minecraft.getInstance().player)) {
            List<Component> updated = new ArrayList<>(lines);
            updated.add(Component.translatable("art_of_forging.workbench.creative.xp_bypass")
                    .withStyle(ChatFormatting.GREEN));
            cir.setReturnValue(updated);
        }
    }
}
