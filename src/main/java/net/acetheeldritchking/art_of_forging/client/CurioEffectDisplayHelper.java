package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioPotionEffectRegistry;
import net.acetheeldritchking.art_of_forging.item.modular.ModularArtifact;
import net.acetheeldritchking.art_of_forging.item.modular.ModularNecklace;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 饰品栏专属词条客户端显示辅助类。
 * 统一处理静态饰品词条、自动生成的全属性饰品词条以及单效果/复合药水灌注词条的识别、
 * 动态本地化名称解析、多语言【饰品】后缀拼接以及模块化饰品属性屏蔽上下文判定。
 */
public final class CurioEffectDisplayHelper {
    // 饰品专属后缀的多语言键（中文为【饰品】，英文为 [Curio] 等）
    public static final String CURIO_SUFFIX_KEY = ArtOfForging.MOD_ID + ".effect.curio_suffix";

    // 自动生成的饰品属性词条名称格式键（分别对应固定加值、基础倍率、总计倍率）
    public static final String CURIO_ATTR_ADD_NAME_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.add.name";
    public static final String CURIO_ATTR_BASE_NAME_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.base.name";
    public static final String CURIO_ATTR_TOTAL_NAME_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.total.name";

    // 自动生成的饰品属性词条详细说明格式键（用于工作台与全息球统计栏悬停提示）
    public static final String CURIO_ATTR_ADD_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.add.tooltip";
    public static final String CURIO_ATTR_BASE_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.base.tooltip";
    public static final String CURIO_ATTR_TOTAL_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.total.tooltip";

    // 自动生成的饰品属性词条简短说明格式键（用于材料详情页徽章悬停提示）
    public static final String CURIO_ATTR_ADD_SHORT_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.add.tooltip_short";
    public static final String CURIO_ATTR_BASE_SHORT_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.base.tooltip_short";
    public static final String CURIO_ATTR_TOTAL_SHORT_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_attr.total.tooltip_short";

    // 自动生成的药水灌注词条名称格式键（单效果：XX药水灌注；已含“药水”或复合药水原名：XX灌注）
    public static final String CURIO_POTION_SINGLE_NAME_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.single.name";
    public static final String CURIO_POTION_COMPOSITE_NAME_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.name";

    // 单效果药水灌注词条详细说明格式键（参数顺序：%1$s=等级，%2$s=效果名，%3$s=持续秒数）
    public static final String CURIO_POTION_BENEFICIAL_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.beneficial.tooltip";
    public static final String CURIO_POTION_HARMFUL_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.harmful.tooltip";

    // 复合药水灌注词条固定详细说明格式键（参数顺序：%1$s=固定效果清单，%2$s=持续秒数）
    public static final String CURIO_POTION_COMPOSITE_BENEFICIAL_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.beneficial.tooltip";
    public static final String CURIO_POTION_COMPOSITE_HARMFUL_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.harmful.tooltip";
    public static final String CURIO_POTION_COMPOSITE_ENTRY_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.entry";
    public static final String CURIO_POTION_COMPOSITE_ENTRY_PLAIN_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.entry_plain";
    public static final String CURIO_POTION_COMPOSITE_SEPARATOR_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.composite.separator";

    // 药水灌注词条材料详情页简短说明格式键（参数：%s=效果名或复合药水固定效果清单）
    public static final String CURIO_POTION_BENEFICIAL_SHORT_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.beneficial.tooltip_short";
    public static final String CURIO_POTION_HARMFUL_SHORT_TOOLTIP_KEY = ArtOfForging.MOD_ID + ".effect.curio_potion.harmful.tooltip_short";

    // 本模组词条 ID 命名空间前缀
    private static final String EFFECT_ID_PREFIX = ArtOfForging.MOD_ID + ":";

    // Tetra 材料与属性栏标准标题键前缀
    private static final String TETRA_STATS_PREFIX = "tetra.stats." + EFFECT_ID_PREFIX;

    // 本模组效果名称键前后缀
    private static final String EFFECT_NAME_PREFIX = ArtOfForging.MOD_ID + ".effect.";
    private static final String EFFECT_NAME_SUFFIX = ".name";

    // 仅在 Curios 饰品栏中生效的静态词条基础标识集合（唯一数据源）
    private static final Set<String> STATIC_CURIO_EFFECT_PATHS = Set.of(
            "flame_protection",
            "arcane_protection",
            "strength_infused",
            "healing_infused",
            "karma_infused",
            "haste_infused",
            "third_sight",
            "slowness_immunity",
            "mining_fatigue_immunity",
            "weakness_immunity",
            "nausea_immunity",
            "bad_omen_immunity",
            "wither_immunity",
            "poison_immunity",
            "hunger_immunity",
            "blindness_immunity",
            "levitation_immunity",
            "darkness_immunity",
            "wan_fa_bu_qin_immunity"
    );

    // 私有构造方法，防止实例化工具类
    private CurioEffectDisplayHelper() {
    }

    /**
     * 判断传入物品堆是否为本模组的模块化饰品（包含模块化饰件与模块化项链）。
     */
    public static boolean isModularArtifact(@Nullable ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && (stack.getItem() instanceof ModularArtifact || stack.getItem() instanceof ModularNecklace);
    }

    /**
     * 判断当前统计对比上下文是否属于模块化饰品（包含单件查看与工作台/全息球材料预览）。
     */
    public static boolean isModularArtifactStatContext(@Nullable ItemStack currentStack, @Nullable ItemStack previewStack) {
        boolean currentIsArtifact = isModularArtifact(currentStack);
        boolean previewIsArtifact = isModularArtifact(previewStack);
        if (currentIsArtifact) {
            return previewStack == null || previewStack.isEmpty() || previewIsArtifact;
        }
        return previewIsArtifact && (currentStack == null || currentStack.isEmpty());
    }

    /**
     * 判断传入的 Tetra 词条 ID 是否为仅在饰品栏生效的词条（含静态、自动属性、单效果/复合药水灌注词条）。
     */
    public static boolean isCurioEffectId(@Nullable String effectId) {
        if (effectId == null || !effectId.startsWith(EFFECT_ID_PREFIX)) {
            return false;
        }
        String effectPath = effectId.substring(EFFECT_ID_PREFIX.length());
        return STATIC_CURIO_EFFECT_PATHS.contains(effectPath)
                || CurioAttributeEffectRegistry.getByEffectPath(effectPath) != null
                || CurioPotionEffectRegistry.isAnyPotionEffectPath(effectPath);
    }

    /**
     * 判断传入的界面标题语言键是否对应本模组的饰品栏专属词条。
     * 同时兼容 tetra.stats.<命名空间:词条> 与 art_of_forging.effect.<词条>.name 两种键格式。
     */
    public static boolean isCurioLabelKey(@Nullable String labelKey) {
        String effectPath = extractEffectPathFromLabelKey(labelKey);
        if (effectPath == null) {
            return false;
        }
        return STATIC_CURIO_EFFECT_PATHS.contains(effectPath)
                || CurioAttributeEffectRegistry.getByEffectPath(effectPath) != null
                || CurioPotionEffectRegistry.isAnyPotionEffectPath(effectPath);
    }

    /**
     * 从界面标题语言键中提取本模组词条路径；不匹配本模组键格式时返回空。
     */
    @Nullable
    private static String extractEffectPathFromLabelKey(@Nullable String labelKey) {
        if (labelKey == null || labelKey.isEmpty()) {
            return null;
        }

        if (labelKey.startsWith(TETRA_STATS_PREFIX)) {
            return labelKey.substring(TETRA_STATS_PREFIX.length());
        }

        if (labelKey.startsWith(EFFECT_NAME_PREFIX) && labelKey.endsWith(EFFECT_NAME_SUFFIX)) {
            return labelKey.substring(
                    EFFECT_NAME_PREFIX.length(),
                    labelKey.length() - EFFECT_NAME_SUFFIX.length()
            );
        }

        return null;
    }

    /**
     * 根据 Tetra 词条 ID 解析最终本地化显示名称，并自动为饰品专属词条追加多语言后缀。
     */
    public static String resolveDisplayNameForEffectId(String effectId) {
        CurioAttributeEffectRegistry.Entry attributeEntry = CurioAttributeEffectRegistry.getByEffectId(effectId);
        if (attributeEntry != null) {
            return resolveAttributeDisplayName(attributeEntry);
        }

        CurioPotionEffectRegistry.SingleEntry singlePotion = CurioPotionEffectRegistry.getSingleByEffectId(effectId);
        if (singlePotion != null) {
            return resolveSinglePotionDisplayName(singlePotion);
        }

        CurioPotionEffectRegistry.CompositeEntry compositePotion = CurioPotionEffectRegistry.getCompositeByEffectId(effectId);
        if (compositePotion != null) {
            return resolveCompositePotionDisplayName(compositePotion);
        }

        String localized = I18n.get("tetra.stats." + effectId);
        return isCurioEffectId(effectId) ? appendCurioSuffix(localized) : localized;
    }

    /**
     * 根据界面标题语言键与回退文本解析最终本地化显示名称，
     * 针对自动生成的属性/药水灌注词条动态读取原对象本地化名并拼接饰品后缀。
     */
    public static String resolveDisplayNameForLabelKey(@Nullable String labelKey, String fallbackText) {
        String effectPath = extractEffectPathFromLabelKey(labelKey);
        if (effectPath == null) {
            return fallbackText;
        }

        CurioAttributeEffectRegistry.Entry attributeEntry = CurioAttributeEffectRegistry.getByEffectPath(effectPath);
        if (attributeEntry != null) {
            return resolveAttributeDisplayName(attributeEntry);
        }

        CurioPotionEffectRegistry.SingleEntry singlePotion = CurioPotionEffectRegistry.getSingleByEffectPath(effectPath);
        if (singlePotion != null) {
            return resolveSinglePotionDisplayName(singlePotion);
        }

        CurioPotionEffectRegistry.CompositeEntry compositePotion = CurioPotionEffectRegistry.getCompositeByEffectPath(effectPath);
        if (compositePotion != null) {
            return resolveCompositePotionDisplayName(compositePotion);
        }

        if (STATIC_CURIO_EFFECT_PATHS.contains(effectPath)) {
            return appendCurioSuffix(fallbackText);
        }

        return fallbackText;
    }

    /**
     * 解析单个自动生成的饰品属性词条显示名。
     */
    public static String resolveAttributeDisplayName(CurioAttributeEffectRegistry.Entry entry) {
        String overrideKey = "tetra.stats." + entry.effectId();
        if (I18n.exists(overrideKey)) {
            return appendCurioSuffix(I18n.get(overrideKey));
        }

        String attributeName = I18n.get(entry.attribute().getDescriptionId());
        String formattedName = I18n.get(getOperationNameKey(entry.operation()), attributeName);
        return appendCurioSuffix(formattedName);
    }

    /**
     * 解析单状态效果药水灌注词条显示名（例如：迅捷药水灌注【饰品】、中毒药水灌注【饰品】）。
     * 若原效果译名本身已包含“药水”或“Potion”，避免重复拼接字样。
     */
    public static String resolveSinglePotionDisplayName(CurioPotionEffectRegistry.SingleEntry entry) {
        String overrideKey = "tetra.stats." + entry.effectId();
        if (I18n.exists(overrideKey)) {
            return appendCurioSuffix(I18n.get(overrideKey));
        }

        String effectName = I18n.get(entry.mobEffect().getDescriptionId());
        String nameKey = alreadyContainsPotionWord(effectName)
                ? CURIO_POTION_COMPOSITE_NAME_KEY
                : CURIO_POTION_SINGLE_NAME_KEY;
        return appendCurioSuffix(I18n.get(nameKey, effectName));
    }

    /**
     * 解析复合药水灌注词条显示名（例如：神龟药水灌注【饰品】）。
     * 优先读取原药水物品名（item.minecraft.potion.effect.<药水>），未提供时回退为组成效果译名拼接。
     */
    public static String resolveCompositePotionDisplayName(CurioPotionEffectRegistry.CompositeEntry entry) {
        String overrideKey = "tetra.stats." + entry.effectId();
        if (I18n.exists(overrideKey)) {
            return appendCurioSuffix(I18n.get(overrideKey));
        }

        String potionItemKey = entry.potion().getName("item.minecraft.potion.effect.");
        if (I18n.exists(potionItemKey)) {
            String potionName = I18n.get(potionItemKey);
            String nameKey = alreadyContainsPotionWord(potionName)
                    ? CURIO_POTION_COMPOSITE_NAME_KEY
                    : CURIO_POTION_SINGLE_NAME_KEY;
            return appendCurioSuffix(I18n.get(nameKey, potionName));
        }

        String joinedNames = entry.fixedEffects().stream()
                .map(fixed -> I18n.get(fixed.mobEffect().getDescriptionId()))
                .collect(Collectors.joining("/"));
        return appendCurioSuffix(I18n.get(CURIO_POTION_SINGLE_NAME_KEY, joinedNames));
    }

    /**
     * 拼接复合药水内全部固定状态效果及其固有等级（如“§e4§r级缓慢、§e3§r级抗性提升”）。
     */
    public static String formatCompositeEffectsSummary(CurioPotionEffectRegistry.CompositeEntry entry, boolean colored) {
        String entryKey = colored ? CURIO_POTION_COMPOSITE_ENTRY_KEY : CURIO_POTION_COMPOSITE_ENTRY_PLAIN_KEY;
        String separator = I18n.get(CURIO_POTION_COMPOSITE_SEPARATOR_KEY);
        return entry.fixedEffects().stream()
                .map(fixed -> I18n.get(
                        entryKey,
                        Integer.toString(fixed.fixedLevel()),
                        I18n.get(fixed.mobEffect().getDescriptionId())
                ))
                .collect(Collectors.joining(separator));
    }

    /**
     * 判断文本是否已经包含“药水”或“potion”字样，用于避免重复拼出“XX药水药水灌注”。
     */
    private static boolean alreadyContainsPotionWord(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return text.contains("药水") || lower.contains("potion") || lower.contains("зелье") || lower.contains("зелья");
    }

    /**
     * 解析材料详情页效果徽章的简短悬停说明文本。
     */
    public static Component resolveShortTooltipForEffectId(String effectId) {
        CurioAttributeEffectRegistry.Entry attributeEntry = CurioAttributeEffectRegistry.getByEffectId(effectId);
        if (attributeEntry != null) {
            String overrideKey = "tetra.stats." + effectId + ".tooltip_short";
            if (I18n.exists(overrideKey)) {
                return Component.translatable(overrideKey).withStyle(ChatFormatting.GRAY);
            }
            return Component.translatable(
                    getOperationShortTooltipKey(attributeEntry.operation()),
                    Component.translatable(attributeEntry.attribute().getDescriptionId())
            ).withStyle(ChatFormatting.GRAY);
        }

        CurioPotionEffectRegistry.SingleEntry singlePotion = CurioPotionEffectRegistry.getSingleByEffectId(effectId);
        if (singlePotion != null) {
            String overrideKey = "tetra.stats." + effectId + ".tooltip_short";
            if (I18n.exists(overrideKey)) {
                return Component.translatable(overrideKey).withStyle(ChatFormatting.GRAY);
            }
            return Component.translatable(
                    getPotionShortTooltipKey(singlePotion.isHarmful()),
                    Component.translatable(singlePotion.mobEffect().getDescriptionId())
            ).withStyle(ChatFormatting.GRAY);
        }

        CurioPotionEffectRegistry.CompositeEntry compositePotion = CurioPotionEffectRegistry.getCompositeByEffectId(effectId);
        if (compositePotion != null) {
            String overrideKey = "tetra.stats." + effectId + ".tooltip_short";
            if (I18n.exists(overrideKey)) {
                return Component.translatable(overrideKey).withStyle(ChatFormatting.GRAY);
            }
            String fixedSummary = formatCompositeEffectsSummary(compositePotion, false);
            return Component.translatable(
                    getPotionShortTooltipKey(compositePotion.isHarmful()),
                    fixedSummary
            ).withStyle(ChatFormatting.GRAY);
        }

        return Component.translatable("tetra.stats." + effectId + ".tooltip_short").withStyle(ChatFormatting.GRAY);
    }

    /**
     * 根据状态效果是否为负面效果返回单效果药水灌注的详细悬停说明键。
     */
    public static String getSinglePotionTooltipKey(boolean harmful) {
        return harmful ? CURIO_POTION_HARMFUL_TOOLTIP_KEY : CURIO_POTION_BENEFICIAL_TOOLTIP_KEY;
    }

    /**
     * 根据复合药水是否为全负面效果返回复合药水灌注的固定详细悬停说明键。
     */
    public static String getCompositePotionTooltipKey(boolean harmful) {
        return harmful ? CURIO_POTION_COMPOSITE_HARMFUL_TOOLTIP_KEY : CURIO_POTION_COMPOSITE_BENEFICIAL_TOOLTIP_KEY;
    }

    /**
     * 根据药水灌注是否为负面攻击效果返回简短材料徽章说明键。
     */
    public static String getPotionShortTooltipKey(boolean harmful) {
        return harmful ? CURIO_POTION_HARMFUL_SHORT_TOOLTIP_KEY : CURIO_POTION_BENEFICIAL_SHORT_TOOLTIP_KEY;
    }

    /**
     * 根据运算方式返回对应的名称格式多语言键。
     */
    public static String getOperationNameKey(AttributeModifier.Operation operation) {
        return switch (operation) {
            case ADDITION -> CURIO_ATTR_ADD_NAME_KEY;
            case MULTIPLY_BASE -> CURIO_ATTR_BASE_NAME_KEY;
            case MULTIPLY_TOTAL -> CURIO_ATTR_TOTAL_NAME_KEY;
        };
    }

    /**
     * 根据运算方式返回对应的详细悬停说明多语言键。
     */
    public static String getOperationTooltipKey(AttributeModifier.Operation operation) {
        return switch (operation) {
            case ADDITION -> CURIO_ATTR_ADD_TOOLTIP_KEY;
            case MULTIPLY_BASE -> CURIO_ATTR_BASE_TOOLTIP_KEY;
            case MULTIPLY_TOTAL -> CURIO_ATTR_TOTAL_TOOLTIP_KEY;
        };
    }

    /**
     * 根据运算方式返回对应的简短材料徽章说明多语言键。
     */
    public static String getOperationShortTooltipKey(AttributeModifier.Operation operation) {
        return switch (operation) {
            case ADDITION -> CURIO_ATTR_ADD_SHORT_TOOLTIP_KEY;
            case MULTIPLY_BASE -> CURIO_ATTR_BASE_SHORT_TOOLTIP_KEY;
            case MULTIPLY_TOTAL -> CURIO_ATTR_TOTAL_SHORT_TOOLTIP_KEY;
        };
    }

    /**
     * 为已本地化的词条显示名称追加多语言饰品后缀。
     * 若当前语言未提供有效后缀或文本已包含该后缀，则原样返回以避免重复拼接。
     */
    public static String appendCurioSuffix(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String suffix = I18n.get(CURIO_SUFFIX_KEY);
        if (suffix == null || suffix.isEmpty() || CURIO_SUFFIX_KEY.equals(suffix) || text.endsWith(suffix)) {
            return text;
        }

        return text + suffix;
    }
}
