package net.acetheeldritchking.art_of_forging.effects.curio;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 饰品发光标记效果处理器，在玩家攻击目标时为其附加发光状态效果。
 */
public class CurioGlowingEffect implements ICurioItem {

    /**
     * 监听生物受伤事件，当玩家佩戴具备第三视界效果的模块化饰品攻击目标时使目标发光。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity entity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // 仅在伤害来源实体为玩家时检查饰品栏
        if (entity instanceof Player player) {
            // 遍历玩家饰品栏中的模块化物品并触发发光效果
            CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios
                    (itemStack -> itemStack.getItem() instanceof ModularItem).forEach(
                    slotResult -> {
                        slotResult.stack();

                        ItemStack itemStack = slotResult.stack();
                        ModularItem item = (ModularItem) itemStack.getItem();

                        // 获取第三视界效果等级（决定发光持续秒数）
                        int level = item.getEffectLevel(itemStack, thirdSightEffect);

                        // 存在有效效果等级时对受击目标施加发光效果
                        if (level > 0) {
                            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, level * 20,
                                    0, false, false, false));
                        }
                    }
            ));
        }
    }
}
