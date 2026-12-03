package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiRect;
import se.mickelus.mutil.gui.impl.GuiVerticalLayoutGroup;
import se.mickelus.tetra.gui.ZOffsetGui;
import se.mickelus.tetra.gui.stats.sorting.IStatSorter;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSortPopover;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 为全息球排序下拉弹窗添加自适应屏幕高度的按行窗口裁剪、鼠标滚轮上下滚动与右侧细滚动条，
 * 避免排序项过多时超出屏幕底部，同时保持左侧 Shift 数字快捷键提示不被裁剪。
 */
@Mixin(value = HoloSortPopover.class, remap = false)
public abstract class HoloSortPopoverMixin extends ZOffsetGui {
    @Unique
    private static final int ROW_SPACING = 3;
    @Unique
    private static final int ROW_STRIDE = 13;
    @Unique
    private static final int PADDING = 6;
    @Unique
    private static final int SCROLLBAR_WIDTH = 2;
    @Unique
    private static final int SCROLLBAR_GAP = 4;
    @Unique
    private static final int MIN_VISIBLE_ROWS = 4;
    @Unique
    private static final int MAX_VISIBLE_ROWS = 12;
    @Unique
    private static final int VERTICAL_SCREEN_RESERVE = 96;

    @Shadow
    @Final
    private GuiVerticalLayoutGroup items;

    @Shadow
    @Final
    private GuiElement backdrop;

    @Unique
    private final List<GuiElement> artOfForging$allItems = new ArrayList<>();

    @Unique
    private int artOfForging$scrollOffset = 0;

    @Unique
    private int artOfForging$visibleRows = 0;

    @Unique
    private int artOfForging$baseContentWidth = 0;

    @Unique
    private GuiRect artOfForging$scrollTrack;

    @Unique
    private GuiRect artOfForging$scrollThumb;

    protected HoloSortPopoverMixin(int x, int y, double z) {
        super(x, y, z);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void artOfForging$initScrollbar(int x, int y, Consumer<IStatSorter> onSelect, CallbackInfo ci) {
        this.artOfForging$scrollTrack = new GuiRect(0, PADDING, SCROLLBAR_WIDTH, 10, 0xFFFFFF);
        this.artOfForging$scrollTrack.setOpacity(0.16F);
        this.artOfForging$scrollTrack.setVisible(false);
        this.addChild(this.artOfForging$scrollTrack);

        this.artOfForging$scrollThumb = new GuiRect(0, PADDING, SCROLLBAR_WIDTH, 10, 0xFFFFFF);
        this.artOfForging$scrollThumb.setOpacity(0.78F);
        this.artOfForging$scrollThumb.setVisible(false);
        this.addChild(this.artOfForging$scrollThumb);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$captureScrollItems(IStatSorter[] sorters, CallbackInfo ci) {
        this.artOfForging$allItems.clear();
        this.artOfForging$allItems.addAll(this.items.getChildren());
        this.artOfForging$baseContentWidth = Math.max(0, this.getWidth() - PADDING * 2);
        this.artOfForging$scrollOffset = 0;
        this.artOfForging$applyScrollWindow();
    }

    @Inject(method = "onShow", at = @At("TAIL"))
    private void artOfForging$refreshOnShow(CallbackInfo ci) {
        this.artOfForging$applyScrollWindow();
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double distance) {
        if (!this.isVisible() || !this.hasFocus()) {
            return false;
        }
        int maxOffset = Math.max(0, this.artOfForging$allItems.size() - this.artOfForging$visibleRows);
        if (maxOffset > 0 && distance != 0.0D) {
            int step = distance > 0.0D ? -1 : 1;
            int next = Math.max(0, Math.min(maxOffset, this.artOfForging$scrollOffset + step));
            if (next != this.artOfForging$scrollOffset) {
                this.artOfForging$scrollOffset = next;
                this.artOfForging$applyScrollWindow();
            }
        }
        // 吞掉弹窗区域内的滚轮事件，避免同时滚动背后的变体列表
        return true;
    }

    @Unique
    private void artOfForging$applyScrollWindow() {
        int total = this.artOfForging$allItems.size();
        int guiHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int maxByScreen = Math.max(
                MIN_VISIBLE_ROWS,
                (guiHeight - VERTICAL_SCREEN_RESERVE - PADDING * 2 + ROW_SPACING) / ROW_STRIDE);
        this.artOfForging$visibleRows = Math.min(total, Math.min(MAX_VISIBLE_ROWS, maxByScreen));

        int maxOffset = Math.max(0, total - this.artOfForging$visibleRows);
        this.artOfForging$scrollOffset = Math.max(0, Math.min(this.artOfForging$scrollOffset, maxOffset));

        for (int i = 0; i < total; i++) {
            GuiElement child = this.artOfForging$allItems.get(i);
            boolean inWindow = i >= this.artOfForging$scrollOffset
                    && i < this.artOfForging$scrollOffset + this.artOfForging$visibleRows;
            if (!inWindow && child.hasFocus()) {
                // 滚出视野前主动失焦，避免再次滚回时残留高亮色
                child.updateFocusState(0, 0, -99999, -99999);
            }
            child.setVisible(inWindow);
            if (inWindow) {
                child.setY((i - this.artOfForging$scrollOffset) * ROW_STRIDE);
            }
        }

        int contentHeight = this.artOfForging$visibleRows == 0
                ? 0
                : this.artOfForging$visibleRows * ROW_STRIDE - ROW_SPACING;
        boolean scrollable = maxOffset > 0;
        int extraWidth = scrollable ? (SCROLLBAR_GAP + SCROLLBAR_WIDTH) : 0;

        this.items.setHeight(contentHeight);
        this.setHeight(contentHeight + PADDING * 2);
        this.setWidth(this.artOfForging$baseContentWidth + PADDING * 2 + extraWidth);
        this.backdrop.setHeight(this.getHeight());
        this.backdrop.setWidth(this.getWidth());

        if (this.artOfForging$scrollTrack != null && this.artOfForging$scrollThumb != null) {
            if (!scrollable) {
                this.artOfForging$scrollTrack.setVisible(false);
                this.artOfForging$scrollThumb.setVisible(false);
            } else {
                int trackX = PADDING + this.artOfForging$baseContentWidth + SCROLLBAR_GAP;
                int trackHeight = Math.max(8, contentHeight);
                int thumbHeight = Math.max(10, Math.round((float) trackHeight * this.artOfForging$visibleRows / (float) total));
                int thumbTravel = Math.max(0, trackHeight - thumbHeight);
                int thumbY = PADDING + Math.round((float) thumbTravel * this.artOfForging$scrollOffset / (float) maxOffset);

                this.artOfForging$scrollTrack.setX(trackX);
                this.artOfForging$scrollTrack.setY(PADDING);
                this.artOfForging$scrollTrack.setHeight(trackHeight);
                this.artOfForging$scrollTrack.setVisible(true);

                this.artOfForging$scrollThumb.setX(trackX);
                this.artOfForging$scrollThumb.setY(thumbY);
                this.artOfForging$scrollThumb.setHeight(thumbHeight);
                this.artOfForging$scrollThumb.setVisible(true);
            }
        }
    }
}
