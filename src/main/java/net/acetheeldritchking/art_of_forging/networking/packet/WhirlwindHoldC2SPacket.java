package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.effects.WhirlwindCleaveEffect;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 旋风斩长按右键状态上报数据包（客户端 -> 服务端）。
 */
public class WhirlwindHoldC2SPacket {
    private final boolean holding;
    private final byte handOrd;

    public WhirlwindHoldC2SPacket(boolean holding, InteractionHand hand) {
        this.holding = holding;
        this.handOrd = (byte) (hand == InteractionHand.OFF_HAND ? 1 : 0);
    }

    public WhirlwindHoldC2SPacket(FriendlyByteBuf buf) {
        this.holding = buf.readBoolean();
        this.handOrd = buf.readByte();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.holding);
        buf.writeByte(this.handOrd);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            InteractionHand hand = this.handOrd == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            WhirlwindCleaveEffect.setWhirlwindHolding(sender, this.holding, hand);
        }
        return true;
    }
}
