package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.data.VariantData;

@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModularHammerRendering {
    private ModularHammerRendering() {
    }

    @SubscribeEvent
    public static void registerItemColor(RegisterColorHandlersEvent.Item event) {
        event.register((stack, index) -> switch (index) {
            case 0 -> tint(stack, ModularHammerItem.BASIS);
            case 1 -> tint(stack, ModularHammerItem.HEAD);
            default -> -1;
        }, AoFRegistry.MODULAR_HAMMER.get());
    }

    @SubscribeEvent
    public static void registerBlockColor(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> {
            ModularHammerBlockEntity hammer = level != null && pos != null ? ModularHammerBaseBlock.at(level, pos) : null;
            return hammer != null ? tint(hammer.hammer(), ModularHammerItem.BASIS) : -1;
        }, AoFRegistry.MODULAR_HAMMER_BASE.get());
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AoFRegistry.MODULAR_HAMMER_ENTITY.get(), HeadRenderer::new);
    }

    private static int tint(ItemStack stack, String slot) {
        if (stack.getItem() instanceof ModularHammerItem item) {
            ItemModule module = item.getModuleFromSlot(stack, slot);
            VariantData variant = module != null ? module.getVariantData(stack) : null;
            if (variant != null) {
                return 0xFF000000 | ModularGauntletItem.extractModelTintRgb(variant.models, 0xFFFFFF);
            }
        }
        return -1;
    }

    private static final class HeadRenderer implements BlockEntityRenderer<ModularHammerBlockEntity> {
        private final BlockRenderDispatcher blocks;

        private HeadRenderer(BlockEntityRendererProvider.Context context) {
            blocks = context.getBlockRenderDispatcher();
        }

        @Override
        public void render(ModularHammerBlockEntity hammer, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, int overlay) {
            if (hammer.getLevel() == null) {
                return;
            }
            BlockState head = hammer.getLevel().getBlockState(hammer.getBlockPos().below());
            if (!head.is(AoFRegistry.MODULAR_HAMMER_HEAD.get())) {
                return;
            }
            long now = Util.getMillis();
            double lift = Mth.clamp((now - hammer.strikeTime()) / 400.0, 0, 0.875);
            lift = Math.min(lift, 0.25 + Mth.clamp((now - hammer.unjamTime()) / 800.0, 0, 1) - 0.125);
            if (hammer.isJammed()) {
                lift = Math.min(lift, 0.25);
            }
            int rgb = tint(hammer.hammer(), ModularHammerItem.HEAD);
            pose.pushPose();
            pose.translate(0, lift - 1, 0);
            blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.solidBlockSheet()), head,
                    blocks.getBlockModel(head), (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f,
                    light, overlay);
            pose.popPose();
        }
    }
}
