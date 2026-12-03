package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.schematic.RemoveSchematic;

import java.util.Map;

/**
 * 拦截 Tetra 拆除模块图纸的校验逻辑，
 * 使创造模式玩家在拆除模块时无视工具等级与完整度限制。
 */
@Mixin(value = RemoveSchematic.class, remap = false)
public abstract class RemoveSchematicMixin {
    // 拆除图纸重写了父类校验方法，创造模式下直接放行工具与完整度检查
    @Inject(method = "canApplyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassToolAndIntegrityCheckInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(true);
        }
    }
}
