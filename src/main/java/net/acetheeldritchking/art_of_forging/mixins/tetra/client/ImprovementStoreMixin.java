package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.holo.HoloModuleExtractSorterHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.data.ImprovementStore;
import se.mickelus.tetra.module.data.ImprovementData;
import se.mickelus.tetra.module.data.MaterialImprovementData;

import java.util.stream.Stream;

/**
 * 在 Tetra 改进数据展开材料变体前，快照所有基于硬度、密度、韧性三围的 extract 映射，
 * 供全息球排序弹窗在查看改进原理图时自动补全、置顶并变色高亮对应排序项。
 */
@Mixin(value = ImprovementStore.class, remap = false)
public abstract class ImprovementStoreMixin {
    @Inject(method = "processData()V", at = @At("HEAD"))
    private void artOfForging$resetImprovementSnapshots(CallbackInfo ci) {
        HoloModuleExtractSorterHelper.clearImprovementSnapshots();
    }

    @Inject(method = "expandMaterialImprovement", at = @At("HEAD"))
    private void artOfForging$snapshotMaterialImprovementExtract(
            MaterialImprovementData data,
            CallbackInfoReturnable<Stream<ImprovementData>> cir) {
        HoloModuleExtractSorterHelper.recordImprovementExtract(data);
    }
}
