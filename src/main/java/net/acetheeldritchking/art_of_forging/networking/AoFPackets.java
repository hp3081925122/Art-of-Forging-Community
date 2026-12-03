package net.acetheeldritchking.art_of_forging.networking;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.networking.packet.LifeStealParticlesS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.SoulChargedParticlesS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 模组网络通信管理类，负责创建网络通道、注册数据包并提供消息发送辅助方法。
 */
public class AoFPackets {
    // 模组简单网络通道单例
    private static SimpleChannel INSTANCE;

    // 数据包自增编号计数器
    private static int packetId = 0;

    /**
     * 分配并返回下一个数据包编号，同时自增计数器。
     */
    private static int id() {
        return packetId++;
    }

    /**
     * 构建模组网络通道并按方向注册所有自定义数据包。
     */
    public static void register() {
        // 创建命名通道并配置协议版本与双端版本兼容策略
        SimpleChannel net = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(ArtOfForging.MOD_ID,
                        "aof_packets"))
                .networkProtocolVersion(() -> "1.0")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        // 服务端发往客户端的数据包注册

        // 注册生命窃取环形粒子同步数据包
        net.messageBuilder(LifeStealParticlesS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(LifeStealParticlesS2CPacket::new)
                .encoder(LifeStealParticlesS2CPacket::toBytes)
                .consumerMainThread(LifeStealParticlesS2CPacket::handle)
                .add();

        // 注册灵魂充能环形粒子同步数据包
        net.messageBuilder(SoulChargedParticlesS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SoulChargedParticlesS2CPacket::new)
                .encoder(SoulChargedParticlesS2CPacket::toBytes)
                .consumerMainThread(SoulChargedParticlesS2CPacket::handle)
                .add();
    }

    /**
     * 通过网络通道发送数据包（当前内部实际向服务端方向发送）。
     */
    public static <MSG> void sendToClient(MSG message) {
        INSTANCE.sendToServer(message);
    }

    /**
     * 向指定服务端玩家发送数据包。
     */
    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /**
     * 向正在追踪指定生物实体的所有客户端分发数据包。
     */
    public static <MGS> void sendToEntity(MGS message, LivingEntity entity) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), message);
    }
}
