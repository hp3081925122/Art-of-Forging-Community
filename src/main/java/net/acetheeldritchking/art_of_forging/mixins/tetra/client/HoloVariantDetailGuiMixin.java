package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.acetheeldritchking.art_of_forging.client.holo.HoloImprovementListPositionAccess;
import net.acetheeldritchking.art_of_forging.client.holo.HoloStatsLayoutAccess;
import net.acetheeldritchking.art_of_forging.client.holo.HoloVariantDetailAccess;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.mutil.gui.impl.GuiHorizontalLayoutGroup;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloImprovementButton;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloImprovementListGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloVariantDetailGui;
import se.mickelus.tetra.module.schematic.OutcomePreview;

import javax.annotation.Nullable;

/**
 * 拦截全息球部件详情页的统计刷新与改进列表展开流程，
 * 根据主属性条与独立小词条区的实际高度动态下移“改进”按钮与改进列表，避免发生文字重叠；
 * 同时为 improvement 独立预览修正标题、屏蔽空白模块上的嵌套改进按钮，并按基线物品堆显示属性差值。
 */
@Mixin(value = HoloVariantDetailGui.class, remap = false)
public abstract class HoloVariantDetailGuiMixin implements HoloVariantDetailAccess {
    // 原版 stats 起始纵坐标及改进按钮/列表默认纵坐标
    @Unique
    private static final int STATS_START_Y = 24;
    @Unique
    private static final int DEFAULT_BUTTON_Y = 64;
    @Unique
    private static final int STATS_BOTTOM_PADDING = 6;
    @Unique
    private static final int BUTTON_TO_LIST_GAP = 14;

    @Shadow
    @Final
    private GuiHorizontalLayoutGroup header;

    @Shadow
    @Final
    private GuiString variantLabel;

    @Shadow
    @Final
    private HoloStatsGui stats;

    @Shadow
    @Final
    private HoloImprovementButton improvementButton;

    @Shadow
    @Final
    private HoloImprovementListGui improvements;

    // 标记当前是否正处于悬停改进项预览中，防止改进列表在鼠标正下方上下跳动造成闪烁
    @Unique
    private boolean artOfForging$hoveringImprovement = false;

    @Unique
    @Nullable
    private ItemStack artOfForging$previewBaseStack;

    @Unique
    private boolean artOfForging$useBaseDiff = false;

    @Override
    public void artOfForging$setPreviewBaseStack(@Nullable ItemStack baseStack) {
        this.artOfForging$previewBaseStack = baseStack;
    }

    @Inject(method = "onImprovementHover", at = @At("HEAD"))
    private void artOfForging$beginImprovementHover(OutcomePreview preview, CallbackInfo ci) {
        this.artOfForging$hoveringImprovement = true;
    }

    @Inject(method = "onImprovementHover", at = @At("TAIL"))
    private void artOfForging$endImprovementHover(OutcomePreview preview, CallbackInfo ci) {
        this.artOfForging$hoveringImprovement = false;
    }

    @Inject(method = "onImprovementBlur", at = @At("HEAD"))
    private void artOfForging$beginImprovementBlur(OutcomePreview preview, CallbackInfo ci) {
        this.artOfForging$hoveringImprovement = true;
    }

    @Inject(method = "onImprovementBlur", at = @At("TAIL"))
    private void artOfForging$endImprovementBlur(OutcomePreview preview, CallbackInfo ci) {
        this.artOfForging$hoveringImprovement = false;
    }

    @Inject(method = "updateVariant", at = @At("TAIL"))
    private void artOfForging$fixImprovementTitle(OutcomePreview selected, OutcomePreview hovered, String slot, CallbackInfo ci) {
        OutcomePreview outcome = hovered != null ? hovered : selected;
        if (outcome == null || outcome.moduleKey != null) {
            return;
        }
        String displayName = outcome.variantName;
        if ((displayName == null || displayName.isEmpty()) && outcome.variantKey != null) {
            String schematicKey = "tetra.schematic." + outcome.variantKey + ".name";
            if (I18n.exists(schematicKey)) {
                displayName = I18n.get(schematicKey);
            }
        }
        if (displayName != null && !displayName.isEmpty()) {
            this.variantLabel.setString(displayName);
            this.header.forceLayout();
        }
        if (HoloBlankPreviewHelper.isBlankModuleStack(outcome.itemStack, slot)) {
            this.improvementButton.updateCount(0);
        }
    }

    @Inject(method = "updateStats", at = @At("HEAD"))
    private void artOfForging$beginStatsUpdate(OutcomePreview selected, OutcomePreview hovered, CallbackInfo ci) {
        boolean singleImprovement = (selected == null && hovered != null && hovered.moduleKey == null)
                || (selected != null && hovered == null && selected.moduleKey == null);
        this.artOfForging$useBaseDiff = singleImprovement
                && this.artOfForging$previewBaseStack != null
                && !this.artOfForging$previewBaseStack.isEmpty();
    }

    @Redirect(
            method = "updateStats",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/HoloStatsGui;update(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/world/entity/player/Player;)V"
            )
    )
    private void artOfForging$redirectStatsUpdate(
            HoloStatsGui statsGui,
            ItemStack itemStack,
            ItemStack previewStack,
            String slot,
            String improvement,
            Player player) {
        ItemStack base = this.artOfForging$useBaseDiff ? this.artOfForging$previewBaseStack : itemStack;
        statsGui.update(base, previewStack, slot, improvement, player);
    }

    @Inject(method = "updateStats", at = @At("TAIL"))
    private void artOfForging$reflowAfterStatsUpdate(OutcomePreview selected, OutcomePreview hovered, CallbackInfo ci) {
        this.artOfForging$useBaseDiff = false;
        artOfForging$reflowLayout(!this.artOfForging$hoveringImprovement);
    }

    @Inject(method = "showImprovements", at = @At("HEAD"))
    private void artOfForging$reflowBeforeShowImprovements(CallbackInfo ci) {
        artOfForging$reflowLayout(true);
    }

    @Inject(method = "hideImprovements", at = @At("TAIL"))
    private void artOfForging$reflowAfterHideImprovements(CallbackInfo ci) {
        artOfForging$reflowLayout(true);
    }

    @Unique
    private void artOfForging$reflowLayout(boolean updateImprovementList) {
        int statsHeight = (this.stats instanceof HoloStatsLayoutAccess layout)
                ? layout.artOfForging$getTotalContentHeight()
                : 0;
        int buttonY = Math.max(DEFAULT_BUTTON_Y, STATS_START_Y + statsHeight + STATS_BOTTOM_PADDING);
        int listY = buttonY + BUTTON_TO_LIST_GAP;

        this.improvementButton.setY(buttonY);
        if (updateImprovementList && this.improvements instanceof HoloImprovementListPositionAccess posAccess) {
            posAccess.artOfForging$setDynamicBaseY(listY);
        }

        // 同步扩展详情页容器高度，确保下移后的按钮与小词条均可正常接收悬停与点击事件
        HoloVariantDetailGui self = (HoloVariantDetailGui) (Object) this;
        self.setHeight(Math.max(100, listY + 100));
    }
}
