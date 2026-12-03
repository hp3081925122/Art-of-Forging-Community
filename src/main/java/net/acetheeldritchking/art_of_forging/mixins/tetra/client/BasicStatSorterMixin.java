package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.gui.stats.sorting.BasicStatSorter;

/**
 * 拦截 Tetra 全息球排序器名称读取方法，
 * 若排序项对应本模组饰品栏专属词条（含自动属性词条）则解析动态名称并追加多语言【饰品】后缀。
 */
@Mixin(value = BasicStatSorter.class, remap = false)
public class BasicStatSorterMixin {
    // 影子字段：排序项对应的语言键
    @Shadow
    private String name;

    // 返回排序器名称前解析饰品词条显示名并拼接后缀
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void artOfForging$appendCurioSuffixOnGetName(CallbackInfoReturnable<String> cir) {
        if (CurioEffectDisplayHelper.isCurioLabelKey(this.name)) {
            cir.setReturnValue(CurioEffectDisplayHelper.resolveDisplayNameForLabelKey(this.name, cir.getReturnValue()));
        }
    }
}
