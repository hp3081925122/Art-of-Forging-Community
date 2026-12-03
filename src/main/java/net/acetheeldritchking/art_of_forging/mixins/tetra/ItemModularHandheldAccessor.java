package net.acetheeldritchking.art_of_forging.mixins.tetra;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import se.mickelus.tetra.effect.ChargedAbilityEffect;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

/**
 * 访问并修改 Tetra 手持模块化物品的静态蓄力技能数组。
 */
@Mixin(value = ItemModularHandheld.class, remap = false)
public interface ItemModularHandheldAccessor {
    // 获取原版 Tetra 注册的蓄力技能数组
    @Accessor("abilities")
    static ChargedAbilityEffect[] getAbilities() {
        throw new UnsupportedOperationException();
    }

    // 覆写原版 Tetra 的静态蓄力技能数组以追加本模组技能
    @Mutable
    @Accessor("abilities")
    static void setAbilities(ChargedAbilityEffect[] abilities) {
        throw new UnsupportedOperationException();
    }
}
