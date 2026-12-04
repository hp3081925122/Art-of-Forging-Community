package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.effects.BoltReserveEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 储矢左键发射请求（客户端 -> 服务端），无负载，服务端自行校验手持物与冷却。
 */
public class BoltReserveFireC2SPacket {
    public BoltReserveFireC2SPacket() {
    }

    public BoltReserveFireC2SPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer sender = supplier.get().getSender();
        if (sender != null) {
            BoltReserveEffect.fireLoaded(sender);
        }
        return true;
    }
}
