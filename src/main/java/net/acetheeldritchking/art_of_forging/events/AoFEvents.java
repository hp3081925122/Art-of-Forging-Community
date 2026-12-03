package net.acetheeldritchking.art_of_forging.events;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.capabilities.carnage.PlayerCarnage;
import net.acetheeldritchking.art_of_forging.capabilities.carnage.PlayerCarnageProvider;
import net.acetheeldritchking.art_of_forging.capabilities.conquer.PlayerConquer;
import net.acetheeldritchking.art_of_forging.capabilities.conquer.PlayerConquerProvider;
import net.acetheeldritchking.art_of_forging.capabilities.devouring.PlayerDevouring;
import net.acetheeldritchking.art_of_forging.capabilities.devouring.PlayerDevouringProvider;
import net.acetheeldritchking.art_of_forging.capabilities.karma.PlayerKarma;
import net.acetheeldritchking.art_of_forging.capabilities.karma.PlayerKarmaProvider;
import net.acetheeldritchking.art_of_forging.capabilities.soulCharge.PlayerSoulCharge;
import net.acetheeldritchking.art_of_forging.capabilities.soulCharge.PlayerSoulChargeProvider;
import net.acetheeldritchking.art_of_forging.capabilities.subjugation.PlayerSubjugation;
import net.acetheeldritchking.art_of_forging.capabilities.subjugation.PlayerSubjugationProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;


/**
 * 模组能力事件订阅类，负责向玩家实体挂载自定义能力、处理死亡克隆复制以及注册能力类型。
 */
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID)
public class AoFEvents {

    /**
     * 实体附加能力事件回调，为尚未挂载自定义能力的玩家依次附加六种能力提供者。
     */
    @SubscribeEvent
    public static void onAttachCapabilitiesPlayer(AttachCapabilitiesEvent<Entity> event) {
        // 仅对玩家实体执行能力挂载检查
        if (event.getObject() instanceof Player) {
            // 若玩家尚未挂载吞噬诅咒能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "devouring"), new PlayerDevouringProvider());
            }

            // 若玩家尚未挂载杀戮叠层能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerCarnageProvider.PLAYER_CARNAGE).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "carnage"), new PlayerCarnageProvider());
            }

            // 若玩家尚未挂载灵魂充能能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerSoulChargeProvider.PLAYER_SOUL_CHARGE).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "soul_charge"), new PlayerSoulChargeProvider());
            }

            // 若玩家尚未挂载业力能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerKarmaProvider.PLAYER_KARMA).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "karma"), new PlayerKarmaProvider());
            }

            // 若玩家尚未挂载征服层数能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerConquerProvider.PLAYER_CONQUER).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "conquer"), new PlayerConquerProvider());
            }

            // 若玩家尚未挂载镇压连击能力，则附加对应提供者
            if (!event.getObject().getCapability(PlayerSubjugationProvider.PLAYER_SUBJUGATION).isPresent()) {
                event.addCapability(new ResourceLocation(ArtOfForging.MOD_ID, "subjugation"), new PlayerSubjugationProvider());
            }
        }
    }

    /**
     * 玩家克隆事件回调，在玩家死亡重生时同步吞噬诅咒能力数据。
     */
    @SubscribeEvent
    public static void onPlayerCloned(PlayerEvent.Clone event) {
        // 仅在死亡触发的玩家克隆流程中复制吞噬能力状态
        if (event.isWasDeath()) {
            // 读取原玩家实体的吞噬能力存储并执行数据复制回调
            event.getOriginal().getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).ifPresent(oldStore -> {
                event.getOriginal().getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).ifPresent(newStore -> {
                    newStore.copyFrom(oldStore);
                });
            });
        }
    }

    /**
     * 能力注册事件回调，向框架声明本模组定义的全部玩家能力数据类型。
     */
    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        // 注册吞噬诅咒能力
        event.register(PlayerDevouring.class);

        // 注册杀戮叠层能力
        event.register(PlayerCarnage.class);

        // 注册灵魂充能能力
        event.register(PlayerSoulCharge.class);

        // 注册业力能力
        event.register(PlayerKarma.class);

        // 注册征服层数能力
        event.register(PlayerConquer.class);

        // 注册镇压连击能力
        event.register(PlayerSubjugation.class);
    }

}
