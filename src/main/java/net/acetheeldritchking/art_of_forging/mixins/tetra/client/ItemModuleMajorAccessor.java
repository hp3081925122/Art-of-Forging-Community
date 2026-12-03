package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.ImprovementData;

@Mixin(value = ItemModuleMajor.class, remap = false)
public interface ItemModuleMajorAccessor {
    @Accessor("improvements")
    ImprovementData[] artOfForging$getImprovements();
}
