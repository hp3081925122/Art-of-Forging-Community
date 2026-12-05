package net.acetheeldritchking.art_of_forging.client.holo;

import net.acetheeldritchking.art_of_forging.mixins.tetra.client.ItemModuleMajorAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.ConfigHandler;
import se.mickelus.tetra.data.DataManager;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.ModuleRegistry;
import se.mickelus.tetra.module.data.GlyphData;
import se.mickelus.tetra.module.data.ImprovementData;
import se.mickelus.tetra.module.data.VariantData;
import se.mickelus.tetra.module.schematic.OutcomePreview;
import se.mickelus.tetra.module.schematic.SchematicType;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 仅客户端使用的全息球空白主模块缓存与预览校验工具。
 * 不会写入 ModuleRegistry.moduleMap，避免污染创造物品栏、配方、战利品或真实物品数据。
 */
public final class HoloBlankPreviewHelper {
    public static final String BLANK_MODULE_PREFIX = "art_of_forging_blank_preview/";
    public static final String BLANK_VARIANT_KEY = "art_of_forging_blank_preview";

    private static final Map<String, ItemModuleMajor> MODULE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, String> SANITIZED_SLOT_MAP = new ConcurrentHashMap<>();

    private HoloBlankPreviewHelper() {
    }

    public static void clearCache() {
        MODULE_CACHE.clear();
        SANITIZED_SLOT_MAP.clear();
    }

    public static boolean isBlankModuleKey(@Nullable String path) {
        return path != null && path.startsWith(BLANK_MODULE_PREFIX) && path.length() > BLANK_MODULE_PREFIX.length();
    }

    @Nullable
    public static String extractSlotKey(@Nullable String path) {
        if (!isBlankModuleKey(path)) {
            return null;
        }
        String suffix = path.substring(BLANK_MODULE_PREFIX.length());
        return SANITIZED_SLOT_MAP.getOrDefault(suffix, suffix);
    }

    public static boolean isBlankModuleStack(@Nullable ItemStack stack, @Nullable String slot) {
        if (stack == null || stack.isEmpty() || slot == null || slot.isEmpty() || !stack.hasTag()) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && isBlankModuleKey(tag.getString(slot));
    }

    public static ItemModuleMajor getOrCreateBlankModule(String slotKey) {
        String sanitized = sanitizePath(slotKey);
        SANITIZED_SLOT_MAP.putIfAbsent(sanitized, slotKey);
        return MODULE_CACHE.computeIfAbsent(slotKey, key -> buildBlankModule(key, BLANK_MODULE_PREFIX + sanitized));
    }

    public static ItemStack withBlankModuleIfMissing(@Nullable ItemStack stack, @Nullable String slot) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stripIdentifier(stack.copy());
        if (slot == null || slot.isEmpty()) {
            return copy;
        }
        if (copy.getItem() instanceof IModularItem modularItem
                && !(modularItem.getModuleFromSlot(copy, slot) instanceof ItemModuleMajor)) {
            ItemModuleMajor blank = getOrCreateBlankModule(slot);
            blank.addModule(copy, BLANK_VARIANT_KEY, null);
        }
        return copy;
    }

    public static ItemStack resolvePreviewBaseStack(ItemStack stack, @Nullable String slot, @Nullable UpgradeSchematic schematic) {
        if (schematic != null && isImprovementLike(schematic)) {
            return withBlankModuleIfMissing(stack, slot);
        }
        return stack == null ? ItemStack.EMPTY : stripIdentifier(stack.copy());
    }

    /**
     * 清除预览副本上的固定 id 标记，确保 Tetra 按完整 NBT 区分不同预览项的缓存键。
     */
    public static ItemStack stripIdentifier(ItemStack copy) {
        CompoundTag tag = copy.getTag();
        if (tag != null && tag.contains("id")) {
            tag.remove("id");
        }
        return copy;
    }

    public static boolean isImprovementLike(UpgradeSchematic schematic) {
        SchematicType type = schematic.getType();
        return type != SchematicType.major && type != SchematicType.minor;
    }

    public static boolean hasSafePreviews(UpgradeSchematic schematic, ItemStack previewBaseStack, String slot) {
        OutcomePreview[] previews;
        try {
            previews = schematic.getPreviews(previewBaseStack, slot);
        } catch (RuntimeException ignored) {
            return false;
        }
        if (previews == null || previews.length == 0) {
            return false;
        }
        boolean allowEmptyMaterials = Boolean.TRUE.equals(ConfigHandler.development.get())
                || schematic.getNumMaterialSlots() == 0;
        int visibleCount = 0;
        for (OutcomePreview preview : previews) {
            if (preview == null || preview.materials == null) {
                return false;
            }
            if (!allowEmptyMaterials && preview.materials.length == 0) {
                continue;
            }
            if (preview.category == null
                    || preview.glyph == null
                    || preview.tools == null
                    || preview.itemStack == null
                    || preview.variantName == null) {
                return false;
            }
            visibleCount++;
        }
        return visibleCount > 0;
    }

    private static ItemModuleMajor buildBlankModule(String slotKey, String moduleKey) {
        Map<String, ImprovementData> merged = new LinkedHashMap<>();

        // 优先收集该槽位真实主模块上的改进定义，保证同键名改进在不同槽位保持各自数值
        if (ModuleRegistry.instance != null) {
            for (ItemModule module : ModuleRegistry.instance.getAllModules()) {
                if (module instanceof ItemModuleMajor major && slotKey.equals(major.getSlot())) {
                    addImprovements(merged, ((ItemModuleMajorAccessor) major).artOfForging$getImprovements());
                }
            }
        }

        // 兜底补充全局改进数据，兼容尚未绑定到特定模块的改进原理图
        if (DataManager.instance != null && DataManager.instance.improvementData != null) {
            Map<?, ImprovementData[]> allData = DataManager.instance.improvementData.getData();
            if (allData != null) {
                for (ImprovementData[] entries : allData.values()) {
                    addImprovements(merged, entries);
                }
            }
        }

        return new BlankPreviewMajorModule(slotKey, moduleKey, merged.values().toArray(new ImprovementData[0]));
    }

    private static void addImprovements(Map<String, ImprovementData> target, @Nullable ImprovementData[] entries) {
        if (entries == null) {
            return;
        }
        for (ImprovementData entry : entries) {
            if (entry != null && entry.key != null) {
                target.putIfAbsent(entry.key + "#" + entry.level, entry);
            }
        }
    }

    private static String sanitizePath(String slotKey) {
        String lower = slotKey.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '/' || c == '.' || c == '_' || c == '-') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }

    private static final class BlankPreviewMajorModule extends ItemModuleMajor {
        private BlankPreviewMajorModule(String slotKey, String moduleKey, ImprovementData[] improvements) {
            super(slotKey, moduleKey);
            VariantData blank = new VariantData();
            blank.key = BLANK_VARIANT_KEY;
            blank.category = "misc";
            blank.glyph = new GlyphData();
            this.variantData = new VariantData[]{blank};
            this.improvements = improvements;
        }
    }
}
