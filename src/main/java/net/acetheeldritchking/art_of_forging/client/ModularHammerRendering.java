package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.acetheeldritchking.art_of_forging.item.modular.ModularHammerItem;
import net.minecraft.Util;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import se.mickelus.tetra.blocks.forged.hammer.HammerBaseRenderer;
import se.mickelus.tetra.blocks.forged.hammer.HammerEffect;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.data.VariantData;

import javax.annotation.Nullable;

/**
 * 模块化锻造锤客户端染色与方块实体渲染注册类。
 * 负责物品/底座材质护板染色、极暗材质保色相亮度补偿，以及锤头动画、
 * 正确光照采样与底座热能电池/强化挂件的可视化渲染。
 */
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModularHammerRendering {
    /** 极暗材质柔和提亮阈值：低于该峰值通道的材质按保色相曲线温和提亮，使锻造钢落回 Tetra 原版锻锤质感 */
    private static final int DARK_TINT_THRESHOLD = 104;
    /** 极暗材质提亮后的最小基准通道值 */
    private static final double DARK_TINT_FLOOR = 66.0;

    private ModularHammerRendering() {
    }

    /**
     * 注册模块化锻造锤物品的分层染色处理器（index 0 为底座护板，index 1 为锤头护板）。
     */
    @SubscribeEvent
    public static void registerItemColor(RegisterColorHandlersEvent.Item event) {
        event.register((stack, index) -> switch (index) {
            case 0 -> tint(stack, ModularHammerItem.BASIS);
            case 1 -> tint(stack, ModularHammerItem.HEAD);
            default -> -1;
        }, AoFRegistry.MODULAR_HAMMER.get());
    }

    /**
     * 注册底座方块护板层的静态区块网格染色处理器。
     */
    @SubscribeEvent
    public static void registerBlockColor(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> {
            ModularHammerBlockEntity hammer = level != null && pos != null ? ModularHammerBaseBlock.at(level, pos) : null;
            return hammer != null ? tint(hammer.hammer(), ModularHammerItem.BASIS) : -1;
        }, AoFRegistry.MODULAR_HAMMER_BASE.get());
    }

    /**
     * 注册模块化锻造锤方块实体渲染器（负责锤头动画、热能电池柱与强化侧面插件渲染）。
     */
    @SubscribeEvent
    public static void registerBlockEntityRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AoFRegistry.MODULAR_HAMMER_ENTITY.get(), HeadRenderer::new);
    }

    /**
     * 提取指定模块槽位的材质染色 ARGB，支持模型 tint 缺失时回退至字形 tint，并对极暗材质做保色相亮度补偿。
     */
    private static int tint(ItemStack stack, String slot) {
        if (stack.getItem() instanceof ModularHammerItem item) {
            ItemModule module = item.getModuleFromSlot(stack, slot);
            VariantData variant = module != null ? module.getVariantData(stack) : null;
            if (variant != null) {
                int rawRgb = ModularGauntletItem.extractModelTintRgb(variant.models, -1);
                if (rawRgb == -1 && variant.glyph != null && variant.glyph.tint != 0 && variant.glyph.tint != -1) {
                    rawRgb = variant.glyph.tint & 0xFFFFFF;
                }
                if (rawRgb == -1) {
                    rawRgb = 0xFFFFFF;
                }
                return 0xFF000000 | liftDarkTint(rawRgb);
            }
        }
        return -1;
    }

    /**
     * 对峰值亮度过低的材质（如锻造钢 #262222）做保色相平滑提亮；
     * 正常与明亮材质（峰值 >= 112）保持 100% 原始 RGB 不做改动。
     */
    private static int liftDarkTint(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int peak = Math.max(r, Math.max(g, b));
        if (peak <= 0) {
            return 0x565656;
        }
        if (peak < DARK_TINT_THRESHOLD) {
            double t = peak / (double) DARK_TINT_THRESHOLD;
            double target = DARK_TINT_FLOOR + (DARK_TINT_THRESHOLD - DARK_TINT_FLOOR) * (0.35 * t + 0.65 * t * t);
            double scale = target / peak;
            r = Math.min(255, (int) Math.round(r * scale));
            g = Math.min(255, (int) Math.round(g * scale));
            b = Math.min(255, (int) Math.round(b * scale));
        }
        return (r << 16) | (g << 8) | b;
    }

    /**
     * 模块化锻造锤方块实体渲染器：渲染下方动态锤头、前后热能电池柱及左右已装强化插件外观。
     */
    private static final class HeadRenderer implements BlockEntityRenderer<ModularHammerBlockEntity> {
        private final BlockRenderDispatcher blocks;
        @Nullable
        private final ModelPart cellAUnpowered;
        @Nullable
        private final ModelPart cellAPowered;
        @Nullable
        private final ModelPart cellBUnpowered;
        @Nullable
        private final ModelPart cellBPowered;
        @Nullable
        private final ModelPart[] modulesA;
        @Nullable
        private final ModelPart[] modulesB;

        private HeadRenderer(BlockEntityRendererProvider.Context context) {
            blocks = context.getBlockRenderDispatcher();
            ModelPart root = null;
            try {
                // 复用 Tetra 原版锻造锤底座模型层，确保热能电池柱与强化挂件风格与原版完全一致
                root = context.bakeLayer(HammerBaseRenderer.layer);
            } catch (IllegalArgumentException ignored) {
                // 防御性回退：若环境未注册原版底座层则跳过电池与挂件覆盖层，不影响核心锤头渲染
            }
            if (root != null) {
                cellAUnpowered = root.getChild("cellAunpowered");
                cellAPowered = root.getChild("cellApowered");
                cellBUnpowered = root.getChild("cellBunpowered");
                cellBPowered = root.getChild("cellBpowered");
                HammerEffect[] effects = HammerEffect.values();
                modulesA = new ModelPart[effects.length];
                modulesB = new ModelPart[effects.length];
                for (int i = 0; i < effects.length; i++) {
                    modulesA[i] = root.getChild("moduleA" + i);
                    modulesB[i] = root.getChild("moduleB" + i);
                }
            } else {
                cellAUnpowered = null;
                cellAPowered = null;
                cellBUnpowered = null;
                cellBPowered = null;
                modulesA = null;
                modulesB = null;
            }
        }

        @Override
        public void render(ModularHammerBlockEntity hammer, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, int overlay) {
            Level level = hammer.getLevel();
            if (level == null) {
                return;
            }
            BlockPos basePos = hammer.getBlockPos();
            BlockPos headPos = basePos.below();

            // 1. 渲染悬于底座下方的动态锤头（使用锤头所在空气格的真实光照与 cutout 渲染层）
            BlockState head = level.getBlockState(headPos);
            if (head.is(AoFRegistry.MODULAR_HAMMER_HEAD.get())) {
                long now = Util.getMillis();
                double lift = Mth.clamp((now - hammer.strikeTime()) / 400.0, 0, 0.875);
                lift = Math.min(lift, 0.25 + Mth.clamp((now - hammer.unjamTime()) / 800.0, 0, 1) - 0.125);
                if (hammer.isJammed()) {
                    lift = Math.min(lift, 0.25);
                }
                int headLight = LevelRenderer.getLightColor(level, headPos);
                int rgb = tint(hammer.hammer(), ModularHammerItem.HEAD);
                pose.pushPose();
                pose.translate(0, lift - 1, 0);
                // renderModel 仅对模型中声明 tintindex 的护板面乘以 RGB，未声明 tintindex 的机械骨架层保持原色
                blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), head,
                        blocks.getBlockModel(head), (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f,
                        headLight, overlay);
                pose.popPose();
            }

            // 2. 渲染底座前后热能电池柱与左右强化插件贴片（按各自面向的外侧空气格采样光照）
            if (cellAUnpowered != null) {
                renderBaseAttachments(hammer, level, basePos, pose, buffers, overlay);
            }
        }

        /**
         * 渲染插入底座前后的热能电池（区分有电发光/没电熄灭/未插入）及左右强化槽对应挂件。
         */
        private void renderBaseAttachments(ModularHammerBlockEntity hammer, Level level, BlockPos basePos,
                                           PoseStack pose, MultiBufferSource buffers, int overlay) {
            Direction facing = hammer.getBlockState().getValue(ModularHammerBaseBlock.FACING);
            VertexConsumer consumer = HammerBaseRenderer.material.buffer(buffers, RenderType::entityCutout);

            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(180f));
            pose.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));
            pose.translate(-0.5f, -0.5f, -0.5f);

            // 槽 0 热能电池（位于 facing 朝向一侧）
            if (hammer.hasCell(0)) {
                int cellALight = LevelRenderer.getLightColor(level, basePos.relative(facing));
                ModelPart cellA = hammer.charge(0) > 0 ? cellAPowered : cellAUnpowered;
                if (cellA != null) {
                    cellA.render(pose, consumer, cellALight, overlay);
                }
            }
            // 槽 1 热能电池（位于 facing 反方向一侧）
            if (hammer.hasCell(1)) {
                int cellBLight = LevelRenderer.getLightColor(level, basePos.relative(facing.getOpposite()));
                ModelPart cellB = hammer.charge(1) > 0 ? cellBPowered : cellBUnpowered;
                if (cellB != null) {
                    cellB.render(pose, consumer, cellBLight, overlay);
                }
            }

            // 左右侧面强化插件外观（匹配 Tetra 原版燃烧室/位面稳定器/润滑器贴片）
            ItemStack stack = hammer.hammer();
            if (modulesA != null && modulesB != null && stack.getItem() instanceof ModularHammerItem item) {
                int sideALight = LevelRenderer.getLightColor(level, basePos.relative(facing.getClockWise()));
                int sideBLight = LevelRenderer.getLightColor(level, basePos.relative(facing.getCounterClockWise()));
                renderSlotReinforcements(item, stack, ModularHammerItem.REINFORCEMENT_LEFT, modulesA, pose, consumer, sideALight, overlay);
                renderSlotReinforcements(item, stack, ModularHammerItem.REINFORCEMENT_RIGHT, modulesB, pose, consumer, sideBLight, overlay);
            }

            pose.popPose();
        }

        /**
         * 将指定强化槽已安装的强化（支持单槽组合安装多项强化）渲染到对应侧面导轨上。
         */
        private void renderSlotReinforcements(ModularHammerItem item, ItemStack stack, String slot, ModelPart[] parts,
                                              PoseStack pose, VertexConsumer consumer, int sideLight, int overlay) {
            if (item.hasImprovement(stack, slot, "combustion_chamber")) {
                parts[HammerEffect.power.ordinal()].render(pose, consumer, sideLight, overlay);
            }
            if (item.hasImprovement(stack, slot, "planar_stabilizer")) {
                parts[HammerEffect.precise.ordinal()].render(pose, consumer, sideLight, overlay);
            }
            if (item.hasImprovement(stack, slot, "lubricant_dispenser")) {
                parts[HammerEffect.reliable.ordinal()].render(pose, consumer, sideLight, overlay);
            }
        }
    }
}
