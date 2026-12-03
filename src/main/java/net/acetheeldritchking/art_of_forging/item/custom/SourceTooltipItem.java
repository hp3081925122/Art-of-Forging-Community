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
 * 带获取途径说明的特殊材料物品类，用于在物品悬停提示中展示获取来源与关键用法。
 */
public class SourceTooltipItem extends Item {
    /** 需追加到物品悬停提示的本地化键列表 */
    private final String[] tooltipKeys;

    /**
     * 使用指定物品属性与本地化提示键构造特殊材料物品实例。
     */
    public SourceTooltipItem(Properties properties, String... tooltipKeys) {
        super(properties);
        this.tooltipKeys = tooltipKeys;
    }

    /**
     * 向物品悬停提示栏追加灰色获取方式及用法说明。
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag isAdvanced) {
        for (String tooltipKey : this.tooltipKeys) {
            tooltipComponents.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
        }

        super.appendHoverText(stack, level, tooltipComponents, isAdvanced);
    }
}
