package net.acetheeldritchking.art_of_forging;

import net.acetheeldritchking.art_of_forging.item.custom.AncientItem;
import net.acetheeldritchking.art_of_forging.item.custom.EnigmaticConstructItem;
import net.acetheeldritchking.art_of_forging.item.custom.LifeFiberItem;
import net.acetheeldritchking.art_of_forging.item.custom.SigilOfEdenItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularArtifact;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组物品注册表，集中定义并延迟注册锻造之艺的所有自定义物品。
 */
public class AoFRegistry {
    /** 模组物品延迟注册器 */
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ArtOfForging.MOD_ID);

    // ==================== 模块化与圣物物品 ====================

    /** 模块化圣物，支持在加工台上装配自定义饰品模块 */
    public static final RegistryObject<Item> MODULAR_ARTIFACT = ITEMS.register(ModularArtifact.identifier, ModularArtifact::new);

    /** 奇异圣物，作为模块化圣物或饰品改造的基础胚件 */
    public static final RegistryObject<Item> CURIOUS_ARTIFACT = ITEMS.register("curious_artifact",
            () -> new Item(new Item.Properties()));


    // ==================== 金属锭与晶体材料 ====================

    /** 谐振合金，具有防火属性的锻造合金材料 */
    public static final RegistryObject<Item> RESONANT_ALLOY = ITEMS.register("resonant_alloy",
            () -> new Item(new Item.Properties().fireResistant()));

    /** 锻造钢锭，具有防火属性的基础锻造金属锭 */
    public static final RegistryObject<Item> FORGED_STEEL_INGOT = ITEMS.register("forged_steel_ingot",
            () -> new Item(new Item.Properties().fireResistant()));

    /** 沃布莱特晶体，罕见品质且防火的晶体材料 */
    public static RegistryObject<Item> VOBRITE_CRYSTAL = ITEMS.register("vobrite_crystal",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON).
                    fireResistant()));

    /** 沃布里姆锭，罕见品质且防火的金属锭 */
    public static RegistryObject<Item> VOBRIVIUM_INGOT = ITEMS.register("vobrivium_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON).
                    fireResistant()));

    /** 末影钢锭，罕见品质且防火的末地合金锭 */
    public static RegistryObject<Item> ENDSTEEL_INGOT = ITEMS.register("endsteel_ingot",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.UNCOMMON).fireResistant()));


    // ==================== 珍宝与特殊武器部件 ====================

    /** 生命纤维，稀有品质的自定义特殊材料 */
    public static RegistryObject<Item> LIFE_FIBER = ITEMS.register("life_fiber",
            () -> new LifeFiberItem(new Item.Properties().rarity(Rarity.RARE)));

    /** 唤魔尖牙护符，稀有品质且不可堆叠的护符材料 */
    public static final RegistryObject<Item> FANG_CHARM = ITEMS.register("fang_charm",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).stacksTo(1)));

    /** 伊甸印记，史诗品质、防火且不可堆叠的特殊遗物 */
    public static RegistryObject<Item> SIGIL_OF_EDEN = ITEMS.register("sigil_of_eden",
            () -> new SigilOfEdenItem(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 神秘构装体，史诗品质、防火且不可堆叠的特殊物品 */
    public static RegistryObject<Item> ENIGMATIC_CONSTRUCT = ITEMS.register("enigmatic_construct",
            () -> new EnigmaticConstructItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 远古战斧部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_AXE = ITEMS.register("ancient_axe",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 远古剑刃部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_BLADE = ITEMS.register("ancient_blade",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 远古连枷部件，史诗品质、防火且不可堆叠的待觉醒武器部件 */
    public static RegistryObject<Item> ANCIENT_FLAIL = ITEMS.register("ancient_flail",
            () -> new AncientItem(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 湮灭战斧部件，史诗品质、防火且不可堆叠的恶魔化斧头 */
    public static RegistryObject<Item> DEMONIC_AXE = ITEMS.register("demonic_axe",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 灾厄剑刃部件，史诗品质、防火且不可堆叠的恶魔化剑刃 */
    public static RegistryObject<Item> DEMONIC_BLADE = ITEMS.register("demonic_blade",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 悲恸连枷部件，史诗品质、防火且不可堆叠的恶魔化连枷 */
    public static RegistryObject<Item> DEMONIC_FLAIL = ITEMS.register("demonic_flail",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).fireResistant().stacksTo(1)));

    /** 暗黑宝珠，史诗品质、防火且不可堆叠的恶魔灵魂宝石 */
    public static RegistryObject<Item> DEVILS_SOUL_GEM = ITEMS.register("devils_soul_gem",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 片剪太刀（红），史诗品质、防火且不可堆叠的红色剪刃 */
    public static RegistryObject<Item> RENDING_SCISSOR_RED = ITEMS.register("rending_scissor_red",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 片剪太刀（紫），史诗品质、防火且不可堆叠的紫色剪刃 */
    public static RegistryObject<Item> RENDING_SCISSOR_PURPLE = ITEMS.register("rending_scissor_purple",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    /** 完整片剪太刀，史诗品质、防火且不可堆叠的双刃合并形态 */
    public static RegistryObject<Item> RENDING_SCISSOR_COMPLETE = ITEMS.register("rending_scissor_complete",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1).fireResistant()));


    // ==================== 杂项组件与典籍 ====================

    /** 纳米虫群，罕见品质、最大堆叠 16 的特殊组件 */
    public static RegistryObject<Item> NANO_INSECTOID = ITEMS.register("nano_insectoid",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.UNCOMMON).stacksTo(16)));

    /** 编码容器，罕见品质、最大堆叠 16 的特殊容器 */
    public static RegistryObject<Item> ENCODED_CANISTER = ITEMS.register("encoded_canister",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.UNCOMMON).stacksTo(16)));

    /** 秘术法典，稀有品质且不可堆叠的典籍物品 */
    public static RegistryObject<Item> ESOTERIC_CODEX = ITEMS.register("esoteric_codex",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(1)));

    /** 建筑师伪经，史诗品质且不可堆叠的特殊印记物品 */
    public static RegistryObject<Item> MARK_OF_THE_ARCHITECT = ITEMS.register("mark_of_the_architect",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.EPIC).stacksTo(1)));

    /** 冲击波腔室，稀有品质、最大堆叠 16 的核心部件 */
    public static RegistryObject<Item> SHOCKWAVE_CHAMBER = ITEMS.register("shockwave_chamber",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16)));


    // ==================== 生物掉落物 ====================

    /** 龙魂，稀有品质且防火的末影龙相关掉落物 */
    public static RegistryObject<Item> DRAGON_SOUL = ITEMS.register("dragon_soul",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).fireResistant()));

    /** 恶意碎片，罕见品质且防火的敌对生物掉落物 */
    public static RegistryObject<Item> SHARDS_OF_MALICE = ITEMS.register("shards_of_malice",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.UNCOMMON).fireResistant()));

    /** 强效混合剂，稀有品质的生物掉落材料 */
    public static RegistryObject<Item> POTENT_MIXTURE = ITEMS.register("potent_mixture",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE)));

    /** 末影之心，稀有品质的末地生物掉落物 */
    public static RegistryObject<Item> HEART_OF_ENDER = ITEMS.register("heart_of_ender",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE)));

    /** 诡异碎片，稀有品质、最大堆叠 16 的监守者掉落物 */
    public static RegistryObject<Item> EERIE_SHARD = ITEMS.register("eerie_shard",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16)));

    /** 灵魂余烬，来自灵魂沙峡谷相关生物的掉落材料 */
    public static RegistryObject<Item> SOUL_EMBER = ITEMS.register("soul_ember",
            () -> new Item(new Item.Properties()));

    /** 伊甸碎片，稀有品质、最大堆叠 16 的珍稀掉落物 */
    public static RegistryObject<Item> FRAGMENT_OF_EDEN = ITEMS.register("fragment_of_eden",
            () -> new Item(new Item.Properties().
                    rarity(Rarity.RARE).stacksTo(16)));


}
