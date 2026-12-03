package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.client.LanceClientController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端向客户端广播骑枪冲锋命中反馈（枪身回弹抖动动画与本地命中音效）的数据包。
 */
public class LanceHitFeedbackS2CPacket {
    private final int entityId;

    public LanceHitFeedbackS2CPacket(int entityId) {
        this.entityId = entityId;
    }

    public LanceHitFeedbackS2CPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
    }

    public int getEntityId() {
        return this.entityId;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LanceClientController.handleHitFeedback(this.entityId));
        return true;
    }
}
