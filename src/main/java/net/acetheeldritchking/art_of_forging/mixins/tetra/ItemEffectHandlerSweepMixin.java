package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.effects.AdvancedSweepingEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.effect.ItemEffectHandler;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 拦截 Tetra 左键方块时的真实横扫触发路径（ItemEffectHandler.onLeftClickBlock）：
 * 当武器同时具备「高级横扫」与「真实横扫」时，允许在奔跑、空中与水下左键方块触发真实横扫。
 */
@Mixin(value = ItemEffectHandler.class, remap = false)
public class ItemEffectHandlerSweepMixin {
    @Unique
    private static final ThreadLocal<Deque<Boolean>> artOfForging$leftClickAdvancedSweep =
            ThreadLocal.withInitial(ArrayDeque::new);

    @Inject(
            method = "lambda$onLeftClickBlock$35(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            remap = false
    )
    private static void artOfForging$enterLeftClickBlock(PlayerInteractEvent.LeftClickBlock event, ItemStack itemStack, CallbackInfo ci) {
        artOfForging$leftClickAdvancedSweep.get().push(AdvancedSweepingEffect.hasAdvancedSweeping(itemStack));
    }

    @Inject(
            method = "lambda$onLeftClickBlock$35(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"),
            remap = false
    )
    private static void artOfForging$exitLeftClickBlock(PlayerInteractEvent.LeftClickBlock event, ItemStack itemStack, CallbackInfo ci) {
        Deque<Boolean> deque = artOfForging$leftClickAdvancedSweep.get();
        if (!deque.isEmpty()) {
            deque.pop();
        }
    }

    @Unique
    private static boolean artOfForging$isLeftClickAdvancedSweep() {
        Deque<Boolean> deque = artOfForging$leftClickAdvancedSweep.get();
        return !deque.isEmpty() && Boolean.TRUE.equals(deque.peek());
    }

    @Redirect(
            method = "lambda$onLeftClickBlock$35(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;onGround()Z",
                    remap = true
            ),
            remap = false
    )
    private static boolean artOfForging$bypassLeftClickBlockOnGround(Player player) {
        return player.onGround() || artOfForging$isLeftClickAdvancedSweep();
    }

    @Redirect(
            method = "lambda$onLeftClickBlock$35(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z",
                    remap = true
            ),
            remap = false
    )
    private static boolean artOfForging$bypassLeftClickBlockSprinting(Player player) {
        return !artOfForging$isLeftClickAdvancedSweep() && player.isSprinting();
    }
}
