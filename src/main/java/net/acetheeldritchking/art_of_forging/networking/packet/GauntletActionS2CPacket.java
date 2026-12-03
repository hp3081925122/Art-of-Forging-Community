package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.client.GauntletClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端向追踪玩家与自身客户端广播拳套蓄力与出拳动作的数据包（附带拳面材质 RGB 染色信息）。
 */
public class GauntletActionS2CPacket {
    // 动作类型常量：蓄力开始、蓄力取消、出拳释放、右键冲拳突进
    public static final byte ACTION_CHARGE_START = 0;
    public static final byte ACTION_CHARGE_STOP = 1;
    public static final byte ACTION_PUNCH_FIRE = 2;
    public static final byte ACTION_DASH_LAUNCH = 3;

    private final int entityId;
    private final byte action;
    private final byte handOrd;
    private final int maxChargeTicks;
    private final double x;
    private final double y;
    private final double z;
    private final float dx;
    private final float dy;
    private final float dz;
    private final int tintRgb;

    public GauntletActionS2CPacket(int entityId, byte action, byte handOrd, int maxChargeTicks,
                                   double x, double y, double z,
                                   float dx, float dy, float dz, int tintRgb) {
        this.entityId = entityId;
        this.action = action;
        this.handOrd = handOrd;
        this.maxChargeTicks = maxChargeTicks;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.tintRgb = tintRgb;
    }

    public GauntletActionS2CPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.action = buf.readByte();
        this.handOrd = buf.readByte();
        this.maxChargeTicks = buf.readVarInt();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.dx = buf.readFloat();
        this.dy = buf.readFloat();
        this.dz = buf.readFloat();
        this.tintRgb = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeByte(this.action);
        buf.writeByte(this.handOrd);
        buf.writeVarInt(this.maxChargeTicks);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.dx);
        buf.writeFloat(this.dy);
        buf.writeFloat(this.dz);
        buf.writeInt(this.tintRgb);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GauntletClientHandler.handleAction(this)));
        context.setPacketHandled(true);
        return true;
    }

    public int getEntityId() {
        return entityId;
    }

    public byte getAction() {
        return action;
    }

    public byte getHandOrd() {
        return handOrd;
    }

    public int getMaxChargeTicks() {
        return maxChargeTicks;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getDx() {
        return dx;
    }

    public float getDy() {
        return dy;
    }

    public float getDz() {
        return dz;
    }

    public int getTintRgb() {
        return tintRgb;
    }
}
