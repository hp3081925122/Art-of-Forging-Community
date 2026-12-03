package net.acetheeldritchking.art_of_forging.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.config.AoFConfig;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioPotionEffectRegistry;
import net.acetheeldritchking.art_of_forging.mixins.minecraft.PotionBrewingAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.common.brewing.VanillaBrewingRecipe;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 酿造反应核心自动生成器。
 * 在 Tetra MaterialStore 加载并同步数据包前自动扫描原版与模组注册的全部酿造台配方
 * （包括 PotionBrewing.POTION_MIXES 与 Forge BrewingRecipeRegistry），
 * 为尚未在 data/tetra/materials/reagent/ 中手工定义、且未命中黑名单配置的酿造原材料自动生成反应核心 JSON：
 * - 单效果药水：自动按原药水内状态效果等级（amplifier + 1）分配词条等级，默认效率为 30 秒；
 * - 复合药水（如神龟药水）：绑定独立的复合药水词条（固定写入 [1, 30]），由词条固定提供原药水全部固有效果；
 * - 自动读取 config/art_of_forging-common.toml 中的物品/药水/效果黑名单及瞬发效果跳过开关；
 * - 自动过滤红石/荧石等仅延长或提级已有药水、未引入新状态效果的改性材料。
 */
public final class BrewingReagentAutoGenerator {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 自动生成的反应核心材料键前缀（便于客户端识别并动态解析原材料本地化名称）
    public static final String AUTO_REAGENT_KEY_PREFIX = "reagent_auto_";

    // 默认词条效率（对应默认持续 30 秒）与复合药水固定等级（1 级）
    public static final int COMPOSITE_FIXED_LEVEL = 1;
    public static final int DEFAULT_EFFECT_EFFICIENCY = CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS;

    // 默认反应核心改造经验消耗（与烈焰粉、恶魂之泪、岩浆膏等内置反应核心一致）
    private static final int DEFAULT_EXPERIENCE_COST = 3;

    // 配方优先级常量（数值越小优先级越高）
    private static final int PRIORITY_AWKWARD = 1;
    private static final int PRIORITY_WATER = 2;
    private static final int PRIORITY_OTHER_BASE = 3;
    private static final int PRIORITY_CHAINED = 4;

    /**
     * 单个候选酿造原材料的映射记录，保留配方优先级、输出药水对象及带等级的效果列表。
     */
    private record Candidate(
            int priority,
            @Nullable Potion outputPotion,
            List<MobEffectInstance> introducedEffects
    ) {
    }

    // 私有构造方法，防止实例化工具类
    private BrewingReagentAutoGenerator() {
    }

    /**
     * 判断给定材料键是否由酿造反应核心自动生成器创建。
     */
    public static boolean isAutoReagentKey(@Nullable String materialKey) {
        return materialKey != null && materialKey.startsWith(AUTO_REAGENT_KEY_PREFIX);
    }

    /**
     * 将自动扫描出的酿造反应核心材料 JSON 注入 Tetra MaterialStore 的原始数据表。
     * 由于注入时机位于 DataStore.apply 保存 rawData 与向客户端广播之前，
     * 单人与专用服务端均会自动同步完整材料并在后续模块/原理图重载时无缝展开。
     */
    public static void injectBrewingReagents(Map<ResourceLocation, JsonElement> splashList) {
        if (splashList == null) {
            return;
        }

        CurioPotionEffectRegistry.ensureInitialized();
        boolean skipInstant = AoFConfig.shouldSkipInstantEffects();

        // 1. 收集已有手工/数据包/魔改定义的反应核心材料物品与键名，绝不覆盖已有定义
        Set<ResourceLocation> existingReagentItems = new HashSet<>();
        Set<String> existingKeys = new HashSet<>();
        collectExistingReagents(splashList, existingReagentItems, existingKeys);

        // 2. 扫描原版与 Forge 模组酿造配方，按优先级汇总每个酿造原材料对应的药水与状态效果
        Map<ResourceLocation, Candidate> candidates = new LinkedHashMap<>();
        scanVanillaPotionMixes(candidates, skipInstant);
        scanForgeBrewingRecipes(candidates, skipInstant);

        // 3. 按物品注册 ID 排序后过滤黑名单并生成标准 Tetra MaterialData JSON
        List<Map.Entry<ResourceLocation, Candidate>> ordered = candidates.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .toList();

        int injectedCount = 0;
        int skippedExistingCount = 0;
        int skippedBlacklistedCount = 0;

        for (Map.Entry<ResourceLocation, Candidate> entry : ordered) {
            ResourceLocation itemId = entry.getKey();
            Candidate candidate = entry.getValue();

            if (existingReagentItems.contains(itemId)) {
                skippedExistingCount++;
                continue;
            }
            if (AoFConfig.isItemBlacklisted(itemId)) {
                skippedBlacklistedCount++;
                continue;
            }

            if (candidate.outputPotion() != null && candidate.outputPotion() != Potions.EMPTY) {
                ResourceLocation potionId = ForgeRegistries.POTIONS.getKey(candidate.outputPotion());
                if (AoFConfig.isPotionBlacklisted(potionId)) {
                    skippedBlacklistedCount++;
                    continue;
                }
            }

            String materialKey = buildMaterialKey(itemId);
            ResourceLocation materialLocation = new ResourceLocation("tetra", "reagent/" + materialKey);
            if (existingKeys.contains(materialKey) || splashList.containsKey(materialLocation)) {
                skippedExistingCount++;
                continue;
            }

            JsonObject materialJson = buildReagentMaterialJson(materialKey, itemId, candidate, skipInstant);
            if (materialJson == null) {
                skippedBlacklistedCount++;
                continue;
            }

            JsonArray wrapped = new JsonArray();
            wrapped.add(materialJson);
            splashList.put(materialLocation, wrapped);
            existingKeys.add(materialKey);
            existingReagentItems.add(itemId);
            injectedCount++;
        }

        LOGGER.info("Auto-registered {} brewing reagent materials into Tetra reagent category (skipped {} existing, {} filtered/blacklisted)",
                injectedCount, skippedExistingCount, skippedBlacklistedCount);
    }

    /**
     * 扫描当前数据包中所有位于 tetra:reagent/ 下的现有材料定义，提取其已占用的物品 ID 与材料键。
     */
    private static void collectExistingReagents(
            Map<ResourceLocation, JsonElement> splashList,
            Set<ResourceLocation> existingItems,
            Set<String> existingKeys
    ) {
        ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();

        for (Map.Entry<ResourceLocation, JsonElement> entry : splashList.entrySet()) {
            ResourceLocation rl = entry.getKey();
            if (rl == null || !"tetra".equals(rl.getNamespace()) || !rl.getPath().startsWith("reagent/")) {
                continue;
            }

            JsonElement root = entry.getValue();
            if (root == null) {
                continue;
            }

            if (root.isJsonArray()) {
                for (JsonElement element : root.getAsJsonArray()) {
                    if (element != null && element.isJsonObject()) {
                        extractExistingMaterialEntry(element.getAsJsonObject(), existingItems, existingKeys, tagManager);
                    }
                }
            } else if (root.isJsonObject()) {
                extractExistingMaterialEntry(root.getAsJsonObject(), existingItems, existingKeys, tagManager);
            }
        }
    }

    /**
     * 从单个已有反应核心 JSON 对象中提取 key 与 material 覆盖的物品注册 ID。
     */
    private static void extractExistingMaterialEntry(
            JsonObject obj,
            Set<ResourceLocation> existingItems,
            Set<String> existingKeys,
            @Nullable ITagManager<Item> tagManager
    ) {
        if (obj.has("key") && obj.get("key").isJsonPrimitive()) {
            existingKeys.add(obj.get("key").getAsString());
        }

        if (!obj.has("material") || !obj.get("material").isJsonObject()) {
            return;
        }
        JsonObject materialObj = obj.getAsJsonObject("material");

        if (materialObj.has("items") && materialObj.get("items").isJsonArray()) {
            for (JsonElement itemEl : materialObj.getAsJsonArray("items")) {
                if (itemEl != null && itemEl.isJsonPrimitive()) {
                    ResourceLocation parsed = ResourceLocation.tryParse(itemEl.getAsString());
                    if (parsed != null) {
                        existingItems.add(parsed);
                    }
                }
            }
        }

        if (tagManager != null && materialObj.has("tag") && materialObj.get("tag").isJsonPrimitive()) {
            ResourceLocation tagId = ResourceLocation.tryParse(materialObj.get("tag").getAsString());
            if (tagId != null) {
                TagKey<Item> tagKey = ItemTags.create(tagId);
                for (Item taggedItem : tagManager.getTag(tagKey)) {
                    ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(taggedItem);
                    if (itemKey != null) {
                        existingItems.add(itemKey);
                    }
                }
            }
        }
    }

    /**
     * 扫描原版 PotionBrewing.POTION_MIXES 中的全部药水酿造配方（含原版与调用 addMix 的模组）。
     */
    private static void scanVanillaPotionMixes(Map<ResourceLocation, Candidate> candidates, boolean skipInstant) {
        List<PotionBrewing.Mix<Potion>> mixes;
        try {
            mixes = PotionBrewingAccessor.artOfForging$getPotionMixes();
        } catch (Throwable throwable) {
            LOGGER.warn("Failed to access PotionBrewing.POTION_MIXES: {}", throwable.getMessage());
            return;
        }
        if (mixes == null || mixes.isEmpty()) {
            return;
        }

        for (PotionBrewing.Mix<Potion> mix : mixes) {
            if (mix == null || mix.from == null || mix.to == null || mix.ingredient == null) {
                continue;
            }
            try {
                Potion fromPotion = mix.from.get();
                Potion toPotion = mix.to.get();
                if (fromPotion == null || toPotion == null) {
                    continue;
                }

                List<MobEffectInstance> fromInstances = fromPotion.getEffects();
                List<MobEffectInstance> toInstances = toPotion.getEffects();
                if (toInstances.isEmpty()) {
                    continue;
                }

                int priority = resolvePotionInputPriority(fromPotion, fromInstances);
                List<MobEffectInstance> introduced = extractIntroducedEffects(fromInstances, toInstances, priority, skipInstant);
                if (introduced.isEmpty()) {
                    continue;
                }

                recordIngredientItems(mix.ingredient, priority, toPotion, introduced, candidates);
            } catch (Throwable throwable) {
                LOGGER.debug("Skipping malformed PotionBrewing mix during reagent scan: {}", throwable.getMessage());
            }
        }
    }

    /**
     * 扫描 Forge BrewingRecipeRegistry 注册的全部酿造配方（覆盖 BrewingRecipe 及第三方自定义 IBrewingRecipe）。
     */
    private static void scanForgeBrewingRecipes(Map<ResourceLocation, Candidate> candidates, boolean skipInstant) {
        List<IBrewingRecipe> recipes;
        try {
            recipes = BrewingRecipeRegistry.getRecipes();
        } catch (Throwable throwable) {
            LOGGER.warn("Failed to access BrewingRecipeRegistry recipes: {}", throwable.getMessage());
            return;
        }
        if (recipes == null || recipes.isEmpty()) {
            return;
        }

        // 为第三方自定义 IBrewingRecipe 预准备标准基础药水瓶，按优先级探测其产出
        List<BaseBottleProbe> baseProbes = List.of(
                new BaseBottleProbe(PRIORITY_AWKWARD, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD)),
                new BaseBottleProbe(PRIORITY_WATER, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER)),
                new BaseBottleProbe(PRIORITY_OTHER_BASE, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.THICK)),
                new BaseBottleProbe(PRIORITY_OTHER_BASE, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.MUNDANE))
        );
        List<IBrewingRecipe> customRecipes = new ArrayList<>();

        for (IBrewingRecipe recipe : recipes) {
            if (recipe == null || recipe instanceof VanillaBrewingRecipe) {
                continue;
            }

            if (recipe instanceof BrewingRecipe brewingRecipe) {
                processStandardForgeBrewingRecipe(brewingRecipe, candidates, skipInstant);
            } else {
                boolean acceptsBaseBottle = false;
                for (BaseBottleProbe probe : baseProbes) {
                    try {
                        if (recipe.isInput(probe.bottle())) {
                            acceptsBaseBottle = true;
                            break;
                        }
                    } catch (Throwable ignored) {
                        // 忽略第三方配方实现抛出的异常
                    }
                }
                if (acceptsBaseBottle) {
                    customRecipes.add(recipe);
                }
            }
        }

        if (!customRecipes.isEmpty()) {
            probeCustomBrewingRecipes(customRecipes, baseProbes, candidates, skipInstant);
        }
    }

    /**
     * 解析标准 Forge BrewingRecipe（输入 Ingredient + 酿造原料 Ingredient -> 输出 ItemStack）。
     */
    private static void processStandardForgeBrewingRecipe(
            BrewingRecipe recipe,
            Map<ResourceLocation, Candidate> candidates,
            boolean skipInstant
    ) {
        try {
            ItemStack output = recipe.getOutput();
            if (output == null || output.isEmpty()) {
                return;
            }

            List<MobEffectInstance> toInstances = PotionUtils.getMobEffects(output);
            if (toInstances.isEmpty()) {
                return;
            }
            Potion outPotion = PotionUtils.getPotion(output);

            Ingredient input = recipe.getInput();
            Ingredient ingredient = recipe.getIngredient();
            if (ingredient == null) {
                return;
            }

            int bestPriority = PRIORITY_CHAINED;
            Set<MobEffect> commonInputEffects = null;
            ItemStack[] inputStacks = input != null ? input.getItems() : new ItemStack[0];
            if (inputStacks.length == 0) {
                bestPriority = PRIORITY_OTHER_BASE;
                commonInputEffects = Collections.emptySet();
            } else {
                for (ItemStack inStack : inputStacks) {
                    if (inStack == null || inStack.isEmpty()) {
                        continue;
                    }
                    List<MobEffectInstance> inEffects = PotionUtils.getMobEffects(inStack);
                    Potion inPotion = PotionUtils.getPotion(inStack);
                    int stackPriority = resolvePotionInputPriority(inPotion, inEffects);
                    if (stackPriority < bestPriority) {
                        bestPriority = stackPriority;
                    }

                    Set<MobEffect> effectSet = new HashSet<>();
                    for (MobEffectInstance inst : inEffects) {
                        if (inst != null && inst.getEffect() != null) {
                            effectSet.add(inst.getEffect());
                        }
                    }
                    if (commonInputEffects == null) {
                        commonInputEffects = effectSet;
                    } else {
                        commonInputEffects.retainAll(effectSet);
                    }
                }
                if (commonInputEffects == null) {
                    commonInputEffects = Collections.emptySet();
                }
            }

            List<MobEffectInstance> introduced = extractIntroducedEffects(commonInputEffects, toInstances, bestPriority, skipInstant);
            if (introduced.isEmpty()) {
                return;
            }

            recordIngredientItems(ingredient, bestPriority, outPotion, introduced, candidates);
        } catch (Throwable throwable) {
            LOGGER.debug("Skipping malformed Forge BrewingRecipe during reagent scan: {}", throwable.getMessage());
        }
    }

    /**
     * 安全探测实现了自定义 IBrewingRecipe 的模组配方，仅使用基础药水瓶与单次注册表遍历避免性能损耗。
     */
    private static void probeCustomBrewingRecipes(
            List<IBrewingRecipe> customRecipes,
            List<BaseBottleProbe> baseProbes,
            Map<ResourceLocation, Candidate> candidates,
            boolean skipInstant
    ) {
        Collection<Item> allItems = ForgeRegistries.ITEMS.getValues();
        for (Item item : allItems) {
            if (item == null || item == Items.AIR || item instanceof PotionItem) {
                continue;
            }
            ItemStack ingredientStack = new ItemStack(item);
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
            if (itemId == null) {
                continue;
            }

            for (IBrewingRecipe recipe : customRecipes) {
                try {
                    if (!recipe.isIngredient(ingredientStack)) {
                        continue;
                    }
                    for (BaseBottleProbe probe : baseProbes) {
                        if (!recipe.isInput(probe.bottle())) {
                            continue;
                        }
                        ItemStack output = recipe.getOutput(probe.bottle().copy(), ingredientStack.copy());
                        if (output == null || output.isEmpty()) {
                            continue;
                        }
                        List<MobEffectInstance> toInstances = PotionUtils.getMobEffects(output);
                        List<MobEffectInstance> introduced = extractIntroducedEffects(
                                Collections.emptySet(), toInstances, probe.priority(), skipInstant
                        );
                        if (!introduced.isEmpty()) {
                            Potion outPotion = PotionUtils.getPotion(output);
                            recordCandidate(itemId, probe.priority(), outPotion, introduced, candidates);
                            break;
                        }
                    }
                } catch (Throwable ignored) {
                    // 单个自定义配方异常不影响其余配方扫描
                }
            }
        }
    }

    /**
     * 判定输入药水的优先级：粗制的药水(1) > 水瓶(2) > 其余无效果基础药水(3) > 已有效果的链式药水(4)。
     */
    private static int resolvePotionInputPriority(@Nullable Potion fromPotion, List<MobEffectInstance> fromInstances) {
        if (fromInstances.isEmpty()) {
            if (fromPotion == Potions.AWKWARD) {
                return PRIORITY_AWKWARD;
            }
            if (fromPotion == Potions.WATER) {
                return PRIORITY_WATER;
            }
            return PRIORITY_OTHER_BASE;
        }
        return PRIORITY_CHAINED;
    }

    /**
     * 提取输出药水中的有效状态效果实例（保留等级）；若是链式配方，要求相对输入药水引入至少 1 个新状态效果。
     */
    private static List<MobEffectInstance> extractIntroducedEffects(
            List<MobEffectInstance> fromInstances,
            List<MobEffectInstance> toInstances,
            int priority,
            boolean skipInstant
    ) {
        Set<MobEffect> fromEffects = new HashSet<>();
        for (MobEffectInstance inst : fromInstances) {
            if (inst != null && inst.getEffect() != null) {
                fromEffects.add(inst.getEffect());
            }
        }
        return extractIntroducedEffects(fromEffects, toInstances, priority, skipInstant);
    }

    /**
     * 按输入效果集合与瞬发过滤开关提取输出效果实例，并按 MobEffect 去重保留最高等级。
     */
    private static List<MobEffectInstance> extractIntroducedEffects(
            Set<MobEffect> fromEffects,
            List<MobEffectInstance> toInstances,
            int priority,
            boolean skipInstant
    ) {
        Map<MobEffect, MobEffectInstance> byEffect = new LinkedHashMap<>();
        boolean hasNewEffect = false;

        for (MobEffectInstance instance : toInstances) {
            if (instance == null || instance.getEffect() == null) {
                continue;
            }
            MobEffect effect = instance.getEffect();
            if (skipInstant && effect.isInstantenous()) {
                continue;
            }
            if (priority == PRIORITY_CHAINED) {
                if (fromEffects.contains(effect)) {
                    continue;
                }
                hasNewEffect = true;
            }

            MobEffectInstance prev = byEffect.get(effect);
            if (prev == null || instance.getAmplifier() > prev.getAmplifier()) {
                byEffect.put(effect, instance);
            }
        }

        if (priority == PRIORITY_CHAINED && !hasNewEffect) {
            return Collections.emptyList();
        }
        return List.copyOf(byEffect.values());
    }

    /**
     * 从 Ingredient 中提取全部合法非药水瓶物品并写入候选映射。
     */
    private static void recordIngredientItems(
            Ingredient ingredient,
            int priority,
            @Nullable Potion outputPotion,
            List<MobEffectInstance> effects,
            Map<ResourceLocation, Candidate> candidates
    ) {
        ItemStack[] stacks = ingredient.getItems();
        if (stacks.length == 0) {
            return;
        }
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();
            if (item == Items.AIR || item instanceof PotionItem) {
                continue;
            }
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
            if (itemId != null) {
                recordCandidate(itemId, priority, outputPotion, effects, candidates);
            }
        }
    }

    /**
     * 按配方优先级更新候选原材料映射：高优先级（如粗制的药水、水瓶）优先于链式转化配方。
     */
    private static void recordCandidate(
            ResourceLocation itemId,
            int priority,
            @Nullable Potion outputPotion,
            List<MobEffectInstance> effects,
            Map<ResourceLocation, Candidate> candidates
    ) {
        Candidate existing = candidates.get(itemId);
        if (existing == null || priority < existing.priority()) {
            candidates.put(itemId, new Candidate(priority, outputPotion, effects));
        }
    }

    /**
     * 构造单个自动反应核心的完整 Tetra MaterialData JSON 对象：
     * - 若对应已注册的复合药水（如神龟药水），绑定该复合药水的固定词条 [1, 30]；
     * - 否则按单效果词条写入，词条等级自动取自药水内状态效果等级（amplifier + 1），效率写 30。
     */
    @Nullable
    private static JsonObject buildReagentMaterialJson(
            String materialKey,
            ResourceLocation itemId,
            Candidate candidate,
            boolean skipInstant
    ) {
        JsonObject effectsObj = new JsonObject();
        List<MobEffectInstance> colorInstances = new ArrayList<>();

        // 优先判定是否命中已注册的复合药水词条（复合药水固定 1 级，所有固有效果与等级由词条本身承载）
        Potion outPotion = candidate.outputPotion();
        CurioPotionEffectRegistry.CompositeEntry compositeEntry =
                (outPotion != null && outPotion != Potions.EMPTY && candidate.introducedEffects().size() >= 2)
                        ? CurioPotionEffectRegistry.getCompositeByPotion(outPotion)
                        : null;

        if (compositeEntry != null) {
            // 若复合药水中任一组成效果命中状态效果黑名单或瞬发开关，跳过整个复合药水避免绕过黑名单
            for (CurioPotionEffectRegistry.FixedEffect fixed : compositeEntry.fixedEffects()) {
                MobEffect mobEffect = fixed.mobEffect();
                if (skipInstant && mobEffect.isInstantenous()) {
                    return null;
                }
                if (AoFConfig.isEffectBlacklisted(ForgeRegistries.MOB_EFFECTS.getKey(mobEffect))) {
                    return null;
                }
                colorInstances.add(new MobEffectInstance(mobEffect, DEFAULT_EFFECT_EFFICIENCY * 20, Math.max(0, fixed.fixedLevel() - 1)));
            }

            JsonArray values = new JsonArray();
            values.add(COMPOSITE_FIXED_LEVEL);
            values.add(DEFAULT_EFFECT_EFFICIENCY);
            effectsObj.add(compositeEntry.effectId(), values);
        } else {
            // 单效果药水（或自定义 NBT 药水回退）：按原药水内每个状态效果的实际等级分配词条等级
            for (MobEffectInstance instance : candidate.introducedEffects()) {
                if (instance == null || instance.getEffect() == null) {
                    continue;
                }
                MobEffect mobEffect = instance.getEffect();
                if (skipInstant && mobEffect.isInstantenous()) {
                    continue;
                }
                if (AoFConfig.isEffectBlacklisted(ForgeRegistries.MOB_EFFECTS.getKey(mobEffect))) {
                    continue;
                }
                CurioPotionEffectRegistry.SingleEntry singleEntry = CurioPotionEffectRegistry.getSingleByMobEffect(mobEffect);
                if (singleEntry == null) {
                    continue;
                }

                int level = Math.max(1, instance.getAmplifier() + 1);
                JsonArray values = new JsonArray();
                values.add(level);
                values.add(DEFAULT_EFFECT_EFFICIENCY);
                effectsObj.add(singleEntry.effectId(), values);
                colorInstances.add(new MobEffectInstance(mobEffect, DEFAULT_EFFECT_EFFICIENCY * 20, Math.max(0, level - 1)));
            }
        }

        if (effectsObj.size() == 0) {
            return null;
        }

        int tintColor = computePotionColor(colorInstances);
        String hexColor = String.format(Locale.ROOT, "%06x", tintColor & 0xFFFFFF);

        JsonObject json = new JsonObject();
        json.addProperty("key", materialKey);
        json.addProperty("category", "reagent");
        json.addProperty("primary", 0);
        json.addProperty("secondary", 0);
        json.addProperty("tertiary", 0);
        json.addProperty("durability", 0);
        json.addProperty("integrityCost", 1);
        json.addProperty("integrityGain", 1);
        json.addProperty("magicCapacity", 0);
        json.addProperty("toolLevel", 0);
        json.addProperty("toolEfficiency", 0);

        JsonObject tints = new JsonObject();
        tints.addProperty("glyph", hexColor);
        tints.addProperty("texture", hexColor);
        json.add("tints", tints);

        JsonArray textures = new JsonArray();
        textures.add("default");
        json.add("textures", textures);

        json.add("effects", effectsObj);

        JsonObject materialObj = new JsonObject();
        JsonArray itemsArr = new JsonArray();
        itemsArr.add(itemId.toString());
        materialObj.add("items", itemsArr);
        json.add("material", materialObj);

        json.addProperty("experienceCost", DEFAULT_EXPERIENCE_COST);

        JsonArray sources = new JsonArray();
        sources.add("Art of Forging");
        json.add("sources", sources);

        return json;
    }

    /**
     * 使用原版药水混色算法计算反应核心球珠与符文的着色 RGB。
     */
    private static int computePotionColor(List<MobEffectInstance> instances) {
        if (instances.isEmpty()) {
            return 0x385DC6;
        }
        int color = PotionUtils.getColor(instances);
        return color >= 0 ? (color & 0xFFFFFF) : 0x385DC6;
    }

    /**
     * 将原材料物品 ID 规整为自动反应核心材料键。
     */
    public static String buildMaterialKey(ResourceLocation itemId) {
        return AUTO_REAGENT_KEY_PREFIX
                + CurioPotionEffectRegistry.normalizeSegment(itemId.getNamespace())
                + "_"
                + CurioPotionEffectRegistry.normalizeSegment(itemId.getPath());
    }

    /**
     * 探测自定义 IBrewingRecipe 时使用的基础药水瓶载体。
     */
    private record BaseBottleProbe(int priority, ItemStack bottle) {
    }
}
