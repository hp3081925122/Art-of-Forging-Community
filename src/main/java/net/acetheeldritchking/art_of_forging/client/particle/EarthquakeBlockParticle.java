package net.acetheeldritchking.art_of_forging.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.particle.EarthquakeBlockParticleOption;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * 「劈山」震出真实地表方块 3D 视觉粒子：
 * 在不破坏真实地形的前提下，以地表真实 BlockState（含草皮群系着色与完整六面光照）
 * 模拟地壳沿劈山路径轰然向外翻涌震起、短暂悬停微颤后沉降回地下的视觉效果。
 */
@OnlyIn(Dist.CLIENT)
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EarthquakeBlockParticle extends Particle {
    private final BlockState blockState;
    private final double baseY;
    private final float riseHeight;
    private final float targetTiltX;
    private final float targetTiltZ;
    private final float yaw;
    private final float blockScale;
    private final long renderSeed;

    protected EarthquakeBlockParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            BlockState blockState,
            int duration,
            float riseHeight,
            float tiltX,
            float tiltZ,
            float yaw,
            float scale
    ) {
        super(level, x, y, z);
        this.blockState = (blockState.isAir() || blockState.getRenderShape() != RenderShape.MODEL)
                ? Blocks.STONE.defaultBlockState()
                : blockState;
        this.baseY = y;
        this.lifetime = Math.max(10, duration);
        this.riseHeight = riseHeight;
        this.targetTiltX = tiltX;
        this.targetTiltZ = tiltZ;
        this.yaw = yaw;
        this.blockScale = Mth.clamp(scale, 0.55F, 1.35F);
        this.renderSeed = this.random.nextLong();
        this.gravity = 0.0F;
        this.hasPhysics = false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer ignoredConsumer, Camera camera, float partialTicks) {
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);

        // 分段震地曲线：0~0.22 爆发顶出 -> 0.22~0.66 隆起悬停微颤 -> 0.66~1.00 加速沉回地下
        float heightOffset;
        float tiltFactor;
        float scaleFactor;
        if (progress < 0.22F) {
            float t = progress / 0.22F;
            // 带轻微过冲弹性的爆发顶起
            float ease = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            heightOffset = Mth.lerp(ease, -0.58F, this.riseHeight);
            tiltFactor = Mth.lerp(ease, 0.25F, 1.0F);
            scaleFactor = Mth.lerp(ease, 0.78F, 1.0F);
        } else if (progress < 0.66F) {
            float t = (progress - 0.22F) / 0.44F;
            // 震起后伴随轻微余震抖动与缓慢回压
            float tremor = Mth.sin(t * Mth.TWO_PI * 3.0F) * 0.035F * (1.0F - t);
            heightOffset = this.riseHeight * Mth.lerp(t, 1.0F, 0.88F) + tremor;
            tiltFactor = Mth.lerp(t, 1.0F, 1.08F);
            scaleFactor = 1.0F;
        } else {
            float t = (progress - 0.66F) / 0.34F;
            float fallEase = t * t;
            heightOffset = Mth.lerp(fallEase, this.riseHeight * 0.88F, -0.68F);
            tiltFactor = Mth.lerp(fallEase, 1.08F, 0.55F);
            scaleFactor = Mth.lerp(fallEase, 1.0F, 0.72F);
        }

        Vec3 camPos = camera.getPosition();
        double renderX = this.x - camPos.x();
        double renderY = (this.baseY + heightOffset) - camPos.y();
        double renderZ = this.z - camPos.z();

        PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        poseStack.translate(renderX, renderY, renderZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-this.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(this.targetTiltX * tiltFactor));
        poseStack.mulPose(Axis.ZP.rotationDegrees(this.targetTiltZ * tiltFactor));

        float finalScale = this.blockScale * scaleFactor;
        poseStack.scale(finalScale, finalScale, finalScale);
        // 居中对齐，使旋转围绕方块几何中心进行
        poseStack.translate(-0.5D, -0.5D, -0.5D);

        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        // 从地表上方空气格采样光照与群系色，避免震起方块陷入地下发黑，同时保留草方块群系绿
        BlockPos lightSamplePos = BlockPos.containing(this.x, Math.max(this.baseY + 0.85D, this.baseY + heightOffset + 0.45D), this.z);
        BakedModel model = dispatcher.getBlockModel(this.blockState);
        @SuppressWarnings("deprecation")
        RenderType renderType = ItemBlockRenderTypes.getMovingBlockRenderType(this.blockState);
        VertexConsumer blockConsumer = bufferSource.getBuffer(renderType);

        dispatcher.getModelRenderer().tesselateBlock(
                this.level,
                model,
                this.blockState,
                lightSamplePos,
                poseStack,
                blockConsumer,
                false,
                RandomSource.create(this.renderSeed),
                this.renderSeed,
                OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY,
                renderType
        );
        bufferSource.endBatch(renderType);
        poseStack.popPose();
    }

    @OnlyIn(Dist.CLIENT)
    @ParametersAreNonnullByDefault
    public static class Provider implements ParticleProvider<EarthquakeBlockParticleOption> {
        @Override
        public Particle createParticle(
                EarthquakeBlockParticleOption option,
                ClientLevel level,
                double x,
                double y,
                double z,
                double dx,
                double dy,
                double dz
        ) {
            BlockState state = Block.stateById(option.blockStateId());
            return new EarthquakeBlockParticle(
                    level,
                    x,
                    y,
                    z,
                    state,
                    option.duration(),
                    option.riseHeight(),
                    option.tiltX(),
                    option.tiltZ(),
                    option.yaw(),
                    option.scale()
            );
        }
    }
}
