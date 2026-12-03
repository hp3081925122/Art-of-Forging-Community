package net.acetheeldritchking.art_of_forging.effects.curio;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 饰品状态效果免疫处理器（十字章项链效果免疫体系）：
 * 仅在玩家将带有对应免疫词条的模块化饰品佩戴于 Curios 饰品栏时生效，
 * 既通过 MobEffectEvent.Applicable 阻止新施加对应效果，也在穿戴及周期检测时清除身上已存在的对应效果。
 */
public class CurioEffectImmunityHandler {
    /** 单项状态效果与对应饰品免疫词条的映射表 */
    private static final Map<MobEffect, se.mickelus.tetra.effect.ItemEffect> EFFECT_IMMUNITY_MAP = new LinkedHashMap<>();

    static {
        EFFECT_IMMUNITY_MAP.put(MobEffects.MOVEMENT_SLOWDOWN, slownessImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.DIG_SLOWDOWN, miningFatigueImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.WEAKNESS, weaknessImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.CONFUSION, nauseaImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.BAD_OMEN, badOmenImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.WITHER, witherImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.POISON, poisonImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.HUNGER, hungerImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.BLINDNESS, blindnessImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.LEVITATION, levitationImmunityEffect);
        EFFECT_IMMUNITY_MAP.put(MobEffects.DARKNESS, darknessImmunityEffect);
    }

    /**
     * 监听状态效果施加判定事件，拦截饰品免疫范围内的任意新施加状态效果。
     */
    @SubscribeEvent
    public void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        MobEffectInstance effectInstance = event.getEffectInstance();
        if (effectInstance == null) {
            return;
        }
        MobEffect mobEffect = effectInstance.getEffect();
        se.mickelus.tetra.effect.ItemEffect specificImmunity = EFFECT_IMMUNITY_MAP.get(mobEffect);

        if (hasAnyImmunity(player, specificImmunity)) {
            event.setResult(Event.Result.DENY);
        }
    }

    /**
     * 周期性（每 10 tick）兜底清理玩家身上已存在但被当前佩戴饰品免疫的状态效果，
     * 兼容强制添加状态效果或穿戴后状态残留的情况。
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide || player.tickCount % 10 != 0) {
            return;
        }
        if (player.getActiveEffectsMap().isEmpty()) {
            return;
        }
        cleanseActiveEffects(player);
    }

    /**
     * 立即清除玩家当前身上所有已被饰品栏免疫的状态效果（在穿戴饰品与周期兜底时调用）。
     */
    public static void cleanseActiveEffects(Player player) {
        if (player == null || player.level().isClientSide || player.getActiveEffectsMap().isEmpty()) {
            return;
        }

        List<ItemStack> equippedModularCurios = collectEquippedModularCurios(player);
        if (equippedModularCurios.isEmpty()) {
            return;
        }

        // 万法不侵：免疫并清除全部状态效果（正面与负面一并清除）
        if (hasEffectLevel(equippedModularCurios, wanFaBuQinImmunityEffect)) {
            List<MobEffect> activeKeys = new ArrayList<>(player.getActiveEffectsMap().keySet());
            for (MobEffect active : activeKeys) {
                player.removeEffect(active);
            }
            return;
        }

        // 逐项检查单项状态效果免疫并仅移除玩家当前确实携带的效果
        for (Map.Entry<MobEffect, se.mickelus.tetra.effect.ItemEffect> entry : EFFECT_IMMUNITY_MAP.entrySet()) {
            MobEffect mobEffect = entry.getKey();
            if (player.hasEffect(mobEffect) && hasEffectLevel(equippedModularCurios, entry.getValue())) {
                player.removeEffect(mobEffect);
            }
        }
    }

    /**
     * 判断玩家饰品栏中是否佩戴了万法不侵，或佩戴了指定单项状态效果的免疫词条。
     */
    private static boolean hasAnyImmunity(Player player, se.mickelus.tetra.effect.ItemEffect specificImmunity) {
        List<ItemStack> equippedModularCurios = collectEquippedModularCurios(player);
        if (equippedModularCurios.isEmpty()) {
            return false;
        }
        if (hasEffectLevel(equippedModularCurios, wanFaBuQinImmunityEffect)) {
            return true;
        }
        return specificImmunity != null && hasEffectLevel(equippedModularCurios, specificImmunity);
    }

    /**
     * 收集玩家 Curios 饰品栏中所有已佩戴的模块化物品栈。
     */
    private static List<ItemStack> collectEquippedModularCurios(Player player) {
        List<ItemStack> result = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(inv ->
                inv.findCurios(stack -> !stack.isEmpty() && stack.getItem() instanceof ModularItem)
                        .forEach(slotResult -> result.add(slotResult.stack()))
        );
        return result;
    }

    /**
     * 判断给定模块化饰品列表中是否存在至少一件持有目标词条（等级 > 0）的饰品。
     */
    private static boolean hasEffectLevel(List<ItemStack> curios, se.mickelus.tetra.effect.ItemEffect targetEffect) {
        for (ItemStack stack : curios) {
            if (stack.getItem() instanceof ModularItem modularItem && modularItem.getEffectLevel(stack, targetEffect) > 0) {
                return true;
            }
        }
        return false;
    }
}
