package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.conquer.PlayerConquerProvider;
import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 征服效果处理器，击杀目标积累征服层数，攻击时施加虚弱并在满层时强化自身力量与致命创伤代价。
 */
public class ConqueringEffect {

    /**
     * 监听生物死亡事件，玩家使用带有征服效果的模块化武器击杀生物时在服务端增加 1 层征服计数。
     */
    @SubscribeEvent
    public void onLivingDeathEvent(LivingDeathEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 检查击杀者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定征服效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取征服效果等级以判断是否生效
                int level = item.getEffectLevel(heldStack, conqueringEffect);

                // 仅在服务端且击杀者为玩家时累加征服层数
                if (level > 0 && !attacker.level().isClientSide() && attacker instanceof Player player) {
                    player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer ->
                    {
                        conquer.addConquer(1);
                    });
                }
            }
        }
    }

    /**
     * 监听生物受伤事件，攻击时对受击目标施加虚弱，若玩家征服层数已满（5 层）则提升为虚弱二级。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定征服效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取征服效果等级以判断是否生效
                int level = item.getEffectLevel(heldStack, conqueringEffect);

                // 获取征服效果效率（决定虚弱持续秒数）
                int eff = (int) item.getEffectEfficiency(heldStack, conqueringEffect);

                if (level > 0) {
                    // 先对目标施加基础一级虚弱效果
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff * 20, 0,
                            true, true, true));

                    // 在服务端检查玩家征服层数，达到满层 5 层时施加二级虚弱
                    if (!attacker.level().isClientSide() && attacker instanceof Player player) {
                        player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer ->
                        {
                            if (conquer.getConquer() == 5) {
                                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff * 20, 1,
                                        true, true, true));
                            }
                        });
                    }
                }
            }
        }
    }

    /**
     * 监听玩家刻更新事件，手持带有征服效果的模块化武器时每秒刷新力量效果，满层时额外附带二级力量与致命创伤。
     */
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        ItemStack heldStack = player.getMainHandItem();

        // 每隔 20 游戏刻（1 秒）检查一次主手是否持有模块化武器
        if (player.tickCount % 20 == 0 && heldStack.getItem() instanceof ModularItem item) {
            // 获取征服效果等级（决定满层时致命创伤倍率）
            int level = item.getEffectLevel(heldStack, conqueringEffect);

            // 获取征服效果效率（决定力量效果持续秒数）
            int eff = (int) item.getEffectEfficiency(heldStack, conqueringEffect);

            // 仅在服务端且效果生效时为玩家刷新增益与满层状态
            if (level > 0 && !player.level().isClientSide()) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, eff * 20, 0,
                        true, true, true));

                // 征服层数达到 5 层时叠加致命创伤减益与二级力量增益
                player.getCapability(PlayerConquerProvider.PLAYER_CONQUER).ifPresent(conquer ->
                {
                    if (conquer.getConquer() == 5) {
                        player.addEffect(new MobEffectInstance(PotionEffects.MORTAL_WOUNDS.get(), 20, level,
                                false, false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, eff * 20, 1,
                                true, true, true));
                    }
                });
            }
        }
    }
}
