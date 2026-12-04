package net.acetheeldritchking.art_of_forging.client;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.BoltReserveEffect;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.BoltReserveFireC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 储矢客户端输入（照搬潮光之弩）：手持带储矢的模块化弩时，左键一律改为发射当前一发并取消近战挥击。
 * 按住左键对着方块时原版会每刻重复触发攻击事件，这里每次按下只发送一次请求。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, value = Dist.CLIENT)
public final class BoltReserveClientHandler {
    private static boolean attackHandled = false;

    private BoltReserveClientHandler() {
    }

    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || mc.screen != null || mc.player.isSpectator()
                || BoltReserveEffect.findBoltReserveHand(mc.player) == null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (!attackHandled) {
            attackHandled = true;
            AoFPackets.sendToServer(new BoltReserveFireC2SPacket());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (attackHandled && !mc.options.keyAttack.isDown()) {
            attackHandled = false;
        }
    }
}
