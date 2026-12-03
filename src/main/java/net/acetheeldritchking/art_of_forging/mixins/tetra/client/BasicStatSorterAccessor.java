package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.gui.stats.getter.IStatGetter;
import se.mickelus.tetra.gui.stats.sorting.BasicStatSorter;

@Mixin(value = BasicStatSorter.class, remap = false)
public interface BasicStatSorterAccessor {
    @Accessor("getter")
    IStatGetter artOfForging$getGetter();

    @Accessor("name")
    String artOfForging$getNameKey();
}
