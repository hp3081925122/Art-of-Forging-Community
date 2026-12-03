package net.acetheeldritchking.art_of_forging.mixins.tetra;

import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.effects.AdvancedSweepingEffect;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.effect.EffectHelper;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 拦截 Tetra 手持模块化物品的攻击命中与副手刺击路径（hurtEnemy / use / interactLivingEntity）：
 * 当当前武器激活「高级横扫（art_of_forging:advanced_sweeping）」时，
 * 解除横扫与真实横扫对地面状态（onGround）与非疾跑状态（isSprinting / getSprinting）的限制，
 * 使奔跑、空中（跳跃/跳劈/飞行）以及水下（漂浮/游泳）攻击均可正常触发横扫。
 */
@Mixin(ItemModularHandheld.class)
public class ItemModularHandheldSweepMixin {
    @Unique
    private static final Logger artOfForging$SWEEP_LOGGER = LogUtils.getLogger();

    @Unique
    private static final ThreadLocal<Deque<Boolean>> artOfForging$advancedSweepStack =
            ThreadLocal.withInitial(ArrayDeque::new);

    @Unique
    private static void artOfForging$pushAdvancedSweep(ItemStack stack) {
        artOfForging$advancedSweepStack.get().push(AdvancedSweepingEffect.hasAdvancedSweeping(stack));
    }

    @Unique
    private static void artOfForging$popAdvancedSweep() {
        Deque<Boolean> stack = artOfForging$advancedSweepStack.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    @Unique
    private static boolean artOfForging$isAdvancedSweepActive() {
        Deque<Boolean> stack = artOfForging$advancedSweepStack.get();
        return !stack.isEmpty() && Boolean.TRUE.equals(stack.peek());
    }

    // ==================== 1. 普通近战命中路径（hurtEnemy -> SweepingEffect.sweepAttack） ====================

    @Inject(method = "hurtEnemy", at = @At("HEAD"))
    private void artOfForging$enterHurtEnemy(
            ItemStack itemStack,
            LivingEntity target,
            LivingEntity attacker,
            CallbackInfoReturnable<Boolean> cir
    ) {
        artOfForging$pushAdvancedSweep(itemStack);
    }

    @Inject(method = "hurtEnemy", at = @At("RETURN"))
    private void artOfForging$exitHurtEnemy(
            ItemStack itemStack,
            LivingEntity target,
            LivingEntity attacker,
            CallbackInfoReturnable<Boolean> cir
    ) {
        artOfForging$popAdvancedSweep();
    }

    @Redirect(
            method = "hurtEnemy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;onGround()Z"
            )
    )
    private boolean artOfForging$bypassHurtEnemyOnGround(LivingEntity attacker) {
        if (attacker.onGround()) {
            return true;
        }
        if (artOfForging$isAdvancedSweepActive()) {
            artOfForging$SWEEP_LOGGER.debug("Advanced sweeping bypassed !onGround check in hurtEnemy for {} (inWater={})",
                    attacker.getScoreboardName(), attacker.isInWater());
            return true;
        }
        return false;
    }

    @Redirect(
            method = "hurtEnemy",
            at = @At(
                    value = "INVOKE",
                    target = "Lse/mickelus/tetra/effect/EffectHelper;getSprinting(Lnet/minecraft/world/entity/LivingEntity;)Z",
                    remap = false
            )
    )
    private boolean artOfForging$bypassHurtEnemySprinting(LivingEntity attacker) {
        boolean sprinting = EffectHelper.getSprinting(attacker);
        if (sprinting && artOfForging$isAdvancedSweepActive()) {
            artOfForging$SWEEP_LOGGER.debug("Advanced sweeping bypassed sprinting check in hurtEnemy for {}",
                    attacker.getScoreboardName());
            return false;
        }
        return sprinting;
    }

    // ==================== 2. 副手刺击空挥路径（use -> SweepingEffect.truesweep） ====================

    @Inject(method = "use", at = @At("HEAD"))
    private void artOfForging$enterUse(
            Level level,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        artOfForging$pushAdvancedSweep(player != null ? player.getItemInHand(hand) : ItemStack.EMPTY);
    }

    @Inject(method = "use", at = @At("RETURN"))
    private void artOfForging$exitUse(
            Level level,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        artOfForging$popAdvancedSweep();
    }

    @Redirect(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"
            )
    )
    private boolean artOfForging$bypassUseOnGround(Player player) {
        return player.onGround() || artOfForging$isAdvancedSweepActive();
    }

    @Redirect(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z"
            )
    )
    private boolean artOfForging$bypassUseSprinting(Player player) {
        return !artOfForging$isAdvancedSweepActive() && player.isSprinting();
    }

    // ==================== 3. 副手刺击实体路径（interactLivingEntity -> SweepingEffect.truesweep） ====================

    @Inject(method = "interactLivingEntity", at = @At("HEAD"))
    private void artOfForging$enterInteractLivingEntity(
            ItemStack itemStack,
            Player player,
            LivingEntity target,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        artOfForging$pushAdvancedSweep(itemStack);
    }

    @Inject(method = "interactLivingEntity", at = @At("RETURN"))
    private void artOfForging$exitInteractLivingEntity(
            ItemStack itemStack,
            Player player,
            LivingEntity target,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        artOfForging$popAdvancedSweep();
    }

    @Redirect(
            method = "interactLivingEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"
            )
    )
    private boolean artOfForging$bypassInteractOnGround(Player player) {
        return player.onGround() || artOfForging$isAdvancedSweepActive();
    }

    @Redirect(
            method = "interactLivingEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z"
            )
    )
    private boolean artOfForging$bypassInteractSprinting(Player player) {
        return !artOfForging$isAdvancedSweepActive() && player.isSprinting();
    }
}
