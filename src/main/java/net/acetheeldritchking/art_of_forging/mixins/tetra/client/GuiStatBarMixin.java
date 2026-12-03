package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;

/**
 * 拦截 Tetra 属性统计栏更新逻辑，
 * 当统计栏标题对应本模组饰品栏专属词条（含自动生成的属性词条）时解析动态本地化名称、
 * 追加多语言【饰品】后缀并重新对齐布局。
 */
@Mixin(value = GuiStatBar.class, remap = false)
public abstract class GuiStatBarMixin {
    // 影子字段：统计栏标题对应的语言键
    @Shadow
    protected String labelKey;

    // 影子字段：统计栏左侧/右侧显示的标题文本控件
    @Shadow
    protected GuiString labelString;

    // 影子方法：根据最新标题宽度重新排列标题与子指示器位置
    @Shadow
    protected abstract void realign();

    // 在统计栏完成数据更新后刷新饰品词条显示名与后缀并重新对齐，避免文本与子指示器重叠
    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$appendCurioSuffixOnUpdate(
            Player player,
            ItemStack currentStack,
            ItemStack previewStack,
            String slot,
            String improvement,
            CallbackInfo ci
    ) {
        if (CurioEffectDisplayHelper.isCurioLabelKey(this.labelKey)) {
            String resolved = CurioEffectDisplayHelper.resolveDisplayNameForLabelKey(this.labelKey, I18n.get(this.labelKey));
            this.labelString.setString(resolved);
            this.realign();
        }
    }
}
