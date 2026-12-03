package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.effects.GauntletFlurryEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端上报拳套长按左键状态的数据包。
 */
public class GauntletHoldC2SPacket {
    private final boolean holding;

    public GauntletHoldC2SPacket(boolean holding) {
        this.holding = holding;
    }

    public GauntletHoldC2SPacket(FriendlyByteBuf buf) {
        this.holding = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.holding);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                GauntletFlurryEffect.setHoldingAttack(sender, this.holding);
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
