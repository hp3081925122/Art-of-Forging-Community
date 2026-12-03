package net.acetheeldritchking.art_of_forging.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 蓝图卷轴数据辅助类，负责封装卷轴属性并将其序列化写入物品数据标签。
 */
@ParametersAreNonnullByDefault
public class ScrollHelper {
    // 卷轴数据的编解码器，定义各字段在序列化结构中的键名与读取逻辑
    private static final Codec<ScrollHelper> codec = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("key").forGetter(i -> i.key),
            Codec.STRING.optionalFieldOf("details").forGetter(i -> Optional.ofNullable(i.details)),
            Codec.BOOL.fieldOf("intricate").forGetter(i -> i.isIntricate),
            Codec.INT.fieldOf("material").forGetter(i -> i.material),
            CustomHexCodec.instance.fieldOf("ribbon").forGetter(i -> i.ribbon),
            Codec.INT.listOf().optionalFieldOf("glyphs", Collections.emptyList()).forGetter(i -> i.glyphs),
            ResourceLocation.CODEC.listOf().optionalFieldOf("schematics", Collections.emptyList()).forGetter(i -> i.schematics),
            ResourceLocation.CODEC.listOf().optionalFieldOf("effects", Collections.emptyList()).forGetter(i -> i.craftingEffects)
    ).apply(instance, ScrollHelper::new));

    // 卷轴基础元数据与外观配置字段（标识键、详情键、精巧标记、材质编号、丝带颜色、符文编号列表）
    public String key;
    public String details;
    public boolean isIntricate;
    public int material = 0;
    public int ribbon = 0xffffff;
    public List<Integer> glyphs = Collections.emptyList();

    // 卷轴解锁的蓝图与锻造效果资源定位列表
    public List<ResourceLocation> schematics = Collections.emptyList();
    public List<ResourceLocation> craftingEffects = Collections.emptyList();

    /**
     * 默认无参构造方法，将卷轴标识键初始化为未知占位值。
     */
    public ScrollHelper() {
        key = "unknown";
    }

    /**
     * 全参数构造方法，按传入配置初始化卷轴的元数据、外观及解锁列表。
     */
    public ScrollHelper(String name, Optional<String> details, boolean isIntricate, int material, int ribbon, List<Integer> glyphs, List<ResourceLocation> schematics, List<ResourceLocation> craftingEffects) {
        this.key = name;
        this.details = details.orElse(null);
        this.isIntricate = isIntricate;

        this.material = material;
        this.ribbon = ribbon;
        this.glyphs = glyphs;

        // 仅当蓝图列表非空时覆盖默认空集合
        if (!schematics.isEmpty()) {
            this.schematics = schematics;
        }

        // 仅当锻造效果列表非空时覆盖默认空集合
        if (!craftingEffects.isEmpty()) {
            this.craftingEffects = craftingEffects;
        }
    }

    /**
     * 将卷轴数据数组逐项编码为数据标签列表，并写入目标复合标签的列表字段。
     */
    public static CompoundTag write(ScrollHelper[] data, CompoundTag tag) {
        // 遍历所有卷轴对象执行编解码器编码，过滤出成功结果并汇总为标签列表
        ListTag list = Arrays.stream(data)
                .map(scroll -> ScrollHelper.codec.encodeStart(NbtOps.INSTANCE, scroll))
                .map(DataResult::result)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toCollection(ListTag::new));
        tag.put("data", list);
        return tag;
    }

    /**
     * 将当前卷轴数据编码并写入指定物品堆的方块实体标签中。
     */
    public void write(ItemStack itemStack) {
        itemStack.addTagElement("BlockEntityTag", ScrollHelper.write(new ScrollHelper[]{this}, new CompoundTag()));
    }
}
