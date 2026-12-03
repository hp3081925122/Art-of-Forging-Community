package net.acetheeldritchking.art_of_forging.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.particle.CloudSeverSlashParticleOption;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * 「截云」猩红月牙像素刀光客户端粒子：
 * 原地近战挥砍展开（非弹射物），按交替斜角（右上→左下 / 左上→右下）渲染自发光 4 帧原生像素月牙，
 * 外凸锋刃朝向前方（远离玩家），内凹弧口面向玩家一侧，并同步镜像 UV 与扫过动势。
 */
@OnlyIn(Dist.CLIENT)
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CloudSeverSlashParticle extends TextureSheetParticle {
    private static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder bufferBuilder, TextureManager textureManager) {
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
        }

        @Override
        public String toString() {
            return "AOF_CLOUD_SEVER_SLASH";
        }
    };

    private static final DustParticleOptions CRIMSON_SPARK =
            new DustParticleOptions(new Vector3f(0.855F, 0.227F, 0.227F), 0.65F);
    private static final DustParticleOptions HOT_PINK_SPARK =
            new DustParticleOptions(new Vector3f(0.988F, 0.490F, 0.490F), 0.50F);

    private final SpriteSet sprites;
    private final boolean reverse;
    private final float pitch;
    private final float yaw;
    private final float roll;
    private final float baseScale;

    protected CloudSeverSlashParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            SpriteSet sprites,
            int duration,
            boolean reverse,
            float pitch,
            float yaw,
            float roll,
            float scale
    ) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.lifetime = Math.max(4, duration);
        this.reverse = reverse;
        this.pitch = pitch;
        this.yaw = yaw;
        this.roll = roll;
        this.baseScale = scale;
        this.quadSize = scale * 0.5F;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
        this.alpha = 1.0F;
        this.gravity = 0.0F;
        this.hasPhysics = false;

        // 仅给予极轻微的近战挥斩前探微移（快速衰减，保持贴身挥砍而非飞出弹射物）
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
        this.xd = forward.x * 0.08D;
        this.yd = forward.y * 0.08D;
        this.zd = forward.z * 0.08D;

        this.setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return RENDER_TYPE;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.x += this.xd;
        this.y += this.yd;
        this.z += this.zd;
        this.xd *= 0.65D;
        this.yd *= 0.65D;
        this.zd *= 0.65D;

        this.setSpriteFromAge(this.sprites);

        // 前两帧沿斜月牙两翼撒出少量村正式猩红像素火星
        if (this.age <= 2) {
            spawnArcSparks();
        }
    }

    private void spawnArcSparks() {
        float yawRad = this.yaw * Mth.DEG_TO_RAD;
        float rollRad = this.roll * Mth.DEG_TO_RAD;
        float halfSpan = this.baseScale * 0.44F;
        double rightX = -Mth.cos(yawRad);
        double rightZ = -Mth.sin(yawRad);
        for (int i = 0; i < 2; i++) {
            float side = (this.random.nextFloat() * 2.0F - 1.0F) * halfSpan;
            double px = this.x + rightX * side * Mth.cos(rollRad);
            double py = this.y - side * Mth.sin(rollRad) + (this.random.nextDouble() - 0.5D) * 0.1D;
            double pz = this.z + rightZ * side * Mth.cos(rollRad);
            this.level.addParticle(i == 0 ? CRIMSON_SPARK : HOT_PINK_SPARK, px, py, pz, 0.0D, 0.01D, 0.0D);
        }
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTicks) {
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);
        float alphaNow = progress < 0.60F ? 1.0F : Mth.clamp(1.0F - (progress - 0.60F) / 0.40F, 0.0F, 1.0F);
        if (alphaNow <= 0.01F) {
            return;
        }

        // 初段凌厉展开，末尾微幅舒展
        float growth = progress < 0.25F
                ? Mth.lerp(progress / 0.25F, 0.80F, 1.04F)
                : Mth.lerp((progress - 0.25F) / 0.75F, 1.04F, 1.18F);
        float halfW = this.baseScale * 0.54F * growth;
        float halfL = this.baseScale * 0.50F * growth;

        // 沿挥砍方向做弧形扫过偏转：右上→左下自右向左扫，左上→右下自左向右扫
        float sweepYawOffset = this.reverse
                ? Mth.lerp(progress, 18.0F, -14.0F)
                : Mth.lerp(progress, -18.0F, 14.0F);

        Quaternionf rotation = new Quaternionf();
        rotation.mul(Axis.YP.rotationDegrees(-this.yaw));
        rotation.mul(Axis.XP.rotationDegrees(this.pitch));
        rotation.mul(Axis.ZP.rotationDegrees(this.roll));
        rotation.mul(Axis.YP.rotationDegrees(sweepYawOffset));

        Vec3 camPos = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());

        // 本地 XZ 平面：+Z 为前进方向(远离玩家)采样 v0(外凸锋刃)；-Z 为玩家侧采样 v1(内凹弧口)
        // +X 为玩家左侧，-X 为玩家右侧；reverse 时左右镜像 UV
        Vector3f[] corners = new Vector3f[]{
                new Vector3f(halfW, 0.0F, halfL),
                new Vector3f(-halfW, 0.0F, halfL),
                new Vector3f(-halfW, 0.0F, -halfL),
                new Vector3f(halfW, 0.0F, -halfL)
        };
        for (Vector3f corner : corners) {
            rotation.transform(corner);
            corner.add(cx, cy, cz);
        }

        float uLeft = this.reverse ? this.getU1() : this.getU0();
        float uRight = this.reverse ? this.getU0() : this.getU1();
        float vFront = this.getV0();
        float vBack = this.getV1();
        int light = LightTexture.FULL_BRIGHT;

        consumer.vertex(corners[0].x(), corners[0].y(), corners[0].z()).uv(uLeft, vFront).color(this.rCol, this.gCol, this.bCol, alphaNow).uv2(light).endVertex();
        consumer.vertex(corners[1].x(), corners[1].y(), corners[1].z()).uv(uRight, vFront).color(this.rCol, this.gCol, this.bCol, alphaNow).uv2(light).endVertex();
        consumer.vertex(corners[2].x(), corners[2].y(), corners[2].z()).uv(uRight, vBack).color(this.rCol, this.gCol, this.bCol, alphaNow).uv2(light).endVertex();
        consumer.vertex(corners[3].x(), corners[3].y(), corners[3].z()).uv(uLeft, vBack).color(this.rCol, this.gCol, this.bCol, alphaNow).uv2(light).endVertex();
    }

    @OnlyIn(Dist.CLIENT)
    @ParametersAreNonnullByDefault
    public static class Provider implements ParticleProvider<CloudSeverSlashParticleOption> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                CloudSeverSlashParticleOption option,
                ClientLevel level,
                double x,
                double y,
                double z,
                double dx,
                double dy,
                double dz
        ) {
            return new CloudSeverSlashParticle(
                    level,
                    x,
                    y,
                    z,
                    this.sprites,
                    option.duration(),
                    option.reverse(),
                    option.pitch(),
                    option.yaw(),
                    option.roll(),
                    option.scale()
            );
        }
    }
}
