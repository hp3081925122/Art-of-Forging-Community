package net.acetheeldritchking.art_of_forging;

import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerHeadBlock;
import net.acetheeldritchking.art_of_forging.item.custom.AncientItem;
import net.acetheeldritchking.art_of_forging.item.custom.EnigmaticConstructItem;
import net.acetheeldritchking.art_of_forging.item.custom.LifeFiberItem;
import net.acetheeldritchking.art_of_forging.item.custom.SigilOfEdenItem;
import net.acetheeldritchking.art_of_forging.item.custom.SourceTooltipItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularArtifact;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularNecklace;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组物品注册表，集中定义并延迟注册锻造之艺的所有自定义物品。
 */
public class AoFRegistry {
    /** 模组物品延迟注册器 */
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ArtOfForging.MOD_ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ArtOfForging.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ArtOfForging.MOD_ID);

    public static final RegistryObject<ModularHammerItem> MODULAR_HAMMER =
            ITEMS.register("modular_hammer", ModularHammerItem::new);
    public static final RegistryObject<ModularHammerBaseBlock> MODULAR_HAMMER_BASE =
            BLOCKS.register("modular_hammer_base", ModularHammerBaseBlock::new);
    public static final RegistryObject<ModularHammerHeadBlock> MODULAR_HAMMER_HEAD =
            BLOCKS.register("modular_hammer_head", ModularHammerHeadBlock::new);
    public static final RegistryObject<BlockEntityType<ModularHammerBlockEntity>> MODULAR_HAMMER_ENTITY =
            BLOCK_ENTITIES.register("modular_hammer", () -> BlockEntityType.Builder.of(
                    ModularHammerBlockEntity::new, MODULAR_HAMMER_BASE.get()).build(null));

    // ==================== 模块化与饰件物品 ====================

    /** 模块化饰件，支持在加工台上装配自定义饰品模块 */
    public static final RegistryObject<Item> MODULAR_ARTIFACT = ITEMS.register(ModularArtifact.identifier, ModularArtifact::new);

    /** 模块化项链（十字章项链），支持在加工台上装配绳结、十字章吊坠及多种状态效果免疫改进 */
    public static final RegistryObject<Item> MODULAR_NECKLACE = ITEMS.register(ModularNecklace.identifier, ModularNecklace::new);

    /** 普通十字章项链胚件，放入 Tetra 加工台后通过 replacement 转化为模块化十字章项链 */
    public static final RegistryObject<Item> CROSS_NECKLACE = ITEMS.register("cross_necklace",
            () -> new SourceTooltipItem(new Item.Properties().stacksTo(1),
                    "tooltip.art_of_forging.cross_necklace.usage"));

    /** 模块化拳套武器，支持在加工台上改装拳面与护腕，并支持第一/第三人称 3D 渲染与双持蓄力连拳 */
    public static final RegistryObject<Item> MODULAR_GAUNTLET = ITEMS.register(ModularGauntletItem.identifier, ModularGauntletItem::new);

    /** 普通皮革拳套胚件，放入 Tetra 加工台后通过 replacement 转化为模块化拳套 */
    public static final RegistryObject<Item> LEATHER_GAUNTLET = ITEMS.register("leather_gauntlet",
            () -> new SourceTooltipItem(new Item.Properties().stacksTo(1),
                    "tooltip.art_of_forging.leather_gauntlet.usage"));

    /** 奇异饰件，作为模块化饰件或饰品改造的基础胚件 */
    public static final RegistryObject<Item> CURIOUS_ARTIFACT = ITEMS.register("curious_artifact",
            () -> new SourceTooltipItem(new Item.Properties(),
                    "tooltip.art_of_forging.curious_artifact.source",
                    "tooltip.art_of_forging.curious_artifact.usage"));


    // ==================== 金属锭与晶体材料 ====================

    /** 谐振合金，具有防火属性的锻造合金材料 */
    public static final RegistryObject<Item> RESONANT_ALLOY = ITEMS.register("resonant_alloy",
            () -> new Item(new Item.Properties().fireResistant()));

    /** 锻造钢锭，具有防火属性的基础锻造金属锭 */
    public static final RegistryObject<Item> FORGED_STEEL_INGOT = ITEMS.register("forged_steel_ingot",
            () -> new Item(new Item.Properties().fireResistant()));

    /** 白澜水晶，罕见品质且防火的晶体材料 */
    public static final RegistryObject<Item> VOBRITE_CRYSTAL = ITEMS.register("vobrite_crystal",
            () -> new SourceTooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON).
                    fireResistant(), "tooltip.art_of_forging.vobrite_crystal.source"));

    /** 白澜钢锭，罕见品质且防火的金属锭 */
    public static final RegistryObject<Item> VOBRIVIUM_INGOT = ITEMS.register("vobrivium_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON).
                    fireResistant()));

    /** 末地钢锭，罕见品质且防火的末地合金锭 */
    public static final RegistryObject<Item> ENDSTEEL_INGOT = ITEMS.register("endsteel_ingot",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.UNCOMMON).fireResistant()));


    // ==================== 珍宝与特殊武器部件 ====================

    /** 生命纤维，稀有品质的自定义特殊材料 */
    public static RegistryObject<Item> LIFE_FIBER = ITEMS.register("life_fiber",
            () -> new LifeFiberItem(new Item.Properties().rarity(Rarity.RARE)));

    /** 唤魔者尖牙护符，稀有品质且不可堆叠的护符材料 */
    public static final RegistryObject<Item> FANG_CHARM = ITEMS.register("fang_charm",
            () -> new SourceTooltipItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(1),
                    "tooltip.art_of_forging.fang_charm.source"));

    /** 伊甸印记，史诗品质、防火且不可堆叠的特殊遗物 */
    public static RegistryObject<Item> SIGIL_OF_EDEN = ITEMS.register("sigil_of_eden",
            () -> new SigilOfEdenItem(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 神秘构件，史诗品质、防火且不可堆叠的特殊物品 */
    public static RegistryObject<Item> ENIGMATIC_CONSTRUCT = ITEMS.register("enigmatic_construct",
            () -> new EnigmaticConstructItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 远古斧头部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_AXE = ITEMS.register("ancient_axe",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1),
                    "tooltip.art_of_forging.ancient_axe.source"));

    /** 远古剑刃部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_BLADE = ITEMS.register("ancient_blade",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1),
                    "tooltip.art_of_forging.ancient_blade.source"));

    /** 远古链锤部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_FLAIL = ITEMS.register("ancient_flail",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1),
                    "tooltip.art_of_forging.ancient_flail.source"));

    /** 湮灭斧头部件，史诗品质、防火且不可堆叠的恶魔化斧头 */
    public static RegistryObject<Item> DEMONIC_AXE = ITEMS.register("demonic_axe",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 灾祸剑刃部件，史诗品质、防火且不可堆叠的恶魔化剑刃 */
    public static RegistryObject<Item> DEMONIC_BLADE = ITEMS.register("demonic_blade",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 悲痛链锤部件，史诗品质、防火且不可堆叠的恶魔化链锤 */
    public static RegistryObject<Item> DEMONIC_FLAIL = ITEMS.register("demonic_flail",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 黑暗宝珠，史诗品质、防火且不可堆叠的恶魔灵魂宝石 */
    public static RegistryObject<Item> DEVILS_SOUL_GEM = ITEMS.register("devils_soul_gem",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant(),
                    "tooltip.art_of_forging.devils_soul_gem.source"));

    /** 断斩之剪[红]，史诗品质、防火且不可堆叠的红色剪刃 */
    public static RegistryObject<Item> RENDING_SCISSOR_RED = ITEMS.register("rending_scissor_red",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 断斩之剪[紫]，史诗品质、防火且不可堆叠的紫色剪刃 */
    public static RegistryObject<Item> RENDING_SCISSOR_PURPLE = ITEMS.register("rending_scissor_purple",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 完整断斩之剪，史诗品质、防火且不可堆叠的双刃合并形态 */
    public static RegistryObject<Item> RENDING_SCISSOR_COMPLETE = ITEMS.register("rending_scissor_complete",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));


    // ==================== 杂项组件与典籍 ====================

    /** 纳米昆虫，罕见品质、最大堆叠 16 的特殊组件 */
    public static RegistryObject<Item> NANO_INSECTOID = ITEMS.register("nano_insectoid",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.UNCOMMON).stacksTo(16),
                    "tooltip.art_of_forging.nano_insectoid.source",
                    "tooltip.art_of_forging.nano_insectoid.usage"));

    /** 魂焰纳米昆虫，纳米昆虫 + 灵魂余烬合成的进阶组件，用于无畏弩身「自动装填」打磨 */
    public static RegistryObject<Item> SOUL_NANO_INSECTOID = ITEMS.register("soul_nano_insectoid",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16)));

    /** 加密罐筒，罕见品质、最大堆叠 16 的特殊容器 */
    public static RegistryObject<Item> ENCODED_CANISTER = ITEMS.register("encoded_canister",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.UNCOMMON).stacksTo(16),
                    "tooltip.art_of_forging.encoded_canister.source"));

    /** 奥秘法典，稀有品质且不可堆叠的典籍物品 */
    public static RegistryObject<Item> ESOTERIC_CODEX = ITEMS.register("esoteric_codex",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(1),
                    "tooltip.art_of_forging.esoteric_codex.source"));

    /** 缔造者伪经，史诗品质且不可堆叠的特殊印记物品 */
    public static RegistryObject<Item> MARK_OF_THE_ARCHITECT = ITEMS.register("mark_of_the_architect",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1)));

    /** 震击室，稀有品质、最大堆叠 16 的核心部件 */
    public static RegistryObject<Item> SHOCKWAVE_CHAMBER = ITEMS.register("shockwave_chamber",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16)));


    // ==================== 生物掉落物 ====================

    /** 龙魂，稀有品质且防火的末影龙相关掉落物 */
    public static RegistryObject<Item> DRAGON_SOUL = ITEMS.register("dragon_soul",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE).fireResistant(),
                    "tooltip.art_of_forging.dragon_soul.source"));

    /** 恶意碎片，罕见品质且防火的凋灵骷髅掉落物 */
    public static RegistryObject<Item> SHARDS_OF_MALICE = ITEMS.register("shards_of_malice",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.UNCOMMON).fireResistant(),
                    "tooltip.art_of_forging.shards_of_malice.source"));

    /** 高能混合物，稀有品质的纳米融合苦力怕掉落材料 */
    public static RegistryObject<Item> POTENT_MIXTURE = ITEMS.register("potent_mixture",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE),
                    "tooltip.art_of_forging.potent_mixture.source"));

    /** 末影之心，稀有品质的纳米融合末影人掉落物 */
    public static RegistryObject<Item> HEART_OF_ENDER = ITEMS.register("heart_of_ender",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE),
                    "tooltip.art_of_forging.heart_of_ender.source"));

    /** 怪异碎片，稀有品质、最大堆叠 16 的纳米融合监守者掉落物 */
    public static RegistryObject<Item> EERIE_SHARD = ITEMS.register("eerie_shard",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16),
                    "tooltip.art_of_forging.eerie_shard.source"));

    /** 灵魂余烬，灵魂沙峡谷烈焰人的特殊掉落材料 */
    public static RegistryObject<Item> SOUL_EMBER = ITEMS.register("soul_ember",
            () -> new SourceTooltipItem(new Item.Properties(),
                    "tooltip.art_of_forging.soul_ember.source"));

    /** 伊甸碎片，稀有品质、最大堆叠 16 的凋灵珍稀掉落物 */
    public static RegistryObject<Item> FRAGMENT_OF_EDEN = ITEMS.register("fragment_of_eden",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16),
                    "tooltip.art_of_forging.fragment_of_eden.source"));

    /** 蛮兵战纹，击杀猪灵蛮兵掉落的稀有战利品，用于合成旋风巨斧蓝图卷轴 */
    public static RegistryObject<Item> BRUTE_WAR_EMBLEM = ITEMS.register("brute_war_emblem",
            () -> new SourceTooltipItem(new Item.Properties().
                    rarity(Rarity.RARE).fireResistant(),
                    "tooltip.art_of_forging.brute_war_emblem.source",
                    "tooltip.art_of_forging.brute_war_emblem.usage"));
}
