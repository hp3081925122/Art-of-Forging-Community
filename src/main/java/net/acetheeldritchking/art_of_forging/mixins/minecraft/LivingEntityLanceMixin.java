package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.acetheeldritchking.art_of_forging.util.LanceLivingEntityAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

import javax.annotation.Nullable;

/**
 * 生物实体骑枪支持 Mixin：
 * 1. 暴露攻击冷却计时器读写及冲锋命中回弹时间戳记录；
 * 2. 调整骑枪左键突刺的挥动动画时长；
 * 3. 骑枪结算 hurt 时跳过原版固定 0.4 通用击退，由骑枪受击退抗性控制的可控击退统一接管。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLanceMixin extends Entity implements LanceLivingEntityAccess {
    @Shadow
    protected int attackStrengthTicker;

    @Shadow
    @Nullable
    public InteractionHand swingingArm;

    @Shadow
    public abstract ItemStack getItemInHand(InteractionHand hand);

    @Unique
    private long artOfForging$lastKineticHitFeedbackTime = Long.MIN_VALUE;

    protected LivingEntityLanceMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public int artOfForging$getAttackStrengthTicker() {
        return this.attackStrengthTicker;
    }

    @Override
    public void artOfForging$setAttackStrengthTicker(int value) {
        this.attackStrengthTicker = value;
    }

    @Override
    public void artOfForging$triggerKineticHitFeedback() {
        long now = this.level().getGameTime();
        if (this.artOfForging$lastKineticHitFeedbackTime < 0L || now - this.artOfForging$lastKineticHitFeedbackTime > 10L) {
            this.artOfForging$lastKineticHitFeedbackTime = now;
        }
    }

    @Override
    public float artOfForging$getTicksSinceKineticHitFeedback(float partialTick) {
        if (this.artOfForging$lastKineticHitFeedbackTime < 0L) {
            return 0.0F;
        }
        return (float) (this.level().getGameTime() - this.artOfForging$lastKineticHitFeedbackTime) + partialTick;
    }

    @ModifyConstant(method = "getCurrentSwingDuration", constant = @Constant(intValue = 6))
    private int artOfForging$modifyLanceSwingDuration(int original) {
        InteractionHand hand = this.swingingArm != null ? this.swingingArm : InteractionHand.MAIN_HAND;
        ItemStack stack = this.getItemInHand(hand);
        if (LanceChargeEffect.hasLanceCharge(stack)) {
            return LanceChargeEffect.getSwingDuration((LivingEntity) (Object) this, stack);
        }
        return original;
    }

    @Redirect(
            method = "hurt",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"
            )
    )
    private void artOfForging$suppressDefaultKnockbackDuringLanceHit(LivingEntity instance, double strength, double x, double z) {
        if (!LanceChargeEffect.isSuppressingDefaultKnockback()) {
            instance.knockback(strength, x, z);
        }
    }
}
