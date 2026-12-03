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
 * 古旧兵器物品类，为远古武器坯件提供专属的悬停提示文本。
 */
public class AncientItem extends Item {
    /** 可选的获取途径本地化提示键 */
    @Nullable
    private final String sourceTooltipKey;

    /**
     * 使用指定物品属性构造古旧物品实例。
     */
    public AncientItem(Properties pProperties) {
        this(pProperties, null);
    }

    /**
     * 使用指定物品属性与获取途径提示键构造古旧物品实例。
     */
    public AncientItem(Properties pProperties, @Nullable String sourceTooltipKey) {
        super(pProperties);
        this.sourceTooltipKey = sourceTooltipKey;
    }

    /**
     * 向物品悬停提示栏追加灰色斜体的古旧武器说明文本与获取途径提示。
     */
    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        // 添加本地化描述并设置灰色斜体样式
        pTooltipComponents.add(Component.translatable("item.ancient_item.tooltip").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (this.sourceTooltipKey != null) {
            pTooltipComponents.add(Component.translatable(this.sourceTooltipKey).withStyle(ChatFormatting.GRAY));
        }

        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
    }
}
