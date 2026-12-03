package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 龙息迷雾效果处理器：攻击命中目标时按概率在目标位置生成龙息区域效果云。
 */
public class DragonMistEffect {
    /**
     * 监听 Tetra 武器伤害事件，触发龙息迷雾召唤逻辑。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        int level = event.getEffectLevel(dragonMist);
        float eff = event.getEffectEfficiency(dragonMist);

        // 仅在服务端、效果等级有效且随机概率命中时生成龙息迷雾
        if (level > 0 && !attacker.level().isClientSide()
                && eff > (target.getRandom().nextFloat() * 100)) {
            ServerLevel world = (ServerLevel) attacker.level();

            AreaEffectCloud aoeCloud = new AreaEffectCloud(world, target.getX(), target.getY(), target.getZ());
            aoeCloud.setOwner(attacker);
            aoeCloud.setParticle(ParticleTypes.DRAGON_BREATH);
            aoeCloud.setRadius(0.5F);
            aoeCloud.setDuration(level);
            aoeCloud.setRadiusPerTick((5.0F - aoeCloud.getRadius()) / (float) aoeCloud.getDuration());
            aoeCloud.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 1));

            world.addFreshEntity(aoeCloud);
        }
    }
}
