package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.acetheeldritchking.art_of_forging.util.LancePlayerAccess;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 追踪玩家切换到骑枪时的独立举枪进度计时器，避免突刺重置冷却导致第一人称长枪剧烈上下跳动。
 */
@Mixin(Player.class)
public abstract class PlayerLanceMixin implements LancePlayerAccess {
    @Unique
    private int artOfForging$itemSwapTicker;

    @Shadow
    public abstract float getCurrentItemAttackStrengthDelay();

    @Override
    public float artOfForging$getItemSwapScale(float partialTick) {
        float delay = Math.max(1.0F, this.getCurrentItemAttackStrengthDelay());
        return Mth.clamp((this.artOfForging$itemSwapTicker + partialTick) / delay, 0.0F, 1.0F);
    }

    @Inject(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/entity/player/Player;attackStrengthTicker:I",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void artOfForging$incrementItemSwapTicker(CallbackInfo ci) {
        this.artOfForging$itemSwapTicker++;
    }

    @Inject(method = "resetAttackStrengthTicker", at = @At("HEAD"))
    private void artOfForging$resetItemSwapTicker(CallbackInfo ci) {
        this.artOfForging$itemSwapTicker = 0;
    }
}
