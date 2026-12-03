package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.mutil.util.CastOptional;
import se.mickelus.tetra.advancements.ImprovementCraftCriterion;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.schematic.CleanseSchematic;

import java.util.Arrays;
import java.util.Map;

/**
 * 拦截 Tetra 净化不稳定改进图纸的校验与应用逻辑，
 * 使创造模式玩家无需青金石即可直接净化不稳定词条。
 */
@Mixin(value = CleanseSchematic.class, remap = false)
public abstract class CleanseSchematicMixin {
    // 创造模式下无视青金石与经验需求
    @Inject(method = "canApplyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$bypassMaterialInCreative(
            Player player,
            ItemStack itemStack,
            ItemStack[] materials,
            String slot,
            Map<ToolAction, Integer> availableTools,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(true);
        }
    }

    // 创造模式下净化时不消耗青金石，并正常触发进度
    @Inject(method = "applyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$cleanseWithoutMaterialInCreative(
            ItemStack itemStack,
            ItemStack[] materials,
            boolean consumeMaterials,
            String slot,
            Player player,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!CreativeWorkbenchHelper.isCreative(player)) {
            return;
        }
        ItemStack upgradedStack = itemStack.copy();
        CastOptional.cast(itemStack.getItem(), IModularItem.class)
                .map(item -> item.getModuleFromSlot(itemStack, slot))
                .filter(module -> module instanceof ItemModuleMajor)
                .map(module -> (ItemModuleMajor) module)
                .ifPresent(module -> Arrays.stream(module.getImprovements(itemStack))
                        .filter(improvement -> improvement.aspects != null
                                && improvement.aspects.getLevel(CleanseSchematic.destabilizedAspect) > 0)
                        .forEach(improvement -> module.removeImprovement(upgradedStack, improvement.key)));

        if (consumeMaterials && player instanceof ServerPlayer serverPlayer) {
            CleanseSchematic self = (CleanseSchematic) (Object) this;
            ImprovementCraftCriterion.trigger(serverPlayer, itemStack, upgradedStack, self.getKey(), slot, null, -1, null, -1);
        }
        cir.setReturnValue(upgradedStack);
    }
}
