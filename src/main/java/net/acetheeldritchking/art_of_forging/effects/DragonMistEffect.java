package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 龙息迷雾效果处理器：攻击命中目标时按概率在目标位置生成龙息区域效果云。
 */
public class DragonMistEffect {
    /**
     * 监听生物受到伤害事件，触发龙息迷雾召唤逻辑。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取龙息迷雾效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 迷雾区域效果云的持续游戏刻数
                int level = item.getEffectLevel(heldStack, dragonMist);
                // 触发召唤迷雾的百分比概率
                float eff = item.getEffectEfficiency(heldStack, dragonMist);

                // 仅在服务端、效果等级有效且随机概率命中时生成龙息迷雾
                if (level > 0 && !attacker.level().isClientSide()
                        && eff > (target.getRandom().nextFloat() * 100)) {
                    ServerLevel world = (ServerLevel) attacker.level();

                    // 获取目标当前位置坐标
                    double posX = target.getX();
                    double posY = target.getY();
                    double posZ = target.getZ();

                    // 创建并配置带有龙息粒子与瞬间伤害的区域效果云
                    AreaEffectCloud aoeCloud = new AreaEffectCloud
                            (world, posX, posY, posZ);

                    aoeCloud.setOwner(attacker);
                    aoeCloud.setParticle(ParticleTypes.DRAGON_BREATH);
                    aoeCloud.setRadius(0.5F);
                    aoeCloud.setDuration(level);
                    aoeCloud.setRadiusPerTick((5.0F - aoeCloud.getRadius()) / (float) aoeCloud.getDuration());
                    aoeCloud.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 1));

                    // 将区域效果云加入世界
                    world.addFreshEntity(aoeCloud);
                }
            }
        }
    }
}
