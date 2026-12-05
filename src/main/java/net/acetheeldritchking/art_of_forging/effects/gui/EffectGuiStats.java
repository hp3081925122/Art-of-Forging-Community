package net.acetheeldritchking.art_of_forging.effects.gui;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.SonicShockEffect;
import net.acetheeldritchking.art_of_forging.effects.SoulChargedEffect;
import net.acetheeldritchking.art_of_forging.effects.SubjugationEffect;
import net.acetheeldritchking.art_of_forging.mixins.tetra.ItemModularHandheldAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.effect.ItemEffect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static net.acetheeldritchking.art_of_forging.util.AoFTags.Entities.BOSS_ENTITIES;

/**
 * 模组物品效果标识与界面本地化键常量类，并提供首领判定、百分比计算与蓄力技能注册等辅助方法。
 */
public class EffectGuiStats {
    // 骑兵效果（骑乘状态下造成额外伤害）
    public static final ItemEffect cavalryEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":cavalry");
    public static final String cavalryEffectName =
            ArtOfForging.MOD_ID + ".effect.cavalry.name";
    public static final String cavalryEffectTooltip =
            ArtOfForging.MOD_ID + ".effect.cavalry.tooltip";

    // 唤魔尖牙效果（命中时召唤唤魔者尖牙）
    public static final ItemEffect evokingMaw =
            ItemEffect.get(ArtOfForging.MOD_ID + ":evoking_maw");
    public static final String evokingMawName =
            ArtOfForging.MOD_ID + ".effect.evoking_maw.name";
    public static final String evokingMawTooltip =
            ArtOfForging.MOD_ID + ".effect.evoking_maw.tooltip";

    // 落马效果（对骑乘目标造成额外伤害并概率将其击落）
    public static final ItemEffect dismountingEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":dismounting");
    public static final String dismountingEffectName =
            ArtOfForging.MOD_ID + ".effect.dismounting.name";
    public static final String dismountingEffectTooltip =
            ArtOfForging.MOD_ID + ".effect.dismounting.tooltip";

    // 击退效果（提供额外击退或反向拉近目标）
    public static final ItemEffect knockbackEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":knockback");
    public static final String knockbackEffectName =
            ArtOfForging.MOD_ID + ".effect.knockback.name";
    public static String knockbackEffectTooltip =
            ArtOfForging.MOD_ID + ".effect.knockback.tooltip";

    // 生命纤维损耗效果（击杀敌人后为持有者提供增益）
    public static final ItemEffect lifeFiberLoss =
            ItemEffect.get(ArtOfForging.MOD_ID + ":life_fiber_loss");
    public static final String lifeFiberLossName =
            ArtOfForging.MOD_ID + ".effect.life_fiber_loss.name";
    public static final String lifeFiberLossTooltip =
            ArtOfForging.MOD_ID + ".effect.life_fiber_loss.tooltip";

    // 生命窃取效果（攻击命中时有概率回复生命值）
    public static final ItemEffect lifeSteal =
            ItemEffect.get(ArtOfForging.MOD_ID + ":life_steal");
    public static final String lifeStealName =
            ArtOfForging.MOD_ID + ".effect.life_steal.name";
    public static final String lifeStealTooltip =
            ArtOfForging.MOD_ID + ".effect.life_steal.tooltip";

    // 唤雷效果（攻击命中时有概率召唤闪电）
    public static final ItemEffect stormCaller =
            ItemEffect.get(ArtOfForging.MOD_ID + ":stormcaller");
    public static final String stormCallerName =
            ArtOfForging.MOD_ID + ".effect.stormcaller.name";
    public static final String stormCallerTooltip =
            ArtOfForging.MOD_ID + ".effect.stormcaller.tooltip";

    // 凋零侵蚀效果（命中时对目标施加凋零）
    public static final ItemEffect decaying =
            ItemEffect.get(ArtOfForging.MOD_ID + ":decaying");
    public static final String decayingName =
            ArtOfForging.MOD_ID + ".effect.decaying.name";
    public static final String decayingTooltip =
            ArtOfForging.MOD_ID + ".effect.decaying.tooltip";

    // 龙息迷雾效果（命中时有概率召唤持续龙息迷雾）
    public static final ItemEffect dragonMist =
            ItemEffect.get(ArtOfForging.MOD_ID + ":dragon_mist");
    public static final String dragonMistName =
            ArtOfForging.MOD_ID + ".effect.dragon_mist.name";
    public static final String dragonMistTooltip =
            ArtOfForging.MOD_ID + ".effect.dragon_mist.tooltip";

    // 迷乱效果（对目标施加缓慢、虚弱与反胃）
    public static final ItemEffect disorientingEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":disorienting");
    public static final String disorientingName =
            ArtOfForging.MOD_ID + ".effect.disorienting.name";
    public static final String disorientingTooltip =
            ArtOfForging.MOD_ID + ".effect.disorienting.tooltip";

    // 复仇效果（低生命值时提升攻击伤害）
    public static final ItemEffect vengeanceEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":vengeance");
    public static final String vengeanceName =
            ArtOfForging.MOD_ID + ".effect.vengeance.name";
    public static final String vengeanceTooltip =
            ArtOfForging.MOD_ID + ".effect.vengeance.tooltip";

    // 坚毅效果（低生命值时获得力量与抗性提升）
    public static final ItemEffect resolveEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":resolve");
    public static final String resolveName =
            ArtOfForging.MOD_ID + ".effect.resolve.name";
    public static final String resolveTooltip =
            ArtOfForging.MOD_ID + ".effect.resolve.tooltip";

    // 吞噬诅咒效果（长时间未攻击时消耗持有者生命）
    public static final ItemEffect devouringEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":devouring");
    public static final String devouringEffectName =
            ArtOfForging.MOD_ID + ".effect.devouring.name";
    public static final String devouringEffectTooltip =
            ArtOfForging.MOD_ID + ".effect.devouring.tooltip";

    // 炼狱斥责效果（概率点燃并击退目标）
    public static final ItemEffect infernalRebukeEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":infernal_rebuke");
    public static final String infernalRebukeName =
            ArtOfForging.MOD_ID + ".effect.infernal_rebuke.name";
    public static final String infernalRebukeTooltip =
            ArtOfForging.MOD_ID + ".effect.infernal_rebuke.tooltip";

    // 傲慢诅咒效果（高生命值时增伤，生命值降低后削弱伤害）
    public static final ItemEffect hubrisEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":hubris");
    public static final String hubrisName =
            ArtOfForging.MOD_ID + ".effect.hubris.name";
    public static final String hubrisTooltip =
            ArtOfForging.MOD_ID + ".effect.hubris.tooltip";

    // 屠戮效果（攻击高于指定血量比例的目标时造成额外伤害）
    public static final ItemEffect slaughteringEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":slaughtering");
    public static final String slaughteringName =
            ArtOfForging.MOD_ID + ".effect.slaughtering.name";
    public static final String slaughteringTooltip =
            ArtOfForging.MOD_ID + ".effect.slaughtering.tooltip";

    // 血戮效果（连续攻击叠加伤害加成直至死亡）
    public static final ItemEffect carnageEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":carnage");
    public static final String carnageName =
            ArtOfForging.MOD_ID + ".effect.carnage.name";
    public static final String carnageTooltip =
            ArtOfForging.MOD_ID + ".effect.carnage.tooltip";

    // 裁决效果（目标生命值低于阈值时有概率即死斩杀）
    public static final ItemEffect judgementEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":judgement");
    public static final String judgementName =
            ArtOfForging.MOD_ID + ".effect.judgement.name";
    public static final String judgementTooltip =
            ArtOfForging.MOD_ID + ".effect.judgement.tooltip";

    // 报应效果（受到攻击时有概率反击并伤害攻击者）
    public static final ItemEffect retributionEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":retribution");
    public static final String retributionName =
            ArtOfForging.MOD_ID + ".effect.retribution.name";
    public static final String retributionTooltip =
            ArtOfForging.MOD_ID + ".effect.retribution.tooltip";

    // 奥秘之锋效果（按比例将物理伤害转化为魔法伤害）
    public static final ItemEffect esotericEdgeEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":esoteric_edge");
    public static final String esotericEdgeName =
            ArtOfForging.MOD_ID + ".effect.esoteric_edge.name";
    public static final String esotericEdgeTooltip =
            ArtOfForging.MOD_ID + ".effect.esoteric_edge.tooltip";

    // 饕餮效果（攻击命中时有概率回复饥饿值）
    public static final ItemEffect feastingEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":feasting");
    public static final String feastingName =
            ArtOfForging.MOD_ID + ".effect.feasting.name";
    public static final String feastingTooltip =
            ArtOfForging.MOD_ID + ".effect.feasting.tooltip";

    // 纳米融合效果（概率修改特定生物的战利品掉落）
    public static final ItemEffect nanoFusedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":nano_fused");
    public static final String nanoFusedName =
            ArtOfForging.MOD_ID + ".effect.nano_fused.name";
    public static final String nanoFusedTooltip =
            ArtOfForging.MOD_ID + ".effect.nano_fused.tooltip";

    // 斩首效果（击杀生物或玩家时有概率掉落对应头颅）
    public static final ItemEffect beheadingEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":beheading");
    public static final String beheadingName =
            ArtOfForging.MOD_ID + ".effect.beheading.name";
    public static final String beheadingTooltip =
            ArtOfForging.MOD_ID + ".effect.beheading.tooltip";

    // 灵魂充能效果（击杀积攒灵魂点数，满层后可释放范围火焰与魔法冲击）
    public static final ItemEffect soulChargedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":soul_charged");
    public static final String soulChargedName =
            ArtOfForging.MOD_ID + ".effect.soul_charged.name";
    public static final String soulChargedTooltip =
            ArtOfForging.MOD_ID + ".effect.soul_charged.tooltip";

    // 音爆冲击效果（释放监守者音爆对目标造成伤害）
    public static final ItemEffect sonicShockEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":sonic_shock");
    public static final String sonicShockName =
            ArtOfForging.MOD_ID + ".effect.sonic_shock.name";
    public static final String sonicShockTooltip =
            ArtOfForging.MOD_ID + ".effect.sonic_shock.tooltip";

    // 征服效果（手持获得力量并削弱命中敌人，击杀达上限后强化力量并降低最大生命）
    public static final ItemEffect conqueringEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":conquering");
    public static final String conqueringName =
            ArtOfForging.MOD_ID + ".effect.conquering.name";
    public static final String conqueringTooltip =
            ArtOfForging.MOD_ID + ".effect.conquering.tooltip";

    // 镇压效果（连续命中叠加后释放蓄力重击，施加负面状态并回复自身生命）
    public static final ItemEffect subjugationEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":subjugation");
    public static final String subjugationName =
            ArtOfForging.MOD_ID + ".effect.subjugation.name";
    public static final String subjugationTooltip =
            ArtOfForging.MOD_ID + ".effect.subjugation.tooltip";

    // 巨兽克星效果（对首领及类首领实体造成额外伤害）
    public static final ItemEffect goliathSlayerEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":goliath_slayer");
    public static final String goliathSlayerName =
            ArtOfForging.MOD_ID + ".effect.goliath_slayer.name";
    public static final String goliathSlayerTooltip =
            ArtOfForging.MOD_ID + ".effect.goliath_slayer.tooltip";

    // 高级横扫效果（横扫小词条：解除地面与非疾跑限制，在奔跑时、空中与水下同样可触发横扫）
    public static final ItemEffect advancedSweepingEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":advanced_sweeping");
    public static final String advancedSweepingName =
            ArtOfForging.MOD_ID + ".effect.advanced_sweeping.name";
    public static final String advancedSweepingTooltip =
            ArtOfForging.MOD_ID + ".effect.advanced_sweeping.tooltip";

    // 截云效果（横扫小词条：每次横扫交替斩出一道猩红月牙刀光）
    public static final ItemEffect cloudSeverEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":cloud_sever");
    public static final String cloudSeverName =
            ArtOfForging.MOD_ID + ".effect.cloud_sever.name";
    public static final String cloudSeverTooltip =
            ArtOfForging.MOD_ID + ".effect.cloud_sever.tooltip";
    public static final String cloudSeverTooltipExtended =
            ArtOfForging.MOD_ID + ".effect.cloud_sever.tooltip_extended";

    // 劈山效果（横扫小词条：概率向前纵劈裂地，沿路径震出地表方块并造成高倍率横扫伤害）
    public static final ItemEffect mountainCleaveEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":mountain_cleave");
    public static final String mountainCleaveName =
            ArtOfForging.MOD_ID + ".effect.mountain_cleave.name";
    public static final String mountainCleaveTooltip =
            ArtOfForging.MOD_ID + ".effect.mountain_cleave.tooltip";
    public static final String mountainCleaveTooltipExtended =
            ArtOfForging.MOD_ID + ".effect.mountain_cleave.tooltip_extended";

    // 拳风连击效果（长按左键蓄力连续出拳，伤害为攻击力 * 词条等级 / 100，效率为拳风射程）
    public static final ItemEffect gauntletFlurryEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":gauntlet_flurry");
    public static final String gauntletFlurryName =
            ArtOfForging.MOD_ID + ".effect.gauntlet_flurry.name";
    public static final String gauntletFlurryTooltip =
            ArtOfForging.MOD_ID + ".effect.gauntlet_flurry.tooltip";

    // 冲拳效果（挂靠在拳风连击上的小词条：右键向前高速冲拳，等级决定伤害倍率，效率决定冲锋距离）
    public static final ItemEffect gauntletDashEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":gauntlet_dash");
    public static final String gauntletDashName =
            ArtOfForging.MOD_ID + ".effect.gauntlet_dash.name";
    public static final String gauntletDashTooltip =
            ArtOfForging.MOD_ID + ".effect.gauntlet_dash.tooltip";
    public static final String gauntletDashTooltipExtended =
            ArtOfForging.MOD_ID + ".effect.gauntlet_dash.tooltip_extended";

    // 旋风斩效果（长按右键持续 360° 白色旋风回旋斩，等级决定每圈基础攻击力百分比，效率决定旋风半径）
    public static final ItemEffect whirlwindCleaveEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":whirlwind_cleave");
    public static final String whirlwindCleaveName =
            ArtOfForging.MOD_ID + ".effect.whirlwind_cleave.name";
    public static final String whirlwindCleaveTooltip =
            ArtOfForging.MOD_ID + ".effect.whirlwind_cleave.tooltip";

    // 骑枪突刺效果（左键满冷却向前穿透突刺造成攻击力 * 词条等级% 伤害；右键架枪冲锋按词条效率与相对速度动量造成爆发穿透伤害）
    public static final ItemEffect lanceChargeEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":lance_charge");
    public static final String lanceChargeName =
            ArtOfForging.MOD_ID + ".effect.lance_charge.name";
    public static final String lanceChargeTooltip =
            ArtOfForging.MOD_ID + ".effect.lance_charge.tooltip";

    // 骑枪突刺小词条「奔袭」（挂靠于骑枪突刺主属性条：长按右键冲锋并奔跑时每秒增加 +level% 移速，停止奔跑每秒减少 level% 加成，停止冲锋则移除加成）
    public static final ItemEffect lanceSprintEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":lance_sprint");
    public static final String lanceSprintName =
            ArtOfForging.MOD_ID + ".effect.lance_sprint.name";
    public static final String lanceSprintTooltip =
            ArtOfForging.MOD_ID + ".effect.lance_sprint.tooltip";

    // 骑枪突刺小词条「突进」（挂靠于骑枪突刺主属性条，移植自高版本长矛 Lunge 附魔：左键突刺时沿水平视线方向向前突进）
    public static final ItemEffect lanceLungeEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":lance_lunge");
    public static final String lanceLungeName =
            ArtOfForging.MOD_ID + ".effect.lance_lunge.name";
    public static final String lanceLungeTooltip =
            ArtOfForging.MOD_ID + ".effect.lance_lunge.tooltip";

    // 重锤猛击效果（下落超过 1.5 格命中时触发三段下落额外伤害、免除本次摔伤并释放范围冲击波，等级为威力百分比，效率为冲击波半径）
    public static final ItemEffect heavySmashEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":heavy_smash");
    public static final String heavySmashName =
            ArtOfForging.MOD_ID + ".effect.heavy_smash.name";
    public static final String heavySmashTooltip =
            ArtOfForging.MOD_ID + ".effect.heavy_smash.tooltip";

    // 重锤猛击小词条「风爆」（挂靠于重锤猛击主属性条，移植自高版本 Wind Burst 附魔：猛击命中后引爆风爆高高弹起，并在落回起跳高度以上时免受摔伤）
    public static final ItemEffect windBurstEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":wind_burst");
    public static final String windBurstName =
            ArtOfForging.MOD_ID + ".effect.wind_burst.name";
    public static final String windBurstTooltip =
            ArtOfForging.MOD_ID + ".effect.wind_burst.tooltip";

    // 长弓身词条「贯虹」（箭矢伤害增加 等级x蓄力秒数²%，蓄力最多计到拉弓耗时）
    public static final ItemEffect piercingDrawEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":piercing_draw");
    public static final String piercingDrawName =
            ArtOfForging.MOD_ID + ".effect.piercing_draw.name";
    public static final String piercingDrawTooltip =
            ArtOfForging.MOD_ID + ".effect.piercing_draw.tooltip";

    // 长弓身打磨词条「回蓄」（上次蓄力的 等级% 额外计入本次贯虹蓄力，不受拉弓耗时上限限制）
    public static final ItemEffect echoDrawEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":echo_draw");
    public static final String echoDrawName =
            ArtOfForging.MOD_ID + ".effect.echo_draw.name";
    public static final String echoDrawTooltip =
            ArtOfForging.MOD_ID + ".effect.echo_draw.tooltip";

    // 长弓身打磨词条「稳蓄」（击杀后下一箭的贯虹蓄力不低于本次）
    public static final ItemEffect steadyDrawEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":steady_draw");
    public static final String steadyDrawName =
            ArtOfForging.MOD_ID + ".effect.steady_draw.name";
    public static final String steadyDrawTooltip =
            ArtOfForging.MOD_ID + ".effect.steady_draw.tooltip";

    // 无畏弩身词条「储矢」（拉满后继续按住右键额外存箭，词条等级为最大存箭数，左键逐支射出）
    public static final ItemEffect boltReserveEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":bolt_reserve");
    public static final String boltReserveName =
            ArtOfForging.MOD_ID + ".effect.bolt_reserve.name";
    public static final String boltReserveTooltip =
            ArtOfForging.MOD_ID + ".effect.bolt_reserve.tooltip";

    // 无畏弩身打磨小词条「自动装填」（每 3 秒为背包中装填最多的储矢弩自动装填 1 发）
    public static final ItemEffect boltAutoloadEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":bolt_autoload");
    public static final String boltAutoloadName =
            ArtOfForging.MOD_ID + ".effect.bolt_autoload.name";
    public static final String boltAutoloadTooltip =
            ArtOfForging.MOD_ID + ".effect.bolt_autoload.tooltip";

    // 无畏弩身战争铸造子词条「满载射击」（射出箭矢伤害 + 已装填数量 × 等级%）
    public static final ItemEffect boltVolleyEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":bolt_volley");
    public static final String boltVolleyName =
            ArtOfForging.MOD_ID + ".effect.bolt_volley.name";
    public static final String boltVolleyTooltip =
            ArtOfForging.MOD_ID + ".effect.bolt_volley.tooltip";

    // 无畏弩身打磨子词条「分裂箭」（每次发射额外射出 已装填数量 × 等级% 支箭，向下取整）
    public static final ItemEffect boltSplitEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":bolt_split");
    public static final String boltSplitName =
            ArtOfForging.MOD_ID + ".effect.bolt_split.name";
    public static final String boltSplitTooltip =
            ArtOfForging.MOD_ID + ".effect.bolt_split.tooltip";

    // 拳套打磨子词条「元气弹」（每次出拳射出一道元气弹，造成出拳手攻击力 × 等级% 伤害）
    public static final ItemEffect kiBlastEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":ki_blast");
    public static final String kiBlastName =
            ArtOfForging.MOD_ID + ".effect.ki_blast.name";
    public static final String kiBlastTooltip =
            ArtOfForging.MOD_ID + ".effect.ki_blast.tooltip";

    // 重锤打磨小词条「跃空」（右键在地面向上跃起，词条等级即跃起高度，单位：格）
    public static final ItemEffect maceLeapEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":mace_leap");
    public static final String maceLeapName =
            ArtOfForging.MOD_ID + ".effect.mace_leap.name";
    public static final String maceLeapTooltip =
            ArtOfForging.MOD_ID + ".effect.mace_leap.tooltip";

    // 模块化锻造锤词条「锻造锤等级」（锤头基础挖掘等级 + 高硬度突破加成 + 燃烧室加成）
    public static final ItemEffect forgeHammerTierEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":forge_hammer_tier");
    public static final String forgeHammerTierName =
            "tetra.stats." + ArtOfForging.MOD_ID + ":forge_hammer_tier";
    public static final String forgeHammerTierTooltip =
            ArtOfForging.MOD_ID + ".effect.forge_hammer_tier.tooltip";

    // 模块化锻造锤词条「基础卡锤概率」（决定锻造锤每次锤击触发卡锤的基础百分比）
    public static final ItemEffect hammerJamRiskEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":hammer_jam_risk");
    public static final String hammerJamRiskName =
            "tetra.stats." + ArtOfForging.MOD_ID + ":hammer_jam_risk";
    public static final String hammerJamRiskTooltip =
            ArtOfForging.MOD_ID + ".effect.hammer_jam_risk.tooltip";

    // 模块化锻造锤词条「卡锤概率减免」（抵消基础卡锤概率的百分比点数）
    public static final ItemEffect hammerReliabilityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":hammer_reliability");
    public static final String hammerReliabilityName =
            "tetra.stats." + ArtOfForging.MOD_ID + ":hammer_reliability";
    public static final String hammerReliabilityTooltip =
            ArtOfForging.MOD_ID + ".effect.hammer_reliability.tooltip";

    // ================= 饰品专属效果 =================

    // 额外腰带槽位效果
    public static final ItemEffect extraBeltSlotEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":extra_belt_slot");
    public static final String extraBeltSlotName =
            ArtOfForging.MOD_ID + ".effect.extra_belt_slot.name";
    public static final String extraBeltSlotTooltip =
            ArtOfForging.MOD_ID + ".effect.extra_belt_slot.tooltip";

    // 额外护符槽位效果
    public static final ItemEffect extraCharmSlotEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":extra_charm_slot");
    public static final String extraCharmSlotName =
            ArtOfForging.MOD_ID + ".effect.extra_charm_slot.name";
    public static final String extraCharmSlotTooltip =
            ArtOfForging.MOD_ID + ".effect.extra_charm_slot.tooltip";

    // 额外饰品槽位效果
    public static final ItemEffect extraCurioSlotEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":extra_curio_slot");
    public static final String extraCurioSlotName =
            ArtOfForging.MOD_ID + ".effect.extra_curio_slot.name";
    public static final String extraCurioSlotTooltip =
            ArtOfForging.MOD_ID + ".effect.extra_curio_slot.tooltip";

    // 火焰防护效果（佩戴时提供防火状态）
    public static final ItemEffect flameProtectionEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":flame_protection");
    public static final String flameProtectionName =
            ArtOfForging.MOD_ID + ".effect.flame_protection.name";
    public static final String flameProtectionTooltip =
            ArtOfForging.MOD_ID + ".effect.flame_protection.tooltip";

    // 奥术防护效果（佩戴时减免受到的魔法伤害）
    public static final ItemEffect arcaneProtectionEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":arcane_protection");
    public static final String arcaneProtectionName =
            ArtOfForging.MOD_ID + ".effect.arcane_protection.name";
    public static final String arcaneProtectionTooltip =
            ArtOfForging.MOD_ID + ".effect.arcane_protection.tooltip";

    // 力量灌注效果（佩戴时赋予力量状态）
    public static final ItemEffect strengthInfusedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":strength_infused");
    public static final String strengthInfusedName =
            ArtOfForging.MOD_ID + ".effect.strength_infused.name";
    public static final String strengthInfusedTooltip =
            ArtOfForging.MOD_ID + ".effect.strength_infused.tooltip";

    // 治愈灌注效果（佩戴时赋予生命恢复状态）
    public static final ItemEffect healingInfusedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":healing_infused");
    public static final String healingInfusedName =
            ArtOfForging.MOD_ID + ".effect.healing_infused.name";
    public static final String healingInfusedTooltip =
            ArtOfForging.MOD_ID + ".effect.healing_infused.tooltip";

    // 业力灌注效果（根据击杀生物记录赋予幸运或霉运）
    public static final ItemEffect karmaInfusedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":karma_infused");
    public static final String karmaInfusedName =
            ArtOfForging.MOD_ID + ".effect.karma_infused.name";
    public static final String karmaInfusedTooltip =
            ArtOfForging.MOD_ID + ".effect.karma_infused.tooltip";

    // 急迫灌注效果（佩戴时赋予急迫状态）
    public static final ItemEffect hasteInfusedEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":haste_infused");
    public static final String hasteInfusedName =
            ArtOfForging.MOD_ID + ".effect.haste_infused.name";
    public static final String hasteInfusedTooltip =
            ArtOfForging.MOD_ID + ".effect.haste_infused.tooltip";

    // 猎手印记效果（令受到持有者伤害的生物发光显形）
    public static final ItemEffect thirdSightEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":third_sight");
    public static final String thirdSightName =
            ArtOfForging.MOD_ID + ".effect.third_sight.name";
    public static final String thirdSightTooltip =
            ArtOfForging.MOD_ID + ".effect.third_sight.tooltip";

    // ================= 十字章项链状态效果免疫词条 =================

    // 缓慢免疫效果
    public static final ItemEffect slownessImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":slowness_immunity");
    public static final String slownessImmunityName =
            ArtOfForging.MOD_ID + ".effect.slowness_immunity.name";
    public static final String slownessImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.slowness_immunity.tooltip";

    // 挖掘疲劳免疫效果
    public static final ItemEffect miningFatigueImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":mining_fatigue_immunity");
    public static final String miningFatigueImmunityName =
            ArtOfForging.MOD_ID + ".effect.mining_fatigue_immunity.name";
    public static final String miningFatigueImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.mining_fatigue_immunity.tooltip";

    // 虚弱免疫效果
    public static final ItemEffect weaknessImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":weakness_immunity");
    public static final String weaknessImmunityName =
            ArtOfForging.MOD_ID + ".effect.weakness_immunity.name";
    public static final String weaknessImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.weakness_immunity.tooltip";

    // 反胃免疫效果
    public static final ItemEffect nauseaImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":nausea_immunity");
    public static final String nauseaImmunityName =
            ArtOfForging.MOD_ID + ".effect.nausea_immunity.name";
    public static final String nauseaImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.nausea_immunity.tooltip";

    // 不祥之兆免疫效果（不许放逐）
    public static final ItemEffect badOmenImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":bad_omen_immunity");
    public static final String badOmenImmunityName =
            ArtOfForging.MOD_ID + ".effect.bad_omen_immunity.name";
    public static final String badOmenImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.bad_omen_immunity.tooltip";

    // 凋零免疫效果
    public static final ItemEffect witherImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":wither_immunity");
    public static final String witherImmunityName =
            ArtOfForging.MOD_ID + ".effect.wither_immunity.name";
    public static final String witherImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.wither_immunity.tooltip";

    // 中毒免疫效果
    public static final ItemEffect poisonImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":poison_immunity");
    public static final String poisonImmunityName =
            ArtOfForging.MOD_ID + ".effect.poison_immunity.name";
    public static final String poisonImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.poison_immunity.tooltip";

    // 饥饿免疫效果
    public static final ItemEffect hungerImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":hunger_immunity");
    public static final String hungerImmunityName =
            ArtOfForging.MOD_ID + ".effect.hunger_immunity.name";
    public static final String hungerImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.hunger_immunity.tooltip";

    // 失明免疫效果
    public static final ItemEffect blindnessImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":blindness_immunity");
    public static final String blindnessImmunityName =
            ArtOfForging.MOD_ID + ".effect.blindness_immunity.name";
    public static final String blindnessImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.blindness_immunity.tooltip";

    // 漂浮免疫效果
    public static final ItemEffect levitationImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":levitation_immunity");
    public static final String levitationImmunityName =
            ArtOfForging.MOD_ID + ".effect.levitation_immunity.name";
    public static final String levitationImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.levitation_immunity.tooltip";

    // 黑暗免疫效果
    public static final ItemEffect darknessImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":darkness_immunity");
    public static final String darknessImmunityName =
            ArtOfForging.MOD_ID + ".effect.darkness_immunity.name";
    public static final String darknessImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.darkness_immunity.tooltip";

    // 万法不侵效果（免疫并清除全部正面与负面状态效果）
    public static final ItemEffect wanFaBuQinImmunityEffect =
            ItemEffect.get(ArtOfForging.MOD_ID + ":wan_fa_bu_qin_immunity");
    public static final String wanFaBuQinImmunityName =
            ArtOfForging.MOD_ID + ".effect.wan_fa_bu_qin_immunity.name";
    public static final String wanFaBuQinImmunityTooltip =
            ArtOfForging.MOD_ID + ".effect.wan_fa_bu_qin_immunity.tooltip";

    // ================= 辅助工具方法 =================

    /**
     * 判断指定实体类型是否位于首领实体标签中。
     */
    public static boolean isBossEntity(EntityType<?> entity) {
        return Objects.requireNonNull(ForgeRegistries.ENTITY_TYPES.tags()).getTag(BOSS_ENTITIES).contains(entity);
    }

    /**
     * 按百分比数值计算基准值对应的比例增量。
     */
    public static float getDecimalPercentage(float percentage, float base) {
        float totalPercentage = (base * (percentage / 100));

        return totalPercentage;
    }

    /**
     * 将百分比偏移值直接叠加到基准值上并返回结果。
     */
    public static float getExactPercentage(float base, float percentage) {
        float totalPercentage = base + percentage;

        return totalPercentage;
    }

    /**
     * 向手持模块化物品的全局蓄力技能数组注入本模组自定义蓄力技能。
     */
    public static List<ChargedAbilityEffect> setupAbilites() {
        // 先收集手持模块化物品原有的全部蓄力技能
        List<ChargedAbilityEffect> list = new ArrayList<>();
        list.addAll(Arrays.stream(ItemModularHandheldAccessor.getAbilities()).toList());

        // 追加本模组新增的蓄力技能实例
        list.add(SoulChargedEffect.instance);
        list.add(SonicShockEffect.instance);
        list.add(SubjugationEffect.instance);

        // 过滤潜在空引用并转换为定长数组写回访问器
        list = list.stream().filter(Objects::nonNull).toList();
        ChargedAbilityEffect[] abilityEffects = list.toArray(new ChargedAbilityEffect[list.size()]);
        // 逐项同步填充目标数组元素
        for (int i = 0; i < list.size(); i++) {
            abilityEffects[i] = list.get(i);
        }
        ItemModularHandheldAccessor.setAbilities(abilityEffects);
        return list;
    }
}
