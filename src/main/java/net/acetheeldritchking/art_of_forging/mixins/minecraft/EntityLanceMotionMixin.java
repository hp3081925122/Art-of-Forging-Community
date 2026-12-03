package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.acetheeldritchking.art_of_forging.util.LanceMotionAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 为实体维护基于上一刻位置差分的真实速度，供骑枪冲锋计算攻击者、坐骑与受击目标之间的相对速度。
 */
@Mixin(Entity.class)
public abstract class EntityLanceMotionMixin implements LanceMotionAccess {
    @Unique
    private Vec3 artOfForging$lastKnownSpeed = Vec3.ZERO;

    @Unique
    @Nullable
    private Vec3 artOfForging$lastKnownPosition;

    @Shadow
    public abstract Vec3 position();

    @Override
    public Vec3 artOfForging$getLastKnownSpeed() {
        return this.artOfForging$lastKnownSpeed;
    }

    @Override
    public void artOfForging$resetLastKnownPosition() {
        this.artOfForging$lastKnownPosition = null;
    }

    @Inject(method = "reapplyPosition", at = @At("HEAD"))
    private void artOfForging$resetKnownPosition(CallbackInfo ci) {
        this.artOfForging$lastKnownPosition = null;
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void artOfForging$computeLastKnownSpeed(CallbackInfo ci) {
        if (this.artOfForging$lastKnownPosition == null) {
            this.artOfForging$lastKnownPosition = this.position();
        }
        this.artOfForging$lastKnownSpeed = this.position().subtract(this.artOfForging$lastKnownPosition);
        this.artOfForging$lastKnownPosition = this.position();
    }
}
