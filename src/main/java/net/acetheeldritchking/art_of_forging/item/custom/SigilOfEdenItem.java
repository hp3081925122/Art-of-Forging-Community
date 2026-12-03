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
 * 伊甸印记物品类，为该特殊锻造材料提供深红色斜体的悬停提示文本。
 */
public class SigilOfEdenItem extends Item {
    /**
     * 使用指定物品属性构造伊甸印记物品实例。
     */
    public SigilOfEdenItem(Properties pProperties) {
        super(pProperties);
    }

    /**
     * 向物品悬停提示栏追加深红色斜体的伊甸印记说明文本。
     */
    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        // 添加本地化描述并设置深红色斜体样式
        pTooltipComponents.add(Component.translatable("item.sigil_of_eden.tooltip").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));

        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
    }
}
