package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.util.CreativeConfigSchematicAccess;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.schematic.ConfigSchematic;
import se.mickelus.tetra.module.schematic.OutcomeDefinition;
import se.mickelus.tetra.module.schematic.SchematicDefinition;

import java.util.Optional;

/**
 * 拦截 Tetra 配置型图纸的材料显隐与打造应用逻辑：
 * 1. 创造模式下无视 materialRevealSlot（无需背包携带材料即可直接显示隐藏改进图纸）；
 * 2. 创造模式下支持空槽直接应用唯一产出的改进/模块，且放入样本材料时不消耗材料、不限制数量。
 */
@Mixin(value = ConfigSchematic.class, remap = false)
public abstract class ConfigSchematicMixin implements CreativeConfigSchematicAccess {
    @Shadow
    @Final
    private SchematicDefinition definition;

    @Shadow
    private Optional<OutcomeDefinition> getOutcomeFromMaterial(ItemStack materialStack, int slot) {
        throw new AssertionError();
    }

    @Shadow
    private void applyOutcome(OutcomeDefinition outcome, ItemStack upgradedStack, boolean consumeMaterials, String slot, Player player) {
        throw new AssertionError();
    }

    @Shadow
    private void triggerAdvancement(OutcomeDefinition outcome, Player player, ItemStack itemStack, ItemStack upgradedStack, String slot) {
        throw new AssertionError();
    }

    @Override
    public SchematicDefinition artOfForging$getSchematicDefinition() {
        return this.definition;
    }

    @Override
    public Optional<OutcomeDefinition> artOfForging$matchOutcomeFromMaterial(ItemStack materialStack, int slotIndex) {
        return this.getOutcomeFromMaterial(materialStack, slotIndex);
    }

    // 创造模式下无视“背包持有对应材料才显示图纸”的限制，仍保留其余前置模块/未重复改进条件
    @Redirect(
            method = "matchesRequirements",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/module/schematic/ConfigSchematic;hasAnyMaterial(Lnet/minecraft/world/entity/player/Player;)Z"
            )
    )
    private boolean artOfForging$revealMaterialGatedSchematicsInCreative(ConfigSchematic instance, Player player) {
        if (CreativeWorkbenchHelper.isCreative(player)) {
            return true;
        }
        return this.hasAnyMaterial(player);
    }

    @Shadow
    private boolean hasAnyMaterial(Player player) {
        throw new AssertionError();
    }

    // 创造模式下按创造规则解析各槽位产出（空槽自动选用唯一产出、样本材料不消耗不限数量）
    @Inject(method = "applyUpgrade", at = @At("HEAD"), cancellable = true)
    private void artOfForging$applyUpgradeInCreative(
            ItemStack itemStack,
            ItemStack[] materials,
            boolean consumeMaterials,
            String slot,
            Player player,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!CreativeWorkbenchHelper.isCreative(player) || this.definition.materialSlotCount <= 0) {
            return;
        }

        ItemStack upgradedStack = itemStack.copy();
        for (int i = 0; i < this.definition.materialSlotCount; i++) {
            Optional<OutcomeDefinition> outcomeOpt = CreativeWorkbenchHelper.resolveCreativeOutcomeForSlot(this, materials, i);
            if (outcomeOpt.isPresent()) {
                OutcomeDefinition outcome = outcomeOpt.get();
                this.applyOutcome(outcome, upgradedStack, consumeMaterials, slot, player);
                if (consumeMaterials) {
                    // 创造模式下不扣除材料槽中的物品，同时正常触发进度统计
                    this.triggerAdvancement(outcome, player, itemStack, upgradedStack, slot);
                }
            }
        }
        cir.setReturnValue(upgradedStack);
    }
}
