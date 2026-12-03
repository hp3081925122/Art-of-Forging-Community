package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.events.TetraSweepEvent;
import net.acetheeldritchking.art_of_forging.util.AoFDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.effect.EffectHelper;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.effect.SweepingEffect;

/**
 * 拦截 Tetra 横扫（sweepAttack）与真实横扫（truesweep）：
 * 1. 将两种路径结算伤害时创建的伤害源统一替换为独立横扫伤害类型（art_of_forging:sweeping）；
 * 2. 在结算完成后发布统一的 TetraSweepEvent，供「截云」及后续横扫类小词条监听。
 */
@Mixin(value = SweepingEffect.class, remap = false)
public class SweepingEffectMixin {
    @Redirect(
            method = {
                    "lambda$sweepAttack$4(FLnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/entity/LivingEntity;)V",
                    "lambda$truesweep$7(FLnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/entity/LivingEntity;)V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;",
                    remap = true
            ),
            remap = false
    )
    private static DamageSource artOfForging$useSweepingPlayerDamageType(DamageSources sources, Player attacker) {
        return AoFDamageTypes.sweeping(attacker);
    }

    @Redirect(
            method = {
                    "lambda$sweepAttack$4(FLnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/entity/LivingEntity;)V",
                    "lambda$truesweep$7(FLnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/entity/LivingEntity;)V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/DamageSources;mobAttack(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/damagesource/DamageSource;",
                    remap = true
            ),
            remap = false
    )
    private static DamageSource artOfForging$useSweepingMobDamageType(DamageSources sources, LivingEntity attacker) {
        return AoFDamageTypes.sweeping(attacker);
    }

    @Inject(method = "sweepAttack", at = @At("TAIL"))
    private static void artOfForging$postSweepAttackEvent(
            ItemStack itemStack,
            LivingEntity target,
            LivingEntity attacker,
            int sweepingLevel,
            CallbackInfo ci
    ) {
        if (attacker == null || attacker.level().isClientSide) {
            return;
        }
        boolean trueSweep = EffectHelper.getEffectLevel(itemStack, ItemEffect.truesweep) > 0;
        float multiplier = sweepingLevel * 0.125F;
        float rawDamage = (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        float sweepDamage = Math.max(rawDamage, 1.0F);
        double range = 1.0D + EffectHelper.getEffectEfficiency(itemStack, ItemEffect.sweeping);
        MinecraftForge.EVENT_BUS.post(new TetraSweepEvent(
                TetraSweepEvent.SweepType.SWEEP_ATTACK,
                itemStack,
                attacker,
                target,
                sweepingLevel,
                multiplier,
                rawDamage,
                sweepDamage,
                range,
                trueSweep
        ));
    }

    @Inject(method = "truesweep", at = @At("TAIL"))
    private static void artOfForging$postTrueSweepEvent(
            ItemStack itemStack,
            LivingEntity attacker,
            boolean triggerVfx,
            CallbackInfo ci
    ) {
        if (attacker == null || attacker.level().isClientSide) {
            return;
        }
        int sweepingLevel = SweepingEffect.getSweepingLevel(itemStack);
        float multiplier = sweepingLevel * 0.125F;
        float rawDamage = (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        float sweepDamage = Math.max(rawDamage, 1.0F);
        double range = 2.0D + EffectHelper.getEffectEfficiency(itemStack, ItemEffect.sweeping);
        MinecraftForge.EVENT_BUS.post(new TetraSweepEvent(
                TetraSweepEvent.SweepType.TRUESWEEP,
                itemStack,
                attacker,
                null,
                sweepingLevel,
                multiplier,
                rawDamage,
                sweepDamage,
                range,
                true
        ));
    }
}
