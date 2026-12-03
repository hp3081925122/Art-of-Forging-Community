package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;

/**
 * 拦截 Tetra 子词条指示器的标签读取方法，
 * 若子词条对应饰品栏专属效果则自动追加多语言【饰品】后缀。
 */
@Mixin(value = GuiStatIndicator.class, remap = false)
public class GuiStatIndicatorMixin {
    // 影子字段：子词条指示器使用的语言键
    @Shadow
    protected String label;

    // 返回指示器标签前判断并拼接饰品专属后缀
    @Inject(method = "getLabel", at = @At("RETURN"), cancellable = true)
    private void artOfForging$appendCurioSuffixOnGetLabel(CallbackInfoReturnable<String> cir) {
        if (CurioEffectDisplayHelper.isCurioLabelKey(this.label)) {
            cir.setReturnValue(CurioEffectDisplayHelper.appendCurioSuffix(cir.getReturnValue()));
        }
    }
}
