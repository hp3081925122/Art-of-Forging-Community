package net.acetheeldritchking.art_of_forging.mixins.tetra;

import com.google.gson.JsonElement;
import net.acetheeldritchking.art_of_forging.data.BrewingReagentAutoGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.mutil.data.DataStore;
import se.mickelus.tetra.data.MaterialStore;

import java.util.Map;

/**
 * 拦截 mutil DataStore 数据包应用入口，在 Tetra MaterialStore 落地并同步原始数据前，
 * 自动扫描酿造台配方并将未手工定义的酿造原料注入为反应核心（reagent）材料。
 */
@Mixin(value = DataStore.class, remap = false)
public abstract class DataStoreMixin {
    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD")
    )
    private void artOfForging$injectAutoBrewingReagents(
            Map<ResourceLocation, JsonElement> splashList,
            ResourceManager resourceManager,
            ProfilerFiller profiler,
            CallbackInfo ci
    ) {
        if ((Object) this instanceof MaterialStore) {
            BrewingReagentAutoGenerator.injectBrewingReagents(splashList);
        }
    }
}
