package net.acetheeldritchking.art_of_forging.compat.jade;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerHeadBlock;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * 模块化锻造锤的 Jade（WAILA）悬停信息联动插件，展示当前锤等级、热能电池电量、单次耗电与卡锤状态。
 */
@WailaPlugin
public final class ModularHammerJadePlugin implements IWailaPlugin, IBlockComponentProvider {
    private static final ResourceLocation ID = new ResourceLocation(ArtOfForging.MOD_ID, "modular_hammer");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(this, ModularHammerBaseBlock.class);
        registration.registerBlockComponent(this, ModularHammerHeadBlock.class);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockPos basePos = accessor.getHitResult().getBlockPos();
        if (accessor.getBlock() instanceof ModularHammerHeadBlock) {
            basePos = basePos.above();
        }
        ModularHammerBlockEntity hammer = ModularHammerBaseBlock.at(accessor.getLevel(), basePos);
        if (hammer != null && !hammer.hammer().isEmpty()) {
            tooltip.add(Component.translatable(ModularHammerItem.LEVEL, hammer.hammerLevel()));
            tooltip.add(Component.translatable("tooltip.art_of_forging.modular_hammer.charge", hammer.charge(0), hammer.charge(1)));
            if (hammer.isJammed()) {
                tooltip.add(Component.translatable("tooltip.art_of_forging.modular_hammer.jammed").withStyle(ChatFormatting.RED));
            }
        }
        tooltip.add(Component.translatable(ModularHammerItem.USAGE));
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
