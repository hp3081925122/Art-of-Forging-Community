package net.acetheeldritchking.art_of_forging.capabilities.subjugation;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家镇压连击能力数据类，用于记录与持久化连续攻击目标累积的镇压层数。
 */
public class PlayerSubjugation {
    // ==================== 能力数值与边界常量 ====================
    /** 当前镇压连击层数 */
    private int subjugation;
    /** 镇压连击层数上限 */
    private final int MAX_SUBJUGATION = 10;
    /** 镇压连击层数下限 */
    private final int MIN_SUBJUGATION = 0;

    /**
     * 获取当前镇压连击层数。
     */
    public int getSubjugation() {
        return subjugation;
    }

    /**
     * 直接设置镇压连击层数并返回更新后的数值。
     */
    public int setSubjugation(int set) {
        this.subjugation = set;
        return subjugation;
    }

    /**
     * 将镇压连击层数重置为零。
     */
    public void resetSubjugation() {
        this.subjugation = 0;
    }

    /**
     * 增加指定镇压连击层数，结果不超过上限值。
     */
    public void addSubjugation(int add) {
        this.subjugation = Math.min(subjugation + add, MAX_SUBJUGATION);
    }

    /**
     * 减少指定镇压连击层数，结果不低于下限值。
     */
    public void subSubjugation(int sub) {
        this.subjugation = Math.max(subjugation - sub, MIN_SUBJUGATION);
    }

    /**
     * 从源能力对象复制镇压连击层数。
     */
    public void copyFrom(PlayerSubjugation source) {
        this.subjugation = source.subjugation;
    }

    /**
     * 将当前镇压连击层数写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("subjugation", subjugation);
    }

    /**
     * 从复合标签读取并恢复镇压连击层数。
     */
    public void loadNBTdata(CompoundTag nbt) {
        subjugation = nbt.getInt("subjugation");
    }
}
