package net.acetheeldritchking.art_of_forging.mixins.tetra.client;

import net.acetheeldritchking.art_of_forging.client.AutoReagentClientHelper;
import net.acetheeldritchking.art_of_forging.data.BrewingReagentAutoGenerator;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.data.VariantData;

/**
 * 拦截 Tetra 模块变体名称与前缀本地化解析逻辑：
 * 当部件使用了自动生成的酿造反应核心（如 orb/reagent_auto_minecraft_sugar）且不存在静态语言键时，
 * 自动读取对应酿造原材料的实时本地化名称并拼接进模块名称模板（如“糖球珠组件”）。
 */
@Mixin(value = ItemModule.class, remap = false)
public abstract class ItemModuleMixin {
    @Shadow
    public abstract VariantData getVariantData(ItemStack itemStack);

    @Shadow
    public abstract String getUnlocalizedName();

    @Inject(method = "getName(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private static void artOfForging$resolveAutoReagentVariantName(
            String moduleKey,
            String variantKey,
            CallbackInfoReturnable<String> cir
    ) {
        if (moduleKey == null || variantKey == null) {
            return;
        }
        if (I18n.exists("tetra.variant." + variantKey)) {
            return;
        }

        String materialNameKey = "tetra.module." + moduleKey + ".material_name";
        if (!I18n.exists(materialNameKey)) {
            return;
        }

        int slashIndex = variantKey.indexOf('/');
        String variant = slashIndex >= 0 ? variantKey.substring(slashIndex + 1) : variantKey;
        if (!BrewingReagentAutoGenerator.isAutoReagentKey(variant)
                || I18n.exists("tetra.material." + variant + ".prefix")) {
            return;
        }

        String itemName = AutoReagentClientHelper.resolveMaterialDisplayName(variant);
        if (itemName != null && !itemName.isEmpty()) {
            cir.setReturnValue(I18n.get(materialNameKey, itemName));
        }
    }

    @Inject(method = "getItemPrefix(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void artOfForging$resolveAutoReagentItemPrefix(
            ItemStack itemStack,
            CallbackInfoReturnable<String> cir
    ) {
        VariantData data = this.getVariantData(itemStack);
        if (data == null || data.key == null) {
            return;
        }
        String key = data.key;
        if (I18n.exists("tetra.variant." + key + ".prefix")) {
            return;
        }

        String modulePrefixKey = "tetra.module." + this.getUnlocalizedName() + ".prefix";
        if (!I18n.exists(modulePrefixKey)) {
            return;
        }

        String probe = I18n.get(modulePrefixKey);
        if (!probe.startsWith("Format error:")) {
            return;
        }

        int slashIndex = key.indexOf('/');
        String variant = slashIndex >= 0 ? key.substring(slashIndex + 1) : key;
        if (!BrewingReagentAutoGenerator.isAutoReagentKey(variant)
                || I18n.exists("tetra.material." + variant + ".prefix")) {
            return;
        }

        String itemName = AutoReagentClientHelper.resolveMaterialDisplayName(variant);
        if (itemName != null && !itemName.isEmpty()) {
            cir.setReturnValue(I18n.get(modulePrefixKey, itemName));
        }
    }
}
