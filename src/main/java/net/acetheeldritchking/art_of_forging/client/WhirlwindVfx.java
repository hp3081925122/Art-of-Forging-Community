package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * 旋风巨斧 3D 世界刀光渲染工具：
 * 回旋双层圆盘斩痕与第一人称横扫弧光；贴图为白色，由顶点色按斧头材料染色（见 WhirlwindColor）。
 */
@OnlyIn(Dist.CLIENT)
public final class WhirlwindVfx {
    public static final ResourceLocation SLASH = tex("whirlwind_slash");
    public static final ResourceLocation SLASH_GLOW = tex("whirlwind_slash_glow");
    public static final ResourceLocation ARC_STRIP = tex("whirlwind_arc_strip");
    public static final ResourceLocation ARC_STRIP_GLOW = tex("whirlwind_arc_strip_glow");

    private WhirlwindVfx() {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(ArtOfForging.MOD_ID, "textures/effect/" + name + ".png");
    }

    public static RenderType additive(ResourceLocation texture) {
        if (texture.equals(SLASH)) {
            return RenderType.eyes(SLASH_GLOW);
        }
        if (texture.equals(ARC_STRIP)) {
            return RenderType.eyes(ARC_STRIP_GLOW);
        }
        return RenderType.eyes(texture);
    }

    private static void vtx(PoseStack.Pose pose, VertexConsumer vc, Vec3 p, float u, float v, float r, float g, float b, float a) {
        vc.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z)
                .color(Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F), Mth.clamp(b, 0.0F, 1.0F), Mth.clamp(a, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    private static void quadTwoSided(PoseStack.Pose pose, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                     float u0, float v0, float u1, float v1, float r, float g, float bl, float alpha) {
        vtx(pose, vc, a, u0, v0, r, g, bl, alpha);
        vtx(pose, vc, b, u1, v0, r, g, bl, alpha);
        vtx(pose, vc, c, u1, v1, r, g, bl, alpha);
        vtx(pose, vc, d, u0, v1, r, g, bl, alpha);
        vtx(pose, vc, d, u0, v1, r, g, bl, alpha);
        vtx(pose, vc, c, u1, v1, r, g, bl, alpha);
        vtx(pose, vc, b, u1, v0, r, g, bl, alpha);
        vtx(pose, vc, a, u0, v0, r, g, bl, alpha);
    }

    /**
     * 绘制第一人称视角下的纯白色宽幅弧形斩光。
     */
    public static void drawWhiteSlashArc(PoseStack ps, MultiBufferSource buffers, float bodyYaw, double centerY, double forwardShift,
                                         double innerR, double outerR, float pitchXDeg, float tiltZDeg,
                                         float startDeg, float endDeg, float k, Vector3f color) {
        float sweepProgress = Mth.clamp(k * 3.20F, 0.0F, 1.0F);
        float fade = k < 0.45F ? 1.0F : Mth.clamp((1.0F - k) / 0.55F, 0.0F, 1.0F);
        float currentEnd = Mth.lerp(sweepProgress, startDeg, endDeg);
        float tailStart = Mth.lerp(Mth.clamp((k - 0.18F) * 1.15F, 0.0F, 0.65F), startDeg, endDeg);
        if (fade <= 0.01F || Math.abs(currentEnd - tailStart) <= 2.0F) {
            return;
        }
        ps.pushPose();
        ps.translate(0.0D, centerY, 0.0D);
        ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        ps.translate(0.0D, 0.0D, forwardShift);
        ps.mulPose(Axis.ZP.rotationDegrees(tiltZDeg));
        ps.mulPose(Axis.XP.rotationDegrees(pitchXDeg));

        int segments = 20;
        PoseStack.Pose pose = ps.last();
        VertexConsumer vcBase = buffers.getBuffer(RenderType.entityTranslucent(ARC_STRIP));
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments;
            float t1 = (i + 1) / (float) segments;
            float a0 = Mth.lerp(t0, tailStart, currentEnd) * Mth.DEG_TO_RAD;
            float a1 = Mth.lerp(t1, tailStart, currentEnd) * Mth.DEG_TO_RAD;
            double w0 = 0.28D + 0.72D * Math.sin(Math.PI * Math.pow(t0, 0.72D));
            double w1 = 0.28D + 0.72D * Math.sin(Math.PI * Math.pow(t1, 0.72D));
            double rIn0 = outerR - (outerR - innerR) * w0;
            double rIn1 = outerR - (outerR - innerR) * w1;

            Vec3 in0 = new Vec3(Math.sin(a0) * rIn0, 0.0D, Math.cos(a0) * rIn0);
            Vec3 out0 = new Vec3(Math.sin(a0) * outerR, 0.0D, Math.cos(a0) * outerR);
            Vec3 out1 = new Vec3(Math.sin(a1) * outerR, 0.0D, Math.cos(a1) * outerR);
            Vec3 in1 = new Vec3(Math.sin(a1) * rIn1, 0.0D, Math.cos(a1) * rIn1);

            quadTwoSided(pose, vcBase, in0, in1, out1, out0, t0, 0.0F, t1, 1.0F, 0.98F * color.x, 0.99F * color.y, color.z, 0.94F * fade);
        }

        VertexConsumer vcGlow = buffers.getBuffer(additive(ARC_STRIP));
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments;
            float t1 = (i + 1) / (float) segments;
            float a0 = Mth.lerp(t0, tailStart, currentEnd) * Mth.DEG_TO_RAD;
            float a1 = Mth.lerp(t1, tailStart, currentEnd) * Mth.DEG_TO_RAD;
            double w0 = 0.24D + 0.56D * Math.sin(Math.PI * Math.pow(t0, 0.72D));
            double w1 = 0.24D + 0.56D * Math.sin(Math.PI * Math.pow(t1, 0.72D));
            double rIn0 = outerR - (outerR - innerR) * w0;
            double rIn1 = outerR - (outerR - innerR) * w1;

            Vec3 in0 = new Vec3(Math.sin(a0) * rIn0, 0.015D, Math.cos(a0) * rIn0);
            Vec3 out0 = new Vec3(Math.sin(a0) * (outerR + 0.06D), 0.015D, Math.cos(a0) * (outerR + 0.06D));
            Vec3 out1 = new Vec3(Math.sin(a1) * (outerR + 0.06D), 0.015D, Math.cos(a1) * (outerR + 0.06D));
            Vec3 in1 = new Vec3(Math.sin(a1) * rIn1, 0.015D, Math.cos(a1) * rIn1);

            quadTwoSided(pose, vcGlow, in0, in1, out1, out0, t0, 0.0F, t1, 1.0F, 0.96F * color.x * fade, 0.98F * color.y * fade, color.z * fade, 1.0F);
        }
        ps.popPose();
    }

    /**
     * 绘制第三人称视角下的高速旋转纯白色圆盘刀光。
     */
    public static void drawWhiteSlashDisc(PoseStack ps, MultiBufferSource buffers, double yOffset, float radius, float spinDeg,
                                          float tiltX, float tiltZ, float alpha, boolean silverAccent, Vector3f color) {
        if (alpha <= 0.01F || radius <= 0.05F) {
            return;
        }
        ps.pushPose();
        ps.translate(0.0D, yOffset, 0.0D);
        ps.mulPose(Axis.XP.rotationDegrees(tiltX));
        ps.mulPose(Axis.ZP.rotationDegrees(tiltZ));
        ps.mulPose(Axis.YP.rotationDegrees(spinDeg));
        PoseStack.Pose pose = ps.last();

        Vec3 a = new Vec3(-radius, 0.0D, -radius);
        Vec3 b = new Vec3(radius, 0.0D, -radius);
        Vec3 c = new Vec3(radius, 0.0D, radius);
        Vec3 d = new Vec3(-radius, 0.0D, radius);

        // 内层斩盘略暗，形成内外两层的层次
        float shade = silverAccent ? 0.86F : 1.0F;
        float r = color.x * shade;
        float g = color.y * shade;
        float bl = color.z * shade;
        quadTwoSided(pose, buffers.getBuffer(RenderType.entityTranslucent(SLASH)),
                a, b, c, d, 0.0F, 0.0F, 1.0F, 1.0F, r, g, bl, 0.90F * alpha);
        quadTwoSided(pose, buffers.getBuffer(additive(SLASH)),
                a.add(0.0D, 0.015D, 0.0D), b.add(0.0D, 0.015D, 0.0D),
                c.add(0.0D, 0.015D, 0.0D), d.add(0.0D, 0.015D, 0.0D),
                0.0F, 0.0F, 1.0F, 1.0F, r * alpha, g * alpha, bl * alpha, 1.0F);
        ps.popPose();
    }
}
