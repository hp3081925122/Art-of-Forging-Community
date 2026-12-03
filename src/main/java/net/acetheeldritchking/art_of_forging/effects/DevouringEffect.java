package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.devouring.PlayerDevouring;
import net.acetheeldritchking.art_of_forging.capabilities.devouring.PlayerDevouringProvider;
import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 吞噬效果处理器，持续手持带有该效果的模块化武器会累积吞噬层数并在达标后反噬玩家，攻击目标可重置层数并清除反噬。
 */
public class DevouringEffect {

    /**
     * 监听生物受伤事件，玩家使用带有吞噬效果的模块化武器攻击目标时重置吞噬计数并移除吞噬负面效果。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定吞噬效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取吞噬效果等级以判断是否生效
                int level = item.getEffectLevel(heldStack, devouringEffect);

                // 在服务端重置玩家吞噬计数并清除吞噬状态效果
                if (level > 0 && !attacker.level().isClientSide() && attacker instanceof Player player) {
                    player.getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).ifPresent
                            (PlayerDevouring::resetDevour);

                    player.removeEffect(PotionEffects.DEVOURING.get());
                }
            }
        }
    }

    /**
     * 监听玩家刻更新事件，每 5 秒检查一次主手武器并累积吞噬层数，满 30 层后对玩家施加吞噬反噬效果。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        ItemStack heldStack = event.player.getMainHandItem();

        // 每隔 100 游戏刻（5 秒）检查一次主手是否持有模块化武器
        if (event.player.tickCount % 100 == 0 && heldStack.getItem() instanceof ModularItem item) {
            // 获取吞噬效果等级（决定反噬状态倍率）
            int level = item.getEffectLevel(heldStack, devouringEffect);

            // 获取吞噬效果效率（决定反噬状态持续秒数）
            int eff = (int) item.getEffectEfficiency(heldStack, devouringEffect);

            if (level > 0 && !event.player.hasEffect(PotionEffects.DEVOURING.get()) && !event.player.level().isClientSide()) {
                // 服务端尚未处于吞噬状态时累积层数，达到 30 层后施加吞噬效果
                event.player.getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).ifPresent(devouring
                        -> {
                    devouring.addDevour(1);

                    if (devouring.getDevour() >= 30) {
                        event.player.addEffect(new MobEffectInstance(PotionEffects.DEVOURING.get(),
                                eff * 20, level, true, true, true));
                    }
                });
            } else if (heldStack.getItem() != item && event.player.hasEffect(PotionEffects.DEVOURING.get()) && !event.player.level().isClientSide()) {
                // 若主手物品不再匹配且玩家带有吞噬效果，则在服务端重置层数并移除该状态
                event.player.getCapability(PlayerDevouringProvider.PLAYER_DEVOURING).ifPresent
                        (PlayerDevouring::resetDevour);

                event.player.removeEffect(PotionEffects.DEVOURING.get());
            }
        }
    }

}
