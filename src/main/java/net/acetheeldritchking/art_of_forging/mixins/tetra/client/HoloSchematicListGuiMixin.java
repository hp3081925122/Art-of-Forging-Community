package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.impl.GuiHorizontalScrollable;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.schematic.HoloSchematicListGui;
import se.mickelus.tetra.module.SchematicRegistry;
import se.mickelus.tetra.module.schematic.ConfigSchematic;
import se.mickelus.tetra.module.schematic.CraftingContext;
import se.mickelus.tetra.module.schematic.PreviewVisibility;
import se.mickelus.tetra.module.schematic.SchematicDefinition;
import se.mickelus.tetra.module.schematic.SchematicType;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 在全息球槽位原理图列表中追加可安全预览的 improvement 原理图（排在常规部件之后），
 * 并为原理图列表容器包裹横向滚轮视图，防止条目超过 3 列（24 项）时溢出屏幕右侧。
 */
@Mixin(value = HoloSchematicListGui.class, remap = false)
public abstract class HoloSchematicListGuiMixin extends GuiElement {
    @Unique
    private static final int PAGE_LINES = 8;
    @Unique
    private static final int COLUMN_STRIDE = 106;
    @Unique
    private static final int ITEM_WIDTH = 103;
    @Unique
    private static final int CONTAINER_Y = 23;

    @Shadow
    boolean displayAllSchematics;

    @Shadow
    UpgradeSchematic[] availableSchematics;

    @Shadow
    UpgradeSchematic[] allSchematics;

    @Shadow
    @Final
    private GuiElement schematicContainer;

    @Unique
    private GuiHorizontalScrollable artOfForging$scrollContainer;

    protected HoloSchematicListGuiMixin(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    @Shadow
    private void updateSchematics() {
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void artOfForging$wrapWithHorizontalScroll(
            int x,
            int y,
            int width,
            int height,
            Consumer<UpgradeSchematic> onSchematicSelect,
            CallbackInfo ci) {
        HoloSchematicListGui owner = (HoloSchematicListGui) (Object) this;
        int scrollHeight = Math.max(120, height - CONTAINER_Y);

        this.elements.remove(this.schematicContainer);
        this.schematicContainer.setX(0);
        this.schematicContainer.setY(0);
        this.schematicContainer.setHeight(scrollHeight);

        this.artOfForging$scrollContainer = new GuiHorizontalScrollable(0, CONTAINER_Y, width, scrollHeight) {
            @Override
            public boolean onMouseScroll(double mouseX, double mouseY, double distance) {
                return owner.isVisible()
                        && owner.getOpacity() > 0.01f
                        && getOffsetMax() > 0
                        && super.onMouseScroll(mouseX, mouseY, distance);
            }
        }.setGlobal(true);
        this.artOfForging$scrollContainer.addChild(this.schematicContainer);
        this.addChild(this.artOfForging$scrollContainer);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void artOfForging$appendImprovementSchematics(IModularItem item, String slot, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || item == null || slot == null) {
            return;
        }

        ItemStack blankStack = HoloBlankPreviewHelper.withBlankModuleIfMissing(new ItemStack(item.getItem()), slot);
        CraftingContext blankContext = new CraftingContext(
                mc.player.level(),
                mc.player.getOnPos(),
                null,
                mc.player,
                blankStack,
                slot,
                new ResourceLocation[0]);

        List<UpgradeSchematic> availableImprovements = Arrays.stream(SchematicRegistry.getPreviewSchematics(blankContext, false))
                .filter(s -> !s.isHoning() && s.getType() == SchematicType.improvement)
                .filter(s -> HoloBlankPreviewHelper.hasSafePreviews(s, blankStack, slot))
                .sorted(Comparator.comparing(UpgradeSchematic::getName))
                .toList();

        List<UpgradeSchematic> allImprovements = SchematicRegistry.getAllSchematics().stream()
                .filter(s -> !s.isHoning() && s.getType() == SchematicType.improvement)
                .filter(s -> s.isRelevant(blankStack) && s.isApplicableForSlot(slot, blankStack))
                .filter(s -> artOfForging$canShowInAllList(s, blankContext))
                .filter(s -> HoloBlankPreviewHelper.hasSafePreviews(s, blankStack, slot))
                .sorted(Comparator.comparing(UpgradeSchematic::getName))
                .toList();

        int prevAvailable = this.availableSchematics == null ? 0 : this.availableSchematics.length;
        int prevAll = this.allSchematics == null ? 0 : this.allSchematics.length;

        this.availableSchematics = artOfForging$mergeSchematics(this.availableSchematics, availableImprovements);
        this.allSchematics = artOfForging$mergeSchematics(this.allSchematics, allImprovements);

        if (this.availableSchematics.length != prevAvailable || this.allSchematics.length != prevAll) {
            this.updateSchematics();
        }
    }

    @Inject(method = "updateSchematics", at = @At("TAIL"))
    private void artOfForging$refreshScrollBounds(CallbackInfo ci) {
        UpgradeSchematic[] active = this.displayAllSchematics ? this.allSchematics : this.availableSchematics;
        int count = active == null ? 0 : active.length;
        int cols = (count + PAGE_LINES - 1) / PAGE_LINES;
        int contentWidth = cols == 0 ? 0 : (cols - 1) * COLUMN_STRIDE + ITEM_WIDTH;
        this.schematicContainer.setWidth(contentWidth);
        if (this.artOfForging$scrollContainer != null) {
            this.artOfForging$scrollContainer.setOffset(0);
            this.artOfForging$scrollContainer.markDirty();
        }
    }

    @Unique
    private static boolean artOfForging$canShowInAllList(UpgradeSchematic schematic, CraftingContext context) {
        if (schematic.canPreview(context, true)) {
            return true;
        }
        // 在“显示全部原理图”模式下，也允许 preview=applicable 的特定模块改进被空白模块预览，仍尊重显式 never
        if (schematic instanceof ConfigSchematic configSchematic) {
            SchematicDefinition def = ((ConfigSchematicAccessor) configSchematic).artOfForging$getDefinition();
            return def != null && def.preview != PreviewVisibility.never;
        }
        return false;
    }

    @Unique
    private static UpgradeSchematic[] artOfForging$mergeSchematics(
            UpgradeSchematic[] base,
            List<UpgradeSchematic> extra) {
        Map<String, UpgradeSchematic> merged = new LinkedHashMap<>();
        if (base != null) {
            for (UpgradeSchematic schematic : base) {
                if (schematic != null) {
                    merged.putIfAbsent(schematic.getKey(), schematic);
                }
            }
        }
        for (UpgradeSchematic schematic : extra) {
            if (schematic != null) {
                merged.putIfAbsent(schematic.getKey(), schematic);
            }
        }
        return merged.values().toArray(new UpgradeSchematic[0]);
    }
}
