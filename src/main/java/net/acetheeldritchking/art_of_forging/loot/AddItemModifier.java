package net.acetheeldritchking.art_of_forging.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * 全局战利品修改器实现类，用于在条件满足时将指定附加战利品表的掉落内容合并到原始掉落列表中。
 */
public class AddItemModifier extends LootModifier {
    // ==================== 编解码器与配置字段 ====================
    /** 延迟记忆化的编解码器，用于从数据包配置解析触发条件与附加战利品表路径 */
    public static final Supplier<Codec<AddItemModifier>> CODEC = Suppliers.memoize(()
            -> RecordCodecBuilder.create(inst -> codecStart(inst).and(ResourceLocation.CODEC
            .fieldOf("loot_table").forGetter(m -> m.loot_table)).apply(inst, AddItemModifier::new)));
    /** 需要额外抽取并合并的战利品表资源路径 */
    private final ResourceLocation loot_table;

    /**
     * 构造战利品表追加修改器，传入生效条件数组与附加战利品表路径。
     */
    public AddItemModifier(LootItemCondition[] conditionsIn, ResourceLocation item) {
        super(conditionsIn);
        this.loot_table = item;
    }

    /**
     * 执行战利品修改逻辑，按当前战利品上下文抽取附加战利品表并追加到已有掉落列表。
     */
    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // 从战利品解析器中获取目标附加战利品表
        LootTable addedLootTable = context.getResolver().getLootTable(this.loot_table);
        // 抽取随机掉落物并通过堆叠拆分器回调逐项加入原掉落列表
        addedLootTable.getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), generatedLoot::add));

        return generatedLoot;
    }

    /**
     * 返回当前全局战利品修改器对应的编解码器实例。
     */
    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}