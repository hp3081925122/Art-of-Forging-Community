package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.properties.PropertyHelper;

/**
 * 拦截 Tetra 属性辅助类中工具腰带动作消耗逻辑，
 * 确保创造模式玩家执行工作台快捷动作时不损耗腰带内工具的耐久。
 */
@Mixin(value = PropertyHelper.class, remap = false)
public abstract class PropertyHelperMixin {
    // 创造模式下改为非消耗模式触发工具腰带动作，防止扣减腰带中工具的耐久
    @Inject(method = "consumeActionToolToolbelt", at = @At("HEAD"), cancellable = true)
    private static void artOfForging$skipToolbeltActionConsumeInCreative(
            Player player,
            ItemStack targetStack,
            ToolAction tool,
            int toolLevel,
            boolean consumeResources,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (consumeResources && CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(PropertyHelper.consumeActionToolToolbelt(
                    player,
                    targetStack,
                    tool,
                    toolLevel,
                    false
            ));
        }
    }
}
