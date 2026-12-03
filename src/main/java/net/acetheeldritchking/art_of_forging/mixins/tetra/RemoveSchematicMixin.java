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
 * 使创造模式玩家在拆除可选模块时仅无视所需工具等级限制，仍保留原有完整度校验。
 */
@Mixin(value = RemoveSchematic.class, remap = false)
public abstract class RemoveSchematicMixin {
    // 拆除图纸重写了父类校验方法，创造模式下仅跳过工具等级检查，保留完整度检查
    @Inject(method = "canApplyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassToolCheckInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            RemoveSchematic self = (RemoveSchematic) (Object) this;
            cir.setReturnValue(!self.isIntegrityViolation(player, itemStack, materials, slot));
        }
    }
}
