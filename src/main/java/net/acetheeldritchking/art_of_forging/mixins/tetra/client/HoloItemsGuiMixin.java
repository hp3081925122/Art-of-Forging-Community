package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloPageArrowButtonGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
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
    private static final int artOfForging$ITEMS_PER_PAGE = 9;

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
        this.artOfForging$currentPage = (this.artOfForging$currentPage + delta + pageCount) % pageCount;
        this.artOfForging$rebuildCurrentPage();
        if (this.openAnimation != null) {
            this.openAnimation.start();
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Unique
    private void artOfForging$rebuildCurrentPage() {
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
