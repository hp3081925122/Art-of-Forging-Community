package net.acetheeldritchking.art_of_forging.client.holo;

import com.google.common.collect.Multimap;
import net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.BasicStatSorterAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StatGetterAttributeAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StatGetterAttributeAdditionAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StatGetterAttributeMultiplyAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StatGetterEffectEfficiencyAccessor;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.StatGetterEffectLevelAccessor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.gui.stats.getter.IStatGetter;
import se.mickelus.tetra.gui.stats.getter.StatFormat;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttribute;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttributeAddition;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttributeMultiply;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectEfficiency;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectLevel;
import se.mickelus.tetra.gui.stats.sorting.BasicStatSorter;
import se.mickelus.tetra.gui.stats.sorting.IStatSorter;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.data.EffectData;
import se.mickelus.tetra.module.data.MaterialMultiplier;
import se.mickelus.tetra.module.data.MaterialVariantData;
import se.mickelus.tetra.module.data.ModuleData;
import se.mickelus.tetra.module.data.VariantData;
import se.mickelus.tetra.module.schematic.OutcomePreview;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;
import se.mickelus.tetra.properties.AttributeHelper;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * 在模块展开材料变体前快照各模块基于硬度（primary）、密度（secondary）、韧性/灵活度（tertiary）
 * 转换出的 attribute 与 effect，并在全息球排序下拉框中自动补全缺失的对应排序器。
 */
public final class HoloModuleExtractSorterHelper {
    private static final double ZERO_EPSILON = 1.0E-6D;
    private static final float FLOAT_EPSILON = 1.0E-6F;

    private static final DecimalFormatSymbols ROOT_SYMBOLS = DecimalFormatSymbols.getInstance(Locale.ROOT);
    private static final Map<String, ExtractedStats> MODULE_EXTRACTS = new ConcurrentHashMap<>();

    private HoloModuleExtractSorterHelper() {
    }

    public static void clearSnapshots() {
        MODULE_EXTRACTS.clear();
    }

    public static void recordModuleExtracts(String moduleKey, @Nullable ModuleData moduleData) {
        if (moduleKey == null || moduleKey.isEmpty() || moduleData == null || moduleData.variants == null) {
            return;
        }
        ExtractedStats collected = new ExtractedStats();
        for (VariantData variant : moduleData.variants) {
            if (variant instanceof MaterialVariantData materialVariant && materialVariant.extract != null) {
                collected.collectFrom(materialVariant.extract);
            }
        }
        if (!collected.isEmpty()) {
            MODULE_EXTRACTS.put(moduleKey, collected);
        }
    }

    public static IStatSorter[] mergeWithExtractedSorters(
            IStatSorter[] existing,
            @Nullable OutcomePreview[] previews,
            @Nullable String slot,
            @Nullable UpgradeSchematic schematic,
            @Nullable Player player) {
        if (previews == null || previews.length == 0) {
            return existing;
        }

        ExtractedStats combined = new ExtractedStats();
        Set<String> seenModuleKeys = new HashSet<>();
        for (OutcomePreview preview : previews) {
            if (preview == null) {
                continue;
            }
            if (slot != null && preview.itemStack != null && preview.itemStack.getItem() instanceof IModularItem modularItem) {
                ItemModule installed = modularItem.getModuleFromSlot(preview.itemStack, slot);
                if (installed != null && seenModuleKeys.add(installed.getKey())) {
                    combined.merge(MODULE_EXTRACTS.get(installed.getKey()));
                }
            }
            if (preview.moduleKey != null && seenModuleKeys.add(preview.moduleKey)) {
                combined.merge(MODULE_EXTRACTS.get(preview.moduleKey));
            }
        }
        if (schematic != null) {
            MaterialMultiplier translation = schematic.getMaterialTranslation();
            if (translation != null) {
                combined.collectFrom(translation);
            }
        }
        if (combined.isEmpty()) {
            return existing;
        }

        Set<AttrKey> coveredAttrs = new HashSet<>();
        Set<EffectKey> coveredEffects = new HashSet<>();
        Set<String> coveredNames = new HashSet<>();
        List<IStatSorter> result = new ArrayList<>(existing.length + 8);

        for (IStatSorter sorter : existing) {
            if (sorter == null) {
                continue;
            }
            result.add(sorter);
            String name = sorter.getName();
            if (name != null) {
                coveredNames.add(name);
            }
            indexExistingSorter(sorter, coveredAttrs, coveredEffects);
        }

        boolean addedAny = false;

        for (AttrKey attrKey : combined.attributes) {
            if (coveredAttrs.contains(attrKey)) {
                continue;
            }
            IStatSorter candidate = createAttributeSorter(attrKey.attribute(), attrKey.multiply());
            String displayName = candidate.getName();
            if (displayName == null || displayName.isEmpty() || coveredNames.contains(displayName)) {
                continue;
            }
            if (anyPreviewShows(candidate, previews, player)) {
                result.add(candidate);
                coveredAttrs.add(attrKey);
                coveredNames.add(displayName);
                addedAny = true;
            }
        }

        for (EffectKey effectKey : combined.effects) {
            if (coveredEffects.contains(effectKey)) {
                continue;
            }
            IStatSorter candidate = createEffectSorter(effectKey.effect(), effectKey.efficiency());
            String displayName = candidate.getName();
            if (displayName == null || displayName.isEmpty() || coveredNames.contains(displayName)) {
                continue;
            }
            if (anyPreviewShows(candidate, previews, player)) {
                result.add(candidate);
                coveredEffects.add(effectKey);
                coveredNames.add(displayName);
                addedAny = true;
            }
        }

        if (!addedAny) {
            return existing;
        }

        result.sort(Comparator.comparing(IStatSorter::getPriority).reversed().thenComparing(IStatSorter::getName));
        return result.toArray(new IStatSorter[0]);
    }

    private static boolean anyPreviewShows(IStatSorter sorter, OutcomePreview[] previews, @Nullable Player player) {
        for (OutcomePreview preview : previews) {
            if (preview != null && preview.itemStack != null && !preview.itemStack.isEmpty()
                    && sorter.shouldShow(player, preview.itemStack)) {
                return true;
            }
        }
        return false;
    }

    private static void indexExistingSorter(
            IStatSorter sorter,
            Set<AttrKey> coveredAttrs,
            Set<EffectKey> coveredEffects) {
        if (!(sorter instanceof BasicStatSorter basic)) {
            return;
        }
        BasicStatSorterAccessor accessor = (BasicStatSorterAccessor) basic;
        String nameKey = accessor.artOfForging$getNameKey();
        if ("tetra.stats.attack_damage".equals(nameKey) || "tetra.stats.attack_damage_normalized".equals(nameKey)) {
            coveredAttrs.add(new AttrKey(Attributes.ATTACK_DAMAGE, false));
        } else if ("tetra.stats.speed".equals(nameKey) || "tetra.stats.speed_normalized".equals(nameKey)) {
            coveredAttrs.add(new AttrKey(Attributes.ATTACK_SPEED, false));
        }

        IStatGetter getter = accessor.artOfForging$getGetter();
        if (getter instanceof StatGetterAttribute attrGetter) {
            Attribute attr = ((StatGetterAttributeAccessor) attrGetter).artOfForging$getAttribute();
            if (attr != null) {
                coveredAttrs.add(new AttrKey(attr, false));
            }
        } else if (getter instanceof StatGetterAttributeAddition addGetter) {
            Attribute attr = ((StatGetterAttributeAdditionAccessor) addGetter).artOfForging$getAttribute();
            if (attr != null) {
                coveredAttrs.add(new AttrKey(attr, false));
            }
        } else if (getter instanceof StatGetterAttributeMultiply mulGetter) {
            Attribute attr = ((StatGetterAttributeMultiplyAccessor) mulGetter).artOfForging$getAttribute();
            if (attr != null) {
                coveredAttrs.add(new AttrKey(attr, true));
            }
        } else if (getter instanceof StatGetterEffectLevel lvlGetter) {
            ItemEffect effect = ((StatGetterEffectLevelAccessor) lvlGetter).artOfForging$getEffect();
            if (effect != null) {
                coveredEffects.add(new EffectKey(effect, false));
            }
        } else if (getter instanceof StatGetterEffectEfficiency effGetter) {
            ItemEffect effect = ((StatGetterEffectEfficiencyAccessor) effGetter).artOfForging$getEffect();
            if (effect != null) {
                coveredEffects.add(new EffectKey(effect, true));
            }
        }
    }

    private static IStatSorter createAttributeSorter(Attribute attribute, boolean multiply) {
        String baseName = I18n.get(attribute.getDescriptionId());
        String displayName = multiply ? appendSuffix(baseName, "tetra.attribute.multiplier") : baseName;

        ToDoubleFunction<ItemStack> reader = stack -> {
            if (stack == null || stack.isEmpty()
                    || CurioEffectDisplayHelper.isModularArtifact(stack)
                    || !(stack.getItem() instanceof IModularItem modularItem)) {
                return 0.0D;
            }
            Multimap<Attribute, AttributeModifier> map = modularItem.getAttributeModifiersCached(stack);
            if (map == null) {
                return 0.0D;
            }
            Collection<AttributeModifier> modifiers = map.get(attribute);
            if (modifiers == null || modifiers.isEmpty()) {
                return 0.0D;
            }
            if (multiply) {
                return (AttributeHelper.getMultiplyAmount(modifiers) - 1.0D) * 100.0D;
            }
            return AttributeHelper.getAdditionAmount(modifiers);
        };

        return new DynamicExtractSorter(displayName, reader, multiply);
    }

    private static IStatSorter createEffectSorter(ItemEffect effect, boolean efficiency) {
        String key = effect.getKey();
        CurioAttributeEffectRegistry.Entry curioEntry = CurioAttributeEffectRegistry.getByEffectId(key);
        if (curioEntry != null && !efficiency) {
            double scale = getCurioDisplayScale(curioEntry);
            String displayName = CurioEffectDisplayHelper.resolveAttributeDisplayName(curioEntry);
            ToDoubleFunction<ItemStack> reader = stack -> {
                if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
                    return 0.0D;
                }
                if (modularItem.isBroken(stack)) {
                    return 0.0D;
                }
                return CurioAttributeEffectRegistry.getEffectAmount(modularItem.getEffectDataCached(stack), effect) * scale;
            };
            return new DynamicExtractSorter(displayName, reader, curioEntry.isPercentageOperation());
        }

        String displayName = resolveEffectDisplayName(key, efficiency);
        ToDoubleFunction<ItemStack> reader = stack -> {
            if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
                return 0.0D;
            }
            return efficiency
                    ? modularItem.getEffectEfficiency(stack, effect)
                    : modularItem.getEffectLevel(stack, effect);
        };
        return new DynamicExtractSorter(displayName, reader, false);
    }

    private static double getCurioDisplayScale(CurioAttributeEffectRegistry.Entry entry) {
        if (entry.isPercentageOperation()) {
            return 100.0D;
        }
        if (entry.operation() == AttributeModifier.Operation.ADDITION
                && Attributes.KNOCKBACK_RESISTANCE.equals(entry.attribute())) {
            return 10.0D;
        }
        return 1.0D;
    }

    private static String resolveEffectDisplayName(String effectKey, boolean efficiency) {
        if (efficiency) {
            String effOverride = "tetra.stats." + effectKey + "_efficiency";
            if (I18n.exists(effOverride)) {
                String text = I18n.get(effOverride);
                return CurioEffectDisplayHelper.isCurioEffectId(effectKey)
                        ? CurioEffectDisplayHelper.appendCurioSuffix(text)
                        : text;
            }
        }

        String baseName = null;
        String statsKey = "tetra.stats." + effectKey;
        if (I18n.exists(statsKey)) {
            baseName = I18n.get(statsKey);
        } else if (I18n.exists(statsKey + ".name")) {
            baseName = I18n.get(statsKey + ".name");
        } else {
            int colon = effectKey.indexOf(':');
            if (colon > 0 && colon + 1 < effectKey.length()) {
                String ns = effectKey.substring(0, colon);
                String path = effectKey.substring(colon + 1);
                String modKey = ns + ".effect." + path + ".name";
                if (I18n.exists(modKey)) {
                    baseName = I18n.get(modKey);
                }
            }
        }
        if (baseName == null || baseName.isEmpty()) {
            baseName = effectKey;
        }
        if (efficiency) {
            baseName = appendSuffix(baseName, "tetra.stats.efficiency_suffix");
        }
        return CurioEffectDisplayHelper.isCurioEffectId(effectKey)
                ? CurioEffectDisplayHelper.appendCurioSuffix(baseName)
                : baseName;
    }

    private static String appendSuffix(String base, String suffixKey) {
        if (!I18n.exists(suffixKey)) {
            return base;
        }
        String suffix = I18n.get(suffixKey);
        if (suffix.isEmpty() || base.endsWith(suffix)) {
            return base;
        }
        return base + " " + suffix;
    }

    private static String formatCompact(double value, boolean percent) {
        double normalized = Math.abs(value) < ZERO_EPSILON ? 0.0D : value;
        double abs = Math.abs(normalized);
        String body;
        if (abs >= 1000.0D) {
            body = StatFormat.abbreviate.get(normalized);
        } else if (abs < ZERO_EPSILON || abs >= 10.0D || Math.abs(normalized - Math.rint(normalized)) < 0.01D) {
            body = Long.toString(Math.round(normalized));
        } else if (abs >= 0.1D) {
            body = new DecimalFormat("0.#", ROOT_SYMBOLS).format(normalized);
        } else {
            body = new DecimalFormat("0.##", ROOT_SYMBOLS).format(normalized);
        }
        return percent ? body + "%" : body;
    }

    private record AttrKey(Attribute attribute, boolean multiply) {
    }

    private record EffectKey(ItemEffect effect, boolean efficiency) {
    }

    private static final class ExtractedStats {
        private final Set<AttrKey> attributes = new LinkedHashSet<>();
        private final Set<EffectKey> effects = new LinkedHashSet<>();

        private boolean isEmpty() {
            return this.attributes.isEmpty() && this.effects.isEmpty();
        }

        private void merge(@Nullable ExtractedStats other) {
            if (other == null) {
                return;
            }
            this.attributes.addAll(other.attributes);
            this.effects.addAll(other.effects);
        }

        private void collectFrom(MaterialMultiplier multiplier) {
            collectAttributes(multiplier.primaryAttributes);
            collectAttributes(multiplier.secondaryAttributes);
            collectAttributes(multiplier.tertiaryAttributes);
            collectEffects(multiplier.primaryEffects);
            collectEffects(multiplier.secondaryEffects);
            collectEffects(multiplier.tertiaryEffects);
        }

        private void collectAttributes(@Nullable Multimap<Attribute, AttributeModifier> map) {
            if (map == null || map.isEmpty()) {
                return;
            }
            for (Map.Entry<Attribute, AttributeModifier> entry : map.entries()) {
                Attribute attr = entry.getKey();
                AttributeModifier mod = entry.getValue();
                if (attr != null && mod != null && Math.abs(mod.getAmount()) > ZERO_EPSILON) {
                    boolean multiply = mod.getOperation() != AttributeModifier.Operation.ADDITION;
                    this.attributes.add(new AttrKey(attr, multiply));
                }
            }
        }

        private void collectEffects(@Nullable EffectData data) {
            if (data == null) {
                return;
            }
            if (data.levelMap != null) {
                for (Map.Entry<ItemEffect, Float> entry : data.levelMap.entrySet()) {
                    ItemEffect effect = entry.getKey();
                    Float amount = entry.getValue();
                    if (effect != null && amount != null && Math.abs(amount) > FLOAT_EPSILON) {
                        this.effects.add(new EffectKey(effect, false));
                    }
                }
            }
            if (data.efficiencyMap != null) {
                for (Map.Entry<ItemEffect, Float> entry : data.efficiencyMap.entrySet()) {
                    ItemEffect effect = entry.getKey();
                    Float amount = entry.getValue();
                    if (effect != null && amount != null && Math.abs(amount) > FLOAT_EPSILON) {
                        this.effects.add(new EffectKey(effect, true));
                    }
                }
            }
        }
    }

    private static final class DynamicExtractSorter implements IStatSorter {
        private final String displayName;
        private final ToDoubleFunction<ItemStack> valueReader;
        private final boolean percent;

        private DynamicExtractSorter(String displayName, ToDoubleFunction<ItemStack> valueReader, boolean percent) {
            this.displayName = displayName;
            this.valueReader = valueReader;
            this.percent = percent;
        }

        @Override
        public String getName() {
            return this.displayName;
        }

        @Override
        public <T> Comparator<T> compare(Player player, Function<? super T, ItemStack> getter) {
            return Comparator.comparingDouble(entry -> -this.valueReader.applyAsDouble(getter.apply(entry)));
        }

        @Override
        public String getValue(Player player, ItemStack itemStack) {
            return formatCompact(this.valueReader.applyAsDouble(itemStack), this.percent);
        }

        @Override
        public boolean shouldShow(Player player, ItemStack itemStack) {
            return Math.abs(this.valueReader.applyAsDouble(itemStack)) > ZERO_EPSILON;
        }
    }
}
