package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 纳米融合效果处理器：击杀指定特殊生物时，按效果等级对应的概率追加专属掉落物。
 */
public class NanoFusedEffect {
    /**
     * 监听生物战利品掉落事件，为苦力怕、末影人、监守者与凋灵按概率附加特殊掉落物。
     */
    @SubscribeEvent
    public void onLivingDropEvent(LivingDropsEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 仅处理由生物造成的击杀，并检查其主手物品
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 检查主手物品是否为模块化物品并读取纳米融合效果等级
            if (heldStack.getItem() instanceof ModularItem item) {
                // 触发额外特殊掉落的百分比概率
                float level = item.getEffectLevel(heldStack, nanoFusedEffect);

                // 将百分比概率换算为小数用于随机判定
                float chance = level / 100;

                // 效果等级有效时，按被击杀生物类型匹配对应的专属掉落物品
                if (level > 0) {
                    // 存放匹配到的额外掉落物品栈
                    ItemStack nanoDrop = ItemStack.EMPTY;

                    if (target instanceof Creeper) nanoDrop = new ItemStack(AoFRegistry.POTENT_MIXTURE.get());
                    else if (target instanceof EnderMan) nanoDrop = new ItemStack(AoFRegistry.HEART_OF_ENDER.get());
                    else if (target instanceof Warden) nanoDrop = new ItemStack(AoFRegistry.EERIE_SHARD.get());
                    else if (target instanceof WitherBoss) nanoDrop = new ItemStack(AoFRegistry.DEVILS_SOUL_GEM.get());

                    // 若存在匹配的额外掉落物，则按概率生成掉落物实体并加入本次掉落列表
                    if (!nanoDrop.isEmpty()) {
                        boolean drop = target.level().random.nextFloat() < chance;

                        if (drop) {
                            ItemEntity itemDrop = new ItemEntity
                                    (target.level(), target.getX(), target.getY(), target.getZ(), nanoDrop);
                            itemDrop.setDefaultPickUpDelay();
                            event.getDrops().add(itemDrop);
                        }
                    }
                }
            }
        }
    }
}
