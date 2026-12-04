package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.blocks.workbench.WorkbenchTile;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.impl.dynamic.DynamicModularItem;
import se.mickelus.tetra.items.modular.impl.holo.ModularHolosphereItem;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HolosphereEntryData;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HolosphereEntryStore;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloMaterialApplicable;
import se.mickelus.tetra.module.schematic.SchematicRarity;
import se.mickelus.tetra.module.schematic.SchematicType;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 移除原版工作台适用材料提示中按原理图稀有度/类型硬编码拦截的“详细信息不可用”限制，
 * 改为按全息球条目与可安全生成的预览结果判定是否允许点击跳转。
 */
@Mixin(value = HoloMaterialApplicable.class, remap = false)
public abstract class HoloMaterialApplicableMixin {
    @Shadow
    private List<Component> tooltip;

    @Shadow
    private IModularItem item;

    @Shadow
    private ItemStack itemStack;

    @Shadow
    private String slot;

    @Shadow
    private UpgradeSchematic schematic;

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$unlockHolosphereShortcut(
            Level level,
            BlockPos pos,
            WorkbenchTile tile,
            ItemStack itemStack,
            String slot,
            UpgradeSchematic schematic,
            Player player,
            CallbackInfo ci) {
        if (schematic == null || itemStack == null || this.tooltip == null || this.tooltip.size() < 2) {
            return;
        }
        String[] materials = schematic.getApplicableMaterials();
        if (materials == null || materials.length == 0) {
            return;
        }
        boolean blockedByVanillaRule = (schematic.getType() != SchematicType.major
                && schematic.getType() != SchematicType.minor)
                || schematic.getRarity() != SchematicRarity.basic;
        if (!blockedByVanillaRule) {
            return;
        }
        if (!(itemStack.getItem() instanceof IModularItem modularItem)) {
            return;
        }

        HolosphereEntryData entry = artOfForging$findHolosphereEntry(modularItem, itemStack);
        if (entry == null) {
            return;
        }

        ItemStack rawBase = HoloBlankPreviewHelper.isImprovementLike(schematic)
                ? itemStack
                : entry.getDefaultStack();
        ItemStack previewStack = HoloBlankPreviewHelper.resolvePreviewBaseStack(rawBase, slot, schematic);
        if (!HoloBlankPreviewHelper.hasSafePreviews(schematic, previewStack, slot)) {
            return;
        }

        // 替换原版追加的两行禁用/不可用提示
        this.tooltip.remove(this.tooltip.size() - 1);
        this.tooltip.remove(this.tooltip.size() - 1);

        ItemStack holosphere = artOfForging$findHolosphereOrCreative(player, level, pos);
        if (holosphere.isEmpty()) {
            this.tooltip.add(Component.translatable("tetra.holo.craft.holosphere_shortcut_disabled"));
            this.tooltip.add(Component.translatable("tetra.holo.craft.holosphere_shortcut_missing")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        this.tooltip.add(Component.translatable("tetra.holo.craft.holosphere_shortcut"));
        this.item = modularItem;
        this.itemStack = itemStack;
        this.slot = slot;
        this.schematic = schematic;
    }

    /**
     * 原版「点击查看属性」要求背包或附近有全息球；创造模式玩家视为已持有全息球，直接放行。
     */
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lse/mickelus/tetra/items/modular/impl/holo/ModularHolosphereItem;findHolosphere(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack artOfForging$creativeHolosphere(Player player, Level level, BlockPos pos) {
        return artOfForging$findHolosphereOrCreative(player, level, pos);
    }

    @Unique
    private static ItemStack artOfForging$findHolosphereOrCreative(Player player, Level level, BlockPos pos) {
        ItemStack found = ModularHolosphereItem.findHolosphere(player, level, pos);
        if (found.isEmpty() && player != null && player.isCreative()) {
            return ModularHolosphereItem.getCreativeItemStack();
        }
        return found;
    }

    @Unique
    @Nullable
    private static HolosphereEntryData artOfForging$findHolosphereEntry(IModularItem item, ItemStack stack) {
        for (HolosphereEntryData entry : HolosphereEntryStore.instance.getEntries().values()) {
            if (entry != null && entry.item != null && entry.item.equals(item)
                    && (entry.archetype == null || entry.archetype.equals(DynamicModularItem.getArchetypeKey(stack)))) {
                return entry;
            }
        }
        return null;
    }
}
