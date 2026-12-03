package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 致晕效果处理器，攻击非亡灵生物时施加缓慢与虚弱，并对玩家附加反胃、对苦力怕附加防爆压制。
 */
public class DisorientingEffect {

    /**
     * 监听生物受伤事件，对非亡灵受击目标按实体类型施加对应的致晕减益效果。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定致晕效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取致晕效果等级（决定减益倍率）
                int level = item.getEffectLevel(heldStack, disorientingEffect);
                // 获取致晕效果效率（决定基础持续秒数）
                int eff = (int) item.getEffectEfficiency(heldStack, disorientingEffect);

                // 效果生效且目标不属于亡灵生物时施加对应状态效果
                if (level > 0 && !MobType.UNDEAD.equals(target.getMobType())) {
                    if (target instanceof Player) {
                        // 目标为玩家时额外附加反胃效果
                        applyEffects(level, eff, target);
                        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, eff * 20,
                                level, true, true, true));
                    } else if (target instanceof Creeper creeper) {
                        // 目标为苦力怕时附加 5 倍时长的拆除效果以有效阻止其自爆
                        applyEffects(level, eff, creeper);
                        creeper.addEffect(new MobEffectInstance(PotionEffects.DEFUSE_CREEPER.get(), eff * 100,
                                2, false, false, false));
                    } else {
                        // 其他非亡灵生物仅施加基础缓慢与虚弱效果
                        applyEffects(level, eff, target);
                    }
                }
            }
        }
    }

    /**
     * 为指定目标统一施加缓慢与虚弱状态效果。
     */
    private void applyEffects(int level, int duration, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration * 20,
                level, true, true, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration * 20,
                level, true, true, true));
    }
}
