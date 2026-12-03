package net.acetheeldritchking.art_of_forging.mixins.client;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 解除客户端右键架起骑枪时的原版使用物品 0.2 倍移动减速与疾跑禁用限制，
 * 使玩家在长按右键架枪冲锋期间可保持正常移速、起跑与持续疾跑（复刻高版本长矛与 Spear Legacy 逻辑）。
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerLanceMixin {
    @Unique
    private static final Logger ART_OF_FORGING$LOGGER = LogUtils.getLogger();

    @Unique
    private boolean artOfForging$lanceSprintBypassActive;

    @Redirect(
            method = {"aiStep", "canStartSprinting"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"
            )
    )
    private boolean artOfForging$allowLanceSprintWhileUsing(LocalPlayer player) {
        boolean using = player.isUsingItem();
        if (using && LanceChargeEffect.hasLanceCharge(player.getUseItem())) {
            if (!this.artOfForging$lanceSprintBypassActive) {
                this.artOfForging$lanceSprintBypassActive = true;
                ART_OF_FORGING$LOGGER.debug("Lance charge active: bypassed LocalPlayer item-use slowdown and sprint lock for {}",
                        player.getUseItem().getItem());
            }
            return false;
        }
        if (this.artOfForging$lanceSprintBypassActive) {
            this.artOfForging$lanceSprintBypassActive = false;
            ART_OF_FORGING$LOGGER.debug("Lance charge ended: restored default LocalPlayer item-use movement behavior");
        }
        return using;
    }
}
