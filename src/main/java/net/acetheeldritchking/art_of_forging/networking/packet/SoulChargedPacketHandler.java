package net.acetheeldritchking.art_of_forging.networking.packet;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

/**
 * 灵魂充能粒子数据包的客户端处理器，负责在目标位置渲染向内汇聚的灵魂火焰环形特效。
 */
public class SoulChargedPacketHandler {
    /**
     * 在客户端当前世界中，以指定三维坐标为中心生成一圈向中心收缩的灵魂火焰粒子。
     */
    public static void doSoulParticles(double xPos, double yPos, double zPos) {
        Level world = Minecraft.getInstance().level;
        // 仅在客户端已加载世界时执行粒子生成
        if (world != null) {
            // 配置圆环半径、角度步长及负向汇聚速度倍率
            double radius = 2;
            double angleIncrement = 2.0 * Math.toRadians(0.5 / radius);
            int speedFactor = -10;

            // 沿完整圆周按角度步进计算偏移并添加向中心飞行的灵魂火焰粒子
            for (double angle = 0; angle < Math.PI * 2; angle += angleIncrement) {
                double offsetX = radius * Math.sin(angle);
                double offsetZ = radius * Math.cos(angle);

                double targetX = xPos + offsetX;
                double targetY = yPos;
                double targetZ = zPos + offsetZ;

                world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        targetX, targetY, targetZ, offsetX * speedFactor,
                        0.15D, offsetZ * speedFactor);
            }
        }
    }
}
