package net.acetheeldritchking.art_of_forging.networking.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 生命窃取粒子特效的服务端到客户端同步数据包，用于在客户端指定坐标生成环形粒子。
 */
public class LifeStealParticlesS2CPacket {
    // 粒子生成中心点的世界坐标分量
    private final double xPos;
    private final double yPos;
    private final double zPos;

    /**
     * 根据粒子生成的世界坐标构造数据包实例。
     */
    public LifeStealParticlesS2CPacket(double xPos, double yPos, double zPos) {
        this.xPos = xPos;
        this.yPos = yPos;
        this.zPos = zPos;
    }

    /**
     * 从网络字节缓冲区按顺序反序列化读取三维坐标。
     */
    public LifeStealParticlesS2CPacket(FriendlyByteBuf buf) {
        this.xPos = buf.readDouble();
        this.yPos = buf.readDouble();
        this.zPos = buf.readDouble();
    }

    /**
     * 将三维坐标按顺序写入网络字节缓冲区以便传输。
     */
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(xPos);
        buf.writeDouble(yPos);
        buf.writeDouble(zPos);
    }

    /**
     * 在客户端主线程工作队列中调度执行生命窃取粒子特效渲染。
     */
    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();

        // 切回客户端主线程执行服务端下发的粒子生成逻辑
        context.enqueueWork(() -> {
            LifeStealPacketHandler.doLifestealParticles(this.xPos, this.yPos, this.zPos);
        });
        return true;
    }
}
