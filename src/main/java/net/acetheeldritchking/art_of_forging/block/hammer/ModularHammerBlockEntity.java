package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import se.mickelus.tetra.items.cell.ThermalCellItem;

/**
 * 模块化锻造锤方块实体，挂靠在底座方块上，统一维护锻造锤物品快照、双槽热能电池、
 * 卡锤状态以及敲击/解卡客户端动画时间戳。
 */
public final class ModularHammerBlockEntity extends BlockEntity {
    private static final int STRIKE_EVENT = 1;
    private static final int UNJAM_EVENT = 2;

    /** 已安装的模块化锻造锤物品副本 */
    private ItemStack hammer = ItemStack.EMPTY;
    /** 底座前后两个热能电池槽位（0 为正面朝向槽，1 为背面槽） */
    private final ItemStack[] cells = {ItemStack.EMPTY, ItemStack.EMPTY};
    /** 当前是否处于卡锤状态 */
    private boolean jammed;
    /** 是否跳过全部掉落（创造模式破坏） */
    private boolean skipAllDrops;
    /** 是否跳过锻造锤本体掉落（生存模式未用正确镐具破坏） */
    private boolean skipHammerDrop;
    /** 客户端最近一次锤击动画起始毫秒时间戳 */
    private long strikeTime;
    /** 客户端最近一次解卡回弹动画起始毫秒时间戳 */
    private long unjamTime;

    public ModularHammerBlockEntity(BlockPos pos, BlockState state) {
        super(AoFRegistry.MODULAR_HAMMER_ENTITY.get(), pos, state);
    }

    /**
     * 放置锻造锤时写入物品快照，并还原物品上持久化记录的卡锤状态。
     */
    public void install(ItemStack stack) {
        hammer = stack.copyWithCount(1);
        jammed = ModularHammerItem.isJammed(hammer);
        // 方块状态由方块实体统一维护，避免物品快照内重复携带卡锤标记
        ModularHammerItem.setJammed(hammer, false);
        sync();
    }

    /**
     * 返回底座内保存的锻造锤物品快照。
     */
    public ItemStack hammer() {
        return hammer;
    }

    /**
     * 导出用于掉落回收的锻造锤物品副本（若当前卡锤则持久化保留卡锤标记，防止挖放白嫖解卡）。
     */
    public ItemStack exportHammerStack() {
        if (hammer.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack exported = hammer.copy();
        ModularHammerItem.setJammed(exported, jammed);
        return exported;
    }

    /**
     * 获取指定槽位的热能电池物品堆。
     */
    public ItemStack cell(int slot) {
        return cells[slot];
    }

    /**
     * 判断指定槽位是否装入了热能电池（无论是否有剩余电量）。
     */
    public boolean hasCell(int slot) {
        return cells[slot].getItem() instanceof ThermalCellItem;
    }

    /**
     * 获取指定槽位热能电池的当前剩余电量。
     */
    public int charge(int slot) {
        return cells[slot].getItem() instanceof ThermalCellItem ? ThermalCellItem.getCharge(cells[slot]) : 0;
    }

    /**
     * 获取双槽热能电池的合计可用电量。
     */
    public int totalCharge() {
        return charge(0) + charge(1);
    }

    /**
     * 替换指定槽位的热能电池并同步客户端渲染。
     */
    public void setCell(int slot, ItemStack cell) {
        cells[slot] = cell;
        sync();
    }

    /**
     * 判断锻造锤当前是否卡锤。
     */
    public boolean isJammed() {
        return jammed;
    }

    /**
     * 计算单次锻造所需的总耗电量（基础 5 点，每个燃烧室额外消耗 4 点）。
     */
    public int fuelCost() {
        return hammer.getItem() instanceof ModularHammerItem item ? item.fuelCost(hammer) : 5;
    }

    /**
     * 判断锻造锤当前是否可提供锻造能力（未卡锤、部件完整且双槽总电量满足本次耗电）。
     */
    public boolean canWork() {
        return !jammed && hammer.getItem() instanceof ModularHammerItem item && item.hasMainParts(hammer)
                && totalCharge() >= fuelCost();
    }

    /**
     * 获取锻造锤当前提供的有效锤等级。
     */
    public int hammerLevel() {
        return hammer.getItem() instanceof ModularHammerItem item ? item.hammerLevel(hammer) : 0;
    }

    /**
     * 触发一次常规生存模式锻造锤击（消耗电量、判定卡锤并播放动画与音效）。
     */
    public void strike() {
        strike(true);
    }

    /**
     * 触发一次锻造锤击；当 consumeResources 为 false（如创造模式）时仅播放动画与音效，不耗电也不卡锤。
     */
    public void strike(boolean consumeResources) {
        if (level == null || level.isClientSide || !(hammer.getItem() instanceof ModularHammerItem item)) {
            return;
        }
        if (consumeResources) {
            if (!canWork()) {
                return;
            }
            // 双槽并联供电：总计精确扣除单次耗电量，优先消耗槽 0 电池再顺次扣除槽 1，避免插双电池反致耗电翻倍
            int remaining = fuelCost();
            for (int slot = 0; slot < cells.length && remaining > 0; slot++) {
                int available = charge(slot);
                if (available > 0) {
                    int drained = Math.min(available, remaining);
                    ThermalCellItem.drainCharge(cells[slot], drained);
                    remaining -= drained;
                }
            }
            jammed = level.random.nextFloat() < item.jamChance(hammer);
            sync();
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), STRIKE_EVENT, 0);
        level.playSound(null, worldPosition.below(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS,
                0.2f, 0.5f + level.random.nextFloat() * 0.2f);
        if (consumeResources && jammed) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 0.5f);
        }
    }

    /**
     * 解除当前卡锤状态并通知客户端播放锤头回弹动画与音效。
     */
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

    /**
     * 方块移除时按破坏权限规则弹出底座中的锻造锤与热能电池。
     */
    void dropContents(BlockPos pos) {
        if (level != null && !skipAllDrops) {
            if (!skipHammerDrop) {
                Block.popResource(level, pos, exportHammerStack());
            }
            Block.popResource(level, pos, cells[0]);
            Block.popResource(level, pos, cells[1]);
        }
        hammer = ItemStack.EMPTY;
        cells[0] = ItemStack.EMPTY;
        cells[1] = ItemStack.EMPTY;
    }

    /**
     * 标记跳过全部掉落（用于创造模式破坏）。
     */
    void skipDrops() {
        skipAllDrops = true;
    }

    /**
     * 标记仅跳过锻造锤本体掉落（用于生存模式未使用正确工具挖掘时，槽内电池仍正常弹出）。
     */
    void skipHammerDrop() {
        skipHammerDrop = true;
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
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        super.onDataPacket(net, pkt);
        refreshClientRender();
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        refreshClientRender();
    }

    @Override
    public AABB getRenderBoundingBox() {
        // 覆盖底座、下方活动锤头以及前后凸出的热能电池柱，避免边缘视角被视锥剔除
        return new AABB(worldPosition.below()).expandTowards(0, 1, 0).inflate(0.25, 0, 0.25);
    }

    /**
     * 服务端数据变更后标记脏数据并向附近客户端推送方块实体更新包。
     */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * 客户端接收方块实体同步数据后触发区块网格重绘，使底座材质染色即时刷新。
     */
    private void refreshClientRender() {
        if (level != null && level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }
}
