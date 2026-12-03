package net.acetheeldritchking.art_of_forging.mixins.client;

import net.acetheeldritchking.art_of_forging.client.LanceClientController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 扩展客户端准星拾取逻辑：持有骑枪时按骑枪实际穿透射程更新准星目标，提升远距突刺瞄准反馈。
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererLanceMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void artOfForging$pickLanceTarget(float partialTick, CallbackInfo ci) {
        Entity camera = this.minecraft.getCameraEntity();
        if (camera == null || this.minecraft.level == null || this.minecraft.player == null) {
            return;
        }
        HitResult hitResult = LanceClientController.pickLanceTarget(camera, partialTick, this.minecraft.player.getBlockReach());
        if (hitResult != null && hitResult.getType() != HitResult.Type.MISS) {
            this.minecraft.hitResult = hitResult;
            this.minecraft.crosshairPickEntity = hitResult instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
        }
    }
}
