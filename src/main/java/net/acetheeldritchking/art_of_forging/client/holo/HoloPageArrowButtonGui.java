package net.acetheeldritchking.art_of_forging.client.holo;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import se.mickelus.mutil.gui.GuiClickable;
import se.mickelus.mutil.gui.GuiTexture;

import java.util.Collections;
import java.util.List;

/**
 * 全息球物品页左右翻页箭头按钮：
 * 使用与 Tetra 全息球一致的纯白/灰/黑几何折线箭头贴图，悬停时切换高亮态并显示提示。
 */
@OnlyIn(Dist.CLIENT)
public class HoloPageArrowButtonGui extends GuiClickable {
    private static final ResourceLocation HOLO_SHEET =
            new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");

    private final GuiTexture icon;
    private final int normalU;
    private final int hoverU;
    private final String tooltipKey;

    public HoloPageArrowButtonGui(
            int x,
            int y,
            boolean pointingRight,
            String tooltipKey,
            Runnable onClickHandler
    ) {
        super(x, y, 16, 22, onClickHandler);
        this.normalU = pointingRight ? 96 : 80;
        this.hoverU = pointingRight ? 128 : 112;
        this.tooltipKey = tooltipKey;

        this.icon = new GuiTexture(0, 0, 16, 22, this.normalU, 0, HOLO_SHEET);
        this.addChild(this.icon);
    }

    @Override
    protected void onFocus() {
        super.onFocus();
        this.icon.setTextureCoordinates(this.hoverU, 0);
    }

    @Override
    protected void onBlur() {
        super.onBlur();
        this.icon.setTextureCoordinates(this.normalU, 0);
    }

    @Override
    public List<Component> getTooltipLines() {
        if (this.hasFocus()) {
            return Collections.singletonList(Component.translatable(this.tooltipKey));
        }
        return super.getTooltipLines();
    }
}
