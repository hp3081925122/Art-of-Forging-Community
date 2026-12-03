package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.data.BrewingReagentAutoGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import se.mickelus.tetra.data.DataManager;
import se.mickelus.tetra.module.data.MaterialData;

import javax.annotation.Nullable;

/**
 * 自动生成的酿造反应核心客户端本地化名称解析工具。
 * 由于自动反应核心按已安装模组的酿造配方动态生成，无需为每个原材料预写静态语言键，
 * 而是直接读取对应 MaterialData 中绑定原材料的实时本地化物品名，天然兼容所有原版与模组语言包。
 */
@OnlyIn(Dist.CLIENT)
public final class AutoReagentClientHelper {
    // 私有构造方法，防止实例化工具类
    private AutoReagentClientHelper() {
    }

    /**
     * 从 MaterialData 实例中提取绑定原材料的客户端本地化名称；无法解析时返回 null。
     */
    @Nullable
    public static String resolveMaterialDisplayName(@Nullable MaterialData materialData) {
        if (materialData == null || !BrewingReagentAutoGenerator.isAutoReagentKey(materialData.key)) {
            return null;
        }
        if (materialData.material == null) {
            return null;
        }
        ItemStack[] stacks = materialData.material.getApplicableItemStacks();
        if (stacks == null || stacks.length == 0 || stacks[0] == null || stacks[0].isEmpty()) {
            return null;
        }
        return stacks[0].getHoverName().getString();
    }

    /**
     * 按自动反应核心材料键（如 reagent_auto_minecraft_sugar）从 Tetra MaterialStore 中反查对应原材料的本地化名称。
     */
    @Nullable
    public static String resolveMaterialDisplayName(@Nullable String materialKey) {
        if (!BrewingReagentAutoGenerator.isAutoReagentKey(materialKey) || DataManager.instance == null) {
            return null;
        }

        // 优先直接按标准路径 tetra:reagent/<key> 精准命中
        MaterialData direct = DataManager.instance.materialData.getData(
                new ResourceLocation("tetra", "reagent/" + materialKey)
        );
        String directName = resolveMaterialDisplayName(direct);
        if (directName != null && !directName.isEmpty()) {
            return directName;
        }

        // 兜底遍历已加载材料表，兼容非默认路径存放的同名自动反应核心
        for (MaterialData candidate : DataManager.instance.materialData.getData().values()) {
            if (candidate != null && materialKey.equals(candidate.key)) {
                return resolveMaterialDisplayName(candidate);
            }
        }
        return null;
    }
}
