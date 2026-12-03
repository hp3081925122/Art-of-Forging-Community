package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.client.WhirlwindClientController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 旋风斩旋转状态广播数据包（服务端 -> 追踪客户端与施法玩家自身）。
 */
public class WhirlwindStateS2CPacket {
    private final int entityId;
    private final boolean active;
    private final byte handOrd;
    private final float radius;

    public WhirlwindStateS2CPacket(int entityId, boolean active, InteractionHand hand, float radius) {
        this.entityId = entityId;
        this.active = active;
        this.handOrd = (byte) (hand == InteractionHand.OFF_HAND ? 1 : 0);
        this.radius = radius;
    }

    public WhirlwindStateS2CPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.active = buf.readBoolean();
        this.handOrd = buf.readByte();
        this.radius = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeBoolean(this.active);
        buf.writeByte(this.handOrd);
        buf.writeFloat(this.radius);
    }

    public int getEntityId() {
        return this.entityId;
    }

    public boolean isActive() {
        return this.active;
    }

    public InteractionHand getHand() {
        return this.handOrd == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public float getRadius() {
        return this.radius;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WhirlwindClientController.handleStatePacket(this));
        return true;
    }
}
