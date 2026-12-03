package net.acetheeldritchking.art_of_forging.capabilities.carnage;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家杀戮叠层能力数据类，用于记录与持久化连续攻击累积的杀戮层数。
 */
public class PlayerCarnage {
    // ==================== 能力数值与边界常量 ====================
    /** 当前杀戮层数 */
    private int carnage;
    /** 杀戮层数上限 */
    private final int MAX_CARNAGE = 5;
    /** 杀戮层数下限 */
    private final int MIN_CARNAGE = 0;

    /**
     * 获取当前杀戮层数。
     */
    public int getCarnage() {
        return carnage;
    }

    /**
     * 直接设置杀戮层数并返回更新后的数值。
     */
    public int setCarnage(int set) {
        this.carnage = set;
        return carnage;
    }

    /**
     * 将杀戮层数重置为零。
     */
    public void resetCarnage() {
        this.carnage = 0;
    }

    /**
     * 增加指定杀戮层数，结果不超过上限值。
     */
    public void addCarnage(int add) {
        this.carnage = Math.min(carnage + add, MAX_CARNAGE);
    }

    /**
     * 减少指定杀戮层数，结果不低于下限值。
     */
    public void subCarnage(int sub) {
        this.carnage = Math.max(carnage - sub, MIN_CARNAGE);
    }

    /**
     * 从源能力对象复制杀戮层数。
     */
    public void copyFrom(PlayerCarnage source) {
        this.carnage = source.carnage;
    }

    /**
     * 将当前杀戮层数写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("carnage", carnage);
    }

    /**
     * 从复合标签读取并恢复杀戮层数。
     */
    public void loadNBTdata(CompoundTag nbt) {
        carnage = nbt.getInt("carnage");
    }
}
