package net.acetheeldritchking.art_of_forging.effects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 击退效果处理器：攻击命中目标时根据效果参数执行正向击退或反向拉拽。
 */
public class KnockbackEffect {
    /**
     * 监听生物受到伤害事件，按效果强度与方向标志对受击目标施加位移击退。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物发起的攻击，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取击退效果参数
            if (heldStack.getItem() instanceof ModularItem item) {
                // 击退强度
                float level = item.getEffectLevel(heldStack, knockbackEffect);
                // 方向标志（取值为 1 时表示反向拉拽，其余情况为常规击退）
                int eff = (int) item.getEffectEfficiency(heldStack, knockbackEffect);

                // 获取受击目标水平整点坐标
                int xTarget = (int) target.getX();
                int zTarget = (int) target.getZ();
                // 获取攻击者水平整点坐标
                int xAttacker = (int) attacker.getX();
                int zAttacker = (int) attacker.getZ();

                // 计算并单位化正向击退与反向拉拽方向向量
                Vec3 vec3 = new Vec3(xAttacker, 0, zAttacker).subtract(xTarget, 0, zTarget).normalize();
                Vec3 vec3r = new Vec3(xTarget, 0, zTarget).subtract(xAttacker, 0, zAttacker).normalize();

                // 效果强度有效时施加击退，方向标志为 1 时反转击退方向
                if (level > 0) {
                    target.knockback(level,
                            eff == 1 ? vec3r.x : vec3.x,
                            eff == 1 ? vec3r.z : vec3.z);
                }
            }
        }
    }
}
