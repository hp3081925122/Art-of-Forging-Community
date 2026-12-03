package net.acetheeldritchking.art_of_forging.capabilities.soulCharge;

import net.minecraft.nbt.CompoundTag;

/**
 * 玩家灵魂充能能力数据类，用于记录与持久化击杀生物累积的灵魂充能点数。
 */
public class PlayerSoulCharge {
    // ==================== 能力数值与边界常量 ====================
    /** 当前灵魂充能点数 */
    private int soul_charge;
    /** 灵魂充能点数上限 */
    private final int MAX_CHARGE = 5;
    /** 灵魂充能点数下限 */
    private final int MIN_CHARGE = 0;

    /**
     * 获取当前灵魂充能点数。
     */
    public int getSoulCharge() {
        return soul_charge;
    }

    /**
     * 直接设置灵魂充能点数并返回更新后的数值。
     */
    public int setSoulCharge(int set) {
        this.soul_charge = set;
        return soul_charge;
    }

    /**
     * 将灵魂充能点数重置为零。
     */
    public void resetSoulCharge() {
        this.soul_charge = 0;
    }

    /**
     * 增加指定灵魂充能点数，结果不超过上限值。
     */
    public void addSoulCharge(int add) {
        this.soul_charge = Math.min(soul_charge + add, MAX_CHARGE);
    }

    /**
     * 按传入值调整灵魂充能点数，并确保结果不低于下限值。
     */
    public void subSoulCharge(int sub) {
        this.soul_charge = Math.max(soul_charge + sub, MIN_CHARGE);
    }

    /**
     * 从源能力对象复制灵魂充能点数。
     */
    public void copyFrom(PlayerSoulCharge source) {
        this.soul_charge = source.soul_charge;
    }

    /**
     * 将当前灵魂充能点数写入复合标签用于持久化存储。
     */
    public void saveNBTdata(CompoundTag nbt) {
        nbt.putInt("soul_charge", soul_charge);
    }

    /**
     * 从复合标签读取并恢复灵魂充能点数。
     */
    public void loadNBTdata(CompoundTag nbt) {
        soul_charge = nbt.getInt("soul_charge");
    }
}
