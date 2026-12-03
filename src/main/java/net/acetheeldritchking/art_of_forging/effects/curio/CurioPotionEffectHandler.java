package net.acetheeldritchking.art_of_forging.effects.curio;

import net.acetheeldritchking.art_of_forging.config.AoFConfig;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.EffectData;
import se.mickelus.tetra.module.data.ImprovementData;
import se.mickelus.tetra.module.data.SynergyData;
import se.mickelus.tetra.module.data.TweakData;
import se.mickelus.tetra.module.data.VariantData;
import top.theillusivec4.curios.api.CuriosApi;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.flameProtectionEffect;
import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.hasteInfusedEffect;
import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.healingInfusedEffect;
import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.strengthInfusedEffect;

/**
 * 全饰品药水灌注统一运行时处理器（覆盖单效果药水灌注、复合药水灌注与原有内置饰品药水词条）。
 * 核心结算规则：
 * 1. 单件饰品内按模块/改进/微调/协同逐来源提取 (等级, 持续秒数)，避免 Tetra 合并效率时把持续时间误翻倍；
 * 2. 跨多件已佩戴饰品与新旧同 buff 词条（如力量灌注 + 力量药水灌注 + 复合药水内含的抗性提升）统一汇总：
 *    - 最终 buff 等级 = 全部来源等级之和（amplifier = totalLevel - 1）；
 *    - 最终 buff 持续时间 = 各来源持续时间按等级加权平均：sum(duration_i * level_i) / sum(level_i)；
 * 3. 复合药水无论 Tetra 词条等级写几级，每件饰品均按其固定固有等级计入 1 份，且只要含任意非负面效果即全体给自身。
 */
public class CurioPotionEffectHandler {
    // 防止负面瞬发效果在 LivingDamageEvent 中递归触发自身造成栈溢出
    private static final ThreadLocal<Boolean> APPLYING_ON_HIT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    // 原有内置饰品药水词条的默认兜底持续秒数（与内置 JSON 中的 [1, 5] 保持一致）
    private static final float LEGACY_DEFAULT_DURATION_SECONDS = 5.0F;

    /**
     * 模组原有内置静态饰品药水词条映射，与自动药水灌注词条并入同一套总等级叠加与加权平均时长结算。
     */
    private record LegacySpec(MobEffect mobEffect, float defaultDurationSeconds) {
    }

    private static final Map<ItemEffect, LegacySpec> LEGACY_CURIO_POTION_EFFECTS = Map.of(
            strengthInfusedEffect, new LegacySpec(MobEffects.DAMAGE_BOOST, LEGACY_DEFAULT_DURATION_SECONDS),
            healingInfusedEffect, new LegacySpec(MobEffects.REGENERATION, LEGACY_DEFAULT_DURATION_SECONDS),
            flameProtectionEffect, new LegacySpec(MobEffects.FIRE_RESISTANCE, LEGACY_DEFAULT_DURATION_SECONDS),
            hasteInfusedEffect, new LegacySpec(MobEffects.DIG_SPEED, LEGACY_DEFAULT_DURATION_SECONDS)
    );

    /**
     * 单个状态效果的跨来源累加器（总等级求和 + 等级加权平均时长）。
     */
    private static final class BuffAccumulator {
        private int totalLevel = 0;
        private double weightedDurationSum = 0.0D;

        /**
         * 累加一条来源的等级与持续秒数。
         */
        private void add(int level, double durationSeconds) {
            if (level <= 0) {
                return;
            }
            double safeDuration = Math.max(0.0D, durationSeconds);
            this.totalLevel += level;
            this.weightedDurationSum += safeDuration * level;
        }

        /**
         * 计算按等级加权平均后的最终持续刻数（瞬发效果强制兜底为 1 tick）。
         */
        private int toDurationTicks(MobEffect mobEffect) {
            if (mobEffect.isInstantenous()) {
                return 1;
            }
            double avgSeconds = this.totalLevel > 0 ? (this.weightedDurationSum / this.totalLevel) : 0.0D;
            return Math.max(1, (int) Math.round(avgSeconds * 20.0D));
        }
    }

    /**
     * 单件模块化物品上指定词条按来源聚合后的有效等级与加权平均持续秒数（运行时与客户端提示共用）。
     */
    public record ItemEffectSummary(int level, double weightedDurationSeconds) {
    }

    /**
     * 每秒检测一次佩戴于饰品栏中的模块化饰品，统一汇总并施加全部正面/复合自增益与原有内置饰品药水效果。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Player player = event.player;
        if (player == null || player.level().isClientSide || !player.isAlive() || player.tickCount % 20 != 0) {
            return;
        }

        Map<MobEffect, BuffAccumulator> aggregated = aggregateEquippedPotionEffects(player, false);
        if (aggregated.isEmpty()) {
            return;
        }

        boolean skipInstant = AoFConfig.shouldSkipInstantEffects();
        for (Map.Entry<MobEffect, BuffAccumulator> entry : aggregated.entrySet()) {
            MobEffect mobEffect = entry.getKey();
            BuffAccumulator acc = entry.getValue();
            if (acc.totalLevel <= 0 || (skipInstant && mobEffect.isInstantenous())) {
                continue;
            }

            int amplifier = Math.max(0, acc.totalLevel - 1);
            int durationTicks = acc.toDurationTicks(mobEffect);
            player.addEffect(new MobEffectInstance(mobEffect, durationTicks, amplifier, true, true, true));
        }
    }

    /**
     * 监听玩家攻击造成有效伤害事件，统一汇总并向受击目标施加全部负面药水灌注效果（含全负面复合药水）。
     */
    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent event) {
        if (Boolean.TRUE.equals(APPLYING_ON_HIT.get())) {
            return;
        }

        LivingEntity target = event.getEntity();
        if (target == null || target.level().isClientSide || !target.isAlive() || event.getAmount() <= 0.0F) {
            return;
        }

        Entity sourceEntity = event.getSource().getEntity();
        if (!(sourceEntity instanceof Player attacker) || attacker == target) {
            return;
        }

        Map<MobEffect, BuffAccumulator> aggregated = aggregateEquippedPotionEffects(attacker, true);
        if (aggregated.isEmpty()) {
            return;
        }

        boolean skipInstant = AoFConfig.shouldSkipInstantEffects();
        APPLYING_ON_HIT.set(Boolean.TRUE);
        try {
            for (Map.Entry<MobEffect, BuffAccumulator> entry : aggregated.entrySet()) {
                MobEffect mobEffect = entry.getKey();
                BuffAccumulator acc = entry.getValue();
                if (acc.totalLevel <= 0 || (skipInstant && mobEffect.isInstantenous())) {
                    continue;
                }

                int amplifier = Math.max(0, acc.totalLevel - 1);
                int durationTicks = acc.toDurationTicks(mobEffect);
                target.addEffect(new MobEffectInstance(mobEffect, durationTicks, amplifier, false, true, true));
            }
        } finally {
            APPLYING_ON_HIT.set(Boolean.FALSE);
        }
    }

    /**
     * 扫描玩家 Curios 饰品栏中全部未损毁模块化饰品，按模块/改进逐来源聚合同种 MobEffect 的总等级与加权平均时长。
     *
     * @param player      佩戴饰品的玩家
     * @param harmfulOnly true 仅汇总攻击触发的负面效果；false 汇总每秒给予自身的正面/复合自增益与内置饰品药水效果
     */
    private static Map<MobEffect, BuffAccumulator> aggregateEquippedPotionEffects(Player player, boolean harmfulOnly) {
        Map<MobEffect, BuffAccumulator> aggregated = new LinkedHashMap<>();

        CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios(
                stack -> !stack.isEmpty() && stack.getItem() instanceof ModularItem
        ).forEach(slotResult -> {
            ItemStack stack = slotResult.stack();
            if (!(stack.getItem() instanceof ModularItem modularItem) || modularItem.isBroken(stack)) {
                return;
            }

            EffectData merged = modularItem.getEffectDataCached(stack);
            if (merged == null || merged.levelMap == null || merged.levelMap.isEmpty()) {
                return;
            }

            // O(物品词条数) 快速筛查：若本件饰品不含任何药水灌注或原有内置药水词条，直接跳过无需展开模块
            boolean hasRelevantEffect = false;
            for (ItemEffect effect : merged.levelMap.keySet()) {
                if (CurioPotionEffectRegistry.isAnyPotionEffect(effect)
                        || (!harmfulOnly && LEGACY_CURIO_POTION_EFFECTS.containsKey(effect))) {
                    hasRelevantEffect = true;
                    break;
                }
            }
            if (!hasRelevantEffect) {
                return;
            }

            // 仅在命中相关词条时收集本件物品的逐模块/改进/微调/协同效果块
            List<EffectData> sourceBlocks = collectItemEffectBlocks(modularItem, stack);

            for (ItemEffect effect : merged.levelMap.keySet()) {
                int mergedLevel = modularItem.getEffectLevel(stack, effect);
                if (mergedLevel <= 0) {
                    continue;
                }

                // 1. 单状态效果自动药水灌注词条
                CurioPotionEffectRegistry.SingleEntry singleEntry = CurioPotionEffectRegistry.getSingleByEffect(effect);
                if (singleEntry != null) {
                    if (singleEntry.isHarmful() != harmfulOnly) {
                        continue;
                    }
                    ItemEffectSummary summary = summarizeEffectBlocks(
                            sourceBlocks,
                            effect,
                            mergedLevel,
                            modularItem.getEffectEfficiency(stack, effect),
                            CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS
                    );
                    if (summary.level() > 0) {
                        aggregated.computeIfAbsent(singleEntry.mobEffect(), k -> new BuffAccumulator())
                                .add(summary.level(), summary.weightedDurationSeconds());
                    }
                    continue;
                }

                // 2. 复合药水固定词条（固定按原药水各固有等级计 1 份，不随 Tetra 词条等级倍增）
                CurioPotionEffectRegistry.CompositeEntry compositeEntry = CurioPotionEffectRegistry.getCompositeByEffect(effect);
                if (compositeEntry != null) {
                    if (compositeEntry.isHarmful() != harmfulOnly) {
                        continue;
                    }
                    ItemEffectSummary summary = summarizeEffectBlocks(
                            sourceBlocks,
                            effect,
                            mergedLevel,
                            modularItem.getEffectEfficiency(stack, effect),
                            CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS
                    );
                    double durationSeconds = summary.weightedDurationSeconds() > 0.0D
                            ? summary.weightedDurationSeconds()
                            : CurioPotionEffectRegistry.DEFAULT_DURATION_SECONDS;

                    for (CurioPotionEffectRegistry.FixedEffect fixed : compositeEntry.fixedEffects()) {
                        aggregated.computeIfAbsent(fixed.mobEffect(), k -> new BuffAccumulator())
                                .add(fixed.fixedLevel(), durationSeconds);
                    }
                    continue;
                }

                // 3. 原有内置饰品药水词条（力量/再生/防火/急迫），并入统一自增益叠加结算
                if (!harmfulOnly) {
                    LegacySpec legacy = LEGACY_CURIO_POTION_EFFECTS.get(effect);
                    if (legacy != null) {
                        ItemEffectSummary summary = summarizeEffectBlocks(
                                sourceBlocks,
                                effect,
                                mergedLevel,
                                modularItem.getEffectEfficiency(stack, effect),
                                legacy.defaultDurationSeconds()
                        );
                        if (summary.level() > 0) {
                            aggregated.computeIfAbsent(legacy.mobEffect(), k -> new BuffAccumulator())
                                    .add(summary.level(), summary.weightedDurationSeconds());
                        }
                    }
                }
            }
        }));

        return aggregated;
    }

    /**
     * 供客户端 Tooltip 与运行时共用的单件物品词条聚合查询：
     * 按模块/改进/微调/协同逐来源计算总等级与加权平均持续秒数，确保界面显示与实际生效时长完全一致。
     */
    public static ItemEffectSummary resolveItemEffectSummary(
            @Nullable ItemStack stack,
            ItemEffect effect,
            float defaultDurationSeconds
    ) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return new ItemEffectSummary(0, 0.0D);
        }

        int mergedLevel = modularItem.getEffectLevel(stack, effect);
        if (mergedLevel <= 0) {
            return new ItemEffectSummary(0, 0.0D);
        }

        float mergedEfficiency = modularItem.getEffectEfficiency(stack, effect);
        List<EffectData> sourceBlocks = collectItemEffectBlocks(modularItem, stack);
        return summarizeEffectBlocks(sourceBlocks, effect, mergedLevel, mergedEfficiency, defaultDurationSeconds);
    }

    /**
     * 收集单件模块化物品上来自模块变体、微调、主模块改进与协同的全部原始 EffectData 块。
     */
    private static List<EffectData> collectItemEffectBlocks(IModularItem modularItem, ItemStack stack) {
        List<EffectData> blocks = new ArrayList<>();

        for (ItemModule module : modularItem.getAllModules(stack)) {
            if (module == null) {
                continue;
            }
            VariantData variantData = module.getVariantData(stack);
            if (variantData != null && variantData.effects != null) {
                blocks.add(variantData.effects);
            }
            for (TweakData tweak : module.getTweaks(stack)) {
                if (tweak == null) {
                    continue;
                }
                EffectData tweakEffects = tweak.getEffectData(module.getTweakStep(stack, tweak));
                if (tweakEffects != null) {
                    blocks.add(tweakEffects);
                }
            }
            if (module instanceof ItemModuleMajor majorModule) {
                for (ImprovementData improvement : majorModule.getImprovements(stack)) {
                    if (improvement != null && improvement.effects != null) {
                        blocks.add(improvement.effects);
                    }
                }
            }
        }

        SynergyData[] synergies = modularItem.getSynergyData(stack);
        if (synergies != null) {
            for (SynergyData synergy : synergies) {
                if (synergy != null && synergy.effects != null) {
                    blocks.add(synergy.effects);
                }
            }
        }

        return blocks;
    }

    /**
     * 从单件物品的逐来源 EffectData 块中计算指定词条的有效等级与按等级加权平均后的持续秒数。
     * 额外兼容纯效率增减块（level == 0 且 efficiency != 0），将其作为整体时长偏移叠加到加权平均值上。
     */
    private static ItemEffectSummary summarizeEffectBlocks(
            List<EffectData> sourceBlocks,
            ItemEffect effect,
            int mergedLevel,
            float mergedEfficiency,
            float defaultDurationSeconds
    ) {
        if (mergedLevel <= 0) {
            return new ItemEffectSummary(0, 0.0D);
        }

        int positiveLevelSum = 0;
        double weightedDurationSum = 0.0D;
        double pureDurationDelta = 0.0D;

        for (EffectData block : sourceBlocks) {
            if (block == null) {
                continue;
            }
            float rawLevel = (block.levelMap != null && block.levelMap.containsKey(effect))
                    ? block.levelMap.get(effect)
                    : 0.0F;
            float rawEff = (block.efficiencyMap != null && block.efficiencyMap.containsKey(effect))
                    ? block.efficiencyMap.get(effect)
                    : 0.0F;

            int blockLevel = Math.round(rawLevel);
            if (blockLevel > 0) {
                double duration = rawEff > 0.0F ? rawEff : defaultDurationSeconds;
                positiveLevelSum += blockLevel;
                weightedDurationSum += duration * blockLevel;
            } else if (blockLevel == 0 && Float.isFinite(rawEff) && Math.abs(rawEff) > 1.0E-6F) {
                pureDurationDelta += rawEff;
            }
        }

        if (positiveLevelSum <= 0) {
            double fallbackDuration = mergedEfficiency > 0.0F ? mergedEfficiency : defaultDurationSeconds;
            return new ItemEffectSummary(mergedLevel, fallbackDuration);
        }

        double avgDuration = (weightedDurationSum / positiveLevelSum) + pureDurationDelta;
        if (avgDuration <= 0.0D) {
            avgDuration = defaultDurationSeconds;
        }
        return new ItemEffectSummary(mergedLevel, avgDuration);
    }
}
