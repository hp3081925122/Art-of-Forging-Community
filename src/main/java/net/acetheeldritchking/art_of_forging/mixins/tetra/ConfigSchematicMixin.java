package net.acetheeldritchking.art_of_forging.mixins.tetra;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.util.CreativeConfigSchematicAccess;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.schematic.ConfigSchematic;
import se.mickelus.tetra.module.schematic.CraftingContext;
import se.mickelus.tetra.module.schematic.OutcomeDefinition;
import se.mickelus.tetra.module.schematic.SchematicDefinition;

import java.util.Optional;

/**
 * 拦截 Tetra 配置型图纸的打造应用逻辑：
 * 1. 严格保留模块/图纸的显示前置条件（含 materialRevealSlot 材料显隐、卷轴锁定、打磨与前置模块），创造模式不绕过；
 * 2. 创造模式下支持对已满足显示前置的图纸空槽直接应用唯一产出改进，且放入样本材料时不消耗材料、不限制数量。
 */
@Mixin(value = ConfigSchematic.class, remap = false)
public abstract class ConfigSchematicMixin implements CreativeConfigSchematicAccess {
    @Unique
    private static final Logger ART_OF_FORGING$LOGGER = LogUtils.getLogger();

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

    // 创造模式下不再绕过 materialRevealSlot 等显示前置条件，仅在开启调试日志时记录未满足前置的图纸
    @Inject(method = "matchesRequirements", at = @At("RETURN"))
    private void artOfForging$logCreativeSchematicRequirementCheck(
            CraftingContext context,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (ART_OF_FORGING$LOGGER.isDebugEnabled()
                && !cir.getReturnValueZ()
                && context != null
                && CreativeWorkbenchHelper.isCreative(context.player)
                && this.definition != null) {
            ART_OF_FORGING$LOGGER.debug(
                    "Creative workbench kept schematic hidden by prerequisite: key={}, materialRevealSlot={}, hone={}",
                    this.definition.key,
                    this.definition.materialRevealSlot,
                    this.definition.hone
            );
        }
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

    // 生成全息球预览前剥离基础物品堆上的固定 id，避免所有材质/改进预览共用同一缓存键导致工具等级与属性串值
    @ModifyVariable(method = "getPreviews", at = @At("HEAD"), argsOnly = true)
    private ItemStack artOfForging$stripIdentifierForPreviews(ItemStack itemStack) {
        if (itemStack != null && itemStack.hasTag()) {
            CompoundTag tag = itemStack.getTag();
            if (tag != null && tag.contains("id")) {
                ItemStack stripped = itemStack.copy();
                CompoundTag strippedTag = stripped.getTag();
                if (strippedTag != null) {
                    strippedTag.remove("id");
                }
                if (ART_OF_FORGING$LOGGER.isDebugEnabled()) {
                    ART_OF_FORGING$LOGGER.debug(
                            "Stripped fixed identifier from preview base stack: schematic={}, item={}",
                            this.definition != null ? this.definition.key : "unknown",
                            itemStack.getItem()
                    );
                }
                return stripped;
            }
        }
        return itemStack;
    }
}
