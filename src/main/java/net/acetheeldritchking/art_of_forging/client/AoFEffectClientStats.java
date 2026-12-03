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
        registerIntegerBar(sonicShockEffect, sonicShockName, sonicShockTooltip);
        registerStaticTooltipBar(conqueringEffect, conqueringName, conqueringTooltip);
        registerStaticTooltipBar(subjugationEffect, subjugationName, subjugationTooltip);
        registerIntegerBar(goliathSlayerEffect, goliathSlayerName, goliathSlayerTooltip);

        // ==================== 7 个饰品专属内置词条（由 GuiStatBarMixin 自动追加【饰品】后缀） ====================
        registerIntegerBar(flameProtectionEffect, flameProtectionName, flameProtectionTooltip);
        registerIntegerBar(arcaneProtectionEffect, arcaneProtectionName, arcaneProtectionTooltip);
        registerIntegerBar(strengthInfusedEffect, strengthInfusedName, strengthInfusedTooltip);
        registerIntegerBar(healingInfusedEffect, healingInfusedName, healingInfusedTooltip);
        registerIntegerBar(karmaInfusedEffect, karmaInfusedName, karmaInfusedTooltip);
        registerIntegerBar(hasteInfusedEffect, hasteInfusedName, hasteInfusedTooltip);
        registerIntegerBar(thirdSightEffect, thirdSightName, thirdSightTooltip);

        // ==================== 挂靠于主属性条的小词条指示器 ====================
        registerStatIndicators();

        LOGGER.info("Registered 35 built-in Art of Forging Tetra stat bars and sweeping sub-trait indicators");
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
        appendIndicator(GuiStats.sweeping, cloudSeverIndicator);
        appendIndicator(GuiStats.sweeping, mountainCleaveIndicator);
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
