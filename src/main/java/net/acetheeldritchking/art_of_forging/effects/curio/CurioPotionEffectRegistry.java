package net.acetheeldritchking.art_of_forging.effects.curio;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ItemEffect;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 全状态效果与复合药水自动饰品词条注册中心。
 * 在模组通用初始化阶段自动扫描 Forge 状态效果注册表与药水注册表：
 * 1. 单效果词条（art_of_forging:curio_potion_<命名空间>_<状态效果路径>）：
 *    按词条等级动态决定 buff 等级，非负面每秒给予自身，负面攻击命中给予目标；
 * 2. 复合药水词条（art_of_forging:curio_potion_mix_<命名空间>_<药水路径>）：
 *    针对包含 >= 2 种不同状态效果的复合药水（如神龟药水）单独生成固定词条，
 *    内置各效果的固有等级不再随词条等级倍增；只要包含任意非负面效果即视为正面自增益（全部效果一起给予玩家自身），
 *    仅当全部效果均为负面时才视为攻击命中赋予目标。
 */
public final class CurioPotionEffectRegistry {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 单效果词条路径前缀与复合药水词条路径前缀（彼此与全属性词条前缀完全互斥）
    public static final String SINGLE_PATH_PREFIX = "curio_potion_";
    public static final String COMPOSITE_PATH_PREFIX = "curio_potion_mix_";

    // 默认持续时间（秒）：自动生成数据包写入效率为 30，手写数据包未填效率时同样回退为 30 秒
    public static final int DEFAULT_DURATION_SECONDS = 30;

    // 同步锁，确保多线程初始化与按需重建索引期间数据结构线程安全
    private static final Object LOCK = new Object();

    // 已同步过的 Forge 注册表条目数量，用于检测动态变化并按需增量刷新
    private static volatile int syncedEffectCount = -1;
    private static volatile int syncedPotionCount = -1;

    // 单效果词条索引表
    private static volatile Map<ItemEffect, SingleEntry> singleByEffect = Collections.emptyMap();
    private static volatile Map<String, SingleEntry> singleByEffectId = Collections.emptyMap();
    private static volatile Map<String, SingleEntry> singleByEffectPath = Collections.emptyMap();
    private static volatile Map<MobEffect, SingleEntry> singleByMobEffect = Collections.emptyMap();
    private static volatile List<SingleEntry> orderedSingleEntries = Collections.emptyList();

    // 复合药水词条索引表
    private static volatile Map<ItemEffect, CompositeEntry> compositeByEffect = Collections.emptyMap();
    private static volatile Map<String, CompositeEntry> compositeByEffectId = Collections.emptyMap();
    private static volatile Map<String, CompositeEntry> compositeByEffectPath = Collections.emptyMap();
    private static volatile Map<Potion, CompositeEntry> compositeByPotion = Collections.emptyMap();
    private static volatile List<CompositeEntry> orderedCompositeEntries = Collections.emptyList();

    /**
     * 复合药水中单条固定状态效果及其固有等级（1 起算，即 amplifier + 1）。
     */
    public record FixedEffect(MobEffect mobEffect, int fixedLevel) {
    }

    /**
     * 单状态效果自动饰品词条元数据记录。
     */
    public record SingleEntry(
            ItemEffect effect,
            String effectId,
            String effectPath,
            ResourceLocation mobEffectId,
            MobEffect mobEffect
    ) {
        /**
         * 判断当前状态效果是否属于负面效果（负面效果触发方式为攻击命中施加给目标）。
         */
        public boolean isHarmful() {
            return this.mobEffect.getCategory() == MobEffectCategory.HARMFUL;
        }
    }

    /**
     * 复合药水自动饰品词条元数据记录（如神龟药水：固定 4 级缓慢 + 3 级抗性提升）。
     */
    public record CompositeEntry(
            ItemEffect effect,
            String effectId,
            String effectPath,
            ResourceLocation potionId,
            Potion potion,
            List<FixedEffect> fixedEffects,
            boolean harmful
    ) {
        /**
         * 判断当前复合药水是否归类为负面攻击词条（仅当全部组成效果均为 HARMFUL 时为 true）。
         */
        public boolean isHarmful() {
            return this.harmful;
        }
    }

    // 私有构造方法，防止实例化工具类
    private CurioPotionEffectRegistry() {
    }

    /**
     * 显式初始化全状态效果与复合药水饰品词条注册表，通常在通用初始化阶段的同步队列中调用。
     */
    public static void init() {
        ensureInitialized();
        LOGGER.info("Registered {} single curio potion effects and {} composite curio potion effects",
                orderedSingleEntries.size(), orderedCompositeEntries.size());
    }

    /**
     * 确保注册表已与当前 Forge 状态效果及药水注册表同步；若数量变化则自动重建索引。
     */
    public static void ensureInitialized() {
        int currentEffects = ForgeRegistries.MOB_EFFECTS.getKeys().size();
        int currentPotions = ForgeRegistries.POTIONS.getKeys().size();
        if (syncedEffectCount == currentEffects
                && syncedPotionCount == currentPotions
                && !orderedSingleEntries.isEmpty()) {
            return;
        }

        synchronized (LOCK) {
            currentEffects = ForgeRegistries.MOB_EFFECTS.getKeys().size();
            currentPotions = ForgeRegistries.POTIONS.getKeys().size();
            if (syncedEffectCount == currentEffects
                    && syncedPotionCount == currentPotions
                    && !orderedSingleEntries.isEmpty()) {
                return;
            }

            // 1. 扫描全部状态效果注册单效果词条
            List<Map.Entry<ResourceLocation, MobEffect>> mobEffects = ForgeRegistries.MOB_EFFECTS.getEntries().stream()
                    .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                    .map(entry -> Map.entry(entry.getKey().location(), entry.getValue()))
                    .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                    .toList();

            Map<ItemEffect, SingleEntry> nextSingleByEffect = new LinkedHashMap<>();
            Map<String, SingleEntry> nextSingleById = new HashMap<>();
            Map<String, SingleEntry> nextSingleByPath = new HashMap<>();
            Map<MobEffect, SingleEntry> nextSingleByMob = new LinkedHashMap<>();

            for (Map.Entry<ResourceLocation, MobEffect> mobEffectEntry : mobEffects) {
                registerSingleEntry(
                        mobEffectEntry.getKey(),
                        mobEffectEntry.getValue(),
                        nextSingleByEffect,
                        nextSingleById,
                        nextSingleByPath,
                        nextSingleByMob
                );
            }

            // 2. 扫描全部药水注册表，为包含 >= 2 种不同状态效果的复合药水注册独立固定词条
            List<Map.Entry<ResourceLocation, Potion>> potions = ForgeRegistries.POTIONS.getEntries().stream()
                    .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                    .map(entry -> Map.entry(entry.getKey().location(), entry.getValue()))
                    .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                    .toList();

            Map<ItemEffect, CompositeEntry> nextCompositeByEffect = new LinkedHashMap<>();
            Map<String, CompositeEntry> nextCompositeById = new HashMap<>();
            Map<String, CompositeEntry> nextCompositeByPath = new HashMap<>();
            Map<Potion, CompositeEntry> nextCompositeByPotion = new LinkedHashMap<>();

            for (Map.Entry<ResourceLocation, Potion> potionEntry : potions) {
                registerCompositeEntry(
                        potionEntry.getKey(),
                        potionEntry.getValue(),
                        nextSingleByPath,
                        nextCompositeByEffect,
                        nextCompositeById,
                        nextCompositeByPath,
                        nextCompositeByPotion
                );
            }

            singleByEffect = Collections.unmodifiableMap(nextSingleByEffect);
            singleByEffectId = Collections.unmodifiableMap(nextSingleById);
            singleByEffectPath = Collections.unmodifiableMap(nextSingleByPath);
            singleByMobEffect = Collections.unmodifiableMap(nextSingleByMob);
            orderedSingleEntries = List.copyOf(nextSingleByEffect.values());

            compositeByEffect = Collections.unmodifiableMap(nextCompositeByEffect);
            compositeByEffectId = Collections.unmodifiableMap(nextCompositeById);
            compositeByEffectPath = Collections.unmodifiableMap(nextCompositeByPath);
            compositeByPotion = Collections.unmodifiableMap(nextCompositeByPotion);
            orderedCompositeEntries = List.copyOf(nextCompositeByEffect.values());

            syncedEffectCount = currentEffects;
            syncedPotionCount = currentPotions;
        }
    }

    /**
     * 注册单状态效果对应的 Tetra 饰品词条。
     */
    private static void registerSingleEntry(
            ResourceLocation mobEffectId,
            MobEffect mobEffect,
            Map<ItemEffect, SingleEntry> targetByEffect,
            Map<String, SingleEntry> targetById,
            Map<String, SingleEntry> targetByPath,
            Map<MobEffect, SingleEntry> targetByMob
    ) {
        String effectPath = buildSingleEffectPath(mobEffectId);
        String effectId = ArtOfForging.MOD_ID + ":" + effectPath;

        SingleEntry existing = targetByPath.get(effectPath);
        if (existing != null && !existing.mobEffectId().equals(mobEffectId)) {
            LOGGER.warn("Curio single potion effect key collision on {}: keeping {}, skipping {}",
                    effectId, existing.mobEffectId(), mobEffectId);
            return;
        }

        ItemEffect itemEffect = ItemEffect.get(effectId);
        SingleEntry entry = new SingleEntry(itemEffect, effectId, effectPath, mobEffectId, mobEffect);

        targetByEffect.put(itemEffect, entry);
        targetById.put(effectId, entry);
        targetByPath.put(effectPath, entry);
        targetByMob.put(mobEffect, entry);
    }

    /**
     * 为包含 >= 2 种不同状态效果的复合药水注册独立固定词条。
     */
    private static void registerCompositeEntry(
            ResourceLocation potionId,
            Potion potion,
            Map<String, SingleEntry> existingSingleByPath,
            Map<ItemEffect, CompositeEntry> targetByEffect,
            Map<String, CompositeEntry> targetById,
            Map<String, CompositeEntry> targetByPath,
            Map<Potion, CompositeEntry> targetByPotion
    ) {
        List<MobEffectInstance> rawEffects = potion.getEffects();
        if (rawEffects == null || rawEffects.size() < 2) {
            return;
        }

        // 去重并保留同效果最高固有等级（1 起算）
        Map<MobEffect, Integer> mergedFixed = new LinkedHashMap<>();
        for (MobEffectInstance instance : rawEffects) {
            if (instance == null || instance.getEffect() == null) {
                continue;
            }
            int level = Math.max(1, instance.getAmplifier() + 1);
            mergedFixed.merge(instance.getEffect(), level, Math::max);
        }
        if (mergedFixed.size() < 2) {
            return;
        }

        List<FixedEffect> fixedEffects = mergedFixed.entrySet().stream()
                .map(entry -> new FixedEffect(entry.getKey(), entry.getValue()))
                .toList();

        // 只要复合药水中包含任意非负面（正面/中性）效果，即整体视为正面给玩家自身；仅全负面时为攻击施加目标
        boolean allHarmful = fixedEffects.stream()
                .allMatch(fixed -> fixed.mobEffect().getCategory() == MobEffectCategory.HARMFUL);

        String effectPath = buildCompositeEffectPath(potionId);
        String effectId = ArtOfForging.MOD_ID + ":" + effectPath;

        if (existingSingleByPath.containsKey(effectPath)) {
            LOGGER.warn("Curio composite potion effect key {} collides with single effect key, skipping {}",
                    effectId, potionId);
            return;
        }

        CompositeEntry existing = targetByPath.get(effectPath);
        if (existing != null && !existing.potionId().equals(potionId)) {
            LOGGER.warn("Curio composite potion effect key collision on {}: keeping {}, skipping {}",
                    effectId, existing.potionId(), potionId);
            return;
        }

        ItemEffect itemEffect = ItemEffect.get(effectId);
        CompositeEntry entry = new CompositeEntry(
                itemEffect, effectId, effectPath, potionId, potion, fixedEffects, allHarmful
        );

        targetByEffect.put(itemEffect, entry);
        targetById.put(effectId, entry);
        targetByPath.put(effectPath, entry);
        targetByPotion.put(potion, entry);
    }

    /**
     * 将状态效果资源标识规整为不含命名空间的单效果词条路径。
     */
    public static String buildSingleEffectPath(ResourceLocation mobEffectId) {
        return SINGLE_PATH_PREFIX
                + normalizeSegment(mobEffectId.getNamespace())
                + "_"
                + normalizeSegment(mobEffectId.getPath());
    }

    /**
     * 将复合药水资源标识规整为不含命名空间的复合药水词条路径。
     */
    public static String buildCompositeEffectPath(ResourceLocation potionId) {
        return COMPOSITE_PATH_PREFIX
                + normalizeSegment(potionId.getNamespace())
                + "_"
                + normalizeSegment(potionId.getPath());
    }

    /**
     * 将命名空间或路径中的点号、斜杠及其他特殊字符规整为下划线，保证数据包与语言键安全。
     */
    public static String normalizeSegment(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-') {
                builder.append(ch);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    /**
     * 判断给定不含命名空间的词条路径是否属于自动生成的药水灌注词条（单效果或复合药水）。
     */
    public static boolean isAnyPotionEffectPath(@Nullable String effectPath) {
        if (effectPath == null || effectPath.isEmpty()) {
            return false;
        }
        ensureInitialized();
        return singleByEffectPath.containsKey(effectPath) || compositeByEffectPath.containsKey(effectPath);
    }

    /**
     * 判断给定 Tetra ItemEffect 是否属于自动生成的药水灌注词条（单效果或复合药水）。
     */
    public static boolean isAnyPotionEffect(@Nullable ItemEffect effect) {
        if (effect == null) {
            return false;
        }
        ensureInitialized();
        return singleByEffect.containsKey(effect) || compositeByEffect.containsKey(effect);
    }

    public static List<SingleEntry> getAllSingleEntries() {
        ensureInitialized();
        return orderedSingleEntries;
    }

    public static List<CompositeEntry> getAllCompositeEntries() {
        ensureInitialized();
        return orderedCompositeEntries;
    }

    @Nullable
    public static SingleEntry getSingleByEffect(@Nullable ItemEffect effect) {
        if (effect == null) {
            return null;
        }
        ensureInitialized();
        return singleByEffect.get(effect);
    }

    @Nullable
    public static SingleEntry getSingleByEffectId(@Nullable String effectId) {
        if (effectId == null || effectId.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return singleByEffectId.get(effectId);
    }

    @Nullable
    public static SingleEntry getSingleByEffectPath(@Nullable String effectPath) {
        if (effectPath == null || effectPath.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return singleByEffectPath.get(effectPath);
    }

    @Nullable
    public static SingleEntry getSingleByMobEffect(@Nullable MobEffect mobEffect) {
        if (mobEffect == null) {
            return null;
        }
        ensureInitialized();
        return singleByMobEffect.get(mobEffect);
    }

    @Nullable
    public static CompositeEntry getCompositeByEffect(@Nullable ItemEffect effect) {
        if (effect == null) {
            return null;
        }
        ensureInitialized();
        return compositeByEffect.get(effect);
    }

    @Nullable
    public static CompositeEntry getCompositeByEffectId(@Nullable String effectId) {
        if (effectId == null || effectId.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return compositeByEffectId.get(effectId);
    }

    @Nullable
    public static CompositeEntry getCompositeByEffectPath(@Nullable String effectPath) {
        if (effectPath == null || effectPath.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return compositeByEffectPath.get(effectPath);
    }

    @Nullable
    public static CompositeEntry getCompositeByPotion(@Nullable Potion potion) {
        if (potion == null) {
            return null;
        }
        ensureInitialized();
        return compositeByPotion.get(potion);
    }
}
