package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端向服务端发起骑枪左键穿透突刺攻击的数据包。
 */
public class LanceJabC2SPacket {
    public LanceJabC2SPacket() {
    }

    public LanceJabC2SPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            LanceChargeEffect.handleClientJabPacket(player);
        }
        return true;
    }
}
