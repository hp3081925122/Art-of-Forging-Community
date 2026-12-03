package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import com.google.common.collect.ImmutableList;
import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.material.HoloMaterialEffectGui;

import java.util.List;

/**
 * 拦截 Tetra 全息球与加工台材料页的效果徽章构造逻辑，
 * 为仅在饰品栏生效的词条自动追加多语言【饰品】后缀。
 */
@Mixin(value = HoloMaterialEffectGui.class, remap = false)
public class HoloMaterialEffectGuiMixin {
    // 影子字段：效果徽章主显示文本
    @Shadow
    protected GuiString value;

    // 影子字段：鼠标悬停时的完整提示行列表
    @Shadow
    List<Component> tooltip;

    // 在材料效果控件初始化完成后，为饰品专属词条同步追加后缀到徽章与悬停提示
    @Inject(method = "<init>", at = @At("RETURN"))
    private void artOfForging$appendCurioSuffix(int x, int y, String effect, boolean current, boolean preview, CallbackInfo ci) {
        if (CurioEffectDisplayHelper.isCurioEffectId(effect)) {
            String displayName = CurioEffectDisplayHelper.appendCurioSuffix(I18n.get("tetra.stats." + effect));
            this.value.setString(displayName);
            this.tooltip = ImmutableList.of(
                    Component.translatable("tetra.holo.craft.materials.stat_effect.tooltip", displayName),
                    Component.translatable("tetra.stats." + effect + ".tooltip_short").withStyle(ChatFormatting.GRAY)
            );
        }
    }
}
