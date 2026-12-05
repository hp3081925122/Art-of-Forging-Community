package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.config.AoFConfig;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.blocks.forged.hammer.HammerBaseBlock;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.ImprovementData;

/**
 * 模块化锻造锤加工台打造附带效果处理器。
 * 负责在更换主模块时处理精密锻锤的旧改进继承，以及位面稳定器、易加工、震击室赋予的额外改进。
 */
final class ModularHammerCrafting {
    private ModularHammerCrafting() {
    }

    /**
     * 对使用模块化锻造锤打造后的目标物品施加全部生效的锻造锤强化效果。
     */
    static ItemStack apply(ItemStack hammer, ItemStack previous, ItemStack upgraded, String slot, boolean replacing) {
        if (!(hammer.getItem() instanceof ModularHammerItem hammerItem)
                || !(upgraded.getItem() instanceof IModularItem modular)
                || !(modular.getModuleFromSlot(upgraded, slot) instanceof ItemModuleMajor target)) {
            return upgraded;
        }
        ItemStack result = upgraded.copy();
        if (replacing) {
            // 精密锻锤：仅在替换模块时继承旧模块兼容且完整度允许的改进
            if (previous.getItem() instanceof IModularItem previousItem
                    && previousItem.getModuleFromSlot(previous, slot) instanceof ItemModuleMajor oldModule
                    && hammerItem.hasImprovement(hammer, ModularHammerItem.HEAD, "precision_hammer")) {
                result = preserveImprovements(previous, oldModule, result, target);
            }
            // 与 Tetra 原版锻造锤保持一致：仅在替换主模块时授予高质量、易加工与稳固改进，防止普通廉价改进反复白嫖
            upgradeIfHigher(result, target, HammerBaseBlock.qualityImprovementKey, hammerItem.countReinforcement(hammer, "planar_stabilizer"));
            upgradeIfHigher(result, target, "workable", hammerItem.countReinforcement(hammer, "hammer_workable"));
            upgradeIfHigher(result, target, ItemModuleMajor.settleImprovement, hammerItem.countReinforcement(hammer, "shockwave_chamber"));
            IModularItem.updateIdentifier(result);
        }
        return result;
    }

    /**
     * 逐项检查旧主模块的改进，若不在黑名单中、被新模块接受且完整度足够则保留至新模块。
     */
    private static ItemStack preserveImprovements(ItemStack previous, ItemModuleMajor source, ItemStack result, ItemModuleMajor target) {
        for (ImprovementData improvement : source.getImprovements(previous)) {
            String key = improvement.key;
            int level = source.getImprovementLevel(previous, key);
            if (AoFConfig.isHammerImprovementBlacklisted(key) || !target.acceptsImprovementLevel(key, level)
                    || target.getImprovementLevel(result, key) >= level) {
                continue;
            }
            ItemStack candidate = result.copy();
            target.addImprovement(candidate, key, level);
            IModularItem.updateIdentifier(candidate);
            if (IModularItem.getIntegrityGain(candidate) >= IModularItem.getIntegrityCost(candidate)) {
                result = candidate;
            }
        }
        return result;
    }

    /**
     * 当目标模块可接受且当前改进等级低于授予等级时，将指定改进提升到目标等级。
     */
    private static void upgradeIfHigher(ItemStack stack, ItemModuleMajor target, String key, int level) {
        if (level > 0 && target.acceptsImprovementLevel(key, level) && target.getImprovementLevel(stack, key) < level) {
            target.addImprovement(stack, key, level);
        }
    }
}
