package net.acetheeldritchking.art_of_forging.client.holo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import se.mickelus.mutil.gui.GuiClickable;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiStringSmall;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 全息球部件详情页中的独立小词条容器。
 * 将当前激活的所有挂靠小词条自动换行排布为主属性条下方的紧凑标签；
 * 当小词条超过 4 行时自动启用翻页按钮与悬停滚轮切换，防止撑出屏幕底部。
 */
public class HoloIndicatorStripGui extends GuiElement {
    // 与 HoloStatsGui 五列主属性条总跨度对齐（4 * 68 + 59 = 331）
    public static final int STRIP_WIDTH = 331;
    // 每页最多同时显示的小词条行数（约可同屏容纳 35~40 个常规长度词条）
    private static final int MAX_VISIBLE_ROWS = 4;
    // 分隔标题栏高度
    private static final int HEADER_HEIGHT = 7;
    // 标签横向间距与行间距
    private static final int CHIP_GAP_X = 3;
    private static final int CHIP_GAP_Y = 2;
    private static final int ROW_STEP = HoloIndicatorChipGui.CHIP_HEIGHT + CHIP_GAP_Y;

    private final GuiStringSmall headerLabel;
    private final GuiElement chipContainer;
    private final GuiClickable prevButton;
    private final GuiClickable nextButton;
    private final GuiStringSmall pageLabel;
    private final GuiStringSmall prevText;
    private final GuiStringSmall nextText;

    private List<List<HoloIndicatorChipGui>> wrappedRows = Collections.emptyList();
    private int currentPage = 0;
    private int totalPages = 0;
    private int contentHeight = 0;
    private int dividerStartX = 0;
    private int dividerEndX = STRIP_WIDTH;

    public HoloIndicatorStripGui(int x, int y) {
        super(x, y, STRIP_WIDTH, 0);

        this.headerLabel = new GuiStringSmall(0, 0, "", 0x888888);
        addChild(this.headerLabel);

        this.chipContainer = new GuiElement(0, HEADER_HEIGHT, STRIP_WIDTH, 0);
        addChild(this.chipContainer);

        this.prevText = new GuiStringSmall(1, 0, "<", 0xAAAAAA);
        this.prevButton = new GuiClickable(0, -1, 7, 7, () -> changePage(-1)) {
            @Override
            protected void onFocus() {
                prevText.setColor(0xFFFFAA);
            }

            @Override
            protected void onBlur() {
                prevText.setColor(0xAAAAAA);
            }
        };
        this.prevButton.addChild(this.prevText);
        this.prevButton.setVisible(false);
        addChild(this.prevButton);

        this.pageLabel = new GuiStringSmall(0, 0, "", 0x999999);
        this.pageLabel.setVisible(false);
        addChild(this.pageLabel);

        this.nextText = new GuiStringSmall(1, 0, ">", 0xAAAAAA);
        this.nextButton = new GuiClickable(0, -1, 7, 7, () -> changePage(1)) {
            @Override
            protected void onFocus() {
                nextText.setColor(0xFFFFAA);
            }

            @Override
            protected void onBlur() {
                nextText.setColor(0xAAAAAA);
            }
        };
        this.nextButton.addChild(this.nextText);
        this.nextButton.setVisible(false);
        addChild(this.nextButton);

        setVisible(false);
    }

    /**
     * 使用最新收集的独立小词条标签列表刷新排版与高度。
     */
    public void setChips(List<HoloIndicatorChipGui> chips, boolean resetPage) {
        if (chips == null || chips.isEmpty()) {
            this.wrappedRows = Collections.emptyList();
            this.totalPages = 0;
            this.currentPage = 0;
            this.contentHeight = 0;
            this.chipContainer.clearChildren();
            this.chipContainer.setHeight(0);
            this.prevButton.setVisible(false);
            this.nextButton.setVisible(false);
            this.pageLabel.setVisible(false);
            setHeight(0);
            setVisible(false);
            return;
        }

        // 更新分区小标题并计算分隔线起始横坐标
        String title = I18n.get("art_of_forging.holo.indicator.section", chips.size());
        this.headerLabel.setString(title);
        int titleHalfWidth = (int) Math.ceil(Minecraft.getInstance().font.width(title) / 2.0);
        this.dividerStartX = titleHalfWidth + 4;

        // 按可用总宽度自动换行分组
        List<List<HoloIndicatorChipGui>> rows = new ArrayList<>();
        List<HoloIndicatorChipGui> currentRow = new ArrayList<>();
        int cursorX = 0;
        for (HoloIndicatorChipGui chip : chips) {
            int chipWidth = chip.getWidth();
            if (!currentRow.isEmpty() && cursorX + chipWidth > STRIP_WIDTH) {
                rows.add(currentRow);
                currentRow = new ArrayList<>();
                cursorX = 0;
            }
            chip.setX(cursorX);
            currentRow.add(chip);
            cursorX += chipWidth + CHIP_GAP_X;
        }
        if (!currentRow.isEmpty()) {
            rows.add(currentRow);
        }

        this.wrappedRows = rows;
        this.totalPages = (int) Math.ceil(rows.size() / (double) MAX_VISIBLE_ROWS);
        if (resetPage) {
            this.currentPage = 0;
        } else {
            this.currentPage = Math.max(0, Math.min(this.currentPage, this.totalPages - 1));
        }

        setVisible(true);
        rebuildVisiblePage();
    }

    /**
     * 返回当前小词条区域占用的总像素高度（无词条时为 0）。
     */
    public int getContentHeight() {
        return this.contentHeight;
    }

    @Override
    public boolean onMouseScroll(double mouseX, double mouseY, double distance) {
        // 仅在启用了分页且鼠标直接悬停在小词条区域内时响应滚轮翻页，避免干扰改进列表的横向滚动
        if (isVisible() && this.totalPages > 1 && hasFocus() && distance != 0) {
            changePage(distance < 0 ? 1 : -1);
            return true;
        }
        return super.onMouseScroll(mouseX, mouseY, distance);
    }

    @Override
    public void draw(GuiGraphics graphics, int refX, int refY, int screenWidth, int screenHeight, int mouseX, int mouseY, float opacity) {
        if (!isVisible()) {
            return;
        }
        float effectiveOpacity = Math.max(0f, Math.min(1f, opacity * getOpacity()));
        if (effectiveOpacity > 0.01f && this.dividerEndX > this.dividerStartX + 4) {
            int lineY = refY + this.y + 2;
            int alpha = Math.max(0, Math.min(255, Math.round(255f * 0.24f * effectiveOpacity)));
            graphics.fill(refX + this.x + this.dividerStartX, lineY, refX + this.x + this.dividerEndX, lineY + 1, (alpha << 24) | 0xFFFFFF);
        }
        super.draw(graphics, refX, refY, screenWidth, screenHeight, mouseX, mouseY, opacity);
    }

    private void changePage(int delta) {
        if (this.totalPages <= 1) {
            return;
        }
        int next = (this.currentPage + delta) % this.totalPages;
        if (next < 0) {
            next += this.totalPages;
        }
        if (next != this.currentPage) {
            this.currentPage = next;
            rebuildVisiblePage();
        }
    }

    private void rebuildVisiblePage() {
        this.chipContainer.clearChildren();
        int startRow = this.currentPage * MAX_VISIBLE_ROWS;
        int endRow = Math.min(this.wrappedRows.size(), startRow + MAX_VISIBLE_ROWS);
        int visibleRowCount = Math.max(0, endRow - startRow);

        for (int r = startRow; r < endRow; r++) {
            int localY = (r - startRow) * ROW_STEP;
            for (HoloIndicatorChipGui chip : this.wrappedRows.get(r)) {
                chip.setY(localY);
                this.chipContainer.addChild(chip);
            }
        }

        // 多页时按最大可见行数固定容器高度，避免翻到最后一页时下方按钮上下跳动
        int layoutRows = this.totalPages > 1 ? MAX_VISIBLE_ROWS : visibleRowCount;
        int rowsHeight = layoutRows > 0 ? (layoutRows - 1) * ROW_STEP + HoloIndicatorChipGui.CHIP_HEIGHT : 0;
        this.chipContainer.setHeight(rowsHeight);
        this.contentHeight = layoutRows > 0 ? HEADER_HEIGHT + rowsHeight : 0;
        setHeight(this.contentHeight);

        if (this.totalPages > 1) {
            String pageStr = (this.currentPage + 1) + "/" + this.totalPages;
            this.pageLabel.setString(pageStr);
            int pageHalfWidth = (int) Math.ceil(Minecraft.getInstance().font.width(pageStr) / 2.0);
            int nextX = STRIP_WIDTH - 7;
            int pageX = nextX - pageHalfWidth - 2;
            int prevX = pageX - 8;

            this.prevButton.setX(prevX);
            this.pageLabel.setX(pageX);
            this.nextButton.setX(nextX);
            this.prevButton.setVisible(true);
            this.pageLabel.setVisible(true);
            this.nextButton.setVisible(true);
            this.dividerEndX = prevX - 3;
        } else {
            this.prevButton.setVisible(false);
            this.pageLabel.setVisible(false);
            this.nextButton.setVisible(false);
            this.dividerEndX = STRIP_WIDTH;
        }
    }
}
