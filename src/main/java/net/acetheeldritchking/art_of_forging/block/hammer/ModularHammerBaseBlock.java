package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import se.mickelus.tetra.items.cell.ThermalCellItem;

import javax.annotation.Nullable;

/**
 * 模块化锻造锤底座方块，负责挂载方块实体、前后两面热能电池插拔交互以及与下方锤头方块的联动拆除。
 */
public final class ModularHammerBaseBlock extends BaseEntityBlock {
    /** 底座水平朝向属性（前后两面为热能电池插槽面，左右两面为强化槽面） */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ModularHammerBaseBlock() {
        super(Properties.copy(Blocks.IRON_BLOCK)
                .requiresCorrectToolForDrops()
                .pushReaction(PushReaction.BLOCK)
                .noLootTable());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /**
     * 读取指定坐标处的模块化锻造锤方块实体，不存在或类型不匹配时返回 null。
     */
    @Nullable
    public static ModularHammerBlockEntity at(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ModularHammerBlockEntity hammer ? hammer : null;
    }

    @Override
    public ModularHammerBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ModularHammerBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /**
     * 处理玩家对着前后插槽面右键装入、替换或空手取出热能电池的交互。
     */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        ModularHammerBlockEntity hammer = at(level, pos);
        Direction front = state.getValue(FACING);
        Direction face = hit.getDirection();
        if (hammer == null || face.getAxis() != front.getAxis()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        int slot = face == front ? 0 : 1;
        ItemStack oldCell = hammer.cell(slot);
        if (!(held.getItem() instanceof ThermalCellItem) && (!held.isEmpty() || oldCell.isEmpty())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack newCell = held.isEmpty() ? ItemStack.EMPTY
                    : player.getAbilities().instabuild ? held.copyWithCount(1) : held.split(1);
            hammer.setCell(slot, newCell);
            if (!oldCell.isEmpty()) {
                if (player.getItemInHand(hand).isEmpty()) {
                    player.setItemInHand(hand, oldCell);
                } else if (!player.getInventory().add(oldCell)) {
                    popResource(level, pos.relative(face), oldCell);
                }
            }
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.5f, 0.6f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        ModularHammerBlockEntity hammer = at(level, pos);
        return hammer != null && !hammer.hammer().isEmpty()
                ? hammer.hammer().copy() : AoFRegistry.MODULAR_HAMMER.get().getDefaultInstance();
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        ModularHammerBlockEntity hammer = at(level, pos);
        if (!level.isClientSide && hammer != null) {
            if (player.isCreative()) {
                hammer.skipDrops();
            } else if (!player.hasCorrectToolForDrops(state)) {
                // 生存模式未使用合适镐具挖掘时不掉落锻造锤本体，但仍保留电池槽内物品弹出
                hammer.skipHammerDrop();
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && !level.restoringBlockSnapshots) {
            ModularHammerBlockEntity hammer = at(level, pos);
            if (hammer != null) {
                hammer.dropContents(pos);
            }
            if (level.getBlockState(pos.below()).is(AoFRegistry.MODULAR_HAMMER_HEAD.get())) {
                level.removeBlock(pos.below(), false);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
