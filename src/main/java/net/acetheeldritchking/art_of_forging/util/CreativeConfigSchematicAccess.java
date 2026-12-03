package net.acetheeldritchking.art_of_forging.util;

import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.module.schematic.OutcomeDefinition;
import se.mickelus.tetra.module.schematic.SchematicDefinition;

import java.util.Optional;

/**
 * 通用桥接接口，供服务端与客户端安全访问 ConfigSchematic 的定义与材料匹配结果，
 * 避免公共逻辑引用客户端专属 Accessor。
 */
public interface CreativeConfigSchematicAccess {
    /**
     * 获取当前图纸的底层配置定义。
     */
    SchematicDefinition artOfForging$getSchematicDefinition();

    /**
     * 按指定材料槽索引匹配对应的产出定义。
     */
    Optional<OutcomeDefinition> artOfForging$matchOutcomeFromMaterial(ItemStack materialStack, int slotIndex);
}
