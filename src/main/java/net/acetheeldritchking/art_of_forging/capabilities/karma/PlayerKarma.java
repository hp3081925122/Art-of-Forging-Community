package net.acetheeldritchking.art_of_forging.capabilities.karma;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家业力能力数据类，用于记录与持久化玩家因击杀行为累积的善恶业力值。
 */
public class PlayerKarma {
    // ==================== 能力数值与边界常量 ====================
    /** 当前业力值，正负分别对应幸运与厄运倾向 */
    private int karma;
    /** 业力值上限 */
    private final int MAX_KARMA = 5;
    /** 业力值下限 */
    private final int MIN_KARMA = -5;

    /**
     * 获取当前业力值。
     */
    public int getKarma() {
        return karma;
    }

    /**
     * 直接设置业力值并返回更新后的数值。
     */
    public int setKarma(int set) {
        this.karma = set;
        return karma;
    }

    /**
     * 将业力值重置为零。
     */
    public void resetKarma() {
        this.karma = 0;
    }

    /**
     * 增加指定业力值，结果不超过上限值。
     */
    public void addKarma(int add) {
        this.karma = Math.min(karma + add, MAX_KARMA);
    }

    /**
     * 减少指定业力值，结果不低于下限值。
     */
    public void subKarma(int sub) {
        this.karma = Math.max(karma - sub, MIN_KARMA);
    }

    /**
     * 从源能力对象复制业力值。
     */
    public void copyFrom(PlayerKarma source) {
        this.karma = source.karma;
    }

    /**
     * 将当前业力值写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("karma", karma);
    }

    /**
     * 从复合标签读取并恢复业力值。
     */
    public void loadNBTdata(CompoundTag nbt) {
        karma = nbt.getInt("karma");
    }
}
