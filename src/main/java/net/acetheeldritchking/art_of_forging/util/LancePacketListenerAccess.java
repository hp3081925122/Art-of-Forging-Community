package net.acetheeldritchking.art_of_forging.util;

/**
 * 服务端网络连接处理器扩展接口（注入到 ServerGamePacketListenerImpl）：
 * 接收客户端刻末通知，在本刻未收到移动包时自动将玩家已知移动归零，防止停步后残留冲锋速度。
 */
public interface LancePacketListenerAccess {
    /** 处理客户端刻末同步信号。 */
    void artOfForging$handleLanceClientTickEnd();
}
