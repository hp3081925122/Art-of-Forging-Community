package net.acetheeldritchking.art_of_forging.events;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.event.ModularProjectileSpawnEvent;

/**
 * Tetra 武器攻击事件桥接分发器：
 * 1. 监听 Tetra ModularProjectileSpawnEvent，将发射时的模块远程武器快照绑定到弹射物上；
 * 2. 监听 Forge 原生 LivingAttack / LivingHurt / LivingDamage / LivingDeath / LivingDrops 事件，
 *    结合 TetraWeaponAttackContext 解析出实际攻击所用的 Tetra 武器，并转发为对应的 TetraWeaponAttackEvent 子事件。
 * 内置按阶段独立的线程重入保护，防止监听者内部追加伤害触发无限递归，同时允许合法的链式子攻击（如横扫、截云）。
 */
public class TetraWeaponAttackDispatcher {
    // 各阶段独立线程重入保护标记
    private static final ThreadLocal<Boolean> IN_ATTACK = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IN_HURT = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IN_DAMAGE = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IN_KILL = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> IN_DROPS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * 监听 Tetra 远程模块武器（如模块弓）生成箭矢事件，将发射武器快照绑定至箭矢实体。
     */
    @SubscribeEvent
    public void onModularProjectileSpawn(ModularProjectileSpawnEvent event) {
        AbstractArrow arrow = event.getProjectileEntity();
        ItemStack firingStack = event.getFiringStack();
        if (arrow != null && firingStack != null && !firingStack.isEmpty()) {
            TetraWeaponAttackContext.attachToProjectile(arrow, firingStack);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingAttack(LivingAttackEvent event) {
        if (Boolean.TRUE.equals(IN_ATTACK.get())) {
            return;
        }
        DamageSource source = event.getSource();
        Entity rawAttacker = source.getEntity();
        if (!(rawAttacker instanceof LivingEntity attacker)) {
            return;
        }
        TetraWeaponAttackContext.ResolvedWeapon resolved = TetraWeaponAttackContext.resolve(attacker, source);
        if (resolved == null) {
            return;
        }

        IN_ATTACK.set(Boolean.TRUE);
        try {
            TetraWeaponAttackEvent.Attack tetraEvent = new TetraWeaponAttackEvent.Attack(
                    attacker,
                    event.getEntity(),
                    resolved.weaponStack(),
                    resolved.modularItem(),
                    resolved.hand(),
                    source,
                    resolved.source(),
                    event.getAmount()
            );
            if (MinecraftForge.EVENT_BUS.post(tetraEvent)) {
                event.setCanceled(true);
            }
        } finally {
            IN_ATTACK.set(Boolean.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        if (Boolean.TRUE.equals(IN_HURT.get())) {
            return;
        }
        DamageSource source = event.getSource();
        Entity rawAttacker = source.getEntity();
        if (!(rawAttacker instanceof LivingEntity attacker)) {
            return;
        }
        TetraWeaponAttackContext.ResolvedWeapon resolved = TetraWeaponAttackContext.resolve(attacker, source);
        if (resolved == null) {
            return;
        }

        IN_HURT.set(Boolean.TRUE);
        try {
            TetraWeaponAttackEvent.Hurt tetraEvent = new TetraWeaponAttackEvent.Hurt(
                    attacker,
                    event.getEntity(),
                    resolved.weaponStack(),
                    resolved.modularItem(),
                    resolved.hand(),
                    source,
                    resolved.source(),
                    event.getAmount()
            );
            if (MinecraftForge.EVENT_BUS.post(tetraEvent)) {
                event.setCanceled(true);
            } else {
                event.setAmount(tetraEvent.getAmount());
            }
        } finally {
            IN_HURT.set(Boolean.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingDamage(LivingDamageEvent event) {
        if (Boolean.TRUE.equals(IN_DAMAGE.get())) {
            return;
        }
        DamageSource source = event.getSource();
        Entity rawAttacker = source.getEntity();
        if (!(rawAttacker instanceof LivingEntity attacker)) {
            return;
        }
        TetraWeaponAttackContext.ResolvedWeapon resolved = TetraWeaponAttackContext.resolve(attacker, source);
        if (resolved == null) {
            return;
        }

        IN_DAMAGE.set(Boolean.TRUE);
        try {
            TetraWeaponAttackEvent.Damage tetraEvent = new TetraWeaponAttackEvent.Damage(
                    attacker,
                    event.getEntity(),
                    resolved.weaponStack(),
                    resolved.modularItem(),
                    resolved.hand(),
                    source,
                    resolved.source(),
                    event.getAmount()
            );
            if (MinecraftForge.EVENT_BUS.post(tetraEvent)) {
                event.setCanceled(true);
            } else {
                event.setAmount(tetraEvent.getAmount());
            }
        } finally {
            IN_DAMAGE.set(Boolean.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingDeath(LivingDeathEvent event) {
        if (Boolean.TRUE.equals(IN_KILL.get())) {
            return;
        }
        DamageSource source = event.getSource();
        Entity rawAttacker = source.getEntity();
        if (!(rawAttacker instanceof LivingEntity attacker)) {
            return;
        }
        TetraWeaponAttackContext.ResolvedWeapon resolved = TetraWeaponAttackContext.resolve(attacker, source);
        if (resolved == null) {
            return;
        }

        IN_KILL.set(Boolean.TRUE);
        try {
            TetraWeaponAttackEvent.Kill tetraEvent = new TetraWeaponAttackEvent.Kill(
                    attacker,
                    event.getEntity(),
                    resolved.weaponStack(),
                    resolved.modularItem(),
                    resolved.hand(),
                    source,
                    resolved.source()
            );
            if (MinecraftForge.EVENT_BUS.post(tetraEvent)) {
                event.setCanceled(true);
            }
        } finally {
            IN_KILL.set(Boolean.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingDrops(LivingDropsEvent event) {
        if (Boolean.TRUE.equals(IN_DROPS.get())) {
            return;
        }
        DamageSource source = event.getSource();
        Entity rawAttacker = source.getEntity();
        if (!(rawAttacker instanceof LivingEntity attacker)) {
            return;
        }
        TetraWeaponAttackContext.ResolvedWeapon resolved = TetraWeaponAttackContext.resolve(attacker, source);
        if (resolved == null) {
            return;
        }

        IN_DROPS.set(Boolean.TRUE);
        try {
            TetraWeaponAttackEvent.Drops tetraEvent = new TetraWeaponAttackEvent.Drops(
                    attacker,
                    event.getEntity(),
                    resolved.weaponStack(),
                    resolved.modularItem(),
                    resolved.hand(),
                    source,
                    resolved.source(),
                    event.getDrops(),
                    event.getLootingLevel(),
                    event.isRecentlyHit()
            );
            if (MinecraftForge.EVENT_BUS.post(tetraEvent)) {
                event.setCanceled(true);
            }
        } finally {
            IN_DROPS.set(Boolean.FALSE);
        }
    }
}
