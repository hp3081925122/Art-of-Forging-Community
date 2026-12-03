package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.client.resources.language.I18n;

import java.util.Set;

/**
 * 饰品栏专属词条客户端显示辅助类。
 * 通过统一的多语言后缀键为仅在 Curios 饰品栏生效的词条追加本地化后缀，
 * 避免与武器词条混淆，并兼容第三方汉化与多语言资源包。
 */
public final class CurioEffectDisplayHelper {
    // 饰品专属后缀的多语言键（中文为【饰品】，英文为 [Curio] 等）
    public static final String CURIO_SUFFIX_KEY = ArtOfForging.MOD_ID + ".effect.curio_suffix";

    // 本模组词条 ID 命名空间前缀
    private static final String EFFECT_ID_PREFIX = ArtOfForging.MOD_ID + ":";

    // Tetra 材料与属性栏标准标题键前缀
    private static final String TETRA_STATS_PREFIX = "tetra.stats." + EFFECT_ID_PREFIX;

    // 本模组效果名称键前后缀
    private static final String EFFECT_NAME_PREFIX = ArtOfForging.MOD_ID + ".effect.";
    private static final String EFFECT_NAME_SUFFIX = ".name";

    // 仅在 Curios 饰品栏中生效的词条基础标识集合（唯一数据源）
    private static final Set<String> CURIO_EFFECT_PATHS = Set.of(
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
     * 判断传入的 Tetra 词条 ID 是否为仅在饰品栏生效的词条。
     */
    public static boolean isCurioEffectId(String effectId) {
        if (effectId == null || !effectId.startsWith(EFFECT_ID_PREFIX)) {
            return false;
        }
        return CURIO_EFFECT_PATHS.contains(effectId.substring(EFFECT_ID_PREFIX.length()));
    }

    /**
     * 判断传入的界面标题语言键是否对应本模组的饰品栏专属词条。
     * 同时兼容 tetra.stats.<命名空间:词条> 与 art_of_forging.effect.<词条>.name 两种键格式。
     */
    public static boolean isCurioLabelKey(String labelKey) {
        if (labelKey == null || labelKey.isEmpty()) {
            return false;
        }

        // 匹配 Tetra 材料与属性栏标准键格式：tetra.stats.art_of_forging:<词条>
        if (labelKey.startsWith(TETRA_STATS_PREFIX)) {
            return CURIO_EFFECT_PATHS.contains(labelKey.substring(TETRA_STATS_PREFIX.length()));
        }

        // 匹配本模组效果名称键格式：art_of_forging.effect.<词条>.name
        if (labelKey.startsWith(EFFECT_NAME_PREFIX) && labelKey.endsWith(EFFECT_NAME_SUFFIX)) {
            String effectPath = labelKey.substring(
                    EFFECT_NAME_PREFIX.length(),
                    labelKey.length() - EFFECT_NAME_SUFFIX.length()
            );
            return CURIO_EFFECT_PATHS.contains(effectPath);
        }

        return false;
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
