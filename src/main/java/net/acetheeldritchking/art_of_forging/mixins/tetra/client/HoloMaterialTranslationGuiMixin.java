package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import com.google.common.collect.Multimap;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloMaterialTranslationGui;
import se.mickelus.tetra.module.data.MaterialMultiplier;
import se.mickelus.tetra.module.data.TierData;
import se.mickelus.tetra.module.schematic.SchematicType;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 重写加工台原理图「基于此模块的材质属性获得的属性」悬浮提示：
 * 原版把数据包里的系数截断为整数并以罗马数字显示（如 1.4 显示为 I、0.1 直接消失），
 * 这里改为显示真实数值，并按「每点硬度/密度/韧性提供」分组，乘区属性标注为百分比与乘区类型。
 */
@Mixin(value = HoloMaterialTranslationGui.class, remap = false)
public abstract class HoloMaterialTranslationGuiMixin {
    // 影子字段：鼠标悬停时显示的提示行
    @Shadow
    private List<Component> tooltip;

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$numericTranslationTooltip(UpgradeSchematic schematic, CallbackInfo ci) {
        MaterialMultiplier translation = schematic.getMaterialTranslation();
        if (translation == null) {
            return;
        }
        List<String> result = new ArrayList<>();
        result.add(I18n.get(schematic.getType() == SchematicType.improvement
                ? "tetra.holo.craft.translation_improvement"
                : "tetra.holo.craft.translation_module"));

        // 基础系数：耐久、完整度、魔法容量（与材料对应数值相乘）
        List<String> base = new ArrayList<>();
        artOfForging$addFactor(base, "art_of_forging.holo.translation.durability", translation.durability);
        artOfForging$addFactor(base, "art_of_forging.holo.translation.integrity", translation.integrity);
        artOfForging$addFactor(base, "art_of_forging.holo.translation.magic_capacity", translation.magicCapacity);
        artOfForging$addSection(result, null, base);

        artOfForging$addStatSection(result, "tetra.holo.craft.materials.stat.primary",
                translation.primaryAttributes, translation.primaryEffects);
        artOfForging$addStatSection(result, "tetra.holo.craft.materials.stat.secondary",
                translation.secondaryAttributes, translation.secondaryEffects);
        artOfForging$addStatSection(result, "tetra.holo.craft.materials.stat.tertiary",
                translation.tertiaryAttributes, translation.tertiaryEffects);

        // 模块化锻造锤锤头采用非线性方案 A（基础挖掘等级 + 高硬度突破加成），单独给出准确规则说明
        boolean hasForgeHammerTier = translation.primaryEffects != null
                && translation.primaryEffects.levelMap != null
                && translation.primaryEffects.levelMap.containsKey(EffectGuiStats.forgeHammerTierEffect);
        if (hasForgeHammerTier) {
            List<String> tierLines = List.of(
                    "  " + ChatFormatting.GRAY + I18n.get("art_of_forging.holo.translation.forge_hammer_tier_rule")
            );
            artOfForging$addSection(result, ChatFormatting.GOLD + I18n.get(EffectGuiStats.forgeHammerTierName) + ":", tierLines);
        }

        // 材料提供的工具等级 / 效率
        List<String> tools = new ArrayList<>();
        artOfForging$extractTier(translation.tools, tools, tool -> "tetra.tool." + ((ToolAction) tool).name(), tool -> ((ToolAction) tool).name());
        if (!tools.isEmpty()) {
            artOfForging$addSection(result, ChatFormatting.GOLD + I18n.get("art_of_forging.holo.translation.tools") + ":", tools);
        }

        this.tooltip = result.stream().<Component>map(Component::literal).collect(Collectors.toList());
    }

    @Unique
    private static void artOfForging$addStatSection(List<String> result, String headerKey,
                                                     @Nullable Multimap<Attribute, AttributeModifier> attributes,
                                                     @Nullable TierData<?> effects) {
        List<String> lines = new ArrayList<>();
        if (attributes != null) {
            for (Map.Entry<Attribute, AttributeModifier> entry : attributes.entries()) {
                AttributeModifier modifier = entry.getValue();
                double amount = modifier.getAmount();
                String suffix = "";
                if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_BASE) {
                    amount *= 100.0D;
                    suffix = "% §7[ " + I18n.get("art_of_forging.holo.translation.multiplier_base") + " §7]";
                } else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
                    amount *= 100.0D;
                    suffix = "% §7[ " + I18n.get("art_of_forging.holo.translation.multiplier_total") + " §7]";
                }
                lines.add("  " + ChatFormatting.GRAY + I18n.get(entry.getKey().getDescriptionId()) + ": "
                        + artOfForging$signed(amount) + suffix);
            }
        }
        artOfForging$extractTier(effects, lines,
                effect -> "tetra.stats." + ((se.mickelus.tetra.effect.ItemEffect) effect).getKey(),
                effect -> ((se.mickelus.tetra.effect.ItemEffect) effect).getKey());
        if (!lines.isEmpty()) {
            String header = ChatFormatting.GOLD + I18n.get("art_of_forging.holo.translation.per_point", I18n.get(headerKey)) + ":";
            artOfForging$addSection(result, header, lines);
        }
    }

    /**
     * 效果与工具共用：同一项的等级与效率合并到一行，形如「名称: [ +1.5 等级 , +0.1 效率 ]」。
     */
    @Unique
    private static void artOfForging$extractTier(@Nullable TierData<?> data, List<String> lines,
                                                 java.util.function.Function<Object, String> nameKey,
                                                 java.util.function.Function<Object, String> fallbackName) {
        if (data == null) {
            return;
        }
        Set<Object> keys = new LinkedHashSet<>();
        if (data.levelMap != null) {
            keys.addAll(data.levelMap.keySet());
        }
        if (data.efficiencyMap != null) {
            keys.addAll(data.efficiencyMap.keySet());
        }
        for (Object key : keys) {
            // 锻造锤等级为非线性方案 A，不按“每点硬度 +1”展示，改由独立分段说明输出
            if (EffectGuiStats.forgeHammerTierEffect.equals(key)) {
                continue;
            }
            List<String> parts = new ArrayList<>();
            Float level = data.levelMap != null ? data.levelMap.get(key) : null;
            if (level != null && level != 0.0F) {
                parts.add(artOfForging$signed(level) + " " + ChatFormatting.GRAY + I18n.get("tetra.stats.tier_suffix"));
            }
            Float efficiency = data.efficiencyMap != null ? data.efficiencyMap.get(key) : null;
            if (efficiency != null && efficiency != 0.0F) {
                parts.add(artOfForging$signed(efficiency) + " " + ChatFormatting.GRAY + I18n.get("tetra.stats.efficiency_suffix"));
            }
            if (parts.isEmpty()) {
                continue;
            }
            String langKey = nameKey.apply(key);
            String name = I18n.exists(langKey) ? I18n.get(langKey) : fallbackName.apply(key);
            lines.add("  " + ChatFormatting.GRAY + name + ": §7[ " + String.join("§7 , ", parts) + "§7 ]");
        }
    }

    @Unique
    private static void artOfForging$addFactor(List<String> lines, String key, @Nullable Float value) {
        if (value != null && value != 0.0F) {
            lines.add(ChatFormatting.GRAY + I18n.get(key) + ": " + artOfForging$signed(value));
        }
    }

    @Unique
    private static void artOfForging$addSection(List<String> result, @Nullable String header, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        result.add(" ");
        if (header != null) {
            result.add(header);
        }
        result.addAll(lines);
    }

    /**
     * 带符号与颜色的数值：正数绿色「+」，负数红色「-」，最多保留 3 位小数并去掉末尾 0。
     */
    @Unique
    private static String artOfForging$signed(double value) {
        String sign = value < 0.0D ? ChatFormatting.RED + "-" : ChatFormatting.GREEN + "+";
        double abs = Math.abs(value);
        String text;
        if (abs == Math.floor(abs) && !Double.isInfinite(abs)) {
            text = String.valueOf((long) abs);
        } else {
            text = String.format(java.util.Locale.ROOT, "%.3f", abs).replaceAll("\\.?0+$", "");
        }
        return sign + text;
    }
}
