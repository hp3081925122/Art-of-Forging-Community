package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Objects;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 唤雷者效果处理器：攻击命中目标时按概率在目标所在位置召唤多道闪电。
 */
public class StormCallerEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，在服务端按概率召唤与效果等级等量的闪电。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        // 每次触发召唤的闪电数量
        int level = event.getEffectLevel(stormCaller);
        // 效果触发的百分比概率
        float eff = event.getEffectEfficiency(stormCaller);

        // 仅在服务端、效果等级有效且随机概率命中时执行闪电召唤
        if (level > 0 && attacker.level() instanceof ServerLevel world
                && eff > (target.getRandom().nextFloat() * 100)) {
            ServerPlayer player = attacker instanceof ServerPlayer sp ? sp : null;
            BlockPos position = target.blockPosition();

            // 按效果等级循环在目标方块位置生成闪电实体并加入世界
            for (int i = 0; i < level; i++) {
                world.addFreshEntity(Objects.requireNonNull(EntityType.LIGHTNING_BOLT.spawn(world, null, player, position,
                        MobSpawnType.TRIGGERED, true, true)));
            }
        }
    }
}
