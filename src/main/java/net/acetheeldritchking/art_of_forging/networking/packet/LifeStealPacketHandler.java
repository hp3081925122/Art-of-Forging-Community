package net.acetheeldritchking.art_of_forging.networking.packet;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * 生命窃取粒子数据包的客户端处理器，负责在目标位置渲染环形扩散的红黑渐变粒子。
 */
public class LifeStealPacketHandler {
    /**
     * 在客户端当前世界中，以指定三维坐标为中心生成一圈向外扩散的生命窃取尘埃粒子。
     */
    public static void doLifestealParticles(double xPos, double yPos, double zPos) {
        Level world = Minecraft.getInstance().level;
        // 仅在客户端已加载世界时执行粒子生成
        if (world != null) {
            // 配置圆环半径、角度步长及水平向外扩散速度倍率
            double radius = 0.7;
            double angleIncrement = 2.0 * Math.toRadians(0.5 / radius);
            int speedFactor = 10;

            // 沿完整圆周按角度步进计算偏移并添加红转黑渐变粒子
            for (double angle = 0; angle < Math.PI * 2; angle += angleIncrement) {
                double offsetX = radius * Math.sin(angle);
                double offsetZ = radius * Math.cos(angle);

                double targetX = xPos + offsetX;
                double targetY = yPos;
                double targetZ = zPos + offsetZ;

                world.addParticle(new DustColorTransitionOptions
                                (new Vector3f(0.78F, 0.18F, 0.18F),
                                        new Vector3f(0.0F, 0.0F, 0.0F), 1.0F),
                        targetX, targetY, targetZ,
                        offsetX * speedFactor, 0.15D, offsetZ * speedFactor);
            }
        }
    }
}
