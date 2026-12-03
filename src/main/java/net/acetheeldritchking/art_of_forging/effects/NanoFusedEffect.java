package net.acetheeldritchking.art_of_forging.effects;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 纳米融合效果处理器：击杀指定特殊生物时，按效果等级对应的概率追加专属掉落物。
 */
public class NanoFusedEffect {
    /**
     * 监听 Tetra 武器击杀掉落事件，为苦力怕、末影人、监守者与凋灵按概率附加特殊掉落物。
     */
    @SubscribeEvent
    public void onTetraWeaponDrops(TetraWeaponAttackEvent.Drops event) {
        LivingEntity target = event.getTarget();
        // 触发额外特殊掉落的百分比概率
        float level = event.getEffectLevel(nanoFusedEffect);

        // 将百分比概率换算为小数用于随机判定
        float chance = level / 100.0F;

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
                    ItemEntity itemDrop = new ItemEntity(
                            target.level(), target.getX(), target.getY(), target.getZ(), nanoDrop);
                    itemDrop.setDefaultPickUpDelay();
                    event.getDrops().add(itemDrop);
                }
            }
        }
    }
}
