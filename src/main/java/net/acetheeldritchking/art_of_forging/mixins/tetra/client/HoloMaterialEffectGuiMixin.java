package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import com.google.common.collect.ImmutableList;
import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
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
 * 为静态饰品词条与自动生成的全属性饰品词条解析本地化名称、短说明并追加多语言【饰品】后缀。
 */
@Mixin(value = HoloMaterialEffectGui.class, remap = false)
public class HoloMaterialEffectGuiMixin {
    // 影子字段：效果徽章主显示文本
    @Shadow
    protected GuiString value;

    // 影子字段：鼠标悬停时的完整提示行列表
    @Shadow
    List<Component> tooltip;

    // 在材料效果控件初始化完成后，为饰品专属词条同步更新本地化名称、后缀与悬停提示
    @Inject(method = "<init>", at = @At("RETURN"))
    private void artOfForging$appendCurioSuffix(int x, int y, String effect, boolean current, boolean preview, CallbackInfo ci) {
        if (CurioEffectDisplayHelper.isCurioEffectId(effect)) {
            String displayName = CurioEffectDisplayHelper.resolveDisplayNameForEffectId(effect);
            this.value.setString(displayName);
            this.tooltip = ImmutableList.of(
                    Component.translatable("tetra.holo.craft.materials.stat_effect.tooltip", displayName),
                    CurioEffectDisplayHelper.resolveShortTooltipForEffectId(effect)
            );
        }
    }
}
