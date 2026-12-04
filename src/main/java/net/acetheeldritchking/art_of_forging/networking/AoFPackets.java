package net.acetheeldritchking.art_of_forging.networking;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.networking.packet.GauntletActionS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.GauntletHoldC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceClientTickEndC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceHitFeedbackS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceJabC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.LifeStealParticlesS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.SoulChargedParticlesS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.BoltReserveFireC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.KiBlastS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.WhirlwindHoldC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.WhirlwindStateS2CPacket;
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

        // 注册拳套长按左键状态上报数据包（客户端 -> 服务端）
        net.messageBuilder(GauntletHoldC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(GauntletHoldC2SPacket::new)
                .encoder(GauntletHoldC2SPacket::toBytes)
                .consumerMainThread(GauntletHoldC2SPacket::handle)
                .add();

        // 注册拳套蓄力与出拳动作同步数据包（服务端 -> 客户端）
        net.messageBuilder(GauntletActionS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(GauntletActionS2CPacket::new)
                .encoder(GauntletActionS2CPacket::toBytes)
                .consumerMainThread(GauntletActionS2CPacket::handle)
                .add();

        // 注册旋风斩长按右键状态上报数据包（客户端 -> 服务端）
        net.messageBuilder(WhirlwindHoldC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(WhirlwindHoldC2SPacket::new)
                .encoder(WhirlwindHoldC2SPacket::toBytes)
                .consumerMainThread(WhirlwindHoldC2SPacket::handle)
                .add();

        // 注册旋风斩旋转状态广播数据包（服务端 -> 客户端）
        net.messageBuilder(WhirlwindStateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(WhirlwindStateS2CPacket::new)
                .encoder(WhirlwindStateS2CPacket::toBytes)
                .consumerMainThread(WhirlwindStateS2CPacket::handle)
                .add();

        // 注册元气弹视觉同步数据包（服务端 -> 客户端）
        net.messageBuilder(KiBlastS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(KiBlastS2CPacket::new)
                .encoder(KiBlastS2CPacket::toBytes)
                .consumerMainThread(KiBlastS2CPacket::handle)
                .add();

        // 注册储矢左键射出存箭数据包（客户端 -> 服务端）
        net.messageBuilder(BoltReserveFireC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(BoltReserveFireC2SPacket::new)
                .encoder(BoltReserveFireC2SPacket::toBytes)
                .consumerMainThread(BoltReserveFireC2SPacket::handle)
                .add();

        // 注册骑枪左键穿透突刺触发数据包（客户端 -> 服务端）
        net.messageBuilder(LanceJabC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(LanceJabC2SPacket::new)
                .encoder(LanceJabC2SPacket::toBytes)
                .consumerMainThread(LanceJabC2SPacket::handle)
                .add();

        // 注册骑枪客户端刻末同步数据包（客户端 -> 服务端，用于已知移动归零）
        net.messageBuilder(LanceClientTickEndC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(LanceClientTickEndC2SPacket::new)
                .encoder(LanceClientTickEndC2SPacket::toBytes)
                .consumerMainThread(LanceClientTickEndC2SPacket::handle)
                .add();

        // 注册骑枪冲锋命中回弹反馈数据包（服务端 -> 客户端）
        net.messageBuilder(LanceHitFeedbackS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(LanceHitFeedbackS2CPacket::new)
                .encoder(LanceHitFeedbackS2CPacket::toBytes)
                .consumerMainThread(LanceHitFeedbackS2CPacket::handle)
                .add();
    }

    /**
     * 通过网络通道发送数据包（当前内部实际向服务端方向发送）。
     */
    public static <MSG> void sendToClient(MSG message) {
        INSTANCE.sendToServer(message);
    }

    /**
     * 从客户端向服务端发送数据包。
     */
    public static <MSG> void sendToServer(MSG message) {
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

    /**
     * 向正在追踪指定生物实体的客户端及该实体自身发送数据包。
     */
    public static <MSG> void sendToTrackingAndSelf(MSG message, LivingEntity entity) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }
}
