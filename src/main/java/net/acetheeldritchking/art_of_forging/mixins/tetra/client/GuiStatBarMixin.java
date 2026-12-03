package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.gui.stats.GuiStats;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;

import java.util.List;

/**
 * 拦截 Tetra 属性统计栏显示与更新逻辑：
 * 1. 当统计栏标题对应本模组饰品栏专属词条时解析动态本地化名称并追加【饰品】后缀；
 * 2. 允许横扫主条在仅存在挂靠小词条（如全息球单独预览鬼妖村正改进）时仍保持可见；
 * 3. 在 updateIndicators 完成后刷新组合悬停提示，确保主条首帧即包含最新小词条信息。
 */
@Mixin(value = GuiStatBar.class, remap = false)
public abstract class GuiStatBarMixin {
    // 影子字段：统计栏标题对应的语言键
    @Shadow
    protected String labelKey;

    // 影子字段：统计栏左侧/右侧显示的标题文本控件
    @Shadow
    protected GuiString labelString;

    @Shadow
    protected GuiStatIndicator[] indicators;

    @Shadow
    protected List<Component> tooltip;

    @Shadow
    protected List<Component> extendedTooltip;

    // 影子方法：根据最新标题宽度重新排列标题与子指示器位置
    @Shadow
    protected abstract void realign();

    @Shadow
    protected abstract List<Component> getCombinedTooltip(Player player, ItemStack itemStack);

    @Shadow
    protected abstract List<Component> getCombinedTooltipExtended(Player player, ItemStack itemStack);

    // 若横扫主条自身为 0 但挂靠了已激活的小词条（如「截云」），仍显示横扫主条以便工作台与全息球展示该小词条
    @Inject(method = "shouldShow", at = @At("RETURN"), cancellable = true)
    private void artOfForging$showSweepingBarWhenIndicatorActive(
            Player player,
            ItemStack currentStack,
            ItemStack previewStack,
            String slot,
            String improvement,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            return;
        }
        if ((Object) this != GuiStats.sweeping || this.indicators == null || player == null) {
            return;
        }
        for (GuiStatIndicator indicator : this.indicators) {
            if (indicator != null && (indicator.isActive(player, currentStack)
                    || (!previewStack.isEmpty() && indicator.isActive(player, previewStack)))) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    // 在统计栏完成数据与子指示器更新后刷新饰品后缀与组合悬停提示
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
        if (this.indicators != null && this.indicators.length > 0 && player != null) {
            ItemStack tooltipStack = !previewStack.isEmpty() ? previewStack : currentStack;
            this.tooltip = this.getCombinedTooltip(player, tooltipStack);
            this.extendedTooltip = this.getCombinedTooltipExtended(player, tooltipStack);
        }
    }
}
