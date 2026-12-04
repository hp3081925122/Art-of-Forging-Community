package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import se.mickelus.tetra.items.cell.ThermalCellItem;

public final class ModularHammerBlockEntity extends BlockEntity {
    private static final int STRIKE_EVENT = 1;
    private static final int UNJAM_EVENT = 2;
    private ItemStack hammer = ItemStack.EMPTY;
    private final ItemStack[] cells = {ItemStack.EMPTY, ItemStack.EMPTY};
    private boolean jammed;
    private boolean skipDrops;
    private long strikeTime;
    private long unjamTime;

    public ModularHammerBlockEntity(BlockPos pos, BlockState state) {
        super(AoFRegistry.MODULAR_HAMMER_ENTITY.get(), pos, state);
    }

    public void install(ItemStack stack) {
        hammer = stack.copyWithCount(1);
        sync();
    }

    public ItemStack hammer() {
        return hammer;
    }

    public ItemStack cell(int slot) {
        return cells[slot];
    }

    public int charge(int slot) {
        return cells[slot].getItem() instanceof ThermalCellItem ? ThermalCellItem.getCharge(cells[slot]) : 0;
    }

    public void setCell(int slot, ItemStack cell) {
        cells[slot] = cell;
        sync();
    }

    public boolean isJammed() {
        return jammed;
    }

    public boolean canWork() {
        return !jammed && hammer.getItem() instanceof ModularHammerItem item && item.hasMainParts(hammer)
                && (charge(0) > 0 || charge(1) > 0);
    }

    public int hammerLevel() {
        return hammer.getItem() instanceof ModularHammerItem item ? item.hammerLevel(hammer) : 0;
    }

    public void strike() {
        if (level == null || level.isClientSide || !canWork() || !(hammer.getItem() instanceof ModularHammerItem item)) {
            return;
        }

        // 沿用 Tetra 的基础耗电与每个燃烧室的额外耗电。
        int cost = 5 + 4 * item.countReinforcement(hammer, "combustion_chamber");
        for (int slot = 0; slot < cells.length; slot++) {
            if (charge(slot) > 0) {
                ThermalCellItem.drainCharge(cells[slot], cost);
            }
        }
        jammed = level.random.nextFloat() < item.jamChance(hammer);
        sync();
        level.blockEvent(worldPosition, getBlockState().getBlock(), STRIKE_EVENT, 0);
        level.playSound(null, worldPosition.below(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS,
                0.2f, 0.5f + level.random.nextFloat() * 0.2f);
        if (jammed) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 0.5f);
        }
    }

    public void unjam() {
        if (level == null || level.isClientSide || !jammed) {
            return;
        }
        jammed = false;
        sync();
        level.blockEvent(worldPosition, getBlockState().getBlock(), UNJAM_EVENT, 0);
        level.playSound(null, worldPosition.below(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.PLAYERS, 1, 0.5f);
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        if (id == STRIKE_EVENT) {
            strikeTime = Util.getMillis();
            return true;
        }
        if (id == UNJAM_EVENT) {
            unjamTime = Util.getMillis();
            return true;
        }
        return super.triggerEvent(id, data);
    }

    public long strikeTime() {
        return strikeTime;
    }

    public long unjamTime() {
        return unjamTime;
    }

    void dropContents(BlockPos pos) {
        if (level != null && !skipDrops) {
            Block.popResource(level, pos, hammer);
            Block.popResource(level, pos, cells[0]);
            Block.popResource(level, pos, cells[1]);
        }
        hammer = ItemStack.EMPTY;
        cells[0] = ItemStack.EMPTY;
        cells[1] = ItemStack.EMPTY;
    }

    void skipDrops() {
        skipDrops = true;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        hammer = ItemStack.of(tag.getCompound("Hammer"));
        cells[0] = ItemStack.of(tag.getCompound("CellLeft"));
        cells[1] = ItemStack.of(tag.getCompound("CellRight"));
        jammed = tag.getBoolean("Jammed");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Hammer", hammer.save(new CompoundTag()));
        tag.put("CellLeft", cells[0].save(new CompoundTag()));
        tag.put("CellRight", cells[1].save(new CompoundTag()));
        tag.putBoolean("Jammed", jammed);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.below()).expandTowards(0, 1, 0);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }
}
