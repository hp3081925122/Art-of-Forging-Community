package net.acetheeldritchking.art_of_forging.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.blocks.scroll.ScrollData;
import se.mickelus.tetra.blocks.scroll.ScrollItem;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * JEI 可选联动插件（不写入 mods.toml，未安装 JEI 时不会被加载）：
 * 为 Tetra 卷轴（tetra:scroll_rolled）注册基于语义数据的子类型解释器，
 * 解决全部卷轴共用同一物品 ID 被 JEI 去重合并而无法搜索与查询配方的问题。
 */
@JeiPlugin
@ParametersAreNonnullByDefault
public class AoFJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_UID =
            new ResourceLocation(ArtOfForging.MOD_ID, "jei_plugin");
    private static final ResourceLocation TETRA_SCROLL_ID =
            new ResourceLocation("tetra", ScrollItem.identifier);

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        Item scrollItem = ScrollItem.instance != null
                ? ScrollItem.instance
                : ForgeRegistries.ITEMS.getValue(TETRA_SCROLL_ID);
        if (scrollItem == null) {
            return;
        }

        // 使用全版本 1.20.1 JEI 15.x 及 EMI/JEMI 兼容层均支持的 IIngredientSubtypeInterpreter
        registration.registerSubtypeInterpreter(
                VanillaTypes.ITEM_STACK,
                scrollItem,
                (stack, context) -> {
                    if (!stack.hasTag() || stack.getTagElement("BlockEntityTag") == null) {
                        return IIngredientSubtypeInterpreter.NONE;
                    }
                    ScrollData data = ScrollData.read(stack);
                    if (data.key == null || data.key.isEmpty() || "unknown".equals(data.key)) {
                        return IIngredientSubtypeInterpreter.NONE;
                    }
                    // 仅按语义标识区分卷轴，避免配方手写 NBT 与创造栏 Codec NBT 的无关字段差异导致查不到合成表
                    return data.key + "|" + data.schematics + "|" + data.craftingEffects;
                }
        );
    }
}
