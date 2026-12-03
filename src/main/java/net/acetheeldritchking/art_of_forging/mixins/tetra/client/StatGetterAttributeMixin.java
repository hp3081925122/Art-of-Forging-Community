package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttribute;

/**
 * 拦截 Tetra 综合属性统计读取器，
 * 屏蔽模块化饰品上的原版及材料 attribute 显示，防止槽位预览或改良预览泄露无效材料属性。
 */
@Mixin(value = StatGetterAttribute.class, remap = false)
public class StatGetterAttributeMixin {
    // 禁止模块化饰品上下文中显示基于原始 attribute 的统计栏
    @Inject(method = "shouldShow", at = @At("HEAD"), cancellable = true)
    private void artOfForging$hideAttributeOnArtifact(
            Player player,
            ItemStack currentStack,
            ItemStack previewStack,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CurioEffectDisplayHelper.isModularArtifactStatContext(currentStack, previewStack)) {
            cir.setReturnValue(false);
        }
    }

    // 屏蔽模块化饰品按槽位直读 ItemModule.getAttributeModifiers 的原始属性数值
    @Inject(
            method = "getValue(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)D",
            at = @At("HEAD"),
            cancellable = true
    )
    private void artOfForging$zeroSlotAttributeOnArtifact(
            Player player,
            ItemStack itemStack,
            String slot,
            CallbackInfoReturnable<Double> cir
    ) {
        if (CurioEffectDisplayHelper.isModularArtifact(itemStack)) {
            cir.setReturnValue(0.0D);
        }
    }

    // 屏蔽模块化饰品按改良条目直读 ImprovementData.attributes 的原始属性数值
    @Inject(
            method = "getValue(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;Ljava/lang/String;)D",
            at = @At("HEAD"),
            cancellable = true
    )
    private void artOfForging$zeroImprovementAttributeOnArtifact(
            Player player,
            ItemStack itemStack,
            String slot,
            String improvement,
            CallbackInfoReturnable<Double> cir
    ) {
        if (CurioEffectDisplayHelper.isModularArtifact(itemStack)) {
            cir.setReturnValue(0.0D);
        }
    }
}
