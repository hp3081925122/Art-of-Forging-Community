package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

/**
 * 在 Tetra 手持模块化物品类静态初始化完成后追加本模组的蓄力技能，
 * 并阻止创造模式玩家在工作台快捷动作中消耗工具耐久。
 */
@Mixin(value = ItemModularHandheld.class, remap = false)
public class ItemModularHandheldMixin {
    // 注入静态代码块末尾，向 abilities 数组注册自定义蓄力效果
    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void modifyStaticBlock(CallbackInfo info) {
        EffectGuiStats.setupAbilites();
    }

    // 创造模式下执行工作台快捷动作时避免扣减手持或背包工具耐久
    @Inject(method = "onActionConsume", at = @At("HEAD"), cancellable = true)
    private void artOfForging$skipActionToolConsumeInCreative(
            ItemStack itemStack,
            ItemStack targetStack,
            Player player,
            ToolAction tool,
            int toolLevel,
            boolean consumeResources,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (consumeResources && CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(((ItemModularHandheld) (Object) this).onActionConsume(
                    itemStack,
                    targetStack,
                    player,
                    tool,
                    toolLevel,
                    false
            ));
        }
    }
}
