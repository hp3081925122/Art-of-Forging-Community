package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.acetheeldritchking.art_of_forging.util.LancePacketListenerAccess;
import net.acetheeldritchking.art_of_forging.util.LanceServerPlayerAccess;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 拦截服务端玩家移动、载具移动与实体交互网络包：
 * 1. 记录玩家步行、疾跑与驾驶载具时的服务端真实位移，支持骑枪绝对速度动量冲锋；
 * 2. 当玩家主手持有骑枪武器时屏蔽原版实体交互攻击分支，统一交由骑枪穿透突刺包结算。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplLanceMixin implements LancePacketListenerAccess {
    @Shadow
    public ServerPlayer player;

    @Unique
    private boolean artOfForging$receivedMovementThisTick;

    @Unique
    @Nullable
    private Vec3 artOfForging$vehicleStartPos;

    @Override
    public void artOfForging$handleLanceClientTickEnd() {
        if (!this.artOfForging$receivedMovementThisTick && this.player instanceof LanceServerPlayerAccess access) {
            access.artOfForging$setKnownMovement(Vec3.ZERO);
        }
        this.artOfForging$receivedMovementThisTick = false;
    }

    @Redirect(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;setOnGroundWithKnownMovement(ZLnet/minecraft/world/phys/Vec3;)V"
            )
    )
    private void artOfForging$recordPlayerKnownMovement(ServerPlayer serverPlayer, boolean onGround, Vec3 movement) {
        serverPlayer.setOnGroundWithKnownMovement(onGround, movement);
        if (serverPlayer instanceof LanceServerPlayerAccess access) {
            access.artOfForging$setKnownMovement(movement);
            this.artOfForging$receivedMovementThisTick = true;
        }
    }

    @Inject(method = "handleMoveVehicle", at = @At("HEAD"))
    private void artOfForging$captureVehicleStartPosition(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        if (this.player != null) {
            Entity rootVehicle = this.player.getRootVehicle();
            if (rootVehicle != this.player && rootVehicle.getControllingPassenger() == this.player) {
                this.artOfForging$vehicleStartPos = rootVehicle.position();
                return;
            }
        }
        this.artOfForging$vehicleStartPos = null;
    }

    @Inject(
            method = "handleMoveVehicle",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;checkMovementStatistics(DDD)V"
            )
    )
    private void artOfForging$recordVehicleKnownMovement(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        if (this.artOfForging$vehicleStartPos != null && this.player instanceof LanceServerPlayerAccess access) {
            Entity rootVehicle = this.player.getRootVehicle();
            access.artOfForging$setKnownMovement(rootVehicle.position().subtract(this.artOfForging$vehicleStartPos));
            this.artOfForging$receivedMovementThisTick = true;
            this.artOfForging$vehicleStartPos = null;
        }
    }

    @Redirect(
            method = "handleInteract",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;dispatch(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket$Handler;)V"
            )
    )
    private void artOfForging$skipVanillaAttackForLance(
            ServerboundInteractPacket packet,
            ServerboundInteractPacket.Handler originalHandler
    ) {
        ServerPlayer currentPlayer = this.player;
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(InteractionHand hand) {
                originalHandler.onInteraction(hand);
            }

            @Override
            public void onInteraction(InteractionHand hand, Vec3 location) {
                originalHandler.onInteraction(hand, location);
            }

            @Override
            public void onAttack() {
                if (currentPlayer == null || !LanceChargeEffect.hasLanceCharge(currentPlayer.getMainHandItem())) {
                    originalHandler.onAttack();
                }
            }
        });
    }
}
