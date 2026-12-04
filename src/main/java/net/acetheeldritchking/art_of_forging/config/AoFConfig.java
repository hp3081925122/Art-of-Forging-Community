package net.acetheeldritchking.art_of_forging.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

/**
 * 锻造之艺通用配置文件（config/art_of_forging-common.toml）。
 * 控制酿造反应核心自动生成时的瞬发效果跳过开关以及物品、药水、状态效果黑名单。
 */
public final class AoFConfig {
    // 通用配置规范构建器与最终配置对象
    private static final ForgeConfigSpec.Builder COMMON_BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec SERVER_SPEC;
    private static final List<String> DEFAULT_HAMMER_BLACKLIST = List.of("arrested", "hollow");
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> HAMMER_IMPROVEMENT_BLACKLIST;

    // 酿造反应核心自动生成配置项
    public static final ForgeConfigSpec.BooleanValue SKIP_INSTANT_EFFECTS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REAGENT_ITEM_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REAGENT_POTION_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REAGENT_EFFECT_BLACKLIST;

    static {
        COMMON_BUILDER.comment("酿造反应核心自动生成配置（修改后执行 /reload 即可重新生成反应核心）")
                .push("reagent_auto_generation");

        SKIP_INSTANT_EFFECTS = COMMON_BUILDER
                .comment("是否自动跳过无持续时间的瞬发状态效果（如瞬间治疗、瞬间伤害），默认开启以避免每刻触发造成数值崩坏")
                .define("skipInstantEffects", true);

        REAGENT_ITEM_BLACKLIST = COMMON_BUILDER
                .comment("禁止自动注册为反应核心的酿造原材料物品 ID 黑名单，例如 [\"minecraft:turtle_helmet\"]")
                .defineListAllowEmpty(
                        List.of("itemBlacklist"),
                        Collections::emptyList,
                        AoFConfig::isValidResourceLocationString
                );

        REAGENT_POTION_BLACKLIST = COMMON_BUILDER
                .comment("禁止自动注册为反应核心的药水 ID 黑名单，例如 [\"minecraft:turtle_master\"]")
                .defineListAllowEmpty(
                        List.of("potionBlacklist"),
                        Collections::emptyList,
                        AoFConfig::isValidResourceLocationString
                );

        REAGENT_EFFECT_BLACKLIST = COMMON_BUILDER
                .comment("禁止自动注册为反应核心的状态效果 ID 黑名单，例如 [\"minecraft:resistance\"]")
                .defineListAllowEmpty(
                        List.of("effectBlacklist"),
                        Collections::emptyList,
                        AoFConfig::isValidResourceLocationString
                );

        COMMON_BUILDER.pop();
        COMMON_SPEC = COMMON_BUILDER.build();

        // 服务器配置随联机同步，确保打造与工作台预览使用同一份黑名单。
        ForgeConfigSpec.Builder serverBuilder = new ForgeConfigSpec.Builder();
        serverBuilder.push("modular_hammer");
        HAMMER_IMPROVEMENT_BLACKLIST = serverBuilder
                .comment("精密锻锤更换模块时不保留的改进键。")
                .defineListAllowEmpty(List.of("improvementBlacklist"), () -> DEFAULT_HAMMER_BLACKLIST,
                        AoFConfig::isValidResourceLocationString);
        serverBuilder.pop();
        SERVER_SPEC = serverBuilder.build();
    }

    // 私有构造方法，防止实例化配置工具类
    private AoFConfig() {
    }

    public static boolean isHammerImprovementBlacklisted(String key) {
        List<? extends String> entries = SERVER_SPEC.isLoaded()
                ? HAMMER_IMPROVEMENT_BLACKLIST.get() : DEFAULT_HAMMER_BLACKLIST;
        return entries.stream().anyMatch(entry -> key.equals(entry.trim()));
    }

    /**
     * 校验配置列表中的条目是否为合法的命名空间资源路径字符串。
     */
    private static boolean isValidResourceLocationString(@Nullable Object value) {
        return value instanceof String text && ResourceLocation.tryParse(text.trim()) != null;
    }

    /**
     * 判断是否跳过瞬发状态效果（配置尚未加载完成时安全回退为 true）。
     */
    public static boolean shouldSkipInstantEffects() {
        if (!COMMON_SPEC.isLoaded()) {
            return true;
        }
        return Boolean.TRUE.equals(SKIP_INSTANT_EFFECTS.get());
    }

    /**
     * 判断指定原材料物品 ID 是否位于反应核心物品黑名单中。
     */
    public static boolean isItemBlacklisted(@Nullable ResourceLocation itemId) {
        return containsId(REAGENT_ITEM_BLACKLIST, itemId);
    }

    /**
     * 判断指定药水 ID 是否位于反应核心药水黑名单中。
     */
    public static boolean isPotionBlacklisted(@Nullable ResourceLocation potionId) {
        return containsId(REAGENT_POTION_BLACKLIST, potionId);
    }

    /**
     * 判断指定状态效果 ID 是否位于反应核心状态效果黑名单中。
     */
    public static boolean isEffectBlacklisted(@Nullable ResourceLocation effectId) {
        return containsId(REAGENT_EFFECT_BLACKLIST, effectId);
    }

    /**
     * 统一比对配置列表与目标 ResourceLocation（自动去除空白并按标准资源路径解析）。
     */
    private static boolean containsId(
            ForgeConfigSpec.ConfigValue<List<? extends String>> configList,
            @Nullable ResourceLocation targetId
    ) {
        if (targetId == null || !COMMON_SPEC.isLoaded()) {
            return false;
        }
        List<? extends String> entries = configList.get();
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        for (String raw : entries) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            ResourceLocation parsed = ResourceLocation.tryParse(raw.trim());
            if (targetId.equals(parsed)) {
                return true;
            }
        }
        return false;
    }
}
