package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ThrownModularItemEntity;

/**
 * 拦截 Tetra 投掷模块化武器命中实体时的前置暴击乘法（ThrownModularItemEntity.onHitEntity）：
 * 将前置 CritEffect.rollMultiplier 重定向为 1.0D，避免与 TetraWeaponAttackEvent.Damage 中的统一暴击基础乘区重复触发；
 * 投掷武器命中方块（onHitBlock）的破坏暴击逻辑不受影响。
 */
@Mixin(ThrownModularItemEntity.class)
public class ThrownModularItemEntityMixin {
    @Redirect(
            method = "onHitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/effect/CritEffect;rollMultiplier(Lnet/minecraft/util/RandomSource;Lse/mickelus/tetra/items/modular/IModularItem;Lnet/minecraft/world/item/ItemStack;)D",
                    remap = false
            )
    )
    private double artOfForging$deferThrownCritToTetraWeaponAttackEvent(
            RandomSource random,
            IModularItem item,
            ItemStack itemStack
    ) {
        return 1.0D;
    }
}
