package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttributeMultiply;

@Mixin(value = StatGetterAttributeMultiply.class, remap = false)
public interface StatGetterAttributeMultiplyAccessor {
    @Accessor("attribute")
    Attribute artOfForging$getAttribute();
}
