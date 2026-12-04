package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.event.ModularProjectileSpawnEvent;
import se.mickelus.tetra.items.modular.impl.bow.ModularBowItem;

/**
 * 忆念弓身蓄力体系：
 * 1. 贯虹（art_of_forging:piercing_draw）：箭矢伤害增加 等级x蓄力秒数²%，计入基础增伤乘区；
 *    蓄力秒数取松弦时实际拉弓刻数，最多计到这把弓的拉弓耗时。
 * 2. 回蓄（art_of_forging:echo_draw）：上次蓄力秒数的 等级% 额外计入本次贯虹蓄力，不受拉弓耗时上限限制。
 * 3. 稳蓄（art_of_forging:steady_draw）：箭矢击杀目标后，下一箭的贯虹蓄力不低于这一箭。
 * 蓄力在箭矢生成时结算并写入箭矢持久化数据，命中时只读箭矢数据，射出后切换武器不影响结算。
 */
public class PiercingDrawEffect {
    // 箭矢上的本次基础蓄力秒数（已含稳蓄保底，不含回蓄），供稳蓄记录
    private static final String ARROW_BASE_CHARGE = ArtOfForging.MOD_ID + ":piercing_draw_base";
    // 箭矢上的最终贯虹蓄力秒数（基础蓄力 + 回蓄）
    private static final String ARROW_TOTAL_CHARGE = ArtOfForging.MOD_ID + ":piercing_draw_total";

    // 射手身上保存的回蓄存量与稳蓄保底（秒）
    private static final String SHOOTER_ECHO = ArtOfForging.MOD_ID + ":echo_draw_stored";
    private static final String SHOOTER_STEADY = ArtOfForging.MOD_ID + ":steady_draw_minimum";

    // 同一刻射出的多支箭（多重射击等）共用同一次蓄力结算，避免回蓄与稳蓄被重复消耗
    private static final String SHOOTER_RELEASE_TICK = ArtOfForging.MOD_ID + ":piercing_draw_release_tick";
    private static final String SHOOTER_RELEASE_BASE = ArtOfForging.MOD_ID + ":piercing_draw_release_base";
    private static final String SHOOTER_RELEASE_TOTAL = ArtOfForging.MOD_ID + ":piercing_draw_release_total";

    /**
     * 箭矢生成时结算蓄力：此时 Tetra 弓仍处于使用状态，可直接读取实际拉弓刻数。
     */
    @SubscribeEvent
    public void onProjectileSpawn(ModularProjectileSpawnEvent event) {
        LivingEntity shooter = event.getShooter();
        AbstractArrow arrow = event.getProjectileEntity();
        ItemStack bow = event.getFiringStack();
        if (shooter == null || arrow == null || bow == null || bow.isEmpty() || shooter.level().isClientSide()) {
            return;
        }
        if (!(bow.getItem() instanceof ModularBowItem bowItem)) {
            return;
        }
        if (bowItem.getEffectLevel(bow, EffectGuiStats.piercingDrawEffect) <= 0) {
            return;
        }

        CompoundTag shooterData = shooter.getPersistentData();
        long gameTime = shooter.level().getGameTime();
        double baseCharge;
        double totalCharge;
        if (shooterData.contains(SHOOTER_RELEASE_TICK, Tag.TAG_LONG)
                && shooterData.getLong(SHOOTER_RELEASE_TICK) == gameTime) {
            baseCharge = shooterData.getDouble(SHOOTER_RELEASE_BASE);
            totalCharge = shooterData.getDouble(SHOOTER_RELEASE_TOTAL);
        } else {
            int drawTicks = shooter.isUsingItem() ? shooter.getTicksUsingItem() : 0;
            int drawDuration = Math.max(1, bowItem.getDrawDuration(shooter, bow));
            baseCharge = Math.min(drawTicks, drawDuration) / 20.0D;

            // 稳蓄保底：上一箭击杀留下的蓄力下限，使用一次后清除
            baseCharge = Math.max(baseCharge, shooterData.getDouble(SHOOTER_STEADY));
            shooterData.remove(SHOOTER_STEADY);

            // 回蓄：加入上次蓄力留下的存量，再按本次蓄力刷新存量
            int echoLevel = bowItem.getEffectLevel(bow, EffectGuiStats.echoDrawEffect);
            totalCharge = baseCharge;
            if (echoLevel > 0) {
                totalCharge += shooterData.getDouble(SHOOTER_ECHO);
                shooterData.putDouble(SHOOTER_ECHO, baseCharge * echoLevel / 100.0D);
            } else {
                shooterData.remove(SHOOTER_ECHO);
            }

            shooterData.putLong(SHOOTER_RELEASE_TICK, gameTime);
            shooterData.putDouble(SHOOTER_RELEASE_BASE, baseCharge);
            shooterData.putDouble(SHOOTER_RELEASE_TOTAL, totalCharge);
        }

        CompoundTag arrowData = arrow.getPersistentData();
        arrowData.putDouble(ARROW_BASE_CHARGE, baseCharge);
        arrowData.putDouble(ARROW_TOTAL_CHARGE, totalCharge);
    }

    /**
     * 箭矢命中：按 等级x蓄力秒数²% 计入基础增伤乘区。
     */
    @SubscribeEvent
    public void onHurt(TetraWeaponAttackEvent.Hurt event) {
        if (event.getAttackSource() != TetraWeaponAttackEvent.AttackSource.PROJECTILE) {
            return;
        }
        int level = event.getEffectLevel(EffectGuiStats.piercingDrawEffect);
        if (level <= 0) {
            return;
        }
        CompoundTag arrowData = getArrowData(event);
        if (arrowData == null || !arrowData.contains(ARROW_TOTAL_CHARGE, Tag.TAG_DOUBLE)) {
            return;
        }
        double charge = arrowData.getDouble(ARROW_TOTAL_CHARGE);
        if (charge <= 0.0D) {
            return;
        }
        event.addDamageMultiplier((float) (level * charge * charge / 100.0D));
    }

    /**
     * 箭矢击杀：带稳蓄时记录这一箭的基础蓄力，作为下一箭的蓄力下限。
     */
    @SubscribeEvent
    public void onKill(TetraWeaponAttackEvent.Kill event) {
        if (event.getAttackSource() != TetraWeaponAttackEvent.AttackSource.PROJECTILE) {
            return;
        }
        if (event.getEffectLevel(EffectGuiStats.steadyDrawEffect) <= 0) {
            return;
        }
        CompoundTag arrowData = getArrowData(event);
        LivingEntity attacker = event.getAttacker();
        if (arrowData == null || attacker == null || !arrowData.contains(ARROW_BASE_CHARGE, Tag.TAG_DOUBLE)) {
            return;
        }
        double charge = arrowData.getDouble(ARROW_BASE_CHARGE);
        if (charge > 0.0D) {
            attacker.getPersistentData().putDouble(SHOOTER_STEADY, charge);
        }
    }

    private static CompoundTag getArrowData(TetraWeaponAttackEvent event) {
        if (event.getDamageSource() == null) {
            return null;
        }
        Entity direct = event.getDamageSource().getDirectEntity();
        return direct instanceof AbstractArrow ? direct.getPersistentData() : null;
    }
}
