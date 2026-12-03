package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import java.util.Objects;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 唤雷者效果处理器：攻击命中目标时按概率在目标所在位置召唤多道闪电。
 */
public class StormCallerEffect {
    /**
     * 监听生物受到伤害事件，在服务端按概率召唤与效果等级等量的闪电。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity eAttacker = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (eAttacker instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取唤雷者效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 每次触发召唤的闪电数量
                int level = item.getEffectLevel(heldStack, stormCaller);
                // 效果触发的百分比概率
                float eff = item.getEffectEfficiency(heldStack, stormCaller);

                // 仅在服务端、效果等级有效且随机概率命中时执行闪电召唤
                if (level > 0 && !attacker.level().isClientSide()
                        && eff > (target.getRandom().nextFloat() * 100)) {
                    ServerLevel world = (ServerLevel) attacker.level();
                    ServerPlayer player = (ServerPlayer) attacker;
                    BlockPos position = target.blockPosition();

                    // 按效果等级循环在目标方块位置生成闪电实体并加入世界
                    for (int i = 0; i < level; i++) {
                        world.addFreshEntity(Objects.requireNonNull(EntityType.LIGHTNING_BOLT.spawn(world, null, player, position,
                                MobSpawnType.TRIGGERED, true, true)));
                    }
                }
            }
        }
    }
}
