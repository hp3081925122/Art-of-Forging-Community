package net.acetheeldritchking.art_of_forging.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.particle.MountainCleaveSlashParticleOption;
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
 * 「劈山」玄夜寒钢垂直纵斩像素刀光粒子：
 * 从高空向下猛劈入地，采用主竖刃与双翼微倾 V 形刃面组合，
 * 确保第一人称正视与第三人称侧视均呈现厚重凌厉的开山寒芒。
 */
@OnlyIn(Dist.CLIENT)
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class MountainCleaveSlashParticle extends TextureSheetParticle {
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
            return "AOF_MOUNTAIN_CLEAVE_SLASH";
        }
    };

    private static final DustParticleOptions FROST_SPARK =
            new DustParticleOptions(new Vector3f(0.769F, 0.918F, 1.0F), 0.70F);
    private static final DustParticleOptions NIGHT_BLUE_SPARK =
            new DustParticleOptions(new Vector3f(0.341F, 0.478F, 0.612F), 0.85F);

    private final SpriteSet sprites;
    private final float yaw;
    private final float baseScale;

    protected MountainCleaveSlashParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            SpriteSet sprites,
            int duration,
            float yaw,
            float scale
    ) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.lifetime = Math.max(5, duration);
        this.yaw = yaw;
        this.baseScale = scale;
        this.quadSize = scale * 0.5F;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
        this.alpha = 1.0F;
        this.gravity = 0.0F;
        this.hasPhysics = false;

        // 劈砍瞬间向前猛然压进并贴地收势
        float yawRad = yaw * Mth.DEG_TO_RAD;
        this.xd = -Mth.sin(yawRad) * 0.24D;
        this.yd = -0.05D;
        this.zd = Mth.cos(yawRad) * 0.24D;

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
        this.xd *= 0.68D;
        this.yd *= 0.68D;
        this.zd *= 0.68D;

        this.setSpriteFromAge(this.sprites);

        if (this.age <= 3) {
            spawnFrostSparks();
        }
    }

    private void spawnFrostSparks() {
        float yawRad = this.yaw * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(yawRad);
        double fwdZ = Mth.cos(yawRad);
        for (int i = 0; i < 3; i++) {
            double forward = (this.random.nextDouble() - 0.1D) * this.baseScale * 0.55D;
            double vert = (this.random.nextDouble() - 0.45D) * this.baseScale * 0.65D;
            double side = (this.random.nextDouble() - 0.5D) * 0.35D;
            this.level.addParticle(
                    i == 0 ? FROST_SPARK : NIGHT_BLUE_SPARK,
                    this.x + fwdX * forward - fwdZ * side,
                    this.y + vert,
                    this.z + fwdZ * forward + fwdX * side,
                    0.0D,
                    0.02D,
                    0.0D
            );
        }
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTicks) {
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);
        float alphaNow = progress < 0.58F ? 1.0F : Mth.clamp(1.0F - (progress - 0.58F) / 0.42F, 0.0F, 1.0F);
        if (alphaNow <= 0.01F) {
            return;
        }

        // 初段猛然劈开拉长，后段微扩消散
        float growth = progress < 0.25F
                ? Mth.lerp(progress / 0.25F, 0.72F, 1.06F)
                : Mth.lerp((progress - 0.25F) / 0.75F, 1.06F, 1.22F);
        float halfHeight = this.baseScale * 0.54F * growth;
        float halfDepth = this.baseScale * 0.52F * growth;

        // 纵劈俯冲旋转：从头顶高举(-24°)迅猛劈入地面(+16°)
        float cleavePitch = Mth.lerp(easeOutQuad(progress), -24.0F, 16.0F);

        Vec3 camPos = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());

        // 主竖直刃面 + 左右微张 13° 的双翼刃面（前端锋刃重合，解决第一人称正视纸片变细问题）
        emitVerticalBlade(consumer, cx, cy, cz, cleavePitch, 0.0F, halfHeight, halfDepth, alphaNow);
        emitVerticalBlade(consumer, cx, cy, cz, cleavePitch, 13.0F, halfHeight * 0.96F, halfDepth * 0.96F, alphaNow * 0.78F);
        emitVerticalBlade(consumer, cx, cy, cz, cleavePitch, -13.0F, halfHeight * 0.96F, halfDepth * 0.96F, alphaNow * 0.78F);
    }

    private void emitVerticalBlade(
            VertexConsumer consumer,
            float cx,
            float cy,
            float cz,
            float cleavePitch,
            float wingRollDeg,
            float halfH,
            float halfZ,
            float alphaVal
    ) {
        Quaternionf rot = new Quaternionf();
        rot.mul(Axis.YP.rotationDegrees(-this.yaw));
        rot.mul(Axis.XP.rotationDegrees(cleavePitch));
        if (wingRollDeg != 0.0F) {
            rot.mul(Axis.ZP.rotationDegrees(wingRollDeg));
        }

        // 贴图右侧(u1)为月牙外凸前锋 -> 对应本地 +Z(远离玩家)；左侧(u0)为内凹弧口 -> 本地 -Z(靠近玩家)
        // 贴图顶部(v0)为高空 +Y；底部(v1)为劈入大地 -Y
        Vector3f[] corners = new Vector3f[]{
                new Vector3f(0.0F, halfH, halfZ),
                new Vector3f(0.0F, -halfH, halfZ),
                new Vector3f(0.0F, -halfH, -halfZ),
                new Vector3f(0.0F, halfH, -halfZ)
        };
        for (Vector3f corner : corners) {
            rot.transform(corner);
            corner.add(cx, cy, cz);
        }

        float uBack = this.getU0();
        float uFront = this.getU1();
        float vTop = this.getV0();
        float vBottom = this.getV1();
        int light = LightTexture.FULL_BRIGHT;

        consumer.vertex(corners[0].x(), corners[0].y(), corners[0].z()).uv(uFront, vTop).color(this.rCol, this.gCol, this.bCol, alphaVal).uv2(light).endVertex();
        consumer.vertex(corners[1].x(), corners[1].y(), corners[1].z()).uv(uFront, vBottom).color(this.rCol, this.gCol, this.bCol, alphaVal).uv2(light).endVertex();
        consumer.vertex(corners[2].x(), corners[2].y(), corners[2].z()).uv(uBack, vBottom).color(this.rCol, this.gCol, this.bCol, alphaVal).uv2(light).endVertex();
        consumer.vertex(corners[3].x(), corners[3].y(), corners[3].z()).uv(uBack, vTop).color(this.rCol, this.gCol, this.bCol, alphaVal).uv2(light).endVertex();
    }

    private static float easeOutQuad(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    @OnlyIn(Dist.CLIENT)
    @ParametersAreNonnullByDefault
    public static class Provider implements ParticleProvider<MountainCleaveSlashParticleOption> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                MountainCleaveSlashParticleOption option,
                ClientLevel level,
                double x,
                double y,
                double z,
                double dx,
                double dy,
                double dz
        ) {
            return new MountainCleaveSlashParticle(
                    level,
                    x,
                    y,
                    z,
                    this.sprites,
                    option.duration(),
                    option.yaw(),
                    option.scale()
            );
        }
    }
}
