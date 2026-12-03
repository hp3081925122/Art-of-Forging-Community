package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 凋零效果处理器：攻击命中尚未携带凋零状态的目标时，为其施加凋零状态效果。
 */
public class WitheringEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，为未处于凋零状态的受击目标施加凋零效果。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        // 凋零状态效果的放大倍率
        int level = event.getEffectLevel(decaying);
        // 凋零状态效果的持续秒数
        int efficiency = (int) event.getEffectEfficiency(decaying);

        // 效果等级有效且目标当前不具有凋零状态时，施加对应时长与等级的凋零效果
        if (level > 0 && !target.hasEffect(MobEffects.WITHER)) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, efficiency * 20,
                    level, true, true, true));
        }
    }
}
