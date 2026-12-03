package net.acetheeldritchking.art_of_forging.effects.curio;

import net.acetheeldritchking.art_of_forging.capabilities.karma.PlayerKarmaProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 饰品业力效果处理器，根据玩家击杀目标类型增减业力值，并按业力等级施加幸运或霉运效果。
 */
public class CurioKarmaEffect implements ICurioItem {

    /**
     * 监听生物死亡事件，玩家佩戴具备业力注能效果的饰品击杀怪物时增加业力，击杀非怪物时减少业力。
     */
    @SubscribeEvent
    public void onLivingDeathEvent(LivingDeathEvent event) {
        Entity entity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅在击杀者为玩家时处理业力变动
        if (entity instanceof Player player) {
            // 遍历玩家饰品栏中的所有模块化物品
            CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios
                    (itemStack -> itemStack.getItem() instanceof ModularItem).forEach(
                    slotResult -> {
                        slotResult.stack();

                        ItemStack itemStack = slotResult.stack();
                        ModularItem item = (ModularItem) itemStack.getItem();

                        // 获取业力注能效果等级以判断是否生效
                        int level = item.getEffectLevel(itemStack, karmaInfusedEffect);

                        // 仅在服务端且效果生效时更新玩家业力值
                        if (level > 0 && !player.level().isClientSide()) {
                            if (target instanceof Monster) {
                                // 击杀敌对怪物时增加 1 点业力
                                player.getCapability(PlayerKarmaProvider.PLAYER_KARMA).ifPresent(karma -> {
                                    karma.addKarma(1);
                                });
                            } else {
                                // 击杀非怪物生物时扣除 1 点业力
                                player.getCapability(PlayerKarmaProvider.PLAYER_KARMA).ifPresent(karma -> {
                                    karma.subKarma(1);
                                });
                            }
                        }
                    }
            ));
        }
    }

    /**
     * 监听玩家刻更新事件，每秒检查一次玩家当前业力值并赋予对应等级的幸运或霉运效果。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;

        // 遍历玩家饰品栏中的所有模块化物品
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios
                (itemStack -> itemStack.getItem() instanceof ModularItem).forEach(
                slotResult -> {
                    slotResult.stack();

                    // 每隔 20 游戏刻（1 秒）刷新一次业力对应的状态效果
                    if (event.player.tickCount % 20 == 0) {
                        ItemStack itemStack = slotResult.stack();
                        ModularItem item = (ModularItem) itemStack.getItem();

                        // 获取业力注能效果等级（决定状态效果持续秒数）
                        int level = item.getEffectLevel(itemStack, karmaInfusedEffect);

                        // 仅在服务端且效果生效时根据玩家业力能力施加增益或减益
                        if (level > 0 && !player.level().isClientSide()) {
                            player.getCapability(PlayerKarmaProvider.PLAYER_KARMA).ifPresent(karma -> {
                                // 按业力值（-5 至 5）映射对应等级的霉运、清除或幸运效果
                                switch (karma.getKarma()) {
                                    case -5 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, level * 20,
                                                4, true, true, true));
                                        break;
                                    }
                                    case -4 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, level * 20,
                                                3, true, true, true));
                                        break;
                                    }
                                    case -3 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, level * 20,
                                                2, true, true, true));
                                        break;
                                    }
                                    case -2 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, level * 20,
                                                1, true, true, true));
                                        break;
                                    }
                                    case -1 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, level * 20,
                                                0, true, true, true));
                                        break;
                                    }
                                    case 0 -> {
                                        player.removeEffect(MobEffects.UNLUCK);
                                        player.removeEffect(MobEffects.LUCK);
                                    }
                                    case 1 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.LUCK, level * 20,
                                                0, true, true, true));
                                        break;
                                    }
                                    case 2 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.LUCK, level * 20,
                                                1, true, true, true));
                                        break;
                                    }
                                    case 3 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.LUCK, level * 20,
                                                2, true, true, true));
                                        break;
                                    }
                                    case 4 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.LUCK, level * 20,
                                                3, true, true, true));
                                        break;
                                    }
                                    case 5 -> {
                                        player.addEffect(new MobEffectInstance(MobEffects.LUCK, level * 20,
                                                4, true, true, true));
                                        break;
                                    }
                                }
                            });
                        }
                    }
                }
        ));
    }

}
