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
