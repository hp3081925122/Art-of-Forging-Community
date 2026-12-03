package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.util.LancePacketListenerAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 骑枪客户端刻末同步包：
 * 仅在玩家持有骑枪武器时于客户端刻末发送，用于在本刻无移动包到达时归零服务端已知移动向量。
 */
public class LanceClientTickEndC2SPacket {
    public LanceClientTickEndC2SPacket() {
    }

    public LanceClientTickEndC2SPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (player != null && player.connection instanceof LancePacketListenerAccess access) {
            access.artOfForging$handleLanceClientTickEnd();
        }
        return true;
    }
}
