package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.authlib.GameProfile;
import net.acetheeldritchking.art_of_forging.events.TetraWeaponAttackEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 斩首效果处理器，使用带有斩首效果的模块化武器击杀生物时有概率额外掉落对应头颅。
 */
public class BeheadingEffect {

    /**
     * 监听 Tetra 武器击杀掉落事件，按实际击杀武器上的斩首等级对应百分比概率向掉落列表追加目标头颅。
     */
    @SubscribeEvent
    public void onTetraWeaponDrops(TetraWeaponAttackEvent.Drops event) {
        LivingEntity target = event.getTarget();
        // 获取斩首效果等级（表示掉落头颅的百分数）
        float level = event.getEffectLevel(beheadingEffect);

        // 将效果等级换算为 0 至 1 之间的实际触发概率
        float chance = level / 100.0F;

        if (level > 0) {
            // 按被击杀目标类型匹配对应的头颅物品
            ItemStack headDrop = ItemStack.EMPTY;

            if (target instanceof Zombie) headDrop = new ItemStack(Items.ZOMBIE_HEAD);
            else if (target instanceof Creeper) headDrop = new ItemStack(Items.CREEPER_HEAD);
            else if (target instanceof Skeleton) headDrop = new ItemStack(Items.SKELETON_SKULL);
            else if (target instanceof WitherSkeleton || target instanceof WitherBoss)
                headDrop = new ItemStack(Items.WITHER_SKELETON_SKULL);
            else if (target instanceof EnderDragon) headDrop = new ItemStack(Items.DRAGON_HEAD);
            else if (target instanceof Player player) {
                // 击杀玩家时生成玩家头颅并写入对应玩家档案标签
                headDrop = new ItemStack(Items.PLAYER_HEAD);
                GameProfile profile = player.getGameProfile();
                headDrop.getOrCreateTag().put("SkullOwner", NbtUtils.writeGameProfile(new CompoundTag(), profile));
            }

            // 匹配到有效头颅时按概率生成掉落物实体并加入事件掉落列表
            if (!headDrop.isEmpty()) {
                boolean drop = target.level().random.nextFloat() < chance;

                if (drop) {
                    ItemEntity itemDrop = new ItemEntity(
                            target.level(), target.getX(), target.getY(), target.getZ(), headDrop);
                    itemDrop.setDefaultPickUpDelay();
                    event.getDrops().add(itemDrop);
                }
            }
        }
    }
}
