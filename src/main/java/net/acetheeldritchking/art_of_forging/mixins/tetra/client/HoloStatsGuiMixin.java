package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloIndicatorChipGui;
import net.acetheeldritchking.art_of_forging.client.holo.HoloIndicatorCollector;
import net.acetheeldritchking.art_of_forging.client.holo.HoloIndicatorStripGui;
import net.acetheeldritchking.art_of_forging.client.holo.HoloStatsLayoutAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;

import java.util.List;

/**
 * 拦截全息球部件详情页的属性统计栏，
 * 在主属性条网格下方挂载独立的小词条标签区，使挂靠到主词条上的小词条直接可见且可单独悬停查看。
 */
@Mixin(value = HoloStatsGui.class, remap = false)
public abstract class HoloStatsGuiMixin implements HoloStatsLayoutAccess {
    @Shadow
    @Final
    private GuiElement barGroup;

    // 独立小词条容器（作为 barGroup 的同级子控件，避免影响 realignBars 对 barGroup 子项的类型强转）
    @Unique
    private HoloIndicatorStripGui artOfForging$indicatorStrip;

    // 当前可见主属性条与小词条区合计占用的像素高度
    @Unique
    private int artOfForging$totalContentHeight = 0;

    // 记录上一次刷新的物品与预览栈，切换部件时重置翻页，同一部件重绘时保留当前页码
    @Unique
    private ItemStack artOfForging$lastItemStack = ItemStack.EMPTY;

    @Unique
    private ItemStack artOfForging$lastPreviewStack = ItemStack.EMPTY;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void artOfForging$initIndicatorStrip(int x, int y, CallbackInfo ci) {
        HoloStatsGui self = (HoloStatsGui) (Object) this;
        self.setWidth(HoloIndicatorStripGui.STRIP_WIDTH);
        this.barGroup.setWidth(HoloIndicatorStripGui.STRIP_WIDTH);
        this.artOfForging$indicatorStrip = new HoloIndicatorStripGui(0, 0);
        self.addChild(this.artOfForging$indicatorStrip);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$updateIndicatorStrip(
            ItemStack itemStack,
            ItemStack previewStack,
            String slot,
            String improvement,
            Player player,
            CallbackInfo ci
    ) {
        HoloStatsGui self = (HoloStatsGui) (Object) this;
        if (this.artOfForging$indicatorStrip == null) {
            return;
        }
        if (!self.isVisible()) {
            this.artOfForging$indicatorStrip.setChips(List.of(), true);
            this.artOfForging$totalContentHeight = 0;
            this.artOfForging$lastItemStack = ItemStack.EMPTY;
            this.artOfForging$lastPreviewStack = ItemStack.EMPTY;
            return;
        }

        int barCount = this.barGroup.getNumChildren();
        int mainRows = barCount > 0 ? (barCount + 4) / 5 : 0;
        int mainHeight = mainRows > 0 ? (mainRows - 1) * 17 + 12 : 0;
        this.barGroup.setHeight(mainHeight);

        boolean sameTarget = ItemStack.matches(this.artOfForging$lastItemStack, itemStack)
                && ItemStack.matches(this.artOfForging$lastPreviewStack, previewStack);
        this.artOfForging$lastItemStack = itemStack.copy();
        this.artOfForging$lastPreviewStack = previewStack.copy();

        List<HoloIndicatorChipGui> chips = HoloIndicatorCollector.collect(this.barGroup, player, itemStack, previewStack);
        int stripY = mainRows > 0 ? mainHeight + 4 : 0;
        this.artOfForging$indicatorStrip.setY(stripY);
        this.artOfForging$indicatorStrip.setChips(chips, !sameTarget);

        this.artOfForging$totalContentHeight = this.artOfForging$indicatorStrip.isVisible()
                ? stripY + this.artOfForging$indicatorStrip.getContentHeight()
                : mainHeight;
        self.setHeight(Math.max(52, this.artOfForging$totalContentHeight));
    }

    @Override
    public int artOfForging$getTotalContentHeight() {
        return this.artOfForging$totalContentHeight;
    }
}
