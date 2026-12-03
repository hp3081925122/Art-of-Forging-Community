package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectLevel;

@Mixin(value = StatGetterEffectLevel.class, remap = false)
public interface StatGetterEffectLevelAccessor {
    @Accessor("effect")
    ItemEffect artOfForging$getEffect();
}
