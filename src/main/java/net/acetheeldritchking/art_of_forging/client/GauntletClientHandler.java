package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.GauntletFlurryEffect;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.GauntletActionS2CPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.GauntletHoldC2SPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 拳套客户端综合控制器：
 * 负责左键长按输入拦截与同步、第一人称蓄力/出拳/冲拳手部动画、第三人称双拳格斗与冲锋姿态，
 * 以及按拳面材质动态染色的 3D 冲击波环与破风速度线世界特效渲染。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, value = Dist.CLIENT)
public final class GauntletClientHandler {
    // 出拳动画与冲击波持续时间（tick）
    private static final int PUNCH_ANIM_DURATION = 6;
    private static final int PUNCH_VFX_DURATION = 7;
    private static final int DASH_VFX_DURATION = 9;

    // 灰度可染色拳风特效贴图
    private static final ResourceLocation TEX_RING =
            new ResourceLocation(ArtOfForging.MOD_ID, "textures/effect/gauntlet_ring.png");
    private static final ResourceLocation TEX_STREAK =
            new ResourceLocation(ArtOfForging.MOD_ID, "textures/effect/gauntlet_streak.png");

    // 第三人称拳套格斗、出拳与冲拳自定义手臂姿态
    public static final HumanoidModel.ArmPose GAUNTLET_ARM_POSE = HumanoidModel.ArmPose.create(
            "ART_OF_FORGING_GAUNTLET",
            false,
            GauntletClientHandler::transformArmPose
    );

    // 客户端按实体 ID 维护的动画状态与世界冲击波队列
    private static final Int2ObjectMap<PlayerAnimState> PLAYER_STATES = new Int2ObjectOpenHashMap<>();
    private static final List<PunchBurst> PUNCH_BURSTS = new ArrayList<>();
    private static boolean lastSentHolding = false;
    private static int holdResyncTicker = 0;

    private GauntletClientHandler() {
    }

    /**
     * 为 ModularGauntletItem 创建客户端扩展，挂接第一人称手部动画与第三人称格斗姿态。
     */
    public static IClientItemExtensions createClientExtensions() {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                return GAUNTLET_ARM_POSE;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                                   ItemStack itemInHand, float partialTick,
                                                   float equipProcess, float swingProcess) {
                return applyFirstPersonTransform(poseStack, player, arm, partialTick, equipProcess);
            }
        };
    }

    /**
     * 处理服务端下发的拳套蓄力、连拳与右键冲拳同步数据包。
     */
    public static void handleAction(GauntletActionS2CPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        InteractionHand hand = packet.getHandOrd() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        PlayerAnimState state = PLAYER_STATES.computeIfAbsent(packet.getEntityId(), k -> new PlayerAnimState());
        Entity entity = mc.level.getEntity(packet.getEntityId());
        state.tintRgb = packet.getTintRgb();

        switch (packet.getAction()) {
            case GauntletActionS2CPacket.ACTION_CHARGE_START -> {
                state.charging = true;
                state.chargeHand = hand;
                state.chargeTicks = 0;
                state.maxChargeTicks = Math.max(1, packet.getMaxChargeTicks());
            }
            case GauntletActionS2CPacket.ACTION_CHARGE_STOP -> {
                state.charging = false;
                state.chargeTicks = 0;
            }
            case GauntletActionS2CPacket.ACTION_PUNCH_FIRE -> {
                state.charging = false;
                state.chargeTicks = 0;
                HumanoidArm firedArm = resolveArm(entity, hand);
                if (firedArm == HumanoidArm.RIGHT) {
                    state.rightPunchTicks = 0;
                } else {
                    state.leftPunchTicks = 0;
                }
                Vec3 pos = new Vec3(packet.getX(), packet.getY(), packet.getZ());
                Vec3 dir = new Vec3(packet.getDx(), packet.getDy(), packet.getDz());
                dir = dir.lengthSqr() < 1.0E-5D ? new Vec3(0.0D, 0.0D, 1.0D) : dir.normalize();
                spawnBurst(new PunchBurst(false, packet.getEntityId(), firedArm == HumanoidArm.RIGHT,
                        pos, dir, PUNCH_VFX_DURATION, packet.getTintRgb()));
            }
            case GauntletActionS2CPacket.ACTION_DASH_LAUNCH -> {
                state.charging = false;
                state.chargeTicks = 0;
                state.dashTicks = 0;
                state.dashDuration = Math.max(5, packet.getMaxChargeTicks());
                state.dashArm = resolveArm(entity, hand);
                Vec3 pos = new Vec3(packet.getX(), packet.getY(), packet.getZ());
                Vec3 dir = new Vec3(packet.getDx(), packet.getDy(), packet.getDz());
                dir = dir.lengthSqr() < 1.0E-5D ? new Vec3(0.0D, 0.0D, 1.0D) : dir.normalize();
                state.dashDir = dir;
                spawnBurst(new PunchBurst(true, packet.getEntityId(), state.dashArm == HumanoidArm.RIGHT,
                        pos, dir, DASH_VFX_DURATION, packet.getTintRgb()));
            }
            default -> {
            }
        }
    }

    private static void spawnBurst(PunchBurst burst) {
        if (PUNCH_BURSTS.size() >= 64) {
            PUNCH_BURSTS.remove(0);
        }
        PUNCH_BURSTS.add(burst);
    }

    private static HumanoidArm resolveArm(Entity entity, InteractionHand hand) {
        if (entity instanceof LivingEntity living) {
            HumanoidArm main = living.getMainArm();
            return hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
        }
        return hand == InteractionHand.MAIN_HAND ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
    }

    /**
     * 当玩家手持带拳风连击词条的武器时拦截原版左键普通挥击与挖掘，转由长按蓄力连拳接管。
     */
    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && GauntletFlurryEffect.canHoldPunch(mc.player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /**
     * 客户端每 tick 监听攻击键按住状态并同步至服务端，同时推进各实体动画与冲击波生命周期。
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            PLAYER_STATES.clear();
            PUNCH_BURSTS.clear();
            lastSentHolding = false;
            holdResyncTicker = 0;
            return;
        }

        boolean wantHold = mc.screen == null
                && mc.options.keyAttack.isDown()
                && GauntletFlurryEffect.canHoldPunch(mc.player)
                && !mc.player.isUsingItem()
                && !mc.player.isSpectator();

        if (wantHold != lastSentHolding) {
            lastSentHolding = wantHold;
            holdResyncTicker = 0;
            AoFPackets.sendToServer(new GauntletHoldC2SPacket(wantHold));
        } else if (wantHold) {
            holdResyncTicker++;
            if (holdResyncTicker >= 15) {
                holdResyncTicker = 0;
                PlayerAnimState local = PLAYER_STATES.get(mc.player.getId());
                if (local == null || (!local.charging && local.rightPunchTicks < 0 && local.leftPunchTicks < 0)) {
                    AoFPackets.sendToServer(new GauntletHoldC2SPacket(true));
                }
            }
        }

        if (mc.isPaused()) {
            return;
        }

        Iterator<Int2ObjectMap.Entry<PlayerAnimState>> stateIt = PLAYER_STATES.int2ObjectEntrySet().iterator();
        while (stateIt.hasNext()) {
            Int2ObjectMap.Entry<PlayerAnimState> entry = stateIt.next();
            Entity ent = mc.level.getEntity(entry.getIntKey());
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) {
                stateIt.remove();
                continue;
            }
            PlayerAnimState st = entry.getValue();
            if (st.charging) {
                ItemStack held = living.getItemInHand(st.chargeHand);
                if (!GauntletFlurryEffect.hasGauntletFlurry(held)) {
                    st.charging = false;
                    st.chargeTicks = 0;
                } else if (st.chargeTicks < st.maxChargeTicks + 4) {
                    st.chargeTicks++;
                }
            }
            if (st.rightPunchTicks >= 0) {
                st.rightPunchTicks++;
                if (st.rightPunchTicks >= PUNCH_ANIM_DURATION) {
                    st.rightPunchTicks = -1;
                }
            }
            if (st.leftPunchTicks >= 0) {
                st.leftPunchTicks++;
                if (st.leftPunchTicks >= PUNCH_ANIM_DURATION) {
                    st.leftPunchTicks = -1;
                }
            }
            if (st.dashTicks >= 0) {
                st.dashTicks++;
                if (st.dashTicks >= st.dashDuration) {
                    st.dashTicks = -1;
                }
            }
            if (!st.charging && st.rightPunchTicks < 0 && st.leftPunchTicks < 0 && st.dashTicks < 0) {
                stateIt.remove();
            }
        }

        Iterator<PunchBurst> burstIt = PUNCH_BURSTS.iterator();
        while (burstIt.hasNext()) {
            PunchBurst burst = burstIt.next();
            burst.age++;
            if (burst.age >= burst.duration) {
                burstIt.remove();
            }
        }
    }

    /**
     * 第一人称手部位置与蓄力、出拳、冲拳突进动画变换。
     */
    public static boolean applyFirstPersonTransform(PoseStack ps, LocalPlayer player, HumanoidArm arm,
                                                    float partialTick, float equipProcess) {
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        PlayerAnimState state = PLAYER_STATES.get(player.getId());
        boolean activeAnim = state != null
                && (state.charging || state.rightPunchTicks >= 0 || state.leftPunchTicks >= 0 || state.dashTicks >= 0);
        float equipDip = activeAnim ? 0.0F : equipProcess * -0.6F;

        float time = player.tickCount + partialTick;
        float idleBobY = Mth.sin(time * 0.10F) * 0.012F;
        float idleBobX = Mth.cos(time * 0.05F) * 0.008F * sign;

        ps.translate(sign * 0.48F + idleBobX, -0.46F + equipDip + idleBobY, -0.68F);

        if (state == null) {
            return true;
        }

        // 冲拳突进动画：出拳手前探扭转直冲，另一手后收护身
        if (state.dashTicks >= 0) {
            float k = Mth.clamp((state.dashTicks + partialTick) / (float) Math.max(1, state.dashDuration), 0.0F, 1.0F);
            float wave = Mth.sin(k * (float) Math.PI);
            if (arm == state.dashArm) {
                float jitter = Mth.sin(time * 2.8F) * 0.012F * wave;
                ps.translate(-sign * 0.24F * wave + jitter, 0.12F * wave, -0.56F * wave);
                ps.mulPose(Axis.XP.rotationDegrees(-24.0F * wave));
                ps.mulPose(Axis.YP.rotationDegrees(sign * 14.0F * wave));
                ps.mulPose(Axis.ZP.rotationDegrees(sign * 36.0F * wave));
            } else {
                ps.translate(sign * 0.10F * wave, -0.08F * wave, 0.16F * wave);
                ps.mulPose(Axis.XP.rotationDegrees(14.0F * wave));
            }
            return true;
        }

        int punchTicks = arm == HumanoidArm.RIGHT ? state.rightPunchTicks : state.leftPunchTicks;
        if (punchTicks >= 0) {
            float age = punchTicks + partialTick;
            float thrust;
            if (age < 1.2F) {
                float t = age / 1.2F;
                thrust = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            } else if (age < 2.1F) {
                thrust = 1.0F - (age - 1.2F) * 0.04F;
            } else {
                float t = Mth.clamp((age - 2.1F) / (PUNCH_ANIM_DURATION - 2.1F), 0.0F, 1.0F);
                thrust = (1.0F - t) * (1.0F - t) * 0.96F;
            }

            float shockJitter = (age >= 1.0F && age <= 2.4F) ? Mth.sin(age * 18.0F) * 0.014F : 0.0F;
            ps.translate(-sign * 0.28F * thrust + shockJitter, 0.14F * thrust, -0.62F * thrust);
            ps.mulPose(Axis.YP.rotationDegrees(sign * 8.0F * thrust));
            ps.mulPose(Axis.XP.rotationDegrees(-20.0F * thrust));
            ps.mulPose(Axis.ZP.rotationDegrees(sign * 34.0F * thrust));
            return true;
        }

        if (state.charging) {
            HumanoidArm chargingArm = resolveArm(player, state.chargeHand);
            float chargeRatio = Mth.clamp((state.chargeTicks + partialTick) / (float) state.maxChargeTicks, 0.0F, 1.0F);
            float ease = 1.0F - (1.0F - chargeRatio) * (1.0F - chargeRatio);
            if (chargingArm == arm) {
                float tremor = Mth.sin(time * 2.4F) * 0.014F * chargeRatio * chargeRatio;
                ps.translate(sign * 0.10F * ease + tremor, -0.06F * ease + tremor * 0.6F, 0.26F * ease);
                ps.mulPose(Axis.YP.rotationDegrees(-sign * 10.0F * ease));
                ps.mulPose(Axis.XP.rotationDegrees(16.0F * ease));
                ps.mulPose(Axis.ZP.rotationDegrees(-sign * 18.0F * ease));
            } else {
                ps.translate(sign * 0.04F * ease, -0.06F * ease, 0.06F * ease);
                ps.mulPose(Axis.XP.rotationDegrees(-6.0F * ease));
            }
        }

        return true;
    }

    /**
     * 第三人称人物模型手臂姿态变换（格斗架势、蓄力转肩、直拳轰出、冲拳破风直刺）。
     */
    private static void transformArmPose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart armPart = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float partialTick = Minecraft.getInstance().getFrameTime();
        float pitch = Mth.clamp(model.head.xRot, -1.15F, 1.15F);
        float headYaw = Mth.clamp(model.head.yRot, -0.85F, 0.85F);

        // 基础拳击格斗架势
        armPart.xRot = armPart.xRot * 0.40F - 0.66F;
        armPart.yRot = -sign * 0.22F;
        armPart.zRot = sign * 0.12F;

        PlayerAnimState state = PLAYER_STATES.get(entity.getId());
        if (state == null) {
            return;
        }

        if (state.dashTicks >= 0) {
            float k = Mth.clamp((state.dashTicks + partialTick) / (float) Math.max(1, state.dashDuration), 0.0F, 1.0F);
            float wave = Mth.sin(k * (float) Math.PI);
            if (arm == state.dashArm) {
                armPart.xRot = Mth.lerp(wave, armPart.xRot, -1.62F + pitch);
                armPart.yRot = Mth.lerp(wave, armPart.yRot, -sign * 0.12F + headYaw * 0.6F);
                armPart.zRot = Mth.lerp(wave, armPart.zRot, -sign * 0.55F);
                model.body.yRot = -sign * 0.40F * wave;
                syncShoulderPivots(model, armPart, -1.15F * wave);
            } else {
                armPart.xRot = Mth.lerp(wave, armPart.xRot, 0.55F);
                armPart.yRot = Mth.lerp(wave, armPart.yRot, sign * 0.25F);
                armPart.zRot = Mth.lerp(wave, armPart.zRot, sign * 0.35F);
            }
            return;
        }

        int punchTicks = arm == HumanoidArm.RIGHT ? state.rightPunchTicks : state.leftPunchTicks;
        if (punchTicks >= 0) {
            float age = punchTicks + partialTick;
            float thrust;
            if (age < 1.2F) {
                float t = age / 1.2F;
                thrust = 1.0F - (1.0F - t) * (1.0F - t);
            } else if (age < 2.2F) {
                thrust = 1.0F;
            } else {
                float t = Mth.clamp((age - 2.2F) / (PUNCH_ANIM_DURATION - 2.2F), 0.0F, 1.0F);
                thrust = (1.0F - t) * (1.0F - t);
            }

            float targetX = -1.56F + pitch;
            float targetY = -sign * 0.16F + headYaw * 0.65F;
            float targetZ = -sign * 0.48F;

            armPart.xRot = Mth.lerp(thrust, armPart.xRot, targetX);
            armPart.yRot = Mth.lerp(thrust, armPart.yRot, targetY);
            armPart.zRot = Mth.lerp(thrust, armPart.zRot, targetZ);
            model.body.yRot = -sign * 0.34F * thrust;
            syncShoulderPivots(model, armPart, -0.85F * thrust);
            return;
        }

        if (state.charging) {
            HumanoidArm chargingArm = resolveArm(entity, state.chargeHand);
            float ratio = Mth.clamp((state.chargeTicks + partialTick) / (float) state.maxChargeTicks, 0.0F, 1.0F);
            float ease = 1.0F - (1.0F - ratio) * (1.0F - ratio);
            if (chargingArm == arm) {
                float tremor = Mth.sin((entity.tickCount + partialTick) * 2.5F) * 0.045F * ratio;
                armPart.xRot = Mth.lerp(ease, armPart.xRot, 0.42F + pitch * 0.30F) + tremor;
                armPart.yRot = Mth.lerp(ease, armPart.yRot, sign * 0.38F);
                armPart.zRot = Mth.lerp(ease, armPart.zRot, sign * 0.32F) + tremor;
                model.body.yRot = sign * 0.28F * ease;
                syncShoulderPivots(model, armPart, 0.55F * ease);
                if (entity instanceof Player p && !GauntletFlurryEffect.isDualWielding(p)) {
                    ModelPart otherArm = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
                    otherArm.xRot = Mth.lerp(ease, otherArm.xRot, -1.05F + pitch * 0.45F);
                    otherArm.yRot = Mth.lerp(ease, otherArm.yRot, sign * 0.32F);
                }
            } else {
                armPart.xRot = Mth.lerp(ease, armPart.xRot, -1.12F + pitch * 0.45F);
                armPart.yRot = Mth.lerp(ease, armPart.yRot, -sign * 0.30F);
            }
        }
    }

    /**
     * 随躯干扭转同步肩关节枢轴，使出拳与冲拳时肩膀随身体自然前探。
     */
    private static void syncShoulderPivots(HumanoidModel<?> model, ModelPart activeArm, float extraZ) {
        float by = model.body.yRot;
        model.rightArm.z = Mth.sin(by) * 5.0F;
        model.rightArm.x = -Mth.cos(by) * 5.0F;
        model.leftArm.z = -Mth.sin(by) * 5.0F;
        model.leftArm.x = Mth.cos(by) * 5.0F;
        activeArm.z += extraZ;
    }

    /**
     * 在世界实体渲染完成后绘制拳口蓄力气环、冲拳缠身破风流光与出拳冲击波特效。
     */
    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        if (PLAYER_STATES.isEmpty() && PUNCH_BURSTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        float partialTick = event.getPartialTick();
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean firstPersonSelf = mc.options.getCameraType().isFirstPerson();
        int selfId = mc.player != null ? mc.player.getId() : -1;

        ps.pushPose();
        ps.translate(-camPos.x, -camPos.y, -camPos.z);

        for (Int2ObjectMap.Entry<PlayerAnimState> entry : PLAYER_STATES.int2ObjectEntrySet()) {
            Entity ent = mc.level.getEntity(entry.getIntKey());
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) {
                continue;
            }
            PlayerAnimState state = entry.getValue();
            boolean isFirstPersonOwner = firstPersonSelf && entry.getIntKey() == selfId;
            if (state.charging) {
                renderChargingRing(living, state, partialTick, isFirstPersonOwner, ps, buffers);
            }
            if (state.dashTicks >= 0 && !isFirstPersonOwner) {
                renderDashBodyAura(living, state, partialTick, ps, buffers, camPos);
            }
        }

        for (PunchBurst burst : PUNCH_BURSTS) {
            float age = burst.age + partialTick;
            if (age > burst.duration) {
                continue;
            }
            boolean isFirstPersonOwner = firstPersonSelf && burst.ownerId == selfId;
            if (burst.isDash) {
                renderDashLaunchWave(burst, age, isFirstPersonOwner, ps, buffers, camPos);
            } else {
                renderPunchWave(burst, age, isFirstPersonOwner, ps, buffers, camPos);
            }
        }

        ps.popPose();

        buffers.endBatch(RenderType.entityTranslucent(TEX_RING));
        buffers.endBatch(RenderType.eyes(TEX_RING));
        buffers.endBatch(RenderType.entityTranslucent(TEX_STREAK));
        buffers.endBatch(RenderType.eyes(TEX_STREAK));
    }

    /**
     * 绘制蓄力期间环绕拳口收束的材质色气劲环。
     */
    private static void renderChargingRing(LivingEntity living, PlayerAnimState state, float partialTick,
                                           boolean firstPersonOwner, PoseStack ps, MultiBufferSource buffers) {
        float ratio = Mth.clamp((state.chargeTicks + partialTick) / (float) state.maxChargeTicks, 0.0F, 1.0F);
        HumanoidArm arm = resolveArm(living, state.chargeHand);
        double sign = arm == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        float time = living.tickCount + partialTick;

        Vec3 look = living.getViewVector(partialTick).normalize();
        Vec3 horiz = new Vec3(look.x, 0.0D, look.z);
        horiz = horiz.lengthSqr() > 1.0E-5D ? horiz.normalize() : Vec3.directionFromRotation(0.0F, living.getViewYRot(partialTick));
        Vec3 right = new Vec3(-horiz.z, 0.0D, horiz.x);

        Vec3 fistWorld;
        if (firstPersonOwner) {
            Vec3 up = right.cross(look).normalize();
            fistWorld = living.getEyePosition(partialTick)
                    .add(look.scale(0.62D - 0.14D * ratio))
                    .add(right.scale(sign * (0.36D + 0.05D * ratio)))
                    .add(up.scale(-0.24D - 0.04D * ratio));
        } else {
            float bodyYaw = Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot);
            Vec3 bodyFwd = Vec3.directionFromRotation(0.0F, bodyYaw);
            Vec3 bodyRight = new Vec3(-bodyFwd.z, 0.0D, bodyFwd.x);
            fistWorld = living.getPosition(partialTick)
                    .add(0.0D, living.getBbHeight() * 0.62D, 0.0D)
                    .add(bodyRight.scale(sign * 0.42D))
                    .add(bodyFwd.scale(0.18D - 0.34D * ratio));
        }

        float[] rgb = extractLiftedRgb(state.tintRgb);
        float scaleMul = firstPersonOwner ? 0.46F : 0.88F;
        float radius = (0.55F - 0.25F * ratio) * scaleMul;
        Quaternionf align = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) look.x, (float) look.y, (float) look.z);

        ps.pushPose();
        ps.translate(fistWorld.x, fistWorld.y, fistWorld.z);
        ps.mulPose(align);
        drawFlatRing(ps, buffers, 0.0D, radius, time * (20.0F + 22.0F * ratio) * (float) sign,
                rgb[0], rgb[1], rgb[2], 0.72F * ratio,
                rgb[0] * 0.75F * ratio, rgb[1] * 0.75F * ratio, rgb[2] * 0.75F * ratio);
        ps.popPose();
    }

    /**
     * 绘制冲拳发动瞬间起手处的大型扩张破风气环与激射气浪条带。
     */
    private static void renderDashLaunchWave(PunchBurst burst, float age, boolean firstPersonOwner,
                                             PoseStack ps, MultiBufferSource buffers, Vec3 camPos) {
        float k = Mth.clamp(age / burst.duration, 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
        float fade = 1.0F - k;
        float[] rgb = extractLiftedRgb(burst.tintRgb);

        Vec3 dir = burst.dir;
        Vec3 center = burst.pos.add(0.0D, 0.95D, 0.0D);
        Quaternionf align = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) dir.x, (float) dir.y, (float) dir.z);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);
        ps.mulPose(align);

        float ringR = (firstPersonOwner ? 0.55F : 0.72F) + 1.55F * ease;
        drawFlatRing(ps, buffers, 0.10D, ringR, age * 28.0F,
                rgb[0], rgb[1], rgb[2], 0.88F * fade,
                rgb[0] * 0.82F * fade, rgb[1] * 0.82F * fade, rgb[2] * 0.82F * fade);
        drawFlatRing(ps, buffers, 0.55D + 1.25D * ease, ringR * 0.68F, -age * 34.0F,
                Mth.lerp(0.50F, rgb[0], 1.0F), Mth.lerp(0.50F, rgb[1], 1.0F), Mth.lerp(0.50F, rgb[2], 1.0F), 0.78F * fade,
                0.90F * fade, 0.94F * fade, 1.0F * fade);
        ps.popPose();

        // 沿冲拳方向延伸的 6 条高速破风流光
        Vec3 upRef = Math.abs(dir.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 axisA = dir.cross(upRef).normalize();
        Vec3 axisB = dir.cross(axisA).normalize();
        PoseStack.Pose worldPose = ps.last();

        double startDist = 0.25D + 1.0D * k;
        double endDist = 1.80D + 4.40D * ease;
        float baseR = firstPersonOwner ? 0.52F : 0.72F;
        float tipR = firstPersonOwner ? 0.30F : 0.42F;

        VertexConsumer vcStreak = buffers.getBuffer(RenderType.entityTranslucent(TEX_STREAK));
        VertexConsumer vcGlow = buffers.getBuffer(RenderType.eyes(TEX_STREAK));
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0D * i / 6.0D) + age * 0.24D;
            Vec3 radial = axisA.scale(Math.cos(ang)).add(axisB.scale(Math.sin(ang)));
            Vec3 p0 = center.add(dir.scale(startDist)).add(radial.scale(baseR));
            Vec3 p1 = center.add(dir.scale(endDist)).add(radial.scale(tipR));
            Vec3 side = dir.cross(camPos.subtract(p0.add(p1).scale(0.5D)));
            side = side.lengthSqr() < 1.0E-5D ? radial : side.normalize();
            float w = (firstPersonOwner ? 0.12F : 0.18F) * fade;

            quadTwoSided(worldPose, vcStreak,
                    p0.add(side.scale(w)), p1.add(side.scale(w * 0.35F)),
                    p1.subtract(side.scale(w * 0.35F)), p0.subtract(side.scale(w)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    rgb[0], rgb[1], rgb[2], 0.80F * fade);
            quadTwoSided(worldPose, vcGlow,
                    p0.add(side.scale(w * 0.55F)), p1.add(side.scale(w * 0.22F)),
                    p1.subtract(side.scale(w * 0.22F)), p0.subtract(side.scale(w * 0.55F)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    rgb[0] * 0.90F * fade, rgb[1] * 0.90F * fade, rgb[2] * 0.90F * fade, 1.0F);
        }
    }

    /**
     * 第三人称与旁观视角下，冲拳期间缠绕在玩家身周的疾风推进环与气尾。
     */
    private static void renderDashBodyAura(LivingEntity living, PlayerAnimState state, float partialTick,
                                           PoseStack ps, MultiBufferSource buffers, Vec3 camPos) {
        float age = state.dashTicks + partialTick;
        float k = Mth.clamp(age / (float) Math.max(1, state.dashDuration), 0.0F, 1.0F);
        float fade = Mth.sin(k * (float) Math.PI);
        float[] rgb = extractLiftedRgb(state.tintRgb);

        Vec3 dir = state.dashDir;
        Vec3 bodyCenter = living.getPosition(partialTick).add(0.0D, living.getBbHeight() * 0.52D, 0.0D);
        Quaternionf align = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) dir.x, (float) dir.y, (float) dir.z);

        ps.pushPose();
        ps.translate(bodyCenter.x, bodyCenter.y, bodyCenter.z);
        ps.mulPose(align);
        drawFlatRing(ps, buffers, 0.45D, 0.85F, age * 38.0F,
                rgb[0], rgb[1], rgb[2], 0.78F * fade,
                rgb[0] * 0.82F * fade, rgb[1] * 0.82F * fade, rgb[2] * 0.82F * fade);
        ps.popPose();

        Vec3 upRef = Math.abs(dir.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 axisA = dir.cross(upRef).normalize();
        Vec3 axisB = dir.cross(axisA).normalize();
        PoseStack.Pose worldPose = ps.last();
        VertexConsumer vcGlow = buffers.getBuffer(RenderType.eyes(TEX_STREAK));
        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5D * i) + age * 0.45D;
            Vec3 radial = axisA.scale(Math.cos(ang)).add(axisB.scale(Math.sin(ang)));
            Vec3 p0 = bodyCenter.add(dir.scale(0.85D)).add(radial.scale(0.32D));
            Vec3 p1 = bodyCenter.add(dir.scale(-1.25D)).add(radial.scale(0.75D));
            Vec3 side = dir.cross(camPos.subtract(bodyCenter));
            side = side.lengthSqr() < 1.0E-5D ? radial : side.normalize();
            float w = 0.14F * fade;
            quadTwoSided(worldPose, vcGlow,
                    p0.add(side.scale(w * 0.4F)), p1.add(side.scale(w)),
                    p1.subtract(side.scale(w)), p0.subtract(side.scale(w * 0.4F)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    rgb[0] * 0.85F * fade, rgb[1] * 0.85F * fade, rgb[2] * 0.85F * fade, 1.0F);
        }
    }

    /**
     * 绘制出拳瞬间沿拳路向前轰出的双层扩张气浪环与 4 条破风速度线。
     */
    private static void renderPunchWave(PunchBurst burst, float age, boolean firstPersonOwner,
                                        PoseStack ps, MultiBufferSource buffers, Vec3 camPos) {
        float k = Mth.clamp(age / burst.duration, 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
        float fade = 1.0F - k * k;
        float spinSign = burst.rightArm ? 1.0F : -1.0F;
        float[] rgb = extractLiftedRgb(burst.tintRgb);

        Vec3 dir = burst.dir;
        Vec3 startOrigin = firstPersonOwner ? burst.pos.add(dir.scale(0.36D)) : burst.pos;
        Quaternionf align = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) dir.x, (float) dir.y, (float) dir.z);

        ps.pushPose();
        ps.translate(startOrigin.x, startOrigin.y, startOrigin.z);
        ps.mulPose(align);

        // 主气浪环（带拳面材质染色）
        double ring1Dist = 0.42D + 2.30D * ease;
        float ring1R = (firstPersonOwner ? 0.38F : 0.48F) + 0.85F * ease;
        drawFlatRing(ps, buffers, ring1Dist, ring1R, age * 30.0F * spinSign,
                rgb[0], rgb[1], rgb[2], 0.86F * fade,
                rgb[0] * 0.78F * fade, rgb[1] * 0.78F * fade, rgb[2] * 0.78F * fade);

        // 领先高光冲击环（偏亮白内核）
        double ring2Dist = 0.80D + 3.45D * ease;
        float ring2R = (firstPersonOwner ? 0.28F : 0.36F) + 0.58F * ease;
        drawFlatRing(ps, buffers, ring2Dist, ring2R, -age * 36.0F * spinSign,
                Mth.lerp(0.45F, rgb[0], 1.0F), Mth.lerp(0.45F, rgb[1], 1.0F), Mth.lerp(0.45F, rgb[2], 1.0F), 0.78F * fade,
                0.85F * fade, 0.90F * fade, 0.95F * fade);

        ps.popPose();

        // 沿拳路扩散的 4 条破风速度线
        Vec3 upRef = Math.abs(dir.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 axisA = dir.cross(upRef).normalize();
        Vec3 axisB = dir.cross(axisA).normalize();
        PoseStack.Pose worldPose = ps.last();

        double coneStart = 0.16D + 0.85D * k;
        double coneEnd = 1.20D + 3.40D * ease;
        float baseR = 0.22F + 0.14F * ease;
        float tipR = 0.55F + 0.62F * ease;

        VertexConsumer vcStreak = buffers.getBuffer(RenderType.entityTranslucent(TEX_STREAK));
        VertexConsumer vcGlow = buffers.getBuffer(RenderType.eyes(TEX_STREAK));
        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5D * i) + (age * 0.26D * spinSign);
            Vec3 radial = axisA.scale(Math.cos(ang)).add(axisB.scale(Math.sin(ang)));
            Vec3 p0 = startOrigin.add(dir.scale(coneStart)).add(radial.scale(baseR * 0.85D));
            Vec3 p1 = startOrigin.add(dir.scale(coneEnd)).add(radial.scale(tipR * 0.90D));
            Vec3 side = dir.cross(camPos.subtract(p0.add(p1).scale(0.5D)));
            side = side.lengthSqr() < 1.0E-5D ? radial : side.normalize();
            float w = (firstPersonOwner ? 0.11F : 0.14F) * fade;

            quadTwoSided(worldPose, vcStreak,
                    p0.add(side.scale(w)), p1.add(side.scale(w * 0.30F)),
                    p1.subtract(side.scale(w * 0.30F)), p0.subtract(side.scale(w)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    rgb[0], rgb[1], rgb[2], 0.78F * fade);

            quadTwoSided(worldPose, vcGlow,
                    p0.add(side.scale(w * 0.55F)), p1.add(side.scale(w * 0.20F)),
                    p1.subtract(side.scale(w * 0.20F)), p0.subtract(side.scale(w * 0.55F)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    rgb[0] * 0.85F * fade, rgb[1] * 0.85F * fade, rgb[2] * 0.85F * fade, 1.0F);
        }
    }

    /**
     * 在当前矩阵局部 XZ 平面（高度 yOffset）绘制双面半透明 + 自发光气浪环。
     */
    private static void drawFlatRing(PoseStack ps, MultiBufferSource buffers, double yOffset, float radius, float spinDeg,
                                     float r, float g, float b, float alpha,
                                     float glowR, float glowG, float glowB) {
        ps.pushPose();
        ps.translate(0.0D, yOffset, 0.0D);
        ps.mulPose(Axis.YP.rotationDegrees(spinDeg));
        PoseStack.Pose pose = ps.last();

        Vec3 a = new Vec3(-radius, 0.0D, -radius);
        Vec3 bPos = new Vec3(radius, 0.0D, -radius);
        Vec3 c = new Vec3(radius, 0.0D, radius);
        Vec3 d = new Vec3(-radius, 0.0D, radius);

        quadTwoSided(pose, buffers.getBuffer(RenderType.entityTranslucent(TEX_RING)),
                a, bPos, c, d, 0.0F, 0.0F, 1.0F, 1.0F, r, g, b, alpha);
        quadTwoSided(pose, buffers.getBuffer(RenderType.eyes(TEX_RING)),
                a, bPos, c, d, 0.0F, 0.0F, 1.0F, 1.0F, glowR, glowG, glowB, 1.0F);
        ps.popPose();
    }

    /**
     * 写出双面全亮四边形顶点。
     */
    private static void quadTwoSided(PoseStack.Pose pose, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                     float u0, float v0, float u1, float v1,
                                     float r, float g, float bl, float alpha) {
        emitVertex(pose, vc, a, u0, v0, r, g, bl, alpha);
        emitVertex(pose, vc, b, u1, v0, r, g, bl, alpha);
        emitVertex(pose, vc, c, u1, v1, r, g, bl, alpha);
        emitVertex(pose, vc, d, u0, v1, r, g, bl, alpha);
        emitVertex(pose, vc, d, u0, v1, r, g, bl, alpha);
        emitVertex(pose, vc, c, u1, v1, r, g, bl, alpha);
        emitVertex(pose, vc, b, u1, v0, r, g, bl, alpha);
        emitVertex(pose, vc, a, u0, v0, r, g, bl, alpha);
    }

    private static void emitVertex(PoseStack.Pose pose, VertexConsumer vc, Vec3 p,
                                   float u, float v, float r, float g, float b, float a) {
        vc.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z)
                .color(Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F),
                        Mth.clamp(b, 0.0F, 1.0F), Mth.clamp(a, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    /**
     * 将模块材质 RGB 做适度提亮，确保深暗材质（如下界合金、黑曜石）的冲击波仍具清晰轮廓。
     */
    private static float[] extractLiftedRgb(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        return new float[]{
                Mth.lerp(0.38F, r, 1.0F),
                Mth.lerp(0.38F, g, 1.0F),
                Mth.lerp(0.38F, b, 1.0F)
        };
    }

    private static final class PlayerAnimState {
        boolean charging;
        InteractionHand chargeHand = InteractionHand.MAIN_HAND;
        int chargeTicks;
        int maxChargeTicks = GauntletFlurryEffect.SINGLE_CHARGE_TICKS;
        int rightPunchTicks = -1;
        int leftPunchTicks = -1;
        int dashTicks = -1;
        int dashDuration = 8;
        HumanoidArm dashArm = HumanoidArm.RIGHT;
        Vec3 dashDir = new Vec3(0.0D, 0.0D, 1.0D);
        int tintRgb = 0xDCEBFF;
    }

    private static final class PunchBurst {
        final boolean isDash;
        final int ownerId;
        final boolean rightArm;
        final Vec3 pos;
        final Vec3 dir;
        final int duration;
        final int tintRgb;
        int age;

        PunchBurst(boolean isDash, int ownerId, boolean rightArm, Vec3 pos, Vec3 dir, int duration, int tintRgb) {
            this.isDash = isDash;
            this.ownerId = ownerId;
            this.rightArm = rightArm;
            this.pos = pos;
            this.dir = dir;
            this.duration = duration;
            this.tintRgb = tintRgb;
        }
    }
}
