package net.acetheeldritchking.art_of_forging.capabilities.conquer;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家征服层数能力数据类，用于记录与持久化击杀敌人累积的征服层数。
 */
public class PlayerConquer {
    // ==================== 能力数值与边界常量 ====================
    /** 当前征服层数 */
    private int conquer;
    /** 征服层数上限 */
    private final int MAX_CONQUER = 5;
    /** 征服层数下限 */
    private final int MIN_CONQUER = 0;

    /**
     * 获取当前征服层数。
     */
    public int getConquer() {
        return conquer;
    }

    /**
     * 直接设置征服层数并返回更新后的数值。
     */
    public int setConquer(int set) {
        this.conquer = set;
        return conquer;
    }

    /**
     * 将征服层数重置为零。
     */
    public void resetConquer() {
        this.conquer = 0;
    }

    /**
     * 增加指定征服层数，结果不超过上限值。
     */
    public void addConquer(int add) {
        this.conquer = Math.min(conquer + add, MAX_CONQUER);
    }

    /**
     * 减少指定征服层数，结果不低于下限值。
     */
    public void subConquer(int sub) {
        this.conquer = Math.max(conquer - sub, MIN_CONQUER);
    }

    /**
     * 从源能力对象复制征服层数。
     */
    public void copyFrom(PlayerConquer source) {
        this.conquer = source.conquer;
    }

    /**
     * 将当前征服层数写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("conquer", conquer);
    }

    /**
     * 从复合标签读取并恢复征服层数。
     */
    public void loadNBTdata(CompoundTag nbt) {
        conquer = nbt.getInt("conquer");
    }
}
