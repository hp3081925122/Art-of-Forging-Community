package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.TetraToolActions;
import se.mickelus.tetra.blocks.workbench.WorkbenchTile;
import se.mickelus.tetra.blocks.workbench.action.WorkbenchAction;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.Map;

/**
 * 拦截 Tetra 工作台方块实体的动作工具校验与工具消耗逻辑，
 * 使创造模式玩家无视工作台快捷动作的工具等级要求，并在打造时不损耗工具耐久与锻造锤能量。
 */
@Mixin(value = WorkbenchTile.class, remap = false)
public abstract class WorkbenchTileMixin {
    // 创造模式下执行工作台快捷动作（如敲开晶洞等）时直接无视所需工具等级
    @Inject(
            method = "checkActionTools(Lnet/minecraft/world/entity/player/Player;Lse/mickelus/tetra/blocks/workbench/action/WorkbenchAction;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void artOfForging$bypassActionToolsInCreative(
            Player player,
            WorkbenchAction action,
            ItemStack targetStack,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(true);
        }
    }

    // 创造模式下每次改造完成后直接把打磨进度填满（打磨后也会立即重新可打磨）
    @Inject(method = "applyCraftingBonusEffects", at = @At("RETURN"))
    private static void artOfForging$fillHoningInCreative(
            ItemStack upgradedStack,
            String slot,
            boolean isReplacing,
            Player player,
            ItemStack[] preMaterials,
            ItemStack[] postMaterials,
            Map<ToolAction, Integer> tools,
            UpgradeSchematic schematic,
            Level world,
            BlockPos pos,
            BlockState blockState,
            boolean consumeResources,
            float severity,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack result = cir.getReturnValue();
        if (!consumeResources || !CreativeWorkbenchHelper.isCreative(player) || result == null || result.isEmpty()) {
            return;
        }
        if (result.getItem() instanceof IModularItem item && item.canGainHoneProgress(result)) {
            CompoundTag tag = result.getOrCreateTag();
            tag.putInt(IModularItem.honeProgressKey, 0);
            tag.putBoolean(IModularItem.honeAvailableKey, true);
        }
    }

    // 创造模式下打造完成后跳过工具耐久及锻造锤等方块工具的能量消耗
    @Inject(method = "consumeCraftingToolEffects", at = @At("HEAD"), cancellable = true)
    private static void artOfForging$skipCraftingToolConsumeInCreative(
            ItemStack upgradedStack,
            String slot,
            boolean isReplacing,
            ToolAction tool,
            int toolLevel,
            Player player,
            Level world,
            BlockPos pos,
            BlockState blockState,
            boolean consumeResources,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (consumeResources && CreativeWorkbenchHelper.isCreative(player)) {
            // 创造模式实际打造时，若工作台正上方装有模块化锻造锤，仍触发一次纯视觉锤击动画与音效（不耗电、不卡锤）
            if (world != null && !world.isClientSide && tool == TetraToolActions.hammer
                    && world.getBlockState(pos.above()).is(AoFRegistry.MODULAR_HAMMER_HEAD.get())) {
                ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(world, pos.above(2));
                if (hammer != null && hammer.canWork()) {
                    hammer.strike(false);
                }
            }
            cir.setReturnValue(WorkbenchTile.consumeCraftingToolEffects(
                    upgradedStack,
                    slot,
                    isReplacing,
                    tool,
                    toolLevel,
                    player,
                    world,
                    pos,
                    blockState,
                    false
            ));
        }
    }
}
