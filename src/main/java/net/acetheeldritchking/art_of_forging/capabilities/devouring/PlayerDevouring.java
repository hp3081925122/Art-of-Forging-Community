package net.acetheeldritchking.art_of_forging.capabilities.devouring;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家吞噬诅咒能力数据类，用于记录与持久化未攻击目标时的吞噬累计进度。
 */
public class PlayerDevouring {
    // ==================== 能力数值与边界常量 ====================
    /** 当前吞噬累计值 */
    private int devour;
    /** 吞噬累计值上限 */
    private final int MAX_DEVOUR = 30;
    /** 吞噬累计值下限 */
    private final int MIN_DEVOUR = 0;

    /**
     * 获取当前吞噬累计值。
     */
    public int getDevour() {
        return devour;
    }

    /**
     * 增加指定吞噬累计值，结果不超过上限值。
     */
    public void addDevour(int add) {
        this.devour = Math.min(devour + add, MAX_DEVOUR);
    }

    /**
     * 减少指定吞噬累计值，结果不低于下限值。
     */
    public void subDevour(int sub) {
        this.devour = Math.max(devour - sub, MIN_DEVOUR);
    }

    /**
     * 直接设置吞噬累计值并返回更新后的数值。
     */
    public int setDevour(int set) {
        this.devour = set;
        return devour;
    }

    /**
     * 将吞噬累计值重置为零。
     */
    public void resetDevour() {
        this.devour = 0;
    }

    /**
     * 从源能力对象复制吞噬累计值。
     */
    public void copyFrom(PlayerDevouring source) {
        this.devour = source.devour;
    }

    /**
     * 将当前吞噬累计值写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("devouring", devour);
    }

    /**
     * 从复合标签读取并恢复吞噬累计值。
     */
    public void loadNBTdata(CompoundTag nbt) {
        devour = nbt.getInt("devouring");
    }
}
