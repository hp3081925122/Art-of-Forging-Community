package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 决意效果处理器：玩家主手持模块化物品且生命值不高于阈值时，持续获得防御与攻击增益。
 */
public class ResolveEffect {
    /**
     * 监听玩家每游戏刻更新事件，检查生命值条件并触发决意增益状态。
     */
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        ItemStack heldStack = event.player.getMainHandItem();

        // 检查玩家主手物品是否为模块化物品并读取决意效果参数
        if (heldStack.getItem() instanceof ModularItem item) {
            // 药水状态持续秒数
            int level = item.getEffectLevel(heldStack, resolveEffect);

            // 触发效果所需的剩余生命值上限
            float eff = item.getEffectEfficiency(heldStack, resolveEffect);

            // 玩家当前生命值
            float health = event.player.getHealth();

            // 效果等级有效且玩家生命值不高于阈值时施加增益状态
            if (level > 0 && eff >= health) {
                applyEffects(level, event.player);
            }
        }
    }

    /**
     * 为使用者施加抗性提升与力量状态效果（持续秒数按每秒二十游戏刻换算）。
     */
    private void applyEffects(int duration, LivingEntity user) {
        user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration * 20,
                1, true, true, true));
        user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration * 20,
                1, true, true, true));
        user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration * 20,
                1, true, true, true));
    }
}
