package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.capabilities.carnage.PlayerCarnageProvider;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 屠戮效果处理器，玩家使用带有屠戮效果的模块化武器连续攻击时叠层并提升百分比额外伤害。
 */
public class CarnageEffect {

    /**
     * 监听生物受伤事件，累加玩家屠戮层数并根据当前层数提高本次攻击伤害。
     */
    @SubscribeEvent
    public void onLivingAttackEvent(LivingDamageEvent event) {
        Entity attackingEntity = event.getSource().getEntity();

        // 检查攻击者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定屠戮效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取屠戮效果等级以判断是否启用该效果
                int level = item.getEffectLevel(heldStack, carnageEffect);

                // 获取屠戮效果效率（决定初始额外伤害百分比）
                float eff = item.getEffectEfficiency(heldStack, carnageEffect);

                // 记录本次攻击的基础伤害值
                float baseAmount = event.getAmount();
                // 按效果效率换算基础附加伤害，后续从第 3 层起每层再额外增加 10% 基础伤害
                float bonusDamage = baseAmount * (eff / 100);

                // 效果生效且攻击者为玩家时读取并更新屠戮能力
                if (level > 0 && attacker instanceof Player player) {
                    player.getCapability(PlayerCarnageProvider.PLAYER_CARNAGE).ifPresent(carnage -> {
                        carnage.addCarnage(1);

                        // 根据当前屠戮层数（1 至 5 层）计算最终伤害并在满层时播放咆哮音效
                        switch (carnage.getCarnage()) {
                            case 1 -> {
                                event.setAmount(baseAmount);
                                break;
                            }
                            case 2 -> {
                                event.setAmount((baseAmount + bonusDamage));
                                break;
                            }
                            case 3 -> {
                                event.setAmount((baseAmount + bonusDamage) + addedPercent(baseAmount, 0.10F));
                                break;
                            }
                            case 4 -> {
                                event.setAmount((baseAmount + bonusDamage) + addedPercent(baseAmount, 0.20F));
                                break;
                            }
                            case 5 -> {
                                event.setAmount((baseAmount + bonusDamage) + addedPercent(baseAmount, 0.30F));

                                // 满层时在玩家位置播放劫掠兽咆哮音效
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0F, 0.5F);
                                break;
                            }
                        }
                    });
                }
            }
        }
    }

    /**
     * 计算基础数值按指定小数倍率得出的额外增量。
     */
    private float addedPercent(float base, float added) {
        float total = base * added;

        return total;
    }
}
