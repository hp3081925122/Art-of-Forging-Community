package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloBlankPreviewHelper;
import net.acetheeldritchking.art_of_forging.client.holo.HoloModuleExtractSorterHelper;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ModuleRegistry;
import se.mickelus.tetra.module.data.ModuleData;

import java.util.Map;

/**
 * 仅在客户端按需解析全息球改进预览专用的虚拟空白主模块，
 * 并在模块展开材料变体前快照三维度 extract 映射、在重载时清理缓存。
 */
@Mixin(value = ModuleRegistry.class, remap = false)
public abstract class ModuleRegistryMixin {
    @Inject(method = "setupModules", at = @At("HEAD"))
    private void artOfForging$resetExtractSnapshots(Map<ResourceLocation, ModuleData> data, CallbackInfo ci) {
        HoloModuleExtractSorterHelper.clearSnapshots();
    }

    @Inject(method = "setupModule", at = @At("HEAD"))
    private void artOfForging$snapshotModuleExtract(ResourceLocation identifier, ModuleData data, CallbackInfoReturnable<ItemModule> cir) {
        if (identifier != null) {
            HoloModuleExtractSorterHelper.recordModuleExtracts(identifier.getPath(), data);
        }
    }

    @Inject(method = "setupModules", at = @At("TAIL"))
    private void artOfForging$clearBlankPreviewCache(Map<ResourceLocation, ModuleData> data, CallbackInfo ci) {
        HoloBlankPreviewHelper.clearCache();
    }

    @Inject(method = "getModule", at = @At("HEAD"), cancellable = true)
    private void artOfForging$resolveBlankPreviewModule(ResourceLocation identifier, CallbackInfoReturnable<ItemModule> cir) {
        if (identifier != null
                && "tetra".equals(identifier.getNamespace())
                && HoloBlankPreviewHelper.isBlankModuleKey(identifier.getPath())) {
            String slotKey = HoloBlankPreviewHelper.extractSlotKey(identifier.getPath());
            if (slotKey != null && !slotKey.isEmpty()) {
                cir.setReturnValue(HoloBlankPreviewHelper.getOrCreateBlankModule(slotKey));
            }
        }
    }
}
