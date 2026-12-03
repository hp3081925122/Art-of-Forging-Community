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
 * 诡秘造物物品类，为该特殊物品提供深紫色斜体的悬停提示文本。
 */
public class EnigmaticConstructItem extends Item {
    /**
     * 使用指定物品属性构造诡秘造物物品实例。
     */
    public EnigmaticConstructItem(Properties pProperties) {
        super(pProperties);
    }

    /**
     * 向物品悬停提示栏追加深紫色斜体的诡秘造物说明文本。
     */
    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        // 添加本地化描述并设置深紫色斜体样式
        pTooltipComponents.add(Component.translatable("item.enigmatic_construct.tooltip").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));

        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
    }
}
