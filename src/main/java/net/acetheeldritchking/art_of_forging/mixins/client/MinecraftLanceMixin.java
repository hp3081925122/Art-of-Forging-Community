package net.acetheeldritchking.art_of_forging.mixins.client;

import net.acetheeldritchking.art_of_forging.client.LanceClientController;
import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 客户端 Minecraft 左键攻击拦截 Mixin：
 * 1. 当主手持有携带「骑枪突刺」词条的武器时，将左键攻击转交骑枪穿透突刺逻辑；
 * 2. 阻止长按左键使用骑枪时错误进入挖掘方块状态（与高版本长矛一致）。
 */
@Mixin(Minecraft.class)
public abstract class MinecraftLanceMixin {
    @Shadow
    public LocalPlayer player;

    @Shadow
    public MultiPlayerGameMode gameMode;

    @Inject(
            method = "startAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/client/ForgeHooksClient;onClickInput(ILnet/minecraft/client/KeyMapping;Lnet/minecraft/world/InteractionHand;)Lnet/minecraftforge/client/event/InputEvent$InteractionKeyMappingTriggered;",
                    remap = false
            ),
            cancellable = true
    )
    private void artOfForging$handleLanceJabAttack(CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null
                && this.gameMode != null
                && this.gameMode.getPlayerMode() != GameType.SPECTATOR
                && LanceChargeEffect.hasLanceCharge(this.player.getItemInHand(InteractionHand.MAIN_HAND))) {
            cir.setReturnValue(LanceClientController.startJabAttack((Minecraft) (Object) this));
        }
    }

    @Redirect(
            method = "continueAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"
            )
    )
    private boolean artOfForging$preventLanceBlockBreaking(LocalPlayer localPlayer) {
        if (localPlayer.isUsingItem()) {
            return true;
        }
        return LanceChargeEffect.hasLanceCharge(localPlayer.getItemInHand(InteractionHand.MAIN_HAND));
    }
}
