package net.acetheeldritchking.art_of_forging.compat.jade;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerHeadBlock;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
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
 * 模块化锻造锤的 Jade（WAILA）悬停信息联动插件，仅提示可在加工台改造升级。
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
        tooltip.add(Component.translatable(ModularHammerItem.USAGE));
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
