package net.acetheeldritchking.art_of_forging.item.modular;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.acetheeldritchking.art_of_forging.effects.curio.CurioAttributeEffectRegistry;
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
 * 模块化遗物物品类，支持在工作台中改装外壳、内部核心与附件模块，并通过 Curios 官方 API 作为饰品佩戴生效。
 * 原版材料/模块自带的普通 attribute 不会在本饰品上生效或显示，
 * 所有饰品栏属性加成均由自动生成的饰品属性词条经由 Curios API 统一提供与渲染。
 */
public class ModularArtifact extends ModularItem implements ICurioItem {
    // 主次模块槽位键名常量
    public final static String artifactCasing = "artifact/casing";
    public final static String artifactInternal = "artifact/internal";
    public final static String artifactAttachment = "artifact/attachment";

    // 模块化遗物的注册标识符
    public static final String identifier = "modular_artifact";

    // 工作台界面中主模块与次模块槽位的渲染坐标偏移
    private static final GuiModuleOffsets majorOffsets = new GuiModuleOffsets(-13, -1, 3, 19);
    private static final GuiModuleOffsets minorOffsets = new GuiModuleOffsets(6, 1);

    // 物品注册表对象持有者静态实例
    @ObjectHolder(
            registryName = "item",
            value = "art_of_forging:modular_artifact"
    )
    public static ModularArtifact instance;

    /**
     * 构造模块化遗物实例，初始化物品属性与主次、必需模块槽位配置。
     */
    public ModularArtifact() {
        super(new Item.Properties().stacksTo(1).fireResistant());

        // 禁用该模块化遗物的打磨升级机制
        canHone = false;

        // 配置主模块、次模块及必需模块槽位列表
        majorModuleKeys = new String[]{artifactCasing, artifactInternal};
        minorModuleKeys = new String[]{artifactAttachment};

        requiredModules = new String[]{artifactCasing, artifactInternal};

        // 当前暂不注册该模块化遗物的模块拆卸蓝图
    }

    /**
     * 从物品堆的数据标签中解析并返回所有已安装的主模块与次模块实例集合。
     */
    @Override
    public Collection<ItemModule> getAllModules(ItemStack stack) {
        CompoundTag stackTag = stack.getTag();
        // 仅当物品存在数据标签时，合并主次槽位键并从升级注册表查询有效模块
        if (stackTag != null) {
            return Stream.concat(Arrays.stream(getMajorModuleKeys(stack)), Arrays.stream(getMinorModuleKeys(stack)))
                    .map(stackTag::getString)
                    .map(ItemUpgradeRegistry.instance::getModule)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }

        // 无数据标签时返回空集合
        return Collections.emptyList();
    }

    /**
     * 屏蔽原版装备槽位属性修饰符，确保材料自带 attribute 不会以手持/穿戴属性方式生效或显示。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化饰品读取模块原始属性，防止材料 attribute 参与饰品数值计算或显示。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getModuleAttributes(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化饰品的普通效果属性合并，饰品属性统一走 Curios 官方 API 通道。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getEffectAttributes(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化饰品的原始 Tetra 属性汇总，避免材料与联动自带 attribute 显示或生效。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化饰品的折叠属性汇总，保持与原始属性屏蔽策略一致。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiersCollapsed(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽模块化饰品的缓存属性汇总，避免工作台、全息球或外部查询读出材料 attribute。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiersCached(ItemStack itemStack) {
        return ImmutableMultimap.of();
    }

    /**
     * 屏蔽 Tetra 物品悬停扩展提示中的原版装备属性块，由 Curios 原生提示统一展示饰品栏加成。
     */
    @Override
    public Multimap<String, Component> getAttributesTooltip(ItemStack itemStack, Player player) {
        return ArrayListMultimap.create();
    }

    /**
     * 实现 Curios 官方饰品属性接口：将模块化饰品上的自动属性词条转换为 Curios 原生属性修饰符。
     * 由 Curios 自动负责佩戴生效、卸下移除、物品 Tooltip 渲染以及广播 CurioAttributeModifierEvent，
     * 从而天然兼容所有支持 Curios 的属性来源/面板类第三方模组。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid, ItemStack stack) {
        return CurioAttributeEffectRegistry.collectCurioAttributeModifiers(this, stack, slotContext, uuid);
    }

    /**
     * 仅客户端调用，获取主模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    public GuiModuleOffsets getMajorGuiOffsets(ItemStack itemStack) {
        return majorOffsets;
    }

    /**
     * 仅客户端调用，获取次模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    public GuiModuleOffsets getMinorGuiOffsets(ItemStack itemStack) {
        return minorOffsets;
    }
}
