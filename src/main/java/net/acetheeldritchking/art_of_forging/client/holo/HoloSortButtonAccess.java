package net.acetheeldritchking.art_of_forging.client.holo;

import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;

public interface HoloSortButtonAccess {
    void artOfForging$setSchematicContext(@Nullable UpgradeSchematic schematic, @Nullable String slot);
}
