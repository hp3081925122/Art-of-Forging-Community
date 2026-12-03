package net.acetheeldritchking.art_of_forging.mixins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.acetheeldritchking.art_of_forging.client.LanceClientController;
import net.acetheeldritchking.art_of_forging.client.WhirlwindClientController;
import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.acetheeldritchking.art_of_forging.util.LancePlayerAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 拦截第一人称手持渲染：
 * 1. 当玩家处于旋风斩状态并手动切回第一人称视角时，接管武器姿态执行围绕胸口的 360° 水平轨道旋斩；
 * 2. 当玩家持有骑枪时，接管第一人称左键突刺与右键架枪冲锋动画，并使用独立切枪进度防止突刺重置冷却导致剧烈下沉。
 */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Redirect(
            method = "renderArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/client/extensions/common/IClientItemExtensions;applyForgeHandTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/entity/HumanoidArm;Lnet/minecraft/world/item/ItemStack;FFF)Z",
                    remap = false
            )
    )
    private boolean artOfForging$applyFirstPersonCustomTransforms(
            IClientItemExtensions extensions,
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack itemInHand,
            float partialTick,
            float equipProcess,
            float swingProcess
    ) {
        if (WhirlwindClientController.applyFirstPersonTransform(poseStack, player, arm, partialTick)) {
            return true;
        }
        if (LanceClientController.applyFirstPersonTransform(poseStack, player, arm, itemInHand, partialTick, equipProcess, swingProcess)) {
            return true;
        }
        return extensions.applyForgeHandTransform(poseStack, player, arm, itemInHand, partialTick, equipProcess, swingProcess);
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"
            )
    )
    private float artOfForging$useLanceSwapScale(LocalPlayer player, float partialTick) {
        if (LanceChargeEffect.hasLanceCharge(player.getMainHandItem()) && player instanceof LancePlayerAccess access) {
            return access.artOfForging$getItemSwapScale(partialTick);
        }
        return player.getAttackStrengthScale(partialTick);
    }
}
