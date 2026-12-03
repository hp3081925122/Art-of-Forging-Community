package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.gui.stats.getter.StatGetterAttributeAddition;

@Mixin(value = StatGetterAttributeAddition.class, remap = false)
public interface StatGetterAttributeAdditionAccessor {
    @Accessor("attribute")
    Attribute artOfForging$getAttribute();
}
