package net.acetheeldritchking.art_of_forging.client;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.mixins.tetra.client.GuiStatBarAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchStatsGui;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.gui.stats.GuiStats;
import se.mickelus.tetra.gui.stats.StatsHelper;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.bar.GuiStatIndicator;
import se.mickelus.tetra.gui.stats.getter.LabelGetterBasic;
import se.mickelus.tetra.gui.stats.getter.StatFormat;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectEfficiency;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectLevel;
import se.mickelus.tetra.gui.stats.getter.TooltipGetterInteger;
import se.mickelus.tetra.gui.stats.getter.TooltipGetterMultiValue;
import se.mickelus.tetra.gui.stats.getter.TooltipGetterNone;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;

import java.util.function.Supplier;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 锻造之艺原有 35 个内置词条的客户端 Tetra 界面显示注册类。
 * 修复上游 1.20.1 中全部内置词条统计栏被注释且复用同一控件实例的问题：
 * 统一在客户端初始化阶段为工作台与全息球分别创建独立的 GuiStatBar 实例，
 * 并保持客户端 GUI 类与服务端逻辑彻底隔离。
 */
@OnlyIn(Dist.CLIENT)
public final class AoFEffectClientStats {
    // 日志记录器（日志消息保持英文以便排错检索）
    private static final Logger LOGGER = LogUtils.getLogger();

    // 防止客户端初始化重复注册的标记
    private static boolean registered = false;

    // 私有构造方法，防止实例化工具类
    private AoFEffectClientStats() {
    }

    /**
     * 向 Tetra 工作台与全息球统计界面注册全部 28 个武器/工具词条与 7 个饰品专属词条。
     */
    public static void registerStatBars() {
        if (registered) {
            return;
        }
        registered = true;

        // ==================== 28 个武器与工具内置词条 ====================
        registerMultiValueBar(decaying, decayingName, decayingTooltip);
        registerMultiValueBar(stormCaller, stormCallerName, stormCallerTooltip);
        registerIntegerBar(evokingMaw, evokingMawName, evokingMawTooltip);
        registerMultiValueBar(lifeSteal, lifeStealName, lifeStealTooltip);
        registerIntegerBar(knockbackEffect, knockbackEffectName, knockbackEffectTooltip);
        registerIntegerBar(lifeFiberLoss, lifeFiberLossName, lifeFiberLossTooltip);
        registerIntegerBar(cavalryEffect, cavalryEffectName, cavalryEffectTooltip);
        registerMultiValueBar(dismountingEffect, dismountingEffectName, dismountingEffectTooltip);
        registerMultiValueBar(dragonMist, dragonMistName, dragonMistTooltip);
        registerMultiValueBar(disorientingEffect, disorientingName, disorientingTooltip);
        registerMultiValueBar(vengeanceEffect, vengeanceName, vengeanceTooltip);
        registerMultiValueBar(resolveEffect, resolveName, resolveTooltip);
        registerStaticTooltipBar(devouringEffect, devouringEffectName, devouringEffectTooltip);
        registerMultiValueBar(infernalRebukeEffect, infernalRebukeName, infernalRebukeTooltip);
        registerIntegerBar(hubrisEffect, hubrisName, hubrisTooltip);
        registerMultiValueBar(slaughteringEffect, slaughteringName, slaughteringTooltip);
        registerStaticTooltipBar(carnageEffect, carnageName, carnageTooltip);
        registerMultiValueBar(judgementEffect, judgementName, judgementTooltip);
        registerMultiValueBar(retributionEffect, retributionName, retributionTooltip);
        registerIntegerBar(esotericEdgeEffect, esotericEdgeName, esotericEdgeTooltip);
        registerMultiValueBar(feastingEffect, feastingName, feastingTooltip);
        registerIntegerBar(nanoFusedEffect, nanoFusedName, nanoFusedTooltip);
        registerIntegerBar(beheadingEffect, beheadingName, beheadingTooltip);
        registerStaticTooltipBar(soulChargedEffect, soulChargedName, soulChargedTooltip);
        registerPercentageBar(sonicShockEffect, sonicShockName, sonicShockTooltip, 250);
        registerStaticTooltipBar(conqueringEffect, conqueringName, conqueringTooltip);
        registerStaticTooltipBar(subjugationEffect, subjugationName, subjugationTooltip);
        registerIntegerBar(goliathSlayerEffect, goliathSlayerName, goliathSlayerTooltip);
        registerBoltReserveBar();
        registerPiercingDrawBar();
        registerGauntletFlurryBar();
        registerWhirlwindCleaveBar();
        registerLanceChargeBar();
        registerHeavyMaceBar();
        registerModularHammerBars();

        // ==================== 7 个饰品专属内置词条（由 GuiStatBarMixin 自动追加【饰品】后缀） ====================
        registerIntegerBar(flameProtectionEffect, flameProtectionName, flameProtectionTooltip);
        registerIntegerBar(arcaneProtectionEffect, arcaneProtectionName, arcaneProtectionTooltip);
        registerIntegerBar(strengthInfusedEffect, strengthInfusedName, strengthInfusedTooltip);
        registerIntegerBar(healingInfusedEffect, healingInfusedName, healingInfusedTooltip);
        registerIntegerBar(karmaInfusedEffect, karmaInfusedName, karmaInfusedTooltip);
        registerIntegerBar(hasteInfusedEffect, hasteInfusedName, hasteInfusedTooltip);
        registerIntegerBar(thirdSightEffect, thirdSightName, thirdSightTooltip);

        // ==================== 12 个十字章项链状态效果免疫词条（自动追加【饰品】后缀） ====================
        registerStaticTooltipBar(slownessImmunityEffect, slownessImmunityName, slownessImmunityTooltip);
        registerStaticTooltipBar(miningFatigueImmunityEffect, miningFatigueImmunityName, miningFatigueImmunityTooltip);
        registerStaticTooltipBar(weaknessImmunityEffect, weaknessImmunityName, weaknessImmunityTooltip);
        registerStaticTooltipBar(nauseaImmunityEffect, nauseaImmunityName, nauseaImmunityTooltip);
        registerStaticTooltipBar(badOmenImmunityEffect, badOmenImmunityName, badOmenImmunityTooltip);
        registerStaticTooltipBar(witherImmunityEffect, witherImmunityName, witherImmunityTooltip);
        registerStaticTooltipBar(poisonImmunityEffect, poisonImmunityName, poisonImmunityTooltip);
        registerStaticTooltipBar(hungerImmunityEffect, hungerImmunityName, hungerImmunityTooltip);
        registerStaticTooltipBar(blindnessImmunityEffect, blindnessImmunityName, blindnessImmunityTooltip);
        registerStaticTooltipBar(levitationImmunityEffect, levitationImmunityName, levitationImmunityTooltip);
        registerStaticTooltipBar(darknessImmunityEffect, darknessImmunityName, darknessImmunityTooltip);
        registerStaticTooltipBar(wanFaBuQinImmunityEffect, wanFaBuQinImmunityName, wanFaBuQinImmunityTooltip);

        // ==================== 挂靠于主属性条的小词条指示器 ====================
        registerStatIndicators();

        LOGGER.info("Registered 48 built-in Art of Forging Tetra stat bars and sweeping sub-trait indicators");
    }

    /**
     * 向 Tetra 主属性条追加本模组小词条指示器（保留原版已有指示器）。
     */
    private static void registerStatIndicators() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        GuiStatIndicator cloudSeverIndicator = new GuiStatIndicator(
                0,
                0,
                cloudSeverName,
                40,
                0,
                holoSheet,
                new StatGetterEffectLevel(cloudSeverEffect, 1.0),
                new TooltipGetterCloudSever()
        );
        GuiStatIndicator mountainCleaveIndicator = new GuiStatIndicator(
                0,
                0,
                mountainCleaveName,
                48,
                0,
                holoSheet,
                new StatGetterEffectLevel(mountainCleaveEffect, 1.0),
                new TooltipGetterMountainCleave()
        );
        GuiStatIndicator advancedSweepingIndicator = new GuiStatIndicator(
                0,
                0,
                advancedSweepingName,
                64,
                0,
                holoSheet,
                new StatGetterEffectLevel(advancedSweepingEffect, 1.0),
                new TooltipGetterNone(advancedSweepingTooltip)
        );
        appendIndicator(GuiStats.sweeping, cloudSeverIndicator);
        appendIndicator(GuiStats.sweeping, mountainCleaveIndicator);
        appendIndicator(GuiStats.sweeping, advancedSweepingIndicator);
    }

    private static void appendIndicator(GuiStatBar statBar, GuiStatIndicator indicator) {
        GuiStatBarAccessor accessor = (GuiStatBarAccessor) statBar;
        GuiStatIndicator[] existing = accessor.artOfForging$getIndicators();
        int oldLen = existing != null ? existing.length : 0;
        GuiStatIndicator[] merged = new GuiStatIndicator[oldLen + 1];
        if (oldLen > 0) {
            System.arraycopy(existing, 0, merged, 0, oldLen);
        }
        merged[oldLen] = indicator;
        accessor.artOfForging$setIndicators(merged);
    }

    /**
     * 注册百分比显示的单整数参数提示词条统计栏（例如攻击力倍率词条，显示为 N%）。
     */
    private static void registerPercentageBar(ItemEffect effect, String nameKey, String tooltipKey, double max) {
        registerDualBar(() -> {
            StatGetterEffectLevel statGetter = new StatGetterEffectLevel(effect, 1);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    nameKey, 0, max, false, false, false,
                    statGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterInteger(tooltipKey, statGetter)
            );
        });
    }

    /**
     * 注册储矢统计栏（额外容量 0~10），并在右侧挂「自动装填」小词条指示器。
     */
    private static void registerBoltReserveBar() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        registerDualBar(() -> {
            StatGetterEffectLevel statGetter = new StatGetterEffectLevel(boltReserveEffect, 1);
            GuiStatBar bar = new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    boltReserveName, 0, 10, false, false, false,
                    statGetter,
                    LabelGetterBasic.integerLabel,
                    new TooltipGetterInteger(boltReserveTooltip, statGetter)
            );
            StatGetterEffectLevel autoloadGetter = new StatGetterEffectLevel(boltAutoloadEffect, 1.0D);
            GuiStatIndicator autoloadIndicator = new GuiStatIndicator(
                    0,
                    0,
                    boltAutoloadName,
                    64,
                    8,
                    holoSheet,
                    autoloadGetter,
                    new TooltipGetterNone(boltAutoloadTooltip)
            );
            appendIndicator(bar, autoloadIndicator);
            StatGetterEffectLevel volleyGetter = new StatGetterEffectLevel(boltVolleyEffect, 1.0D);
            GuiStatIndicator volleyIndicator = new GuiStatIndicator(
                    0,
                    0,
                    boltVolleyName,
                    72,
                    8,
                    holoSheet,
                    volleyGetter,
                    new TooltipGetterInteger(boltVolleyTooltip, volleyGetter)
            );
            appendIndicator(bar, volleyIndicator);
            StatGetterEffectLevel splitGetter = new StatGetterEffectLevel(boltSplitEffect, 1.0D);
            GuiStatIndicator splitIndicator = new GuiStatIndicator(
                    0,
                    0,
                    boltSplitName,
                    40,
                    16,
                    holoSheet,
                    splitGetter,
                    new TooltipGetterInteger(boltSplitTooltip, splitGetter)
            );
            appendIndicator(bar, splitIndicator);
            return bar;
        });
    }

    /**
     * 注册贯虹统计栏（每平方秒蓄力增伤百分比），并在右侧挂「回蓄」「稳蓄」小词条指示器。
     */
    private static void registerPiercingDrawBar() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        registerDualBar(() -> {
            StatGetterEffectLevel statGetter = new StatGetterEffectLevel(piercingDrawEffect, 1);
            GuiStatBar bar = new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    piercingDrawName, 0, 10, false, false, false,
                    statGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterInteger(piercingDrawTooltip, statGetter)
            );
            StatGetterEffectLevel echoGetter = new StatGetterEffectLevel(echoDrawEffect, 1.0D);
            GuiStatIndicator echoIndicator = new GuiStatIndicator(
                    0,
                    0,
                    echoDrawName,
                    56,
                    16,
                    holoSheet,
                    echoGetter,
                    new TooltipGetterInteger(echoDrawTooltip, echoGetter)
            );
            appendIndicator(bar, echoIndicator);
            GuiStatIndicator steadyIndicator = new GuiStatIndicator(
                    0,
                    0,
                    steadyDrawName,
                    64,
                    16,
                    holoSheet,
                    new StatGetterEffectLevel(steadyDrawEffect, 1.0D),
                    new TooltipGetterNone(steadyDrawTooltip)
            );
            appendIndicator(bar, steadyIndicator);
            return bar;
        });
    }

    /**
     * 注册单整数参数提示的词条统计栏（对应含 1 个占位符的悬停说明）。
     */
    private static void registerIntegerBar(ItemEffect effect, String nameKey, String tooltipKey) {
        registerDualBar(() -> {
            StatGetterEffectLevel statGetter = new StatGetterEffectLevel(effect, 1);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    nameKey, 0, 10, false, false, false,
                    statGetter,
                    LabelGetterBasic.integerLabel,
                    new TooltipGetterInteger(tooltipKey, statGetter)
            );
        });
    }

    /**
     * 注册双参数（等级与效率）提示的词条统计栏（对应含 2 个占位符的悬停说明）。
     */
    private static void registerMultiValueBar(ItemEffect effect, String nameKey, String tooltipKey) {
        registerDualBar(() -> {
            StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(effect, 1);
            StatGetterEffectEfficiency efficiencyGetter = new StatGetterEffectEfficiency(effect, 1.0D);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    nameKey, 0, 10, false, false, false,
                    levelGetter,
                    LabelGetterBasic.integerLabel,
                    new TooltipGetterMultiValue(
                            tooltipKey,
                            StatsHelper.withStats(levelGetter, efficiencyGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.noDecimal)
                    )
            );
        });
    }

    /**
     * 注册拳风连击专属统计栏：主标签以百分比展示攻击倍率（0%~250%），悬停同时显示倍率与小数拳风射程，
     * 并挂靠「冲拳（gauntlet_dash）」小词条指示器。
     */
    private static void registerGauntletFlurryBar() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        registerDualBar(() -> {
            StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(gauntletFlurryEffect, 1);
            StatGetterEffectEfficiency efficiencyGetter = new StatGetterEffectEfficiency(gauntletFlurryEffect, 1.0D);
            GuiStatBar bar = new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    gauntletFlurryName, 0, 250, false, false, false,
                    levelGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterMultiValue(
                            gauntletFlurryTooltip,
                            StatsHelper.withStats(levelGetter, efficiencyGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.oneDecimal)
                    )
            );
            GuiStatIndicator dashIndicator = new GuiStatIndicator(
                    0,
                    0,
                    gauntletDashName,
                    56,
                    0,
                    holoSheet,
                    new StatGetterEffectLevel(gauntletDashEffect, 1.0),
                    new TooltipGetterGauntletDash()
            );
            appendIndicator(bar, dashIndicator);
            StatGetterEffectLevel kiBlastGetter = new StatGetterEffectLevel(kiBlastEffect, 1.0D);
            GuiStatIndicator kiBlastIndicator = new GuiStatIndicator(
                    0,
                    0,
                    kiBlastName,
                    48,
                    16,
                    holoSheet,
                    kiBlastGetter,
                    new TooltipGetterInteger(kiBlastTooltip, kiBlastGetter)
            );
            appendIndicator(bar, kiBlastIndicator);
            return bar;
        });
    }

    /**
     * 注册旋风斩专属统计栏（每圈回旋伤害倍率 0%~200%，悬停同时展示伤害倍率与攻击半径）。
     */
    private static void registerWhirlwindCleaveBar() {
        registerDualBar(() -> {
            StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(whirlwindCleaveEffect, 1);
            StatGetterEffectEfficiency efficiencyGetter = new StatGetterEffectEfficiency(whirlwindCleaveEffect, 1.0D);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    whirlwindCleaveName, 0, 200, false, false, false,
                    levelGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterMultiValue(
                            whirlwindCleaveTooltip,
                            StatsHelper.withStats(levelGetter, efficiencyGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.twoDecimal)
                    )
            );
        });
    }

    /**
     * 注册骑枪突刺专属统计栏（左键突刺倍率 0%~250%，悬停同时展示左右键倍率，并挂靠「奔袭」与「突进」小词条指示器）。
     */
    private static void registerLanceChargeBar() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        registerDualBar(() -> {
            StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(lanceChargeEffect, 1);
            StatGetterEffectEfficiency efficiencyGetter = new StatGetterEffectEfficiency(lanceChargeEffect, 1.0D);
            GuiStatBar bar = new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    lanceChargeName, 0, 250, false, false, false,
                    levelGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterMultiValue(
                            lanceChargeTooltip,
                            StatsHelper.withStats(levelGetter, efficiencyGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.twoDecimal)
                    )
            );
            StatGetterEffectLevel sprintGetter = new StatGetterEffectLevel(lanceSprintEffect, 1.0D);
            GuiStatIndicator sprintIndicator = new GuiStatIndicator(
                    0,
                    0,
                    lanceSprintName,
                    72,
                    0,
                    holoSheet,
                    sprintGetter,
                    new TooltipGetterMultiValue(
                            lanceSprintTooltip,
                            StatsHelper.withStats(sprintGetter, sprintGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.noDecimal)
                    )
            );
            appendIndicator(bar, sprintIndicator);

            StatGetterEffectLevel lungeLevelGetter = new StatGetterEffectLevel(lanceLungeEffect, 1.0D);
            StatGetterEffectLevel lungeSpeedGetter = new StatGetterEffectLevel(lanceLungeEffect, 9.16D);
            StatGetterEffectEfficiency lungeDurabilityGetter = new StatGetterEffectEfficiency(lanceLungeEffect, 1.0D);
            GuiStatIndicator lungeIndicator = new GuiStatIndicator(
                    0,
                    0,
                    lanceLungeName,
                    40,
                    8,
                    holoSheet,
                    lungeLevelGetter,
                    new TooltipGetterMultiValue(
                            lanceLungeTooltip,
                            StatsHelper.withStats(lungeSpeedGetter, lungeDurabilityGetter),
                            StatsHelper.withFormat(StatFormat.oneDecimal, StatFormat.noDecimal)
                    )
            );
            appendIndicator(bar, lungeIndicator);
            return bar;
        });
    }

    /**
     * 注册重锤猛击专属统计栏（猛击威力倍率 0%~250%，悬停同时展示威力倍率与冲击波半径，并挂靠「风爆」小词条指示器）。
     */
    private static void registerHeavyMaceBar() {
        ResourceLocation holoSheet = new ResourceLocation(ArtOfForging.MOD_ID, "textures/gui/holo.png");
        registerDualBar(() -> {
            StatGetterEffectLevel levelGetter = new StatGetterEffectLevel(heavySmashEffect, 1);
            StatGetterEffectEfficiency efficiencyGetter = new StatGetterEffectEfficiency(heavySmashEffect, 1.0D);
            GuiStatBar bar = new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    heavySmashName, 0, 250, false, false, false,
                    levelGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterMultiValue(
                            heavySmashTooltip,
                            StatsHelper.withStats(levelGetter, efficiencyGetter),
                            StatsHelper.withFormat(StatFormat.noDecimal, StatFormat.oneDecimal)
                    )
            );
            StatGetterEffectLevel windBurstGetter = new StatGetterEffectLevel(windBurstEffect, 1.0D);
            GuiStatIndicator windBurstIndicator = new GuiStatIndicator(
                    0,
                    0,
                    windBurstName,
                    48,
                    8,
                    holoSheet,
                    windBurstGetter,
                    new TooltipGetterInteger(windBurstTooltip, windBurstGetter)
            );
            appendIndicator(bar, windBurstIndicator);
            StatGetterEffectLevel maceLeapGetter = new StatGetterEffectLevel(maceLeapEffect, 1.0D);
            GuiStatIndicator maceLeapIndicator = new GuiStatIndicator(
                    0,
                    0,
                    maceLeapName,
                    56,
                    8,
                    holoSheet,
                    maceLeapGetter,
                    new TooltipGetterInteger(maceLeapTooltip, maceLeapGetter)
            );
            appendIndicator(bar, maceLeapIndicator);
            return bar;
        });
    }

    /**
     * 注册模块化锻造锤专属统计栏：锻造锤等级（越高越优）、基础卡锤概率（越低越优，反向高亮）与卡锤概率减免（越高越优）。
     */
    private static void registerModularHammerBars() {
        registerDualBar(() -> {
            StatGetterEffectLevel tierGetter = new StatGetterEffectLevel(forgeHammerTierEffect, 1.0D);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    forgeHammerTierName, 0, 10, false, false, false,
                    tierGetter,
                    LabelGetterBasic.integerLabel,
                    new TooltipGetterInteger(forgeHammerTierTooltip, tierGetter)
            );
        });
        registerDualBar(() -> {
            StatGetterEffectLevel riskGetter = new StatGetterEffectLevel(hammerJamRiskEffect, 1.0D);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    hammerJamRiskName, 0, 50, false, false, true,
                    riskGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterInteger(hammerJamRiskTooltip, riskGetter)
            );
        });
        registerDualBar(() -> {
            StatGetterEffectLevel reliabilityGetter = new StatGetterEffectLevel(hammerReliabilityEffect, 1.0D);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    hammerReliabilityName, 0, 50, false, false, false,
                    reliabilityGetter,
                    LabelGetterBasic.percentageLabel,
                    new TooltipGetterInteger(hammerReliabilityTooltip, reliabilityGetter)
            );
        });
    }

    /**
     * 注册纯静态说明文本的词条统计栏（对应不含数值占位符的悬停说明）。
     */
    private static void registerStaticTooltipBar(ItemEffect effect, String nameKey, String tooltipKey) {
        registerDualBar(() -> {
            StatGetterEffectLevel statGetter = new StatGetterEffectLevel(effect, 1);
            return new GuiStatBar(
                    0, 0, StatsHelper.barLength,
                    nameKey, 0, 10, false, false, false,
                    statGetter,
                    LabelGetterBasic.integerLabel,
                    new TooltipGetterNone(tooltipKey)
            );
        });
    }

    /**
     * 通过工厂方法为工作台与全息球分别构造独立 GuiStatBar 实例并注册，杜绝跨容器共享同一控件实例。
     */
    private static void registerDualBar(Supplier<GuiStatBar> barFactory) {
        WorkbenchStatsGui.addBar(barFactory.get());
        HoloStatsGui.addBar(barFactory.get());
    }
}
