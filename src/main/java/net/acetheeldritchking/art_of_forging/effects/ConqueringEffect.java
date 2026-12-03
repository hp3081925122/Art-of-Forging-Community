package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.conquer.PlayerConquerProvider;
import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.IModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 征服效果处理器，击杀目标积累征服层数，攻击时施加虚弱并在满层时强化自身力量与致命创伤代价。
 */
public class ConqueringEffect {

    /**
     * 监听 Tetra 武器击杀事件，玩家使用带有征服效果的模块化武器击杀生物时在服务端增加 1 层征服计数。
     */
    @SubscribeEvent
    public void onTetraWeaponKill(TetraWeaponAttackEvent.Kill event) {
        LivingEntity attacker = event.getAttacker();
        // 获取实际击杀武器上的征服效果等级
        int level = event.getEffectLevel(conqueringEffect);

        // 仅在服务端且击杀者为玩家时累加征服层数
        if (level > 0 && !attacker.level().isClientSide() && attacker instanceof Player player) {
            player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer ->
                    conquer.addConquer(1));
        }
    }

    /**
     * 监听 Tetra 武器伤害结算事件，攻击时对受击目标施加虚弱，若玩家征服层数已满（5 层）则提升为虚弱二级。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity attacker = event.getAttacker();
        LivingEntity target = event.getTarget();

        // 获取实际攻击武器上的征服效果等级与效率（决定虚弱持续秒数）
        int level = event.getEffectLevel(conqueringEffect);
        int eff = (int) event.getEffectEfficiency(conqueringEffect);

        if (level > 0) {
            // 先对目标施加基础一级虚弱效果
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff * 20, 0,
                    true, true, true));

            // 在服务端检查玩家征服层数，达到满层 5 层时施加二级虚弱
            if (!attacker.level().isClientSide() && attacker instanceof Player player) {
                player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer -> {
                    if (conquer.getConquer() == 5) {
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff * 20, 1,
                                true, true, true));
                    }
                });
            }
        }
    }

    /**
     * 监听玩家刻更新事件，主手或副手持有带有征服效果的模块化武器时每秒刷新力量效果，满层时额外附带二级力量与致命创伤。
     */
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (player.tickCount % 20 != 0 || player.level().isClientSide()) {
            return;
        }

        // 同时兼容主手与副手，取征服等级较高的一侧生效
        ItemStack bestStack = ItemStack.EMPTY;
        IModularItem bestItem = null;
        int bestLevel = 0;
        for (ItemStack candidate : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (candidate.getItem() instanceof IModularItem modularItem && !modularItem.isBroken(candidate)) {
                int candidateLevel = modularItem.getEffectLevel(candidate, conqueringEffect);
                if (candidateLevel > bestLevel) {
                    bestLevel = candidateLevel;
                    bestStack = candidate;
                    bestItem = modularItem;
                }
            }
        }

        if (bestLevel > 0 && bestItem != null) {
            // 获取征服效果效率（决定力量效果持续秒数）
            int eff = (int) bestItem.getEffectEfficiency(bestStack, conqueringEffect);
            int finalLevel = bestLevel;

            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, eff * 20, 0,
                    true, true, true));

            // 征服层数达到 5 层时叠加致命创伤减益与二级力量增益
            player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer -> {
                if (conquer.getConquer() == 5) {
                    player.addEffect(new MobEffectInstance(PotionEffects.MORTAL_WOUNDS.get(), 20, finalLevel,
                            false, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, eff * 20, 1,
                            true, true, true));
                }
            });
        }
    }
}
