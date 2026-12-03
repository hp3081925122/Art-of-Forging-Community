package net.acetheeldritchking.art_of_forging.effects;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import se.mickelus.tetra.items.modular.ModularItem;

import static net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats.*;

/**
 * 斩首效果处理器，使用带有斩首效果的模块化武器击杀生物时有概率额外掉落对应头颅。
 */
public class BeheadingEffect {

    /**
     * 监听生物死亡掉落事件，按斩首效果等级对应的百分比概率向掉落列表追加目标头颅。
     */
    @SubscribeEvent
    public void onLivingDropEvent(LivingDropsEvent event) {
        LivingEntity target = event.getEntity();
        Entity attackingEntity = event.getSource().getEntity();

        // 检查击杀者是否为生物并获取其主手武器
        if (attackingEntity instanceof LivingEntity attacker) {
            ItemStack heldStack = attacker.getMainHandItem();

            // 仅对模块化武器判定斩首效果
            if (heldStack.getItem() instanceof ModularItem item) {
                // 获取斩首效果等级（表示掉落头颅的百分数）
                float level = item.getEffectLevel(heldStack, beheadingEffect);

                // 将效果等级换算为 0 至 1 之间的实际触发概率
                float chance = level / 100;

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
                            ItemEntity itemDrop = new ItemEntity
                                    (target.level(), target.getX(), target.getY(), target.getZ(), headDrop);
                            itemDrop.setDefaultPickUpDelay();
                            event.getDrops().add(itemDrop);
                        }
                    }
                }
            }
        }
    }
}
