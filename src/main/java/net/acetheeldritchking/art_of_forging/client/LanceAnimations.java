package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * 骑枪第一人称与第三人称动画变换器：
 * 完整还原高版本长矛的左键突刺前戳、右键抬枪蓄势、架枪冲锋疲劳微颤与命中回弹反馈动画，
 * 并针对 Tetra 单头模块化武器手持基准角进行精确校准。
 */
public final class LanceAnimations {
    // 第一人称：Tetra modular_single 默认后仰约 20°，高版本长矛前倾 10°，需向前校准 30°
    private static final float FIRST_PERSON_PITCH_CALIBRATION = -30.0F;
    // 第三人称：Tetra modular_single 默认相对高版本长矛偏转约 -10°，微调对齐枪尖朝向
    private static final float THIRD_PERSON_PITCH_CALIBRATION = 10.0F;

    private LanceAnimations() {
    }

    private static float progress(float time, float start, float end) {
        return Mth.clamp(Mth.inverseLerp(time, start, end), 0.0F, 1.0F);
    }

    private static float hitFeedbackAmount(float ticksSinceFeedbackStart) {
        if (ticksSinceFeedbackStart <= 0.0F || ticksSinceFeedbackStart > 12.0F) {
            return 0.0F;
        }
        return 0.4F * (Ease.outQuart(progress(ticksSinceFeedbackStart, 1.0F, 3.0F))
                - Ease.inOutSine(progress(ticksSinceFeedbackStart, 3.0F, 10.0F)));
    }

    /**
     * 第三人称持枪待机与右键架枪手臂姿态变换。
     */
    public static void thirdPersonHandUse(
            ModelPart arm,
            ModelPart head,
            boolean holdingInRightArm,
            ItemStack item,
            boolean isFallFlying,
            float swimAmount,
            float ticksUsingItem,
            boolean isUsingItem,
            InteractionHand useItemHand
    ) {
        int invert = holdingInRightArm ? 1 : -1;
        arm.yRot = -0.1F * invert + head.yRot;
        arm.xRot = (float) (-Math.PI / 2.0D) + head.xRot + 0.8F;
        if (isFallFlying || swimAmount > 0.0F) {
            arm.xRot -= 0.9599311F;
        }

        arm.yRot = (float) (Math.PI / 180.0D) * Mth.clamp((180.0F / (float) Math.PI) * arm.yRot, -60.0F, 60.0F);
        arm.xRot = (float) (Math.PI / 180.0D) * Mth.clamp((180.0F / (float) Math.PI) * arm.xRot, -120.0F, 30.0F);

        if (ticksUsingItem > 0.0F
                && (!isUsingItem || useItemHand == (holdingInRightArm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND))
                && LanceChargeEffect.hasLanceCharge(item)) {
            UseParams params = UseParams.compute(ticksUsingItem);
            arm.yRot += -invert * params.swayScaleFast * (float) (Math.PI / 180.0D) * params.swayIntensity;
            arm.zRot += -invert * params.swayScaleSlow * (float) (Math.PI / 180.0D) * params.swayIntensity * 0.5F;
            arm.xRot += (float) (Math.PI / 180.0D) * (
                    -40.0F * params.raiseProgressStart
                            + 30.0F * params.raiseProgressMiddle
                            - 20.0F * params.raiseProgressEnd
                            + 20.0F * params.lowerProgress
                            + 10.0F * params.raiseBackProgress
                            + 0.6F * params.swayScaleSlow * params.swayIntensity
            );
        }
    }

    /**
     * 第三人称右键架枪冲锋武器模型变换（含枪尖前探、疲劳晃动与命中回弹）。
     */
    public static void thirdPersonUseItem(
            float attackTime,
            float ticksSinceKineticHitFeedback,
            PoseStack poseStack,
            float timeHeld,
            HumanoidArm arm
    ) {
        if (timeHeld <= 0.0F) {
            return;
        }
        float attack = Ease.inQuad(progress(attackTime, 0.05F, 0.2F));
        float retract = Ease.inOutExpo(progress(attackTime, 0.4F, 1.0F));
        UseParams params = UseParams.compute(timeHeld);
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        float raiseModified = 1.0F - Ease.outBack(1.0F - params.raiseProgress);
        float hitFeedback = hitFeedbackAmount(ticksSinceKineticHitFeedback);

        poseStack.translate(
                0.0D,
                -hitFeedback * 0.4D,
                -LanceChargeEffect.FORWARD_MOVEMENT * (raiseModified - params.raiseBackProgress) + hitFeedback
        );
        poseStack.rotateAround(
                Axis.XN.rotationDegrees(70.0F * (params.raiseProgress - params.raiseBackProgress)
                        - 40.0F * (attack - retract)
                        - THIRD_PERSON_PITCH_CALIBRATION),
                0.0F,
                -0.03125F,
                0.125F
        );
        poseStack.rotateAround(
                Axis.YP.rotationDegrees(invert * 90.0F * (params.raiseProgress - params.swayProgress + 3.0F * retract + attack)),
                0.0F,
                0.0F,
                0.125F
        );
    }

    /**
     * 第三人称左键突刺挥臂动画（收臂蓄力 -> 向前猛刺 -> 回正）。
     */
    public static void thirdPersonAttackHand(HumanoidModel<?> model, HumanoidArm arm, float attackTime) {
        model.rightArm.yRot -= model.body.yRot;
        model.leftArm.yRot -= model.body.yRot;
        model.leftArm.xRot -= model.body.yRot;
        float prepare = Ease.inOutSine(progress(attackTime, 0.0F, 0.05F));
        float attack = Ease.inQuad(progress(attackTime, 0.05F, 0.2F));
        float retract = Ease.inOutExpo(progress(attackTime, 0.4F, 1.0F));
        ModelPart targetArm = arm == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
        targetArm.xRot += (90.0F * prepare - 120.0F * attack + 30.0F * retract) * (float) (Math.PI / 180.0D);
    }

    /**
     * 第三人称左键突刺武器前送与压枪变换。
     */
    public static void thirdPersonAttackItem(float attackTime, PoseStack poseStack) {
        if (attackTime <= 0.0F) {
            return;
        }
        float attack = Ease.inQuad(progress(attackTime, 0.05F, 0.2F));
        float retract = Ease.inOutExpo(progress(attackTime, 0.4F, 1.0F));
        poseStack.rotateAround(Axis.XN.rotationDegrees(70.0F * (attack - retract)), 0.0F, -0.125F, 0.125F);
        poseStack.translate(0.0F, LanceChargeEffect.FORWARD_MOVEMENT * (attack - retract), 0.0F);
    }

    /**
     * 第一人称右键架枪冲锋动画变换（含抬枪、横平、疲劳微颤、垂枪与命中回弹）。
     */
    public static void firstPersonUse(
            float ticksSinceKineticHitFeedback,
            PoseStack poseStack,
            float timeHeld,
            HumanoidArm arm
    ) {
        UseParams params = UseParams.compute(timeHeld);
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(
                invert * (
                        params.raiseProgress * 0.15F
                                + params.raiseProgressEnd * -0.05F
                                + params.swayProgress * -0.1F
                                + params.swayScaleSlow * 0.005F
                ),
                params.raiseProgress * -0.075F + params.raiseProgressMiddle * 0.075F + params.swayScaleFast * 0.01F,
                params.raiseProgressStart * 0.05F + params.raiseProgressEnd * -0.05F + params.swayScaleSlow * 0.005F
        );
        poseStack.rotateAround(
                Axis.XP.rotationDegrees(
                        FIRST_PERSON_PITCH_CALIBRATION
                                - 65.0F * Ease.inOutBack(params.raiseProgress)
                                - 35.0F * params.lowerProgress
                                + 100.0F * params.raiseBackProgress
                                - 0.5F * params.swayScaleFast
                ),
                0.0F,
                0.1F,
                0.0F
        );
        poseStack.rotateAround(
                Axis.YN.rotationDegrees(
                        invert * (-90.0F * progress(params.raiseProgress, 0.5F, 0.55F)
                                + 90.0F * params.swayProgress
                                + 2.0F * params.swayScaleSlow)
                ),
                invert * 0.15F,
                0.0F,
                0.0F
        );
        poseStack.translate(0.0F, -hitFeedbackAmount(ticksSinceKineticHitFeedback), 0.0F);
    }

    /**
     * 第一人称左键突刺与待机基准角变换。
     */
    public static void firstPersonAttack(float attack, PoseStack poseStack, int invert) {
        float startingAmount = Ease.inOutSine(progress(attack, 0.0F, 0.05F));
        float middleAmount = Ease.outBack(progress(attack, 0.05F, 0.2F));
        float endingAmount = Ease.inOutExpo(progress(attack, 0.4F, 1.0F));
        poseStack.translate(
                invert * 0.1F * (startingAmount - middleAmount),
                -0.075F * (startingAmount - endingAmount),
                0.65F * (startingAmount - middleAmount)
        );
        poseStack.mulPose(Axis.XP.rotationDegrees(FIRST_PERSON_PITCH_CALIBRATION - 70.0F * (startingAmount - endingAmount)));
        poseStack.translate(0.0D, 0.0D, -0.25D * (endingAmount - middleAmount));
    }

    /**
     * 骑枪右键架枪冲锋各阶段归一化进度参数。
     */
    private record UseParams(
            float raiseProgress,
            float raiseProgressStart,
            float raiseProgressMiddle,
            float raiseProgressEnd,
            float swayProgress,
            float lowerProgress,
            float raiseBackProgress,
            float swayIntensity,
            float swayScaleSlow,
            float swayScaleFast
    ) {
        private static UseParams compute(float time) {
            int finishRaisingTick = LanceChargeEffect.CHARGE_DELAY_TICKS;
            int finishSwayingTick = LanceChargeEffect.DISMOUNT_MAX_TICKS + finishRaisingTick;
            int startSwayingTick = Math.max(finishRaisingTick, finishSwayingTick - 20);
            int finishLoweringTick = LanceChargeEffect.KNOCKBACK_MAX_TICKS + finishRaisingTick;
            int startLoweringTick = Math.max(finishSwayingTick, finishLoweringTick - 40);
            int finishRaisingBackTick = LanceChargeEffect.DAMAGE_MAX_TICKS + finishRaisingTick;

            float raiseProgress = progress(time, 0.0F, (float) finishRaisingTick);
            float raiseProgressStart = progress(raiseProgress, 0.0F, 0.5F);
            float raiseProgressMiddle = progress(raiseProgress, 0.5F, 0.8F);
            float raiseProgressEnd = progress(raiseProgress, 0.8F, 1.0F);
            float swayProgress = progress(time, (float) startSwayingTick, (float) finishSwayingTick);
            float lowerProgress = Ease.outCubic(Ease.inOutElastic(progress(time - 20.0F, (float) startLoweringTick, (float) finishLoweringTick)));
            float raiseBackProgress = progress(time, (float) (finishRaisingBackTick - 5), (float) finishRaisingBackTick);
            float swayIntensity = 2.0F * Ease.outCirc(swayProgress) - 2.0F * Ease.inCirc(raiseBackProgress);
            float swayScaleSlow = Mth.sin(time * 19.0F * (float) (Math.PI / 180.0D)) * swayIntensity;
            float swayScaleFast = Mth.sin(time * 30.0F * (float) (Math.PI / 180.0D)) * swayIntensity;
            return new UseParams(
                    raiseProgress,
                    raiseProgressStart,
                    raiseProgressMiddle,
                    raiseProgressEnd,
                    swayProgress,
                    lowerProgress,
                    raiseBackProgress,
                    swayIntensity,
                    swayScaleSlow,
                    swayScaleFast
            );
        }
    }

    /**
     * 骑枪动画缓动函数集合（与高版本原版长矛曲线保持一致）。
     */
    private static final class Ease {
        private static float cube(float x) {
            return x * x * x;
        }

        private static float inQuad(float x) {
            return x * x;
        }

        private static float inOutSine(float x) {
            return -(Mth.cos((float) Math.PI * x) - 1.0F) / 2.0F;
        }

        private static float outBack(float x) {
            return 1.0F + 2.70158F * cube(x - 1.0F) + 1.70158F * Mth.square(x - 1.0F);
        }

        private static float outQuart(float x) {
            return 1.0F - Mth.square(Mth.square(1.0F - x));
        }

        private static float outCubic(float x) {
            return 1.0F - cube(1.0F - x);
        }

        private static float inOutExpo(float x) {
            if (x < 0.5F) {
                return x == 0.0F ? 0.0F : (float) (Math.pow(2.0D, 20.0D * x - 10.0D) / 2.0D);
            }
            return x == 1.0F ? 1.0F : (float) ((2.0D - Math.pow(2.0D, -20.0D * x + 10.0D)) / 2.0D);
        }

        private static float outCirc(float x) {
            return (float) Math.sqrt(Math.max(0.0F, 1.0F - Mth.square(x - 1.0F)));
        }

        private static float inCirc(float x) {
            return (float) (-Math.sqrt(Math.max(0.0F, 1.0F - x * x))) + 1.0F;
        }

        private static float inOutElastic(float x) {
            if (x <= 0.0F) {
                return 0.0F;
            }
            if (x >= 1.0F) {
                return 1.0F;
            }
            double sin = Math.sin((20.0D * x - 11.125D) * (Math.PI * 4.0D / 9.0D));
            return x < 0.5F
                    ? (float) (-(Math.pow(2.0D, 20.0D * x - 10.0D) * sin) / 2.0D)
                    : (float) (Math.pow(2.0D, -20.0D * x + 10.0D) * sin / 2.0D + 1.0D);
        }

        private static float inOutBack(float x) {
            if (x < 0.5F) {
                return 4.0F * x * x * (7.189819F * x - 2.5949094F) / 2.0F;
            }
            float dt = 2.0F * x - 2.0F;
            return (dt * dt * (3.5949094F * dt + 2.5949094F) + 2.0F) / 2.0F;
        }
    }
}
