package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.client.holo.HoloPageArrowButtonGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiAttachment;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiStringOutline;
import se.mickelus.mutil.gui.animation.Applier;
import se.mickelus.mutil.gui.animation.KeyframeAnimation;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HolosphereEntryData;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemsGui;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * 为 Tetra 全息球 CRFT 物品选择页（HoloItemsGui）增加分页机制、左右翻页箭头与滚轮翻页：
 * 1. 每页固定展示 9 个物品（完美贴合 Tetra 320px 菱形对称九宫排布，彻底避免物品数超过 9 时溢出屏幕边缘）；
 * 2. 当条目总数超过 9 个时，在左右两侧显示 Tetra 风格几何箭头按钮，并在底部材料按钮下方显示页码（如 1 / 2）；
 * 3. 在物品总览界面支持鼠标滚轮上下翻页，点击具体物品或由工作台直达其他页物品时自动切至对应页并隐藏翻页控件。
 */
@Mixin(value = HoloItemsGui.class, remap = false)
public abstract class HoloItemsGuiMixin extends GuiElement {
    @Unique
    private static final Logger artOfForging$LOGGER = LogUtils.getLogger();

    @Unique
    private static final int artOfForging$ITEMS_PER_PAGE = 9;

    /** 翻页过渡动画时长（毫秒），无前置延迟且仅作用于物品容器，避免出现空白卡顿感 */
    @Unique
    private static final int artOfForging$PAGE_SWITCH_DURATION_MS = 80;

    /** 翻页时的水平微位移像素 */
    @Unique
    private static final float artOfForging$PAGE_SWITCH_OFFSET_X = 8.0F;

    /** 翻页首帧起始不透明度（避免归零导致连滚时白屏/空白） */
    @Unique
    private static final float artOfForging$PAGE_SWITCH_START_OPACITY = 0.45F;

    @Shadow
    @Final
    private GuiElement itemContainer;

    @Shadow
    @Final
    private KeyframeAnimation openAnimation;

    @Shadow
    protected abstract HoloItemGui createItem(HolosphereEntryData data, int index);

    @Unique
    private List<HolosphereEntryData> artOfForging$allEntries = Collections.emptyList();

    @Unique
    private int artOfForging$currentPage = 0;

    @Unique
    private int artOfForging$baseY = 0;

    @Unique
    @Nullable
    private String artOfForging$selectedItemKey = null;

    @Unique
    private HoloPageArrowButtonGui artOfForging$prevButton;

    @Unique
    private HoloPageArrowButtonGui artOfForging$nextButton;

    @Unique
    private GuiStringOutline artOfForging$pageLabel;

    @Unique
    private GuiElement artOfForging$scrollCatcher;

    @Unique
    private KeyframeAnimation artOfForging$pageNextAnimation;

    @Unique
    private KeyframeAnimation artOfForging$pagePrevAnimation;

    protected HoloItemsGuiMixin(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void artOfForging$initPaginationControls(
            int x,
            int y,
            int width,
            int height,
            Consumer<String> onItemSelect,
            Consumer<String> onSlotSelect,
            Runnable onMaterialsClick,
            CallbackInfo ci
    ) {
        this.artOfForging$baseY = y;

        // 独立轻量翻页动画：仅作用于 itemContainer，0ms 延迟 + 80ms 平滑滑入；
        // Applier.Opacity(float) 采用相对起点，配合手动设置起始不透明度可避开 mutil 内部 (int) 强转归零缺陷
        this.artOfForging$pageNextAnimation = new KeyframeAnimation(artOfForging$PAGE_SWITCH_DURATION_MS, this.itemContainer)
                .applyTo(new Applier.TranslateX(artOfForging$PAGE_SWITCH_OFFSET_X, 0.0F), new Applier.Opacity(1.0F));
        this.artOfForging$pagePrevAnimation = new KeyframeAnimation(artOfForging$PAGE_SWITCH_DURATION_MS, this.itemContainer)
                .applyTo(new Applier.TranslateX(-artOfForging$PAGE_SWITCH_OFFSET_X, 0.0F), new Applier.Opacity(1.0F));

        // 左侧翻页箭头（与中间行菱形垂直居中对齐，避开最外侧菱形热区）
        this.artOfForging$prevButton = new HoloPageArrowButtonGui(
                -156,
                21,
                false,
                "art_of_forging.holo.page.prev",
                () -> this.artOfForging$stepPage(-1)
        );
        this.artOfForging$prevButton.setAttachment(GuiAttachment.topCenter);
        this.artOfForging$prevButton.setVisible(false);
        this.addChild(this.artOfForging$prevButton);

        // 右侧翻页箭头
        this.artOfForging$nextButton = new HoloPageArrowButtonGui(
                158,
                21,
                true,
                "art_of_forging.holo.page.next",
                () -> this.artOfForging$stepPage(1)
        );
        this.artOfForging$nextButton.setAttachment(GuiAttachment.topCenter);
        this.artOfForging$nextButton.setVisible(false);
        this.addChild(this.artOfForging$nextButton);

        // 底部居中页码文本（位于材料菱形按钮正下方）
        this.artOfForging$pageLabel = new GuiStringOutline(1, 122, "", 0x9F9F9F);
        this.artOfForging$pageLabel.setAttachment(GuiAttachment.topCenter);
        this.artOfForging$pageLabel.setVisible(false);
        this.addChild(this.artOfForging$pageLabel);

        // 滚轮事件监听子节点：仅在物品总览且存在多页时生效，避免干扰材料/原理图等子页面滚动
        this.artOfForging$scrollCatcher = new GuiElement(0, 0, 0, 0) {
            @Override
            public boolean onMouseScroll(double mouseX, double mouseY, double distance) {
                if (distance == 0.0D || artOfForging$selectedItemKey != null || artOfForging$getPageCount() <= 1) {
                    return false;
                }
                artOfForging$stepPage(distance > 0.0D ? -1 : 1);
                return true;
            }
        };
        this.artOfForging$scrollCatcher.setVisible(false);
        this.addChild(this.artOfForging$scrollCatcher);
    }

    @Inject(method = "loadEntries", at = @At("HEAD"), cancellable = true)
    private void artOfForging$loadPagedEntries(List<HolosphereEntryData> entries, CallbackInfo ci) {
        this.artOfForging$allEntries = entries != null ? new ArrayList<>(entries) : Collections.emptyList();
        int pageCount = this.artOfForging$getPageCount();
        if (this.artOfForging$currentPage >= pageCount) {
            this.artOfForging$currentPage = Math.max(0, pageCount - 1);
        }
        this.artOfForging$rebuildCurrentPage();
        ci.cancel();
    }

    @Inject(method = "changeItem", at = @At("HEAD"))
    private void artOfForging$ensureTargetPageBeforeSelect(@Nullable String itemKey, CallbackInfo ci) {
        this.artOfForging$selectedItemKey = itemKey;
        this.artOfForging$resetPageAnimation();
        if (itemKey != null && !this.artOfForging$allEntries.isEmpty()) {
            for (int i = 0; i < this.artOfForging$allEntries.size(); i++) {
                HolosphereEntryData entry = this.artOfForging$allEntries.get(i);
                if (entry != null && itemKey.equals(entry.key)) {
                    int targetPage = i / artOfForging$ITEMS_PER_PAGE;
                    if (targetPage != this.artOfForging$currentPage) {
                        this.artOfForging$currentPage = targetPage;
                        this.artOfForging$rebuildCurrentPage();
                    }
                    break;
                }
            }
        }
    }

    @Inject(method = "changeItem", at = @At("TAIL"))
    private void artOfForging$updatePagerVisibilityAfterSelect(@Nullable String itemKey, CallbackInfo ci) {
        this.artOfForging$updatePagerControls();
    }

    @Unique
    private int artOfForging$getPageCount() {
        if (this.artOfForging$allEntries.isEmpty()) {
            return 1;
        }
        return (this.artOfForging$allEntries.size() + artOfForging$ITEMS_PER_PAGE - 1) / artOfForging$ITEMS_PER_PAGE;
    }

    @Unique
    private void artOfForging$stepPage(int delta) {
        int pageCount = this.artOfForging$getPageCount();
        if (pageCount <= 1 || this.artOfForging$selectedItemKey != null) {
            return;
        }
        int previousPage = this.artOfForging$currentPage;
        this.artOfForging$currentPage = (this.artOfForging$currentPage + delta + pageCount) % pageCount;

        // 若初次展开的 800ms 延迟动画仍在运行，提前结束并恢复可见，避免翻页时整页被压成透明
        if (this.openAnimation != null && this.openAnimation.isActive()) {
            this.openAnimation.stop();
            this.removeAnimation(this.openAnimation);
            this.setY(this.artOfForging$baseY);
            this.setOpacity(1.0F);
        }

        this.artOfForging$rebuildCurrentPage();
        this.artOfForging$playPageSwitchAnimation(delta);
        artOfForging$LOGGER.debug(
                "Holosphere page switched: {} -> {} (totalPages={}, delta={})",
                previousPage + 1,
                this.artOfForging$currentPage + 1,
                pageCount,
                delta
        );
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Unique
    private void artOfForging$resetPageAnimation() {
        if (this.artOfForging$pageNextAnimation != null) {
            this.artOfForging$pageNextAnimation.stop();
            this.itemContainer.removeAnimation(this.artOfForging$pageNextAnimation);
        }
        if (this.artOfForging$pagePrevAnimation != null) {
            this.artOfForging$pagePrevAnimation.stop();
            this.itemContainer.removeAnimation(this.artOfForging$pagePrevAnimation);
        }
        this.itemContainer.setX(0);
        this.itemContainer.setOpacity(1.0F);
    }

    @Unique
    private void artOfForging$playPageSwitchAnimation(int delta) {
        this.artOfForging$resetPageAnimation();
        KeyframeAnimation animation = delta >= 0 ? this.artOfForging$pageNextAnimation : this.artOfForging$pagePrevAnimation;
        if (animation != null) {
            this.itemContainer.setOpacity(artOfForging$PAGE_SWITCH_START_OPACITY);
            animation.start();
        }
    }

    @Unique
    private void artOfForging$rebuildCurrentPage() {
        this.artOfForging$resetPageAnimation();
        this.itemContainer.clearChildren();
        int start = this.artOfForging$currentPage * artOfForging$ITEMS_PER_PAGE;
        int end = Math.min(this.artOfForging$allEntries.size(), start + artOfForging$ITEMS_PER_PAGE);
        for (int i = start; i < end; i++) {
            this.itemContainer.addChild(this.createItem(this.artOfForging$allEntries.get(i), i - start));
        }
        this.artOfForging$updatePagerControls();
    }

    @Unique
    private void artOfForging$updatePagerControls() {
        int pageCount = this.artOfForging$getPageCount();
        boolean showPager = this.artOfForging$selectedItemKey == null && pageCount > 1;
        if (this.artOfForging$prevButton != null) {
            this.artOfForging$prevButton.setVisible(showPager);
        }
        if (this.artOfForging$nextButton != null) {
            this.artOfForging$nextButton.setVisible(showPager);
        }
        if (this.artOfForging$pageLabel != null) {
            this.artOfForging$pageLabel.setString((this.artOfForging$currentPage + 1) + " / " + pageCount);
            this.artOfForging$pageLabel.setVisible(showPager);
        }
        if (this.artOfForging$scrollCatcher != null) {
            this.artOfForging$scrollCatcher.setVisible(showPager);
        }
    }
}
