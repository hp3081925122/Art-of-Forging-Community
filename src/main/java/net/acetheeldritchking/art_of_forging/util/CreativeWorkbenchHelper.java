package net.acetheeldritchking.art_of_forging.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.data.ItemProperties;
import se.mickelus.tetra.module.schematic.CleanseSchematic;
import se.mickelus.tetra.module.schematic.ConfigSchematic;
import se.mickelus.tetra.module.schematic.OutcomeDefinition;
import se.mickelus.tetra.module.schematic.RepairSchematic;
import se.mickelus.tetra.module.schematic.SchematicDefinition;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 创造模式 Tetra 工作台免除工具、经验、完整度与改造材料限制的通用辅助工具类。
 * 仅依赖服务端与客户端共有类型，确保在专用服务端环境下安全加载。
 */
public final class CreativeWorkbenchHelper {
    private CreativeWorkbenchHelper() {
    }

    /**
     * 判断指定玩家当前是否处于创造模式。
     */
    public static boolean isCreative(@Nullable Player player) {
        return player != null && player.isCreative();
    }

    /**
     * 判断指定模块化物品当前是否处于完整度不足（消耗大于上限）状态。
     */
    public static boolean hasIntegrityDeficit(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        ItemProperties properties = modularItem.getProperties(stack);
        return properties != null && properties.integrity < properties.integrityUsage;
    }

    /**
     * 创造模式下的改造材料校验：
     * 1. 无材料槽图纸、修复图纸、净化图纸直接放行；
     * 2. 对配置型图纸（含改进、打磨、唯一模块等）：
     *    - 若玩家在材料槽放入了合法材料，无视所需数量直接放行；
     *    - 若材料槽为空且该槽位存在唯一确定的产出结果（如各类 improvement 改进），无需材料直接放行；
     *    - 若材料槽为空但存在多种不同材质变体（如金属/木材主模块），需放入 1 个目标材质样本以确定目标材质。
     */
    public static boolean isMaterialsValidInCreative(
            UpgradeSchematic schematic,
            ItemStack itemStack,
            String slot,
            @Nullable ItemStack[] materials
    ) {
        if (schematic == null) {
            return false;
        }
        if (schematic.getNumMaterialSlots() == 0
                || schematic instanceof RepairSchematic
                || schematic instanceof CleanseSchematic) {
            return true;
        }
        if (schematic instanceof ConfigSchematic && schematic instanceof CreativeConfigSchematicAccess access) {
            SchematicDefinition def = access.artOfForging$getSchematicDefinition();
            if (def == null || def.materialSlotCount <= 0) {
                return true;
            }
            for (int i = 0; i < def.materialSlotCount; i++) {
                if (resolveCreativeOutcomeForSlot(access, materials, i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }
        return schematic.isMaterialsValid(itemStack, slot, materials);
    }

    /**
     * 为创造模式解析配置型图纸在指定材料槽的最终产出定义：
     * 优先匹配槽位内已有材料（不限制数量）；若槽位为空，则仅当该槽位产出唯一明确时自动选用该产出。
     */
    public static Optional<OutcomeDefinition> resolveCreativeOutcomeForSlot(
            CreativeConfigSchematicAccess access,
            @Nullable ItemStack[] materials,
            int slotIndex
    ) {
        ItemStack stack = (materials != null && slotIndex >= 0 && slotIndex < materials.length && materials[slotIndex] != null)
                ? materials[slotIndex]
                : ItemStack.EMPTY;

        if (!stack.isEmpty()) {
            return access.artOfForging$matchOutcomeFromMaterial(stack, slotIndex);
        }

        SchematicDefinition def = access.artOfForging$getSchematicDefinition();
        if (def == null || def.outcomes == null || def.outcomes.length == 0) {
            return Optional.empty();
        }
        return findUnambiguousOutcome(def, slotIndex);
    }

    /**
     * 在给定材料槽中查找唯一明确的产出定义：
     * 若该槽位仅存在单个产出，或所有产出指向完全一致的模块/变体/改进集合，则返回该产出；否则返回空。
     */
    private static Optional<OutcomeDefinition> findUnambiguousOutcome(SchematicDefinition def, int slotIndex) {
        List<OutcomeDefinition> visible = new ArrayList<>();
        List<OutcomeDefinition> allForSlot = new ArrayList<>();
        for (OutcomeDefinition outcome : def.outcomes) {
            if (outcome != null && outcome.materialSlot == slotIndex) {
                allForSlot.add(outcome);
                if (!outcome.hidden) {
                    visible.add(outcome);
                }
            }
        }
        List<OutcomeDefinition> candidates = visible.isEmpty() ? allForSlot : visible;
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        OutcomeDefinition first = candidates.get(0);
        if (candidates.size() == 1) {
            return Optional.of(first);
        }

        // 若多个不同材料映射到完全相同的模块/变体与改进效果（无歧义），也允许空槽直接应用
        for (int i = 1; i < candidates.size(); i++) {
            OutcomeDefinition other = candidates.get(i);
            if (!Objects.equals(first.moduleKey, other.moduleKey)
                    || !Objects.equals(first.moduleVariant, other.moduleVariant)
                    || !Objects.equals(first.improvements, other.improvements)) {
                return Optional.empty();
            }
        }
        return Optional.of(first);
    }
}
