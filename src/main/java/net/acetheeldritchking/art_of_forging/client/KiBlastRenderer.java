package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.WhirlwindColor;
import net.acetheeldritchking.art_of_forging.networking.packet.KiBlastS2CPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 元气弹客户端渲染：用自绘贴图的面向镜头光球 + 渐隐拖尾 + 命中扩散光环表现，不使用原版粒子。
 * 弹体位置由客户端按服务端下发的初速度自行推进，命中或消失由服务端数据包通知。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, value = Dist.CLIENT)
public final class KiBlastRenderer {
    private static final ResourceLocation CORE = new ResourceLocation(ArtOfForging.MOD_ID, "textures/effect/ki_blast_core.png");
    private static final ResourceLocation RING = new ResourceLocation(ArtOfForging.MOD_ID, "textures/effect/ki_blast_ring.png");
    /** 客户端兜底寿命（刻），防止丢包时弹体残留 */
    private static final int MAX_CLIENT_LIFE = 30;
    /** 拖尾记录的历史位置数量 */
    private static final int TRAIL_LENGTH = 5;
    /** 命中光环持续时间（刻） */
    private static final int BURST_TICKS = 7;

    private static final Int2ObjectMap<Blast> BLASTS = new Int2ObjectOpenHashMap<>();
    private static final List<Burst> BURSTS = new ArrayList<>();

    private KiBlastRenderer() {
    }

    private static final class Blast {
        Vec3 prevPos;
        Vec3 pos;
        final Vec3 velocity;
        final Vector3f color;
        final ArrayDeque<Vec3> trail = new ArrayDeque<>();
        int age;

        Blast(Vec3 pos, Vec3 velocity, Vector3f color) {
            this.prevPos = pos;
            this.pos = pos;
            this.velocity = velocity;
            this.color = color;
        }
    }

    private static final class Burst {
        final Vec3 pos;
        final Vector3f color;
        int age;

        Burst(Vec3 pos, Vector3f color) {
            this.pos = pos;
            this.color = color;
        }
    }

    public static void handlePacket(KiBlastS2CPacket packet) {
        switch (packet.getAction()) {
            case KiBlastS2CPacket.ACTION_SPAWN -> BLASTS.put(packet.getId(),
                    new Blast(packet.getPos(), packet.getVelocity(), WhirlwindColor.toVfxColor(packet.getRgb())));
            case KiBlastS2CPacket.ACTION_BURST -> {
                Blast blast = BLASTS.remove(packet.getId());
                Vector3f color = blast != null ? blast.color : WhirlwindColor.toVfxColor(packet.getRgb());
                BURSTS.add(new Burst(packet.getPos(), color));
            }
            default -> BLASTS.remove(packet.getId());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            BLASTS.clear();
            BURSTS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        Iterator<Blast> it = BLASTS.values().iterator();
        while (it.hasNext()) {
            Blast blast = it.next();
            if (++blast.age > MAX_CLIENT_LIFE) {
                it.remove();
                continue;
            }
            blast.trail.addFirst(blast.pos);
            while (blast.trail.size() > TRAIL_LENGTH) {
                blast.trail.removeLast();
            }
            blast.prevPos = blast.pos;
            blast.pos = blast.pos.add(blast.velocity);
        }
        BURSTS.removeIf(b -> ++b.age > BURST_TICKS);
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || (BLASTS.isEmpty() && BURSTS.isEmpty())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        float partial = event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        VertexConsumer core = buffers.getBuffer(RenderType.eyes(CORE));
        for (Blast blast : BLASTS.values()) {
            Vec3 at = blast.prevPos.lerp(blast.pos, partial);
            float pulse = 1.0F + 0.08F * Mth.sin((blast.age + partial) * 1.6F);
            // 外层柔光 + 内层亮核
            billboard(ps, core, camera, at.subtract(cam), 0.62F * pulse, blast.color, 0.45F);
            billboard(ps, core, camera, at.subtract(cam), 0.34F * pulse, whiten(blast.color, 0.55F), 1.0F);
            // 拖尾：越往后越小越淡
            int i = 0;
            for (Vec3 p : blast.trail) {
                i++;
                float k = 1.0F - i / (float) (TRAIL_LENGTH + 1);
                Vec3 tp = p.add(blast.velocity.scale(partial * 0.5D));
                billboard(ps, core, camera, tp.subtract(cam), 0.32F * k, blast.color, 0.55F * k);
            }
        }
        buffers.endBatch(RenderType.eyes(CORE));

        if (!BURSTS.isEmpty()) {
            VertexConsumer ring = buffers.getBuffer(RenderType.eyes(RING));
            for (Burst burst : BURSTS) {
                float k = Mth.clamp((burst.age + partial) / BURST_TICKS, 0.0F, 1.0F);
                float fade = 1.0F - k;
                billboard(ps, ring, camera, burst.pos.subtract(cam), 0.35F + 1.25F * k, burst.color, fade);
                billboard(ps, ring, camera, burst.pos.subtract(cam), 0.2F + 0.6F * k, whiten(burst.color, 0.5F), fade * fade);
            }
            buffers.endBatch(RenderType.eyes(RING));
        }
    }

    private static Vector3f whiten(Vector3f c, float mix) {
        return new Vector3f(c.x + (1.0F - c.x) * mix, c.y + (1.0F - c.y) * mix, c.z + (1.0F - c.z) * mix);
    }

    /**
     * 在指定相对镜头位置绘制一块面向镜头的方形贴片（加色混合，亮度 = 颜色 × 透明度）。
     */
    private static void billboard(PoseStack ps, VertexConsumer vc, Camera camera, Vec3 rel, float size,
                                  Vector3f color, float alpha) {
        if (alpha <= 0.01F || size <= 0.001F) {
            return;
        }
        ps.pushPose();
        ps.translate(rel.x, rel.y, rel.z);
        ps.mulPose(camera.rotation());
        PoseStack.Pose pose = ps.last();
        float r = color.x * alpha;
        float g = color.y * alpha;
        float b = color.z * alpha;
        // eyes 渲染类型开启了背面剔除，正反两面都画，保证任何朝向都能看见
        vtx(pose, vc, -size, -size, 0.0F, 1.0F, r, g, b, alpha);
        vtx(pose, vc, size, -size, 1.0F, 1.0F, r, g, b, alpha);
        vtx(pose, vc, size, size, 1.0F, 0.0F, r, g, b, alpha);
        vtx(pose, vc, -size, size, 0.0F, 0.0F, r, g, b, alpha);
        vtx(pose, vc, -size, size, 0.0F, 0.0F, r, g, b, alpha);
        vtx(pose, vc, size, size, 1.0F, 0.0F, r, g, b, alpha);
        vtx(pose, vc, size, -size, 1.0F, 1.0F, r, g, b, alpha);
        vtx(pose, vc, -size, -size, 0.0F, 1.0F, r, g, b, alpha);
        ps.popPose();
    }

    private static void vtx(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float u, float v,
                            float r, float g, float b, float a) {
        vc.vertex(pose.pose(), x, y, 0.0F)
                .color(Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F), Mth.clamp(b, 0.0F, 1.0F), Mth.clamp(a, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
                .endVertex();
    }
}
