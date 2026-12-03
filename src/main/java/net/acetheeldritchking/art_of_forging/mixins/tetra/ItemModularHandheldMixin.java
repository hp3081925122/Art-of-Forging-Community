package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

/**
 * 在 Tetra 手持模块化物品类静态初始化完成后追加本模组的蓄力技能。
 */
@Mixin(value = ItemModularHandheld.class, remap = false)
public class ItemModularHandheldMixin {
    // 注入静态代码块末尾，向 abilities 数组注册自定义蓄力效果
    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void modifyStaticBlock(CallbackInfo info) {
        EffectGuiStats.setupAbilites();
    }
}
