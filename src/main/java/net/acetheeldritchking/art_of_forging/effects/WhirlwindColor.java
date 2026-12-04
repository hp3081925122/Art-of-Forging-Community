package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.model.AbstractTextureModelData;
import se.mickelus.tetra.module.model.IModuleModel;

/**
 * 旋风斩特效配色：读取携带「旋风斩」词条的模块所用材料的贴图染色（来自 Tetra 材料数据包的 tints.texture），
 * 换算为适合发光刀光与粒子的亮色。客户端与服务端通用。
 */
public final class WhirlwindColor {
    // 未能读取到材料染色时的回退颜色（纯白）
    public static final int FALLBACK_RGB = 0xFFFFFF;
    // 旋风巨斧只装在左头部，另一侧为右头部
    private static final String OPPOSITE_HEAD_SLOT = "double/head_right";
    private static final String OPPOSITE_AXE_MODULE = "double/basic_axe";

    private WhirlwindColor() {
    }

    /**
     * 读取旋风斩模块的材料染色（RGB，不含透明度）。
     */
    public static int getMaterialRgb(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return FALLBACK_RGB;
        }
        for (ItemModule module : modularItem.getAllModules(stack)) {
            if (module.getEffectLevel(stack, EffectGuiStats.whirlwindCleaveEffect) <= 0) {
                continue;
            }
            Integer rgb = getModuleTint(module, stack);
            if (rgb != null) {
                return rgb;
            }
        }
        return FALLBACK_RGB;
    }

    /**
     * 将材料染色换算为特效用颜色：保持色相，把最亮通道提到满亮度，再向白色混合一部分保证发光层清晰可见。
     */
    public static Vector3f toVfxColor(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        if (max < 0.02F) {
            return new Vector3f(1.0F, 1.0F, 1.0F);
        }
        float scale = 1.0F / max;
        float whiteMix = 0.18F;
        return new Vector3f(
                r * scale * (1.0F - whiteMix) + whiteMix,
                g * scale * (1.0F - whiteMix) + whiteMix,
                b * scale * (1.0F - whiteMix) + whiteMix);
    }

    public static Vector3f getVfxColor(ItemStack stack) {
        return toVfxColor(getMaterialRgb(stack));
    }

    /**
     * 另一侧头部为斧头（double/basic_axe）时，返回该斧头材料对应的特效颜色，用于内层小斩盘；否则返回 null。
     */
    @Nullable
    public static Vector3f getOppositeAxeVfxColor(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return null;
        }
        ItemModule other = modularItem.getModuleFromSlot(stack, OPPOSITE_HEAD_SLOT);
        if (other == null || !other.getKey().startsWith(OPPOSITE_AXE_MODULE)) {
            return null;
        }
        Integer rgb = getModuleTint(other, stack);
        return rgb != null ? toVfxColor(rgb) : null;
    }

    @Nullable
    private static Integer getModuleTint(ItemModule module, ItemStack stack) {
        IModuleModel[] models = module.getModels(stack);
        if (models == null) {
            return null;
        }
        for (IModuleModel model : models) {
            if (model instanceof AbstractTextureModelData data && data.getTint() != null) {
                return data.getTint().getRaw() & 0xFFFFFF;
            }
        }
        return null;
    }
}
