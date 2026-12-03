package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 击退效果处理器：攻击命中目标时根据效果参数执行正向击退或反向拉拽。
 */
public class KnockbackEffect {
    /**
     * 监听 Tetra 武器伤害结算事件，按效果强度与方向标志对受击目标施加位移击退。
     */
    @SubscribeEvent
    public void onTetraWeaponDamage(TetraWeaponAttackEvent.Damage event) {
        LivingEntity target = event.getTarget();
        LivingEntity attacker = event.getAttacker();

        // 击退强度
        float level = event.getEffectLevel(knockbackEffect);
        // 方向标志（取值为 1 时表示反向拉拽，其余情况为常规击退）
        int eff = (int) event.getEffectEfficiency(knockbackEffect);

        // 效果强度有效时施加击退，方向标志为 1 时反转击退方向
        if (level > 0) {
            // 获取受击目标与攻击者水平整点坐标
            int xTarget = (int) target.getX();
            int zTarget = (int) target.getZ();
            int xAttacker = (int) attacker.getX();
            int zAttacker = (int) attacker.getZ();

            // 计算并单位化正向击退与反向拉拽方向向量
            Vec3 vec3 = new Vec3(xAttacker, 0, zAttacker).subtract(xTarget, 0, zTarget).normalize();
            Vec3 vec3r = new Vec3(xTarget, 0, zTarget).subtract(xAttacker, 0, zAttacker).normalize();

            target.knockback(level,
                    eff == 1 ? vec3r.x : vec3.x,
                    eff == 1 ? vec3r.z : vec3.z);
        }
    }
}
