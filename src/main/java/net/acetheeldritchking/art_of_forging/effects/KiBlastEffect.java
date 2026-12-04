package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.KiBlastS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * 元气弹（art_of_forging:ki_blast，拳套指关节打磨子词条）：
 * 每次拳风连击出拳时，从拳头位置沿视线射出一道元气弹，命中第一个敌人造成「出拳手攻击力 × 等级%」伤害。
 * 服务端只做轻量弹道与命中判定；外观由 KiBlastRenderer 用自绘贴图渲染，通过 KiBlastS2CPacket 同步。
 */
public class KiBlastEffect {
    /** 每刻飞行距离（格） */
    private static final double SPEED = 1.5D;
    /** 最长飞行时间（刻），射程约 36 格 */
    private static final int MAX_LIFE_TICKS = 24;
    /** 命中判定半径（格） */
    private static final double HIT_RADIUS = 0.45D;

    private static final List<KiBlast> ACTIVE = new ArrayList<>();
    private static int nextId = 0;

    private static final class KiBlast {
        final int id;
        final ServerLevel level;
        final UUID ownerId;
        final InteractionHand hand;
        final ItemStack weapon;
        final float damage;
        final int rgb;
        Vec3 pos;
        final Vec3 velocity;
        int life;

        KiBlast(int id, ServerLevel level, UUID ownerId, InteractionHand hand, ItemStack weapon, float damage,
                int rgb, Vec3 pos, Vec3 velocity) {
            this.id = id;
            this.level = level;
            this.ownerId = ownerId;
            this.hand = hand;
            this.weapon = weapon;
            this.damage = damage;
            this.rgb = rgb;
            this.pos = pos;
            this.velocity = velocity;
        }
    }

    /**
     * 拳风连击出拳时调用：带元气弹词条则从拳头位置发射一道元气弹。
     */
    public static void launch(ServerLevel level, ServerPlayer player, InteractionHand hand, ItemStack stack,
                              Vec3 origin, Vec3 dir, int tintRgb) {
        if (!(stack.getItem() instanceof IModularItem modularItem)) {
            return;
        }
        int effectLevel = modularItem.getEffectLevel(stack, EffectGuiStats.kiBlastEffect);
        if (effectLevel <= 0) {
            return;
        }
        double baseAttack = GauntletFlurryEffect.computeHandAttackDamage(player, hand, stack);
        float damage = (float) Math.max(0.5D, baseAttack * effectLevel / 100.0D);
        Vec3 velocity = dir.normalize().scale(SPEED);
        KiBlast blast = new KiBlast(nextId++, level, player.getUUID(), hand, stack.copy(), damage, tintRgb, origin, velocity);
        ACTIVE.add(blast);
        AoFPackets.sendToTrackingAndSelf(new KiBlastS2CPacket(KiBlastS2CPacket.ACTION_SPAWN, blast.id, origin, velocity, tintRgb), player);
        level.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 0.55F, 1.45F + level.random.nextFloat() * 0.15F);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<KiBlast> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (tickBlast(it.next())) {
                it.remove();
            }
        }
    }

    /**
     * 推进一刻，返回 true 表示元气弹已消散。
     */
    private static boolean tickBlast(KiBlast blast) {
        ServerLevel level = blast.level;
        Player owner = level.getPlayerByUUID(blast.ownerId);
        if (owner == null) {
            return true;
        }
        if (blast.life++ >= MAX_LIFE_TICKS) {
            notifyClients(owner, blast, KiBlastS2CPacket.ACTION_REMOVE, blast.pos);
            return true;
        }
        Vec3 start = blast.pos;
        Vec3 end = start.add(blast.velocity);

        // 方块阻挡
        HitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        // 沿本刻线段找最近的可命中敌人
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        AABB sweep = new AABB(start, end).inflate(HIT_RADIUS + 1.0D);
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, sweep, e -> canHit(owner, e))) {
            AABB box = candidate.getBoundingBox().inflate(HIT_RADIUS);
            double dist = box.contains(start) ? 0.0D
                    : box.clip(start, end).map(start::distanceToSqr).orElse(Double.MAX_VALUE);
            if (dist < best) {
                best = dist;
                target = candidate;
            }
        }

        if (target != null) {
            if (target.invulnerableTime <= 12) {
                target.invulnerableTime = 0;
            }
            try (TetraWeaponAttackContext.Scope scope = TetraWeaponAttackContext.push(
                    owner, blast.weapon, blast.hand, TetraWeaponAttackEvent.AttackSource.GAUNTLET_FLURRY)) {
                target.hurt(owner.damageSources().playerAttack(owner), blast.damage);
            }
            impact(owner, blast, target.getBoundingBox().getCenter());
            return true;
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            impact(owner, blast, end);
            return true;
        }
        blast.pos = end;
        return false;
    }

    private static boolean canHit(Player owner, LivingEntity candidate) {
        if (candidate == owner || !candidate.isAlive() || candidate.isSpectator()
                || candidate instanceof ArmorStand || owner.isAlliedTo(candidate)) {
            return false;
        }
        return !(candidate instanceof Player other) || owner.canHarmPlayer(other);
    }

    private static void impact(Player owner, KiBlast blast, Vec3 at) {
        notifyClients(owner, blast, KiBlastS2CPacket.ACTION_BURST, at);
        blast.level.playSound(null, at.x, at.y, at.z,
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.6F, 1.3F);
    }

    private static void notifyClients(Player owner, KiBlast blast, byte action, Vec3 at) {
        if (owner instanceof ServerPlayer serverOwner) {
            AoFPackets.sendToTrackingAndSelf(new KiBlastS2CPacket(action, blast.id, at, Vec3.ZERO, blast.rgb), serverOwner);
        }
    }
}
