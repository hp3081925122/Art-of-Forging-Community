package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.effect.CritEffect;

/**
 * 拦截 Tetra 原生实体暴击（CritEffect.critEntity）：
 * 取消其在 CriticalHitEvent 中硬编码读取主手并独立乘算暴击倍率的旧路径，
 * 统一交由 TetraNativeDamageEffectsHandler 在 TetraWeaponAttackEvent.Damage 基础增伤乘区中按真实攻击武器结算；
 * 原版跳劈暴击、背刺（backstab）以及挖掘暴击（critBlock）保持不变。
 */
@Mixin(value = CritEffect.class, remap = false)
public class CritEffectMixin {
    @Inject(method = "critEntity", at = @At("HEAD"), cancellable = true)
    private static void artOfForging$delegateCritToTetraWeaponAttackEvent(
            CriticalHitEvent event,
            ItemStack itemStack,
            int critLevel,
            CallbackInfo ci
    ) {
        ci.cancel();
    }
}
