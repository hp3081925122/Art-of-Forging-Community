package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import se.mickelus.tetra.items.modular.impl.crossbow.ModularCrossbowItemImpl;

/**
 * 暴露 Tetra 模块化弩的受保护发射方法，供「储矢」左键射出存箭时复用原版发射流程
 * （多重射击、穿透、速度、ModularLooseProjectilesEvent / ModularProjectileSpawnEvent、耐久与进度）。
 */
@Mixin(value = ModularCrossbowItemImpl.class, remap = false)
public interface ModularCrossbowItemImplInvoker {
    @Invoker("fireProjectiles")
    void artOfForging$fireProjectiles(ItemStack itemStack, Level world, LivingEntity entity);
}
