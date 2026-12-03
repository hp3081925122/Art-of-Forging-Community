package net.acetheeldritchking.art_of_forging.effects.curio;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 饰品魔法抗性效果处理器，根据佩戴饰品的奥术防护等级按百分比减免魔法伤害。
 */
public class CurioMagicResistanceEffect implements ICurioItem {

    /**
     * 监听生物受伤事件，当伤害来源实体为玩家且伤害类型为魔法伤害时，按饰品效果等级削减伤害值。
     */
    @SubscribeEvent
    public void onLivingHurtEvent(LivingHurtEvent event) {
        Entity entity = event.getSource().getEntity();

        // 检查伤害来源实体是否为玩家并遍历其饰品栏中的模块化物品
        if (entity instanceof Player player) {
            CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios
                    (itemStack -> itemStack.getItem() instanceof ModularItem).forEach(
                    slotResult -> {
                        slotResult.stack();

                        ItemStack itemStack = slotResult.stack();
                        ModularItem item = (ModularItem) itemStack.getItem();

                        // 获取奥术防护效果等级（对应伤害减免百分比）
                        int level = item.getEffectLevel(itemStack, arcaneProtectionEffect);

                        float baseAmount = event.getAmount();
                        // 计算按百分比需要减免的伤害数值
                        float reductionPercentage = baseAmount * ((float) level / 100);

                        // 具备有效效果等级且伤害来源属于魔法伤害时扣除对应减免量
                        if (level > 0 && event.getSource().is(DamageTypes.MAGIC)) {
                            event.setAmount(baseAmount - reductionPercentage);
                        }
                    }
            ));
        }
    }
}
