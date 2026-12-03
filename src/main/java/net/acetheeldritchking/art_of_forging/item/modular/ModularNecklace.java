package net.acetheeldritchking.art_of_forging.item.modular;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioEffectImmunityHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ObjectHolder;
import se.mickelus.tetra.gui.GuiModuleOffsets;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemUpgradeRegistry;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 模块化项链物品类（十字章项链载体）：
 * 包含「绳结」与「吊坠」两个主模块槽位，佩戴于 Curios necklace 槽位生效。
 * 屏蔽材料自带的普通 attribute，仅通过 Curios 饰品体系提供状态效果免疫与自动饰品属性词条。
 */
public class ModularNecklace extends ModularItem implements ICurioItem {
    // 主模块槽位键名常量
    public static final String necklaceKnots = "necklace/knots";
    public static final String necklacePendant = "necklace/pendant";

    // 模块化项链注册标识符
    public static final String identifier = "modular_necklace";

    // 工作台界面中主次模块槽位的渲染坐标偏移（与绳结、吊坠上下布局对齐）
    private static final GuiModuleOffsets majorOffsets = new GuiModuleOffsets(3, -1, 3, 19);
    private static final GuiModuleOffsets minorOffsets = new GuiModuleOffsets();

    // 物品注册表对象持有者静态实例
    @ObjectHolder(
            registryName = "item",
            value = "art_of_forging:modular_necklace"
    )
    public static ModularNecklace instance;

    /**
     * 构造模块化项链实例，初始化物品属性与双主槽模块配置。
     */
    public ModularNecklace() {
        super(new Item.Properties().stacksTo(1).fireResistant());

        // 禁用项链的打磨升级机制，完整度由绳结与吊坠材质决定
        canHone = false;

        majorModuleKeys = new String[]{necklaceKnots, necklacePendant};
        minorModuleKeys = new String[0];
        requiredModules = new String[]{necklaceKnots, necklacePendant};
    }

    /**
     * 构造带有默认「线绳结 + 铁十字章吊坠」的标准模块化项链物品栈，供创造栏与全息球预览使用。
     */
    public static ItemStack createDefaultStack() {
        return createStack("string", "iron");
    }

    /**
     * 按指定绳结与十字章吊坠材质变体构造模块化项链物品栈。
     */
    public static ItemStack createStack(String knotsMaterial, String pendantMaterial) {
        ItemStack stack = new ItemStack(AoFRegistry.MODULAR_NECKLACE.get());
        IModularItem.putModuleInSlot(stack, necklaceKnots, "necklace/knots", "necklace/knots_material", "knots/" + knotsMaterial);
        IModularItem.putModuleInSlot(stack, necklacePendant, "necklace/cross_pendant", "necklace/cross_pendant_material", "cross_pendant/" + pendantMaterial);
        IModularItem.updateIdentifier(stack);
        return stack;
    }

    /**
     * 覆写默认物品实例，使全息球与指令获取的默认项链即装配基础绳结与十字章吊坠。
     */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        IModularItem.putModuleInSlot(stack, necklaceKnots, "necklace/knots", "necklace/knots_material", "knots/string");
        IModularItem.putModuleInSlot(stack, necklacePendant, "necklace/cross_pendant", "necklace/cross_pendant_material", "cross_pendant/iron");
        IModularItem.updateIdentifier(stack);
        return stack;
    }

    /**
     * 从物品堆的数据标签中解析并返回所有已安装的主次模块实例集合。
     */
    @Override
    public Collection<ItemModule> getAllModules(ItemStack stack) {
        CompoundTag stackTag = stack.getTag();
        if (stackTag != null) {
            return Stream.concat(Arrays.stream(getMajorModuleKeys(stack)), Arrays.stream(getMinorModuleKeys(stack)))
                    .map(stackTag::getString)
                    .map(ItemUpgradeRegistry.instance::getModule)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * 佩戴进 Curios 项链槽时立即清除身上已被免疫的残留状态效果。
     */
    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide) {
            CurioEffectImmunityHandler.cleanseActiveEffects(player);
        }
    }

    /**
     * 屏蔽原版装备槽位属性修饰符。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化项链读取模块原始属性。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getModuleAttributes(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化项链的普通效果属性合并，饰品属性统一走 Curios 官方 API。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getEffectAttributes(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化项链的原始 Tetra 属性汇总。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化项链的折叠属性汇总。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiersCollapsed(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化项链的缓存属性汇总。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiersCached(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽 Tetra 物品悬停扩展提示中的原版装备属性块。
     */
    @Override
    public Multimap<String, Component> getAttributesTooltip(ItemStack itemStack, Player player) {
        return ArrayListMultimap.create();
    }

    /**
     * 通过 Curios 官方饰品属性接口暴露自动饰品属性词条修饰符。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid, ItemStack stack) {
        return CurioAttributeEffectRegistry.collectCurioAttributeModifiers(this, stack, slotContext, uuid);
    }

    /**
     * 仅客户端调用，获取主模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMajorGuiOffsets(ItemStack itemStack) {
        return majorOffsets;
    }

    /**
     * 仅客户端调用，获取次模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMinorGuiOffsets(ItemStack itemStack) {
        return minorOffsets;
    }
}
