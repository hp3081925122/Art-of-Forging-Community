package net.acetheeldritchking.art_of_forging.util;

import net.minecraft.world.phys.Vec3;

/**
 * 服务端玩家已知客户端移动访问接口（注入到 ServerPlayer）：
 * 用于精准获取玩家奔跑、骑乘或滑翔时的服务端真实位移速度，驱动骑枪绝对速度冲锋结算。
 */
public interface LanceServerPlayerAccess {
    /** 获取服务端最近记录的客户端位移向量（单位：格/刻）。 */
    Vec3 artOfForging$getKnownMovement();

    /** 更新服务端记录的客户端位移向量（单位：格/刻）。 */
    void artOfForging$setKnownMovement(Vec3 movement);
}
