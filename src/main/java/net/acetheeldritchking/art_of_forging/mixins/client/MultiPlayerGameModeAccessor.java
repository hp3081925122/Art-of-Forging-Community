package net.acetheeldritchking.art_of_forging.mixins.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 访问 MultiPlayerGameMode 的 ensureHasSentCarriedItem 方法，确保发送骑枪左键突刺包前已同步当前选定快捷栏。
 */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Invoker("ensureHasSentCarriedItem")
    void artOfForging$ensureHasSentCarriedItem();
}
