package net.acetheeldritchking.art_of_forging.mixins.tetra;

import net.acetheeldritchking.art_of_forging.client.WhirlwindClientController;
import net.acetheeldritchking.art_of_forging.effects.WhirlwindCleaveEffect;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackContext;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.acetheeldritchking.art_of_forging.util.CreativeWorkbenchHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.fml.DistExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.effect.AbilityUseResult;
import se.mickelus.tetra.items.modular.ItemModularHandheld;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 在 Tetra 手持模块化物品类静态初始化完成后追加本模组的蓄力技能，
 * 阻止创造模式玩家在工作台快捷动作中消耗工具耐久，
 * 并在 hitEntity 技能打击期间自动挂载真实武器攻击上下文（支持主/副手释放的各类 Tetra 技能）。
 */
@Mixin(value = ItemModularHandheld.class, remap = false)
public class ItemModularHandheldMixin {
    @Unique
    private static final ThreadLocal<Deque<TetraWeaponAttackContext.Scope>> artOfForging$hitScopes =
            ThreadLocal.withInitial(ArrayDeque::new);

    // 注入静态代码块末尾，向 abilities 数组注册自定义蓄力效果
    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void modifyStaticBlock(CallbackInfo info) {
        EffectGuiStats.setupAbilites();
    }

    // 技能命中入口推入当前参与打击的真实武器上下文
    @Inject(
            method = "hitEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;DDFF)Lse/mickelus/tetra/effect/AbilityUseResult;",
            at = @At("HEAD")
    )
    private void artOfForging$pushHitEntityWeaponContext(
            ItemStack itemStack,
            Player player,
            LivingEntity target,
            double damageMultiplier,
            double damageBonus,
            float knockbackBase,
            float knockbackMultiplier,
            CallbackInfoReturnable<AbilityUseResult> cir
    ) {
        artOfForging$hitScopes.get().push(TetraWeaponAttackContext.push(
                player, itemStack, null, TetraWeaponAttackEvent.AttackSource.ABILITY_HIT));
    }

    // 技能命中结束时弹出武器上下文
    @Inject(
            method = "hitEntity(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/LivingEntity;DDFF)Lse/mickelus/tetra/effect/AbilityUseResult;",
            at = @At("RETURN")
    )
    private void artOfForging$popHitEntityWeaponContext(
            ItemStack itemStack,
            Player player,
            LivingEntity target,
            double damageMultiplier,
            double damageBonus,
            float knockbackBase,
            float knockbackMultiplier,
            CallbackInfoReturnable<AbilityUseResult> cir
    ) {
        Deque<TetraWeaponAttackContext.Scope> deque = artOfForging$hitScopes.get();
        if (!deque.isEmpty()) {
            deque.pop().close();
        }
    }

    // 创造模式下执行工作台快捷动作时避免扣减手持或背包工具耐久
    @Inject(method = "onActionConsume", at = @At("HEAD"), cancellable = true)
    private void artOfForging$skipActionToolConsumeInCreative(
            ItemStack itemStack,
            ItemStack targetStack,
            Player player,
            ToolAction tool,
            int toolLevel,
            boolean consumeResources,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (consumeResources && CreativeWorkbenchHelper.isCreative(player)) {
            cir.setReturnValue(((ItemModularHandheld) (Object) this).onActionConsume(
                    itemStack,
                    targetStack,
                    player,
                    tool,
                    toolLevel,
                    false
            ));
        }
    }

    // 携带旋风斩词条的 Tetra 手持武器在非潜行右键时优先触发旋风斩输入，避免被默认蓄力动作抢占
    @Inject(method = "use", at = @At("HEAD"), cancellable = true, remap = true)
    private void artOfForging$handleWhirlwindUse(
            Level level,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        if (player == null || player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!WhirlwindCleaveEffect.hasWhirlwindCleave(stack)) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WhirlwindClientController.notifyUseTriggered(hand));
        }
        cir.setReturnValue(InteractionResultHolder.consume(stack));
    }
}
