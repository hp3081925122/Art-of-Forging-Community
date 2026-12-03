package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.schematic.BaseSchematic;

import java.util.Map;

/**
 * 拦截 Tetra 基础图纸的可应用与完整度校验逻辑：
 * 使创造模式玩家在工作台中无视工具等级、经验等级、完整度限制，
 * 并在产出唯一明确（如各类 improvement 改进）或放入任意数量合法材料样本时放行材料校验。
 */
@Mixin(value = BaseSchematic.class, remap = false)
public abstract class BaseSchematicMixin {
    // 创造模式下无视完整度不足限制
    @Inject(method = "isIntegrityViolation", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassIntegrityViolationInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(false);
        }
    }

    // 创造模式下跳过工具、经验、完整度限制，并按创造模式材料规则校验（支持空槽直接应用改进与无视材料数量）
    @Inject(method = "canApplyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassRestrictionsInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            BaseSchematic self = (BaseSchematic) (Object) this;
            cir.setReturnValue(CreativeWorkbenchHelper.isMaterialsValidInCreative(self, itemStack, slot, materials));
        }
    }
}
