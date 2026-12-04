package net.acetheeldritchking.art_of_forging.block.hammer;

import net.acetheeldritchking.art_of_forging.config.AoFConfig;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.blocks.forged.hammer.HammerBaseBlock;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.ImprovementData;

final class ModularHammerCrafting {
    private ModularHammerCrafting() {
    }

    static ItemStack apply(ItemStack hammer, ItemStack previous, ItemStack upgraded, String slot, boolean replacing) {
        if (!(hammer.getItem() instanceof ModularHammerItem hammerItem)
                || !(upgraded.getItem() instanceof IModularItem modular)
                || !(modular.getModuleFromSlot(upgraded, slot) instanceof ItemModuleMajor target)) {
            return upgraded;
        }
        ItemStack result = upgraded.copy();
        if (replacing && previous.getItem() instanceof IModularItem previousItem
                && previousItem.getModuleFromSlot(previous, slot) instanceof ItemModuleMajor oldModule
                && hammerItem.hasImprovement(hammer, ModularHammerItem.HEAD, "precision_hammer")) {
            result = preserveImprovements(previous, oldModule, result, target);
        }
        upgradeIfHigher(result, target, HammerBaseBlock.qualityImprovementKey, hammerItem.countReinforcement(hammer, "planar_stabilizer"));
        upgradeIfHigher(result, target, "workable", hammerItem.countReinforcement(hammer, "hammer_workable"));
        upgradeIfHigher(result, target, ItemModuleMajor.settleImprovement, hammerItem.countReinforcement(hammer, "shockwave_chamber"));
        IModularItem.updateIdentifier(result);
        return result;
    }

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

    private static void upgradeIfHigher(ItemStack stack, ItemModuleMajor target, String key, int level) {
        if (level > 0 && target.acceptsImprovementLevel(key, level) && target.getImprovementLevel(stack, key) < level) {
            target.addImprovement(stack, key, level);
        }
    }
}
