package net.acetheeldritchking.art_of_forging.effects.curio;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.data.EffectData;
import top.theillusivec4.curios.api.SlotContext;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 全属性自动饰品词条注册中心。
 * 在模组通用初始化阶段自动扫描 Forge 属性注册表中的全部原版及模组属性，
 * 为每项属性生成对应的固定加值、基础倍率与总计倍率三种 Tetra 饰品词条，
 * 并在佩戴模块化饰品时通过 Curios 官方 API 转换为原生属性修饰符。
 */
public final class CurioAttributeEffectRegistry {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 三种属性运算方式对应的词条路径前缀（彼此完全互斥，杜绝与任意模组命名空间冲突）
    public static final String PREFIX_ADDITION = "curio_attr_add_";
    public static final String PREFIX_MULTIPLY_BASE = "curio_attr_base_";
    public static final String PREFIX_MULTIPLY_TOTAL = "curio_attr_total_";

    // 数值归零判定阈值，避免浮点误差生成无效的 0 加成修饰符
    private static final double ZERO_EPSILON = 1.0E-6D;

    // 同步锁，确保多线程初始化与延迟刷新期间数据结构线程安全
    private static final Object LOCK = new Object();

    // 已同步过的 Forge 属性注册表数量，用于检测动态变化并按需增量刷新
    private static volatile int syncedAttributeCount = -1;

    // 按 Tetra ItemEffect 实例索引的只读映射表
    private static volatile Map<ItemEffect, Entry> byEffect = Collections.emptyMap();

    // 按完整词条 ID（如 art_of_forging:curio_attr_add_minecraft_generic_max_health）索引的映射表
    private static volatile Map<String, Entry> byEffectId = Collections.emptyMap();

    // 按去命名空间词条路径（如 curio_attr_add_minecraft_generic_max_health）索引的映射表
    private static volatile Map<String, Entry> byEffectPath = Collections.emptyMap();

    // 按属性注册 ID 与运算方式稳定排序后的全部词条条目列表
    private static volatile List<Entry> orderedEntries = Collections.emptyList();

    /**
     * 单个自动生成的饰品属性词条元数据记录。
     *
     * @param effect      Tetra 效果键实例
     * @param effectId    完整带命名空间的词条 ID
     * @param effectPath  不含命名空间前缀的词条路径
     * @param attributeId 对应的 Forge 属性注册表 ID
     * @param attribute   对应的实体属性对象
     * @param operation   属性修饰符运算方式
     */
    public record Entry(
            ItemEffect effect,
            String effectId,
            String effectPath,
            ResourceLocation attributeId,
            Attribute attribute,
            AttributeModifier.Operation operation
    ) {
        /**
         * 判断当前词条是否属于百分比乘法运算（基础倍率或总计倍率）。
         */
        public boolean isPercentageOperation() {
            return this.operation == AttributeModifier.Operation.MULTIPLY_BASE
                    || this.operation == AttributeModifier.Operation.MULTIPLY_TOTAL;
        }
    }

    // 私有构造方法，防止实例化工具类
    private CurioAttributeEffectRegistry() {
    }

    /**
     * 显式初始化全属性饰品词条注册表，通常在通用初始化阶段的同步队列中调用。
     */
    public static void init() {
        ensureInitialized();
        LOGGER.info("Registered {} auto-generated curio attribute effects for {} Forge attributes",
                orderedEntries.size(), syncedAttributeCount);
    }

    /**
     * 确保注册表已与当前 Forge 属性注册表同步；若属性集合发生增长则自动重建索引。
     */
    public static void ensureInitialized() {
        int currentCount = ForgeRegistries.ATTRIBUTES.getKeys().size();
        if (syncedAttributeCount == currentCount && !orderedEntries.isEmpty()) {
            return;
        }

        synchronized (LOCK) {
            currentCount = ForgeRegistries.ATTRIBUTES.getKeys().size();
            if (syncedAttributeCount == currentCount && !orderedEntries.isEmpty()) {
                return;
            }

            // 按资源路径字母顺序收集所有有效属性，保证客户端显示与提示顺序稳定一致
            List<Map.Entry<ResourceLocation, Attribute>> attributes = ForgeRegistries.ATTRIBUTES.getEntries().stream()
                    .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                    .map(entry -> Map.entry(entry.getKey().location(), entry.getValue()))
                    .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                    .toList();

            Map<ItemEffect, Entry> nextByEffect = new LinkedHashMap<>();
            Map<String, Entry> nextByEffectId = new HashMap<>();
            Map<String, Entry> nextByEffectPath = new HashMap<>();

            // 为每个注册属性自动创建固定加值、基础倍率与总计倍率三个词条
            for (Map.Entry<ResourceLocation, Attribute> attributeEntry : attributes) {
                ResourceLocation attributeId = attributeEntry.getKey();
                Attribute attribute = attributeEntry.getValue();
                registerOperationEntry(attributeId, attribute, AttributeModifier.Operation.ADDITION,
                        nextByEffect, nextByEffectId, nextByEffectPath);
                registerOperationEntry(attributeId, attribute, AttributeModifier.Operation.MULTIPLY_BASE,
                        nextByEffect, nextByEffectId, nextByEffectPath);
                registerOperationEntry(attributeId, attribute, AttributeModifier.Operation.MULTIPLY_TOTAL,
                        nextByEffect, nextByEffectId, nextByEffectPath);
            }

            byEffect = Collections.unmodifiableMap(nextByEffect);
            byEffectId = Collections.unmodifiableMap(nextByEffectId);
            byEffectPath = Collections.unmodifiableMap(nextByEffectPath);
            orderedEntries = List.copyOf(nextByEffect.values());
            syncedAttributeCount = currentCount;
        }
    }

    /**
     * 注册单个属性在指定运算方式下的 Tetra 饰品词条，并检测可能存在的规整后键名冲突。
     */
    private static void registerOperationEntry(
            ResourceLocation attributeId,
            Attribute attribute,
            AttributeModifier.Operation operation,
            Map<ItemEffect, Entry> targetByEffect,
            Map<String, Entry> targetByEffectId,
            Map<String, Entry> targetByEffectPath
    ) {
        String effectPath = buildEffectPath(attributeId, operation);
        String effectId = ArtOfForging.MOD_ID + ":" + effectPath;

        // 极端情况下若不同属性规整后发生键名冲突，记录警告并跳过重复覆写
        Entry existing = targetByEffectPath.get(effectPath);
        if (existing != null && !existing.attributeId().equals(attributeId)) {
            LOGGER.warn("Curio attribute effect key collision on {}: keeping {}, skipping {}",
                    effectId, existing.attributeId(), attributeId);
            return;
        }

        // 通过 Tetra 官方 ItemEffect.get 注册或复用全局效果键实例
        ItemEffect itemEffect = ItemEffect.get(effectId);
        Entry entry = new Entry(itemEffect, effectId, effectPath, attributeId, attribute, operation);

        targetByEffect.put(itemEffect, entry);
        targetByEffectId.put(effectId, entry);
        targetByEffectPath.put(effectPath, entry);
    }

    /**
     * 将属性资源标识与运算方式规整为统一词条路径（不含模组命名空间前缀）。
     */
    public static String buildEffectPath(ResourceLocation attributeId, AttributeModifier.Operation operation) {
        String normalizedNamespace = normalizeSegment(attributeId.getNamespace());
        String normalizedPath = normalizeSegment(attributeId.getPath());
        return getOperationPrefix(operation) + normalizedNamespace + "_" + normalizedPath;
    }

    /**
     * 将属性资源标识与运算方式规整为完整的 Tetra 词条 ID。
     */
    public static String buildEffectId(ResourceLocation attributeId, AttributeModifier.Operation operation) {
        return ArtOfForging.MOD_ID + ":" + buildEffectPath(attributeId, operation);
    }

    /**
     * 根据属性修饰符运算方式返回对应的词条路径前缀。
     */
    public static String getOperationPrefix(AttributeModifier.Operation operation) {
        return switch (operation) {
            case ADDITION -> PREFIX_ADDITION;
            case MULTIPLY_BASE -> PREFIX_MULTIPLY_BASE;
            case MULTIPLY_TOTAL -> PREFIX_MULTIPLY_TOTAL;
        };
    }

    /**
     * 将命名空间或路径中的点号、斜杠及其他特殊字符规整为下划线，确保数据包与界面键名统一安全。
     */
    private static String normalizeSegment(String raw) {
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
     * 获取全部已注册的饰品属性词条条目（只读有序列表）。
     */
    public static List<Entry> getAllEntries() {
        ensureInitialized();
        return orderedEntries;
    }

    /**
     * 根据 Tetra ItemEffect 查询对应的饰品属性词条元数据。
     */
    @Nullable
    public static Entry getByEffect(@Nullable ItemEffect effect) {
        if (effect == null) {
            return null;
        }
        ensureInitialized();
        return byEffect.get(effect);
    }

    /**
     * 根据完整词条 ID（含 art_of_forging: 前缀）查询对应的饰品属性词条元数据。
     */
    @Nullable
    public static Entry getByEffectId(@Nullable String effectId) {
        if (effectId == null || effectId.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return byEffectId.get(effectId);
    }

    /**
     * 根据不含命名空间前缀的词条路径查询对应的饰品属性词条元数据。
     */
    @Nullable
    public static Entry getByEffectPath(@Nullable String effectPath) {
        if (effectPath == null || effectPath.isEmpty()) {
            return null;
        }
        ensureInitialized();
        return byEffectPath.get(effectPath);
    }

    /**
     * 从 Tetra EffectData 中读取指定词条的精确浮点总值。
     * 直接读取原始 levelMap 与 efficiencyMap 并求和，避免 Tetra 默认 getLevel 四舍五入丢失小数，
     * 同时完整支持单值小数（如 0.05）、负值（如 -2）以及二元数组（如 [2, 0.5] 或 [0, 0.05]）。
     */
    public static double getEffectAmount(@Nullable EffectData effectData, @Nullable ItemEffect effect) {
        if (effectData == null || effect == null) {
            return 0.0D;
        }

        double total = 0.0D;
        if (effectData.levelMap != null) {
            Float levelValue = effectData.levelMap.get(effect);
            if (levelValue != null && Float.isFinite(levelValue)) {
                total += levelValue.doubleValue();
            }
        }
        if (effectData.efficiencyMap != null) {
            Float efficiencyValue = effectData.efficiencyMap.get(effect);
            if (efficiencyValue != null && Float.isFinite(efficiencyValue)) {
                total += efficiencyValue.doubleValue();
            }
        }
        return total;
    }

    /**
     * 从模块化物品堆的饰品属性词条中收集全部 Curios 原生属性修饰符。
     * 生成的修饰符直接交由 Curios API 执行生效、卸载、物品 Tooltip 渲染与第三方模组事件广播。
     */
    public static Multimap<Attribute, AttributeModifier> collectCurioAttributeModifiers(
            IModularItem modularItem,
            ItemStack stack,
            @Nullable SlotContext slotContext,
            @Nullable UUID baseUuid
    ) {
        // 空物品或已损毁的模块化饰品不提供任何属性加成
        if (stack.isEmpty() || modularItem.isBroken(stack)) {
            return ImmutableMultimap.of();
        }

        EffectData effectData = modularItem.getEffectDataCached(stack);
        if (effectData == null) {
            return ImmutableMultimap.of();
        }

        // 汇总 levelMap 与 efficiencyMap 中的所有词条键（不走过滤负值的 TierData.getValues）
        Set<ItemEffect> presentEffects = collectAllEffectKeys(effectData);
        if (presentEffects.isEmpty()) {
            return ImmutableMultimap.of();
        }

        ensureInitialized();

        // 使用有序多值映射保持同一物品的提示行顺序稳定
        LinkedHashMultimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        String slotIdentifier = slotContext != null ? slotContext.identifier() : "charm";
        UUID safeBaseUuid = baseUuid != null
                ? baseUuid
                : UUID.nameUUIDFromBytes((ArtOfForging.MOD_ID + ":" + slotIdentifier).getBytes(StandardCharsets.UTF_8));

        // 收集并按词条 ID 排序匹配到的饰品属性词条，确保 Tooltip 与属性应用顺序跨重启稳定一致
        List<Entry> matchedEntries = presentEffects.stream()
                .map(byEffect::get)
                .filter(entry -> entry != null)
                .sorted(Comparator.comparing(Entry::effectId))
                .toList();

        for (Entry entry : matchedEntries) {
            double amount = getEffectAmount(effectData, entry.effect());
            if (!Double.isFinite(amount) || Math.abs(amount) < ZERO_EPSILON) {
                continue;
            }

            UUID modifierUuid = createModifierUuid(safeBaseUuid, entry.attributeId(), entry.operation());
            String modifierName = ArtOfForging.MOD_ID + ":" + slotIdentifier + ":" + entry.effectPath();
            modifiers.put(entry.attribute(), new AttributeModifier(modifierUuid, modifierName, amount, entry.operation()));
        }

        return modifiers;
    }

    /**
     * 收集 EffectData 中 levelMap 与 efficiencyMap 出现过的全部非空词条键，保留正负数值词条。
     */
    private static Set<ItemEffect> collectAllEffectKeys(EffectData effectData) {
        Set<ItemEffect> keys = new LinkedHashSet<>();
        if (effectData.levelMap != null && !effectData.levelMap.isEmpty()) {
            keys.addAll(effectData.levelMap.keySet());
        }
        if (effectData.efficiencyMap != null && !effectData.efficiencyMap.isEmpty()) {
            keys.addAll(effectData.efficiencyMap.keySet());
        }
        return keys;
    }

    /**
     * 基于 Curios 槽位基准 UUID、属性注册 ID 与运算方式派生稳定唯一的修饰符 UUID。
     * 既防止同一饰品对同一属性同时提供固定加值与百分比倍率时在 AttributeInstance 中发生 UUID 冲突，
     * 又保证不同 Curios 槽位或索引可独立叠加并在卸载时精准清除。
     */
    private static UUID createModifierUuid(
            UUID baseUuid,
            ResourceLocation attributeId,
            AttributeModifier.Operation operation
    ) {
        String seed = baseUuid + ":" + attributeId + ":" + operation.name();
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 判断给定集合中是否存在至少一个已注册的自动饰品属性词条（供内部或扩展模组检查）。
     */
    public static boolean containsAnyAttributeEffect(Collection<ItemEffect> effects) {
        if (effects == null || effects.isEmpty()) {
            return false;
        }
        ensureInitialized();
        for (ItemEffect effect : effects) {
            if (byEffect.containsKey(effect)) {
                return true;
            }
        }
        return false;
    }
}
