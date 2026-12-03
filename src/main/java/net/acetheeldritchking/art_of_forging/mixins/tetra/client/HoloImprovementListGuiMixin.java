package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloImprovementListPositionAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import se.mickelus.mutil.gui.animation.Applier;
import se.mickelus.mutil.gui.animation.KeyframeAnimation;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloImprovementListGui;

/**
 * 为全息球改进列表提供动态纵坐标更新能力，
 * 同步重建 showAnimation 与 hideAnimation 的位移动画目标，避免展开时回弹遮挡上方词条区。
 */
@Mixin(value = HoloImprovementListGui.class, remap = false)
public abstract class HoloImprovementListGuiMixin implements HoloImprovementListPositionAccess {
    @Shadow
    @Final
    @Mutable
    private int originalY;

    @Shadow
    @Final
    @Mutable
    private KeyframeAnimation showAnimation;

    @Shadow
    @Final
    @Mutable
    private KeyframeAnimation hideAnimation;

    @Override
    public void artOfForging$setDynamicBaseY(int targetY) {
        if (this.originalY == targetY) {
            return;
        }
        HoloImprovementListGui self = (HoloImprovementListGui) (Object) this;
        boolean shown = self.isVisible() && self.getOpacity() > 0.01f;

        if (this.showAnimation != null) {
            this.showAnimation.stop();
        }
        if (this.hideAnimation != null) {
            this.hideAnimation.stop();
        }

        this.originalY = targetY;
        this.showAnimation = new KeyframeAnimation(60, self)
                .applyTo(new Applier.Opacity(1), new Applier.TranslateY(targetY))
                .withDelay(100);
        this.hideAnimation = new KeyframeAnimation(60, self)
                .applyTo(new Applier.Opacity(0), new Applier.TranslateY(targetY - 5))
                .onStop(finished -> {
                    if (finished) {
                        self.setVisible(false);
                    }
                });

        // 仅在列表实际已展开显示时直接对齐新位置，隐藏或透明态停留在上方 5px 以便下次平滑滑入
        if (shown) {
            self.setY(targetY);
            self.setOpacity(1f);
        } else {
            self.setY(targetY - 5);
        }
    }
}
