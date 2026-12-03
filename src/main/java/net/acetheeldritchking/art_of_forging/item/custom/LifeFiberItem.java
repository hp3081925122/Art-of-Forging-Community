package net.acetheeldritchking.art_of_forging.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 生命纤维物品类，为合成材料生命纤维提供灰色斜体的悬停提示文本。
 */
public class LifeFiberItem extends Item {
    /**
     * 使用指定物品属性构造生命纤维物品实例。
     */
    public LifeFiberItem(Properties pProperties) {
        super(pProperties);
    }

    /**
     * 向物品悬停提示栏追加灰色斜体的生命纤维说明文本。
     */
    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        // 添加本地化描述并设置灰色斜体样式
        pTooltipComponents.add(Component.translatable("item.life_fiber.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));

        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
    }
}
