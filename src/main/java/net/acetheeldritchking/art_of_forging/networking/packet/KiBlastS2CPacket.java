package net.acetheeldritchking.art_of_forging.networking.packet;

import net.acetheeldritchking.art_of_forging.client.KiBlastRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 元气弹视觉同步数据包（服务端 -> 客户端）：生成、命中爆散、静默消失。
 */
public class KiBlastS2CPacket {
    public static final byte ACTION_SPAWN = 0;
    public static final byte ACTION_BURST = 1;
    public static final byte ACTION_REMOVE = 2;

    private final byte action;
    private final int id;
    private final double x;
    private final double y;
    private final double z;
    private final float vx;
    private final float vy;
    private final float vz;
    private final int rgb;

    public KiBlastS2CPacket(byte action, int id, Vec3 pos, Vec3 velocity, int rgb) {
        this.action = action;
        this.id = id;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.vx = (float) velocity.x;
        this.vy = (float) velocity.y;
        this.vz = (float) velocity.z;
        this.rgb = rgb;
    }

    public KiBlastS2CPacket(FriendlyByteBuf buf) {
        this.action = buf.readByte();
        this.id = buf.readVarInt();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.vx = buf.readFloat();
        this.vy = buf.readFloat();
        this.vz = buf.readFloat();
        this.rgb = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeVarInt(this.id);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.vx);
        buf.writeFloat(this.vy);
        buf.writeFloat(this.vz);
        buf.writeInt(this.rgb);
    }

    public byte getAction() {
        return this.action;
    }

    public int getId() {
        return this.id;
    }

    public Vec3 getPos() {
        return new Vec3(this.x, this.y, this.z);
    }

    public Vec3 getVelocity() {
        return new Vec3(this.vx, this.vy, this.vz);
    }

    public int getRgb() {
        return this.rgb;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KiBlastRenderer.handlePacket(this));
        return true;
    }
}
