package net.acetheeldritchking.art_of_forging.effects.curio;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 饰品防火效果处理器，在玩家佩戴对应模块化饰品时周期性赋予抗火状态效果。
 */
public class CurioFireResistanceEffect implements ICurioItem {

    /**
     * 监听玩家刻更新事件，每秒检查一次饰品栏中的模块化物品并施加抗火效果。
     */
    @SubscribeEvent
    public void onPlayerTickEvent(TickEvent.PlayerTickEvent event) {
        Player player = event.player;

        // 遍历玩家饰品栏中的所有模块化物品
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios
                (itemStack -> itemStack.getItem() instanceof ModularItem).forEach(
                        slotResult -> {
                            slotResult.stack();

                            // 每隔 20 游戏刻（1 秒）检测并刷新一次状态效果
                            if (event.player.tickCount % 20 == 0) {
                                ItemStack itemStack = slotResult.stack();
                                ModularItem item = (ModularItem) itemStack.getItem();

                                // 获取防火效果等级（决定抗火倍率）
                                int level = item.getEffectLevel(itemStack, flameProtectionEffect);

                                // 获取防火效果效率（决定持续秒数）
                                int eff = (int) item.getEffectEfficiency(itemStack, flameProtectionEffect);

                                // 存在有效效果等级时为玩家赋予抗火效果
                                if (level > 0) {
                                    event.player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, eff * 20,
                                            level - 1, true, true, true));
                                }
                            }
                        }
        ));
    }
}
