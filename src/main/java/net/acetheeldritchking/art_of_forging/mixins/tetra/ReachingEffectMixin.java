package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.effect.ReachingEffect;

/**
 * 拦截 Tetra 原生延伸/长臂增伤（ReachingEffect.onLivingDamage）：
 * 取消其在 ItemEffectHandler 中硬编码读取主手并独立乘算伤害的旧路径，
 * 统一交由 TetraNativeDamageEffectsHandler 在 TetraWeaponAttackEvent.Damage 基础增伤乘区中按真实攻击武器结算；
 * 挖掘速度加成（onBreakSpeed）与工具提示公式（getOffset / getMultiplier）保持不变。
 */
@Mixin(value = ReachingEffect.class, remap = false)
public class ReachingEffectMixin {
    @Inject(method = "onLivingDamage", at = @At("HEAD"), cancellable = true)
    private static void artOfForging$delegateReachingToTetraWeaponAttackEvent(
            LivingDamageEvent event,
            int level,
            float efficiency,
            CallbackInfo ci
    ) {
        ci.cancel();
    }
}
