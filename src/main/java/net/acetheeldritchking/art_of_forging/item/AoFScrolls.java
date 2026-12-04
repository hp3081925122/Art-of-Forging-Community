package net.acetheeldritchking.art_of_forging.item;

import com.mojang.logging.LogUtils;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * 本模组全部 Tetra 原理图卷轴（与战利品表、合成配方中的卷轴数据一致），用于创造模式物品栏展示。
 * 卷轴数据写在 tetra:scroll_rolled 的 BlockEntityTag.data 中，格式与 tetra:scroll 战利品函数相同。
 */
public final class AoFScrolls {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation SCROLL_ITEM = new ResourceLocation("tetra", "scroll_rolled");

    // 每项为一卷卷轴的 SNBT 数据（key、details、intricate、material、ribbon、glyphs、schematics）
    private static final String[] SCROLL_DATA = {
            "{key:\"bow/stave/dreadnought_stave\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"f3b31f\",glyphs:[I;8,1,9,5],schematics:[\"tetra:bow/stave/dreadnought_stave\",\"tetra:bow/stave/dreadnought_cross_stave\"]}",
            "{key:\"bow/string/compound_string\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"19e588\",glyphs:[I;15,13,12,14],schematics:[\"tetra:bow/string/compound_string\",\"tetra:crossbow/string/compound_cross_string\"]}",
            "{key:\"double/whirlwind_greataxe/whirlwind_greataxe\",details:\"whirlwind_greataxe\",intricate:0b,material:1,ribbon:\"ebf4ff\",glyphs:[I;6,12,3,10],schematics:[\"tetra:double/whirlwind_greataxe/whirlwind_greataxe\"]}",
            "{key:\"single/head/halberd_head/halberd_head\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"444aff\",glyphs:[I;8,1,4,5],schematics:[\"tetra:single/head/halberd_head/halberd_head\"]}",
            "{key:\"single/head/heavy_mace/heavy_mace\",details:\"heavy_mace\",intricate:0b,material:2,ribbon:\"7a82c4\",glyphs:[I;6,15,4,8],schematics:[\"tetra:single/head/heavy_mace/heavy_mace\"]}",
            "{key:\"single/head/lance_head/lance_head\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"708090\",glyphs:[I;7,5,2,7],schematics:[\"tetra:single/head/lance_head/lance_head\"]}",
            "{key:\"single/head/mace_head/mace_head\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"560060\",glyphs:[I;9,3,6,2],schematics:[\"tetra:single/head/mace_head/mace_head\"]}",
            "{key:\"sword/crucible/architects_crucible_blade\",details:\"true_crucible\",intricate:1b,material:2,ribbon:\"ff0042\",glyphs:[I;8,7,9,2],schematics:[\"tetra:sword/crucible_blade\",\"tetra:sword/crucible/architects_crucible_blade\"]}",
            "{key:\"sword/katana/katana_blade\",details:\"art_of_forging\",intricate:0b,material:2,ribbon:\"dbff10\",glyphs:[I;5,10,13,2],schematics:[\"tetra:sword/katana/katana_blade\",\"tetra:sword/tsuba_guard\"]}",
            "{key:\"sword/katana/murasama_blade\",details:\"otherworldly\",intricate:0b,material:2,ribbon:\"c52323\",glyphs:[I;6,7,13,15],schematics:[\"tetra:sword/katana/murasama_blade\"]}",
            "{key:\"sword/key_guard\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"fae409\",glyphs:[I;0,1,9,4],schematics:[\"tetra:sword/key_guard\"]}",
            "{key:\"sword/thousand_cold_nights\",details:\"otherworldly\",intricate:1b,material:2,ribbon:\"5c7c80\",glyphs:[I;7,8,14,13],schematics:[\"tetra:sword/katana/murasama_blade\",\"tetra:sword/thousand_cold_nights\"]}",
            "{key:\"sword/tonal_blade\",details:\"art_of_forging\",intricate:0b,material:1,ribbon:\"daf7a6\",glyphs:[I;3,5,6,9],schematics:[\"tetra:sword/tonal_blade\"]}",
            "{key:\"tetra/crucible_blade\",details:\"art_of_forging\",intricate:0b,material:2,ribbon:\"ff1e00\",glyphs:[I;8,7,9,2],schematics:[\"tetra:sword/crucible_blade\"]}",
            "{key:\"tetra/flamberge_blade\",details:\"art_of_forging\",intricate:0b,material:2,ribbon:\"ff9612\",glyphs:[I;6,15,4,7],schematics:[\"tetra:sword/flamberge_blade\"]}",
            "{key:\"tetra/rending_scissor_complete\",details:\"otherworldly\",intricate:0b,material:2,ribbon:\"e32182\",glyphs:[I;1,15,2,13],schematics:[\"tetra:sword/scissor_blade_left\",\"tetra:sword/scissor_blade_right\",\"tetra:sword/rending_scissor_complete\"]}",
            "{key:\"utilize/hammer\",details:\"art_of_forging\",intricate:0b,material:2,ribbon:\"fa97e9\",glyphs:[I;1,15,12,8],schematics:[\"tetra:utilize/hammer\"]}",
            "{key:\"warforge/dreadnought_crossbow\",details:\"warforge_dreadnought_crossbow\",intricate:0b,material:2,ribbon:\"5b8fb3\",glyphs:[I;8,5,10,7],schematics:[\"tetra:warforge/dreadnought_crossbow\"]}",
            "{key:\"warforge/lance\",details:\"warforge_lance\",intricate:0b,material:2,ribbon:\"e09f3e\",glyphs:[I;7,10,5,11],schematics:[\"tetra:warforge/lance\"]}"
    };

    private AoFScrolls() {
    }

    public static List<ItemStack> createAll() {
        List<ItemStack> result = new ArrayList<>();
        Item scrollItem = ForgeRegistries.ITEMS.getValue(SCROLL_ITEM);
        if (scrollItem == null) {
            return result;
        }
        for (String data : SCROLL_DATA) {
            try {
                CompoundTag entry = TagParser.parseTag(data);
                ListTag list = new ListTag();
                list.add(entry);
                CompoundTag blockEntity = new CompoundTag();
                blockEntity.put("data", list);
                ItemStack stack = new ItemStack(scrollItem);
                stack.getOrCreateTag().put("BlockEntityTag", blockEntity);
                result.add(stack);
            } catch (CommandSyntaxException e) {
                LOGGER.error("Failed to parse scroll data: {}", data, e);
            }
        }
        return result;
    }
}
