package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.potion.PotionEffects;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 唤魔尖牙效果处理器：攻击命中目标时为目标施加唤魔尖牙状态效果。
 */
public class EvokingMawEffect {
    /**
     * 监听 Tetra 武器伤害事件，在服务端对受击目标施加唤魔尖牙状态效果。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        int level = event.getEffectLevel(evokingMaw);
        int eff = (int) event.getEffectEfficiency(evokingMaw);

        if (level > 0 && !attacker.level().isClientSide()) {
            target.addEffect(new MobEffectInstance(
                    PotionEffects.EVOKING_MAW.get(), eff * 20, level, false, false, false));
        }
    }
}
