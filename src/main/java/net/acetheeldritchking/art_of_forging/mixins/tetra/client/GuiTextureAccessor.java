package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.mutil.gui.GuiTexture;

/**
 * 读取 mutil 纹理控件的贴图位置、UV 坐标与染色信息，用于克隆全息球小词条图标快照。
 */
@Mixin(value = GuiTexture.class, remap = false)
public interface GuiTextureAccessor {
    @Accessor("textureLocation")
    ResourceLocation artOfForging$getTextureLocation();

    @Accessor("textureWidth")
    int artOfForging$getTextureWidth();

    @Accessor("textureHeight")
    int artOfForging$getTextureHeight();

    @Accessor("textureX")
    int artOfForging$getTextureX();

    @Accessor("textureY")
    int artOfForging$getTextureY();

    @Accessor("color")
    int artOfForging$getColor();
}
