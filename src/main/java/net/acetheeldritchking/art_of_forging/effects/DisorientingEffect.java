package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 致晕效果处理器，攻击非亡灵生物时施加缓慢与虚弱，并对玩家附加反胃、对苦力怕附加防爆压制。
 */
public class DisorientingEffect {

    /**
     * 监听 Tetra 武器伤害事件，对非亡灵受击目标按实体类型施加对应的致晕减益效果。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        int level = event.getEffectLevel(disorientingEffect);
        int eff = (int) event.getEffectEfficiency(disorientingEffect);

        // 效果生效且目标不属于亡灵生物时施加对应状态效果
        if (level > 0 && !MobType.UNDEAD.equals(target.getMobType())) {
            if (target instanceof Player) {
                applyEffects(level, eff, target);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, eff * 20,
                        level, true, true, true));
            } else if (target instanceof Creeper creeper) {
                applyEffects(level, eff, creeper);
                creeper.addEffect(new MobEffectInstance(PotionEffects.DEFUSE_CREEPER.get(), eff * 100,
                        2, false, false, false));
            } else {
                applyEffects(level, eff, target);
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
