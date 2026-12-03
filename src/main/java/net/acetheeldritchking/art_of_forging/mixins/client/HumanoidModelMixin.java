package net.acetheeldritchking.art_of_forging.mixins.client;

import net.acetheeldritchking.art_of_forging.client.LanceClientController;
import net.acetheeldritchking.art_of_forging.client.WhirlwindClientController;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截人形实体模型动画计算：
 * 1. 当玩家施放旋风巨斧旋风斩时，覆写双臂角度为双手水平平握巨斧的大风车回旋姿态；
 * 2. 当实体持有或架起骑枪时，套用高版本持枪与冲锋晃动姿态，并接管左键突刺挥臂动作。
 */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void artOfForging$applyCustomArmPoses(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
        LanceClientController.applyThirdPersonArmPose(self, entity);
        WhirlwindClientController.applyWhirlwindArmPose(self, entity);
    }

    @Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void artOfForging$applyLanceAttackAnimation(T entity, float ageInTicks, CallbackInfo ci) {
        if (LanceClientController.applyThirdPersonAttackPose((HumanoidModel<?>) (Object) this, entity)) {
            ci.cancel();
        }
    }
}
