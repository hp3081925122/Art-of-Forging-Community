package net.acetheeldritchking.art_of_forging.util;

import net.minecraft.world.phys.Vec3;

/**
 * 骑枪动量追踪接口（注入到 Entity）：
 * 为非玩家实体与载具提供基于上一刻位置差分的真实速度，避免服务端 deltaMovement 失真。
 */
public interface LanceMotionAccess {
    /** 获取上一游戏刻测得的实体位移速度（单位：格/刻）。 */
    Vec3 artOfForging$getLastKnownSpeed();

    /** 重置位置采样缓存（如传送或强制重置坐标时调用）。 */
    void artOfForging$resetLastKnownPosition();
}
