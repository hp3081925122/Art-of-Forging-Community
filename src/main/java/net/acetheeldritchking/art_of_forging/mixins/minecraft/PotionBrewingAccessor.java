package net.acetheeldritchking.art_of_forging.mixins.minecraft;

import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * 访问原版酿造台药水配方表（PotionBrewing.POTION_MIXES），
 * 用于在材料数据包加载阶段自动发现原版及模组注册的药水酿造原材料。
 */
@Mixin(PotionBrewing.class)
public interface PotionBrewingAccessor {
    @Accessor("POTION_MIXES")
    static List<PotionBrewing.Mix<Potion>> artOfForging$getPotionMixes() {
        throw new AssertionError();
    }
}
