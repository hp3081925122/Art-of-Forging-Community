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
 * 拦截 Tetra 基础图纸的可应用校验逻辑，
 * 使创造模式玩家在工作台中仅无视工具等级与经验等级要求，完整保留材料与完整度等原有校验。
 */
@Mixin(value = BaseSchematic.class, remap = false)
public abstract class BaseSchematicMixin {
    // 创造模式下保留材料与完整度检查，仅跳过工具等级与经验等级限制
    @Inject(method = "canApplyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassToolAndXpChecksInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            BaseSchematic self = (BaseSchematic) (Object) this;
            cir.setReturnValue(self.isMaterialsValid(itemStack, slot, materials)
                    && !self.isIntegrityViolation(player, itemStack, materials, slot));
        }
    }
}
