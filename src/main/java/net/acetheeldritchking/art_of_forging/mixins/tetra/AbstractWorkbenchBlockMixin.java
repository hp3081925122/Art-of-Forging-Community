package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.blocks.workbench.AbstractWorkbenchBlock;

/**
 * 拦截 Tetra 工作台方块的工具消耗回调，
 * 使创造模式玩家执行工作台快捷动作时不消耗锻造锤等周围工具方块的能量或耐久。
 */
@Mixin(value = AbstractWorkbenchBlock.class, remap = false)
public abstract class AbstractWorkbenchBlockMixin {
    // 创造模式下执行工作台动作时改为非消耗模式调用，避免损耗锻造锤等周边工具方块资源
    @Inject(method = "onActionConsumeTool", at = @At("HEAD"), cancellable = true)
    private void artOfForging$skipBlockActionConsumeInCreative(
            Level world,
            BlockPos pos,
            BlockState blockState,
            ItemStack targetStack,
            Player player,
            ToolAction tool,
            int toolLevel,
            boolean consumeResources,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (consumeResources && CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(((AbstractWorkbenchBlock) (Object) this).onActionConsumeTool(
                    world,
                    pos,
                    blockState,
                    targetStack,
                    player,
                    tool,
                    toolLevel,
                    false
            ));
        }
    }
}
