package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectEfficiency;

@Mixin(value = StatGetterEffectEfficiency.class, remap = false)
public interface StatGetterEffectEfficiencyAccessor {
    @Accessor("effect")
    ItemEffect artOfForging$getEffect();
}
