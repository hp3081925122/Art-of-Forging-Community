package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolAction;
import se.mickelus.tetra.TetraToolActions;
import se.mickelus.tetra.blocks.IToolProviderBlock;
import se.mickelus.tetra.blocks.forged.hammer.HammerHeadBlock;
import se.mickelus.tetra.blocks.salvage.BlockInteraction;
import se.mickelus.tetra.blocks.salvage.IInteractiveBlock;
import se.mickelus.tetra.blocks.workbench.WorkbenchTile;

import java.util.Collection;
import java.util.List;

public final class ModularHammerHeadBlock extends Block implements IToolProviderBlock, IInteractiveBlock {
    private static final BlockInteraction[] NO_INTERACTIONS = {};
    private static final BlockInteraction[] UNJAM_INTERACTIONS = {
            new BlockInteraction(TetraToolActions.hammer, 4, Direction.EAST, 1, 11, 7, 11,
                    (level, pos, state, player, hand, face) -> {
                        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
                        if (hammer == null || !hammer.isJammed()) {
                            return false;
                        }
                        hammer.unjam();
                        return true;
                    })
    };

    public ModularHammerHeadBlock() {
        super(Properties.copy(Blocks.IRON_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable());
    }

    @Override
    public boolean canProvideTools(Level level, BlockPos pos, BlockPos workbenchPos) {
        return workbenchPos.equals(pos.below()) && getToolLevel(level, pos, level.getBlockState(pos), TetraToolActions.hammer) > 0;
    }

    @Override
    public Collection<ToolAction> getTools(Level level, BlockPos pos, BlockState state) {
        return getToolLevel(level, pos, state, TetraToolActions.hammer) > 0 ? List.of(TetraToolActions.hammer) : List.of();
    }

    @Override
    public int getToolLevel(Level level, BlockPos pos, BlockState state, ToolAction tool) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        return tool == TetraToolActions.hammer && hammer != null && hammer.canWork() ? hammer.hammerLevel() : -1;
    }

    @Override
    public ItemStack onCraftConsumeTool(Level level, BlockPos pos, BlockState state, ItemStack upgraded, String slot,
                                       boolean replacing, Player player, ToolAction tool, int toolLevel, boolean consumeResources) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        if (tool != TetraToolActions.hammer || hammer == null || !hammer.canWork()) {
            return null;
        }
        ItemStack previous = level.getBlockEntity(pos.below()) instanceof WorkbenchTile workbench
                ? workbench.getTargetItemStack() : ItemStack.EMPTY;
        ItemStack result = ModularHammerCrafting.apply(hammer.hammer(), previous, upgraded, slot, replacing);
        if (consumeResources) {
            hammer.strike();
        }
        return result;
    }

    @Override
    public ItemStack onActionConsumeTool(Level level, BlockPos pos, BlockState state, ItemStack target, Player player,
                                        ToolAction tool, int toolLevel, boolean consumeResources) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        if (tool != TetraToolActions.hammer || hammer == null || !hammer.canWork()) {
            return null;
        }
        if (consumeResources) {
            hammer.strike();
        }
        return target;
    }

    @Override
    public BlockInteraction[] getPotentialInteractions(Level level, BlockPos pos, BlockState state, Direction face,
                                                       Collection<ToolAction> tools) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        return face.getAxis().isHorizontal() && hammer != null && hammer.isJammed() ? UNJAM_INTERACTIONS : NO_INTERACTIONS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        if (hammer != null && hammer.isJammed() && random.nextInt(4) == 0) {
            double x = pos.getX() + (random.nextBoolean() ? 0.1 : 0.9);
            double z = pos.getZ() + (random.nextBoolean() ? 0.1 : 0.9);
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.8, z, 0, 0.02, 0);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        return context == CollisionContext.empty() || (hammer != null && hammer.isJammed())
                ? HammerHeadBlock.jamShape : HammerHeadBlock.shape;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        BlockState base = level.getBlockState(pos.above());
        return AoFRegistry.MODULAR_HAMMER_BASE.get().getCloneItemStack(base, target, level, pos.above(), player);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(level, pos.above());
        if (!level.isClientSide && player.isCreative() && hammer != null) {
            hammer.skipDrops();
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && !level.restoringBlockSnapshots
                && level.getBlockState(pos.above()).is(AoFRegistry.MODULAR_HAMMER_BASE.get())) {
            level.removeBlock(pos.above(), false);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
