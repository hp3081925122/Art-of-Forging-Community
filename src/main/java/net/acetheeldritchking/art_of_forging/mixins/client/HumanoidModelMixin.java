package net.acetheeldritchking.art_of_forging.mixins.client;

import net.acetheeldritchking.art_of_forging.client.WhirlwindClientController;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截人形实体模型动画计算末尾：
 * 当玩家正在施放旋风巨斧旋风斩时，覆写双臂角度为双手水平平握巨斧的大风车回旋姿态。
 */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void artOfForging$applyWhirlwindArmPose(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        WhirlwindClientController.applyWhirlwindArmPose((HumanoidModel<?>) (Object) this, entity);
    }
}
