package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
import net.acetheeldritchking.art_of_forging.item.modular.ModularArtifact;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * 饰品栏专属词条客户端显示辅助类。
 * 统一处理静态饰品词条与自动生成的全属性饰品词条的识别、动态本地化名称解析、
 * 多语言【饰品】后缀拼接以及模块化饰品属性屏蔽上下文判定。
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
            "third_sight"
    );

    // 私有构造方法，防止实例化工具类
    private CurioEffectDisplayHelper() {
    }

    /**
     * 判断传入物品堆是否为本模组的模块化饰品。
     */
    public static boolean isModularArtifact(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ModularArtifact;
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
     * 判断传入的 Tetra 词条 ID 是否为仅在饰品栏生效的词条（含静态词条与自动属性词条）。
     */
    public static boolean isCurioEffectId(@Nullable String effectId) {
        if (effectId == null || !effectId.startsWith(EFFECT_ID_PREFIX)) {
            return false;
        }
        String effectPath = effectId.substring(EFFECT_ID_PREFIX.length());
        return STATIC_CURIO_EFFECT_PATHS.contains(effectPath)
                || CurioAttributeEffectRegistry.getByEffectPath(effectPath) != null;
    }

    /**
     * 判断传入的界面标题语言键是否对应本模组的饰品栏专属词条（含静态词条与自动属性词条）。
     * 同时兼容 tetra.stats.<命名空间:词条> 与 art_of_forging.effect.<词条>.name 两种键格式。
     */
    public static boolean isCurioLabelKey(@Nullable String labelKey) {
        String effectPath = extractEffectPathFromLabelKey(labelKey);
        if (effectPath == null) {
            return false;
        }
        return STATIC_CURIO_EFFECT_PATHS.contains(effectPath)
                || CurioAttributeEffectRegistry.getByEffectPath(effectPath) != null;
    }

    /**
     * 从界面标题语言键中提取本模组词条路径；不匹配本模组键格式时返回空。
     */
    @Nullable
    private static String extractEffectPathFromLabelKey(@Nullable String labelKey) {
        if (labelKey == null || labelKey.isEmpty()) {
            return null;
        }

        // 匹配 Tetra 材料与属性栏标准键格式：tetra.stats.art_of_forging:<词条>
        if (labelKey.startsWith(TETRA_STATS_PREFIX)) {
            return labelKey.substring(TETRA_STATS_PREFIX.length());
        }

        // 匹配本模组效果名称键格式：art_of_forging.effect.<词条>.name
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

        String localized = I18n.get("tetra.stats." + effectId);
        return isCurioEffectId(effectId) ? appendCurioSuffix(localized) : localized;
    }

    /**
     * 根据界面标题语言键与回退文本解析最终本地化显示名称，
     * 针对自动生成的属性词条动态读取对应属性的本地化名并拼接运算类型与饰品后缀。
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

        if (STATIC_CURIO_EFFECT_PATHS.contains(effectPath)) {
            return appendCurioSuffix(fallbackText);
        }

        return fallbackText;
    }

    /**
     * 解析单个自动生成的饰品属性词条显示名。
     * 若资源包为该词条提供了专属翻译键则优先采用，否则自动结合原属性翻译名、运算方式与【饰品】后缀生成。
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

        return Component.translatable("tetra.stats." + effectId + ".tooltip_short").withStyle(ChatFormatting.GRAY);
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
