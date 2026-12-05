package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.module.data.EffectData;
import se.mickelus.tetra.module.data.MaterialData;
import se.mickelus.tetra.module.data.MaterialMultiplier;
import se.mickelus.tetra.module.data.MaterialVariantData;
import se.mickelus.tetra.module.data.VariantData;

import java.util.HashMap;
import java.util.Map;

/**
 * 拦截 Tetra 材料变体合并流程：
 * 当模块在 extract.primaryEffects 中声明了 forge_hammer_tier 词条时，
 * 覆写线性乘法结果，改按方案 A（材料基础挖掘等级 toolLevel + 高硬度突破加成）写入最终锻造锤等级，
 * 保证服务端打造判定、加工台与全息球面板及排序全部读取同一变体词条值。
 */
@Mixin(value = MaterialVariantData.class, remap = false)
public abstract class MaterialVariantDataMixin {
    @Shadow
    public MaterialMultiplier extract;

    @Inject(method = "combine", at = @At("RETURN"))
    private void artOfForging$applyForgeHammerTierFormula(
            MaterialData material,
            CallbackInfoReturnable<VariantData> cir
    ) {
        if (material == null
                || this.extract == null
                || this.extract.primaryEffects == null
                || this.extract.primaryEffects.levelMap == null
                || !this.extract.primaryEffects.levelMap.containsKey(EffectGuiStats.forgeHammerTierEffect)) {
            return;
        }
        VariantData result = cir.getReturnValue();
        if (result == null) {
            return;
        }

        float primary = material.primary != null ? material.primary : 0.0f;
        int tier = ModularHammerItem.computeHeadTier(material.toolLevel, primary);

        if (result.effects == null) {
            result.effects = new EffectData();
        }
        // 复制为独立可变映射，避免修改到任何共享模板 EffectData
        Map<ItemEffect, Float> levelMap = result.effects.levelMap != null
                ? new HashMap<>(result.effects.levelMap)
                : new HashMap<>();
        if (tier > 0) {
            levelMap.put(EffectGuiStats.forgeHammerTierEffect, (float) tier);
        } else {
            levelMap.remove(EffectGuiStats.forgeHammerTierEffect);
        }
        result.effects.levelMap = levelMap;
    }
}
