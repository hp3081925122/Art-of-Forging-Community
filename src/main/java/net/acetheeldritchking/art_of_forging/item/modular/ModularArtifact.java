package net.acetheeldritchking.art_of_forging.item.modular;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ObjectHolder;
import se.mickelus.tetra.gui.GuiModuleOffsets;
import se.mickelus.tetra.items.modular.ModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemUpgradeRegistry;
import se.mickelus.tetra.module.schematic.RemoveSchematic;
import top.theillusivec4.curios.api.type.capability.ICurio;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 模块化遗物物品类，支持在工作台中改装外壳、内部核心与附件模块，并可作为饰品佩戴。
 */
public class ModularArtifact extends ModularItem implements ICurio {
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

    /**
     * 实现饰品接口的物品堆获取方法，当前默认返回空值。
     */
    @Override
    public ItemStack getStack() {
        return null;
    }
}
