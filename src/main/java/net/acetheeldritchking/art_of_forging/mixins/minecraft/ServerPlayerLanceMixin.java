package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.acetheeldritchking.art_of_forging.util.LanceServerPlayerAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 为服务端玩家存储最近一次客户端上报的真实位移向量（单位：格/刻），并在开始骑乘时清零。
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerLanceMixin implements LanceServerPlayerAccess {
    @Unique
    private Vec3 artOfForging$lastKnownClientMovement = Vec3.ZERO;

    @Override
    public Vec3 artOfForging$getKnownMovement() {
        return this.artOfForging$lastKnownClientMovement;
    }

    @Override
    public void artOfForging$setKnownMovement(Vec3 movement) {
        this.artOfForging$lastKnownClientMovement = movement != null ? movement : Vec3.ZERO;
    }

    @Inject(
            method = "startRiding",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;positionRider(Lnet/minecraft/world/entity/Entity;)V"
            )
    )
    private void artOfForging$resetKnownMovementOnRide(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        this.artOfForging$lastKnownClientMovement = Vec3.ZERO;
    }
}
