package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.WhirlwindCleaveEffect;
import net.acetheeldritchking.art_of_forging.effects.WhirlwindColor;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.WhirlwindHoldC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.WhirlwindStateS2CPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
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
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.Iterator;

/**
 * 旋风巨斧客户端动画、视角切换与纯白色 3D 刀光控制器：
 * 1. 检测右键长按（>= 2 tick）并向服务端同步启停状态；
 * 2. 施放时自动从第一人称切换至第三人称背面视角，松开后自动还原（尊重玩家期间手动 F5 切换）；
 * 3. 在第三人称驱动玩家整体 360° 高速回旋、锁头、双手平握持斧与武器水平外展姿态，并绘制纯白色双层旋转斩盘；
 * 4. 玩家切回第一人称时改为围绕胸口的 360° 轨道旋斩与第一人称纯白弧形刀光。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, value = Dist.CLIENT)
public final class WhirlwindClientController {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Int2ObjectMap<SpinAnimState> SPIN_STATES = new Int2ObjectOpenHashMap<>();

    // 本地客户端输入与视角状态记录
    private static boolean useTriggeredSession = false;
    private static InteractionHand triggeredHand = InteractionHand.MAIN_HAND;
    private static int holdUseTicks = 0;
    private static boolean lastSentHolding = false;
    private static boolean autoSwitchedToThirdPerson = false;
    private static boolean manualPerspectiveChanged = false;
    private static CameraType lastObservedCamera = CameraType.FIRST_PERSON;

    // 渲染线程单帧上下文：在 RenderPlayerEvent.Pre/Post 之间锁定头部朝向并协调手持武器姿态
    @Nullable
    private static Player renderingSpinningPlayer;
    private static HumanoidArm renderingSpinningArm = HumanoidArm.RIGHT;
    private static boolean pushedPlayerSpinPose = false;
    private static float savedYHeadRot;
    private static float savedYHeadRotO;
    private static float savedXRot;
    private static float savedXRotO;

    private WhirlwindClientController() {
    }

    public static void notifyUseTriggered(InteractionHand hand) {
        useTriggeredSession = true;
        triggeredHand = hand;
    }

    public static void handleStatePacket(WhirlwindStateS2CPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (packet.isActive()) {
            SpinAnimState st = SPIN_STATES.computeIfAbsent(packet.getEntityId(), k -> new SpinAnimState());
            boolean newlyStarted = !st.active;
            st.active = true;
            st.hand = packet.getHand();
            st.radius = packet.getRadius() > 0.5F ? packet.getRadius() : (float) WhirlwindCleaveEffect.DEFAULT_WHIRLWIND_RADIUS;
            if (newlyStarted) {
                st.spinTicks = 0;
                Entity owner = mc.level.getEntity(packet.getEntityId());
                if (owner instanceof LivingEntity living) {
                    refreshColors(st, living.getItemInHand(st.hand));
                }
            }
            if (mc.player != null && packet.getEntityId() == mc.player.getId() && newlyStarted) {
                onLocalWhirlwindStarted(mc);
            }
        } else {
            SPIN_STATES.remove(packet.getEntityId());
            if (mc.player != null && packet.getEntityId() == mc.player.getId()) {
                onLocalWhirlwindStopped(mc);
            }
        }
    }

    private static void onLocalWhirlwindStarted(Minecraft mc) {
        CameraType current = mc.options.getCameraType();
        manualPerspectiveChanged = false;
        if (current.isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            autoSwitchedToThirdPerson = true;
            lastObservedCamera = CameraType.THIRD_PERSON_BACK;
            LOGGER.debug("Whirlwind cleave local start: switched camera to THIRD_PERSON_BACK");
        } else {
            autoSwitchedToThirdPerson = false;
            lastObservedCamera = current;
        }
    }

    private static void onLocalWhirlwindStopped(Minecraft mc) {
        if (autoSwitchedToThirdPerson && !manualPerspectiveChanged && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            LOGGER.debug("Whirlwind cleave local stop: restored FIRST_PERSON camera");
        }
        autoSwitchedToThirdPerson = false;
        manualPerspectiveChanged = false;
    }

    public static boolean isLocalSpinning() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        SpinAnimState st = SPIN_STATES.get(mc.player.getId());
        return st != null && st.active;
    }

    private static HumanoidArm resolveArm(LivingEntity living, InteractionHand hand) {
        HumanoidArm main = living.getMainArm();
        return hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
    }

    /**
     * 在第三人称 HumanoidModel.setupAnim 末尾套用双手水平端持巨斧的大风车姿态。
     */
    public static void applyWhirlwindArmPose(HumanoidModel<?> model, LivingEntity entity) {
        SpinAnimState st = SPIN_STATES.get(entity.getId());
        if (st == null || !st.active) {
            return;
        }
        HumanoidArm activeArm = resolveArm(entity, st.hand);
        ModelPart mainArm = activeArm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart offArm = activeArm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        float sign = activeArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        mainArm.xRot = -1.42F;
        mainArm.yRot = -sign * 0.22F;
        mainArm.zRot = sign * 0.10F;

        offArm.xRot = -1.28F;
        offArm.yRot = sign * 0.68F;
        offArm.zRot = 0.0F;
    }

    /**
     * 在第三人称 ItemInHandLayer 渲染手持武器前将巨斧调整为水平横扫外展角度。
     */
    public static void applyThirdPersonWeaponPose(LivingEntity entity, HumanoidArm arm, PoseStack poseStack) {
        if (renderingSpinningPlayer == null || renderingSpinningPlayer != entity || renderingSpinningArm != arm) {
            return;
        }
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        // 原版手持 2D 挤出斧面在手中呈竖直立面，绕 Z/X 轴旋转使斧刃水平铺平向外扫出并略微放大增强气势
        poseStack.translate(0.0F, 0.06F, -0.08F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(sign * 86.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
        poseStack.scale(1.22F, 1.22F, 1.22F);
    }

    /**
     * 当玩家处于旋风斩期间并处于第一人称时，驱动武器绕胸口水平 360° 回旋。
     */
    public static boolean applyFirstPersonTransform(PoseStack ps, LocalPlayer player, HumanoidArm arm, float partialTick) {
        SpinAnimState st = SPIN_STATES.get(player.getId());
        if (st == null || !st.active) {
            return false;
        }
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        HumanoidArm activeArm = resolveArm(player, st.hand);
        if (activeArm != arm) {
            ps.translate(sign * 0.65F, -1.45F, -0.60F);
            return true;
        }

        float period = WhirlwindCleaveEffect.SPIN_PERIOD_TICKS;
        float phase = ((st.spinTicks + partialTick) % period) / period;
        float yawDeg = sign * (-110.0F + phase * 360.0F);

        ps.translate(0.0F, -0.30F, 0.05F);
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));
        ps.translate(0.0F, 0.0F, -0.52F);
        ps.mulPose(Axis.XP.rotationDegrees(-82.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(sign * 78.0F));
        return true;
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && isLocalSpinning()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            SPIN_STATES.clear();
            useTriggeredSession = false;
            holdUseTicks = 0;
            lastSentHolding = false;
            autoSwitchedToThirdPerson = false;
            manualPerspectiveChanged = false;
            return;
        }

        // 检测旋风斩期间玩家是否主动按 F5 切换视角
        if (isLocalSpinning()) {
            CameraType nowCam = mc.options.getCameraType();
            if (nowCam != lastObservedCamera) {
                manualPerspectiveChanged = true;
                lastObservedCamera = nowCam;
            }
        }

        boolean keyDown = mc.screen == null && mc.options.keyUse.isDown() && !mc.player.isShiftKeyDown();
        InteractionHand validHand = WhirlwindCleaveEffect.findWhirlwindHand(mc.player);
        if (!keyDown || validHand == null || mc.player.isSpectator() || !mc.player.isAlive()) {
            useTriggeredSession = false;
            holdUseTicks = 0;
        } else if (useTriggeredSession || lastSentHolding) {
            triggeredHand = validHand;
            holdUseTicks++;
        }

        boolean onCooldown = false;
        if (validHand != null) {
            ItemStack validStack = mc.player.getItemInHand(validHand);
            onCooldown = mc.player.getCooldowns().isOnCooldown(validStack.getItem());
        }

        // 长按右键判定（>= 2 tick 区分普通单击交互与长按旋风斩）
        boolean wantHold = holdUseTicks >= 2 && validHand != null && !onCooldown;
        if (wantHold != lastSentHolding) {
            lastSentHolding = wantHold;
            AoFPackets.sendToServer(new WhirlwindHoldC2SPacket(wantHold, triggeredHand));
            if (!wantHold && isLocalSpinning()) {
                SPIN_STATES.remove(mc.player.getId());
                onLocalWhirlwindStopped(mc);
            }
        }

        if (mc.isPaused()) {
            return;
        }

        Iterator<Int2ObjectMap.Entry<SpinAnimState>> it = SPIN_STATES.int2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            Int2ObjectMap.Entry<SpinAnimState> entry = it.next();
            Entity entity = mc.level.getEntity(entry.getIntKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            SpinAnimState st = entry.getValue();
            if (!WhirlwindCleaveEffect.hasWhirlwindCleave(living.getItemInHand(st.hand))) {
                it.remove();
                if (mc.player != null && entry.getIntKey() == mc.player.getId()) {
                    onLocalWhirlwindStopped(mc);
                }
                continue;
            }
            // 刀光颜色跟随斧头模块材料的数据包染色
            refreshColors(st, living.getItemInHand(st.hand));
            st.spinTicks++;
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        SpinAnimState st = SPIN_STATES.get(player.getId());
        pushedPlayerSpinPose = false;
        renderingSpinningPlayer = null;
        if (st == null || !st.active) {
            return;
        }

        float partialTick = event.getPartialTick();
        HumanoidArm activeArm = resolveArm(player, st.hand);
        float spinSign = activeArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float spinDeg = ((st.spinTicks + partialTick) / (float) WhirlwindCleaveEffect.SPIN_PERIOD_TICKS) * 360.0F;

        savedYHeadRot = player.yHeadRot;
        savedYHeadRotO = player.yHeadRotO;
        savedXRot = player.getXRot();
        savedXRotO = player.xRotO;

        // 旋转期间锁定模型头部与躯干同向，避免脖子扭向镜头方向
        player.yHeadRot = player.yBodyRot;
        player.yHeadRotO = player.yBodyRotO;
        player.setXRot(6.0F);
        player.xRotO = 6.0F;

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(spinSign * spinDeg));

        pushedPlayerSpinPose = true;
        renderingSpinningPlayer = player;
        renderingSpinningArm = activeArm;
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (!pushedPlayerSpinPose) {
            return;
        }
        Player player = event.getEntity();
        event.getPoseStack().popPose();

        player.yHeadRot = savedYHeadRot;
        player.yHeadRotO = savedYHeadRotO;
        player.setXRot(savedXRot);
        player.xRotO = savedXRotO;

        pushedPlayerSpinPose = false;
        renderingSpinningPlayer = null;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SPIN_STATES.isEmpty()) {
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
        boolean drewAny = false;

        ps.pushPose();
        ps.translate(-camPos.x, -camPos.y, -camPos.z);

        for (Int2ObjectMap.Entry<SpinAnimState> entry : SPIN_STATES.int2ObjectEntrySet()) {
            Entity ent = mc.level.getEntity(entry.getIntKey());
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) {
                continue;
            }
            SpinAnimState st = entry.getValue();
            if (!st.active) {
                continue;
            }
            Vec3 pos = living.getPosition(partialTick);
            HumanoidArm activeArm = resolveArm(living, st.hand);
            float spinSign = activeArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            float period = WhirlwindCleaveEffect.SPIN_PERIOD_TICKS;
            float spinDeg = ((st.spinTicks + partialTick) / period) * 360.0F;
            boolean isFirstPersonOwner = firstPersonSelf && entry.getIntKey() == selfId;
            // 按实际旋风半径同比缩放视觉斩盘尺寸（基准 3.35 格对应 2.75 视觉半径）
            float visualScale = Math.max(0.65F, st.radius / (float) WhirlwindCleaveEffect.DEFAULT_WHIRLWIND_RADIUS);

            ps.pushPose();
            ps.translate(pos.x, pos.y, pos.z);
            if (isFirstPersonOwner) {
                float phase = ((st.spinTicks + partialTick) % period) / period;
                if (phase >= 0.14F && phase <= 0.48F) {
                    float k = (phase - 0.14F) / 0.34F;
                    float yaw = living.getViewYRot(partialTick);
                    WhirlwindVfx.drawWhiteSlashArc(ps, buffers, yaw, 1.24D, 0.28D,
                            1.10D * visualScale, 2.35D * visualScale, 0.0F, 3.0F * spinSign,
                            -68.0F * spinSign, 68.0F * spinSign, k, st.color);
                    drewAny = true;
                }
            } else {
                WhirlwindVfx.drawWhiteSlashDisc(ps, buffers, 0.98D, 2.75F * visualScale, spinSign * spinDeg, 0.0F, 0.0F, 0.88F, false, st.color);
                WhirlwindVfx.drawWhiteSlashDisc(ps, buffers, 1.02D, 2.10F * visualScale, spinSign * spinDeg + 180.0F, 3.0F, -3.0F, 0.74F, true, st.innerColor);
                drewAny = true;
            }
            ps.popPose();
        }

        ps.popPose();

        if (drewAny) {
            buffers.endBatch(RenderType.entityTranslucent(WhirlwindVfx.SLASH));
            buffers.endBatch(RenderType.entityTranslucent(WhirlwindVfx.ARC_STRIP));
            buffers.endBatch(WhirlwindVfx.additive(WhirlwindVfx.SLASH));
            buffers.endBatch(WhirlwindVfx.additive(WhirlwindVfx.ARC_STRIP));
        }
    }

    private static final class SpinAnimState {
        boolean active;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        float radius = (float) WhirlwindCleaveEffect.DEFAULT_WHIRLWIND_RADIUS;
        int spinTicks;
        Vector3f color = new Vector3f(1.0F, 1.0F, 1.0F);
        // 内层小斩盘颜色：另一侧为斧头时取其材料色，否则与外层相同
        Vector3f innerColor = color;
    }

    private static void refreshColors(SpinAnimState st, ItemStack stack) {
        st.color = WhirlwindColor.getVfxColor(stack);
        Vector3f opposite = WhirlwindColor.getOppositeAxeVfxColor(stack);
        st.innerColor = opposite != null ? opposite : st.color;
    }
}
