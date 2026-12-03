package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.effects.AdvancedSweepingEffect;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import se.mickelus.tetra.effect.TruesweepPacket;

/**
 * 拦截 Tetra 空挥真实横扫数据包处理（TruesweepPacket.handle）：
 * 当武器同时拥有「高级横扫」与「真实横扫」时，允许在奔跑、空中与水下空挥触发真实横扫。
 */
@Mixin(value = TruesweepPacket.class, remap = false)
public class TruesweepPacketMixin {
    @Redirect(
            method = "handle",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;onGround()Z",
                    remap = true
            ),
            remap = false
    )
    private boolean artOfForging$bypassTruesweepPacketOnGround(Player player) {
        return player.onGround() || AdvancedSweepingEffect.hasAdvancedSweeping(player.getMainHandItem());
    }

    @Redirect(
            method = "handle",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z",
                    remap = true
            ),
            remap = false
    )
    private boolean artOfForging$bypassTruesweepPacketSprinting(Player player) {
        return !AdvancedSweepingEffect.hasAdvancedSweeping(player.getMainHandItem()) && player.isSprinting();
    }
}
