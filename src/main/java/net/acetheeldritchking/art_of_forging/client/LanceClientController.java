package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.effects.LanceChargeEffect;
import net.acetheeldritchking.art_of_forging.mixins.client.MultiPlayerGameModeAccessor;
import net.acetheeldritchking.art_of_forging.networking.AoFPackets;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceClientTickEndC2SPacket;
import net.acetheeldritchking.art_of_forging.networking.packet.LanceJabC2SPacket;
import net.acetheeldritchking.art_of_forging.sound.AoFSounds;
import net.acetheeldritchking.art_of_forging.util.LanceLivingEntityAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * 骑枪客户端综合控制器：
 * 负责左键穿透突刺输入拦截与发包、刻末移动归零同步、第一/第三人称待机/突刺/架枪姿态驱动、
 * 冲锋命中回弹本地音效与超远准星拾取。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, value = Dist.CLIENT)
public final class LanceClientController {
    // 切换至骑枪时第一人称下沉抬枪幅度倍率（复刻高版本沉稳长柄切枪手感）
    private static final float SWAP_ANIMATION_SCALE = 1.65F;

    private LanceClientController() {
    }

    /**
     * 拦截本地玩家左键点击，执行高版本长矛风格的满冷却穿透突刺发包与本地即时音效反馈。
     */
    public static boolean startJabAttack(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            return false;
        }
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!LanceChargeEffect.hasLanceCharge(held)) {
            return false;
        }
        if (LanceChargeEffect.cannotAttackWithLance(player, held, 0)) {
            return false;
        }

        InputEvent.InteractionKeyMappingTriggered inputEvent =
                ForgeHooksClient.onClickInput(0, mc.options.keyAttack, InteractionHand.MAIN_HAND);
        if (inputEvent.isCanceled()) {
            if (inputEvent.shouldSwingHand()) {
                player.swing(InteractionHand.MAIN_HAND);
            }
            return false;
        }

        ((MultiPlayerGameModeAccessor) mc.gameMode).artOfForging$ensureHasSentCarriedItem();
        AoFPackets.sendToServer(new LanceJabC2SPacket());
        if (player instanceof LanceLivingEntityAccess access) {
            access.artOfForging$setAttackStrengthTicker(0);
        }
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(),
                AoFSounds.LANCE_ATTACK.get(), player.getSoundSource(), 1.0F, 1.0F);

        if (inputEvent.shouldSwingHand()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        return true;
    }

    /**
     * 处理服务端下发的骑枪冲锋命中反馈：记录回弹时间戳并为本地持有者播放命中音效。
     */
    public static void handleHitFeedback(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof LivingEntity living && living instanceof LanceLivingEntityAccess access) {
            access.artOfForging$triggerKineticHitFeedback();
            mc.level.playLocalSound(
                    living.getX(), living.getY(), living.getZ(),
                    AoFSounds.LANCE_HIT.get(), living.getSoundSource(),
                    1.0F, 1.0F, false
            );
        }
    }

    /**
     * 骑枪客户端准星拾取：按骑枪穿刺射程返回最近命中的实体或方块，提升长距离戳刺瞄准反馈。
     */
    @Nullable
    public static HitResult pickLanceTarget(Entity cameraEntity, float partialTick, double blockReach) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || cameraEntity != player) {
            return null;
        }
        ItemStack active = LanceChargeEffect.getActiveItem(player);
        if (!LanceChargeEffect.hasLanceCharge(active)) {
            return null;
        }
        return LanceChargeEffect.getClosestPickHit(
                player, partialTick, blockReach, EntitySelector.NO_SPECTATORS.and(Entity::isPickable));
    }

    /**
     * 第一人称骑枪持握、切枪抬起、左键突刺与右键架枪冲锋变换。
     */
    public static boolean applyFirstPersonTransform(
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack itemInHand,
            float partialTick,
            float equipProcess,
            float swingProcess
    ) {
        if (!LanceChargeEffect.hasLanceCharge(itemInHand)) {
            return false;
        }
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;

        if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
            poseStack.translate(invert * 0.56F, -0.52F, -0.72F);
            float timeHeld = LanceChargeEffect.MAX_USE_DURATION - (player.getUseItemRemainingTicks() - partialTick + 1.0F);
            float hitTicks = player instanceof LanceLivingEntityAccess access
                    ? access.artOfForging$getTicksSinceKineticHitFeedback(partialTick)
                    : 0.0F;
            LanceAnimations.firstPersonUse(hitTicks, poseStack, timeHeld, arm);
        } else if (player.isAutoSpinAttack()) {
            applyEquipOffset(poseStack, invert, equipProcess);
            poseStack.translate(invert * -0.4F, 0.8F, 0.3F);
            poseStack.mulPose(Axis.YP.rotationDegrees(invert * 65.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(invert * -85.0F));
        } else {
            applyEquipOffset(poseStack, invert, equipProcess);
            LanceAnimations.firstPersonAttack(swingProcess, poseStack, invert);
        }
        return true;
    }

    private static void applyEquipOffset(PoseStack poseStack, int invert, float equipProcess) {
        float scaledEquip = Mth.clamp(equipProcess * SWAP_ANIMATION_SCALE, 0.0F, 1.5F);
        poseStack.translate(invert * 0.56F, -0.52F + scaledEquip * -0.6F, -0.72F);
    }

    /**
     * 获取指定实体当前挥动的手臂。
     */
    public static HumanoidArm attackArm(LivingEntity entity) {
        HumanoidArm mainArm = entity.getMainArm();
        return entity.swingingArm != InteractionHand.OFF_HAND ? mainArm : mainArm.getOpposite();
    }

    /**
     * 判断指定实体当前正在挥动的手臂是否持有有效骑枪。
     */
    public static boolean isLanceSwing(LivingEntity entity) {
        ItemStack stack = getItemHeldByArm(entity, attackArm(entity));
        return LanceChargeEffect.hasLanceCharge(stack);
    }

    private static ItemStack getItemHeldByArm(LivingEntity entity, HumanoidArm arm) {
        return entity.getMainArm() == arm ? entity.getMainHandItem() : entity.getOffhandItem();
    }

    private static float ticksUsingItem(LivingEntity entity, float partialTick) {
        return entity.isUsingItem() ? entity.getTicksUsingItem() + partialTick : 0.0F;
    }

    /**
     * 第三人称 HumanoidModel.setupAnim 末尾：为持有或架起骑枪的手臂套用高版本持枪与冲锋晃动姿势。
     */
    public static void applyThirdPersonArmPose(HumanoidModel<?> model, LivingEntity entity) {
        float partialTick = Minecraft.getInstance().getFrameTime();
        applySingleArmLancePose(model, entity, HumanoidArm.RIGHT, partialTick);
        applySingleArmLancePose(model, entity, HumanoidArm.LEFT, partialTick);
    }

    private static void applySingleArmLancePose(
            HumanoidModel<?> model,
            LivingEntity entity,
            HumanoidArm arm,
            float partialTick
    ) {
        ItemStack stack = getItemHeldByArm(entity, arm);
        if (!LanceChargeEffect.hasLanceCharge(stack)) {
            return;
        }
        boolean isRight = arm == HumanoidArm.RIGHT;
        InteractionHand armHand = entity.getMainArm() == arm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean usingThisArm = entity.isUsingItem() && entity.getUsedItemHand() == armHand;
        // 若该手臂正在执行左键突刺挥动，不覆盖 setupAttackAnimation 计算好的挥刺角度
        if (model.attackTime > 0.0F && attackArm(entity) == arm && !usingThisArm) {
            return;
        }
        float ticksUsing = usingThisArm ? ticksUsingItem(entity, partialTick) : 0.0F;
        LanceAnimations.thirdPersonHandUse(
                isRight ? model.rightArm : model.leftArm,
                model.head,
                isRight,
                stack,
                entity.isFallFlying(),
                model.swimAmount,
                ticksUsing,
                entity.isUsingItem(),
                entity.getUsedItemHand()
        );
    }

    /**
     * 第三人称左键突刺攻击姿态接管（在 HumanoidModel.setupAttackAnimation HEAD 调用）。
     */
    public static boolean applyThirdPersonAttackPose(HumanoidModel<?> model, LivingEntity entity) {
        if (model.attackTime <= 0.0F || !isLanceSwing(entity)) {
            return false;
        }
        HumanoidArm arm = attackArm(entity);
        float attackTime = model.attackTime;
        model.body.yRot = Mth.sin(Mth.sqrt(attackTime) * (float) (Math.PI * 2.0D)) * 0.2F;
        if (arm == HumanoidArm.LEFT) {
            model.body.yRot *= -1.0F;
        }
        model.rightArm.z = Mth.sin(model.body.yRot) * 5.0F;
        model.rightArm.x = -Mth.cos(model.body.yRot) * 5.0F;
        model.leftArm.z = -Mth.sin(model.body.yRot) * 5.0F;
        model.leftArm.x = Mth.cos(model.body.yRot) * 5.0F;
        model.rightArm.yRot += model.body.yRot;
        model.leftArm.yRot += model.body.yRot;
        model.leftArm.xRot += model.body.yRot;
        LanceAnimations.thirdPersonAttackHand(model, arm, attackTime);
        return true;
    }

    /**
     * 第三人称手持物品层武器变换：处理骑枪突刺前冲与架枪平端/命中回弹。
     */
    public static void applyThirdPersonWeaponPose(
            LivingEntity entity,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            EntityModel<?> parentModel
    ) {
        if (!LanceChargeEffect.hasLanceCharge(itemStack)) {
            return;
        }
        float attackTime = parentModel.attackTime;
        float partialTick = Minecraft.getInstance().getFrameTime();

        if (attackTime > 0.0F && attackArm(entity) == arm && isLanceSwing(entity)) {
            LanceAnimations.thirdPersonAttackItem(attackTime, poseStack);
        }

        InteractionHand armHand = entity.getMainArm() == arm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean usingThisArm = entity.isUsingItem() && entity.getUsedItemHand() == armHand;
        if (usingThisArm) {
            float ticksUsing = ticksUsingItem(entity, partialTick);
            float hitTicks = entity instanceof LanceLivingEntityAccess access
                    ? access.artOfForging$getTicksSinceKineticHitFeedback(partialTick)
                    : 0.0F;
            LanceAnimations.thirdPersonUseItem(attackTime, hitTicks, poseStack, ticksUsing, arm);
        }
    }

    /**
     * 客户端刻末监听：当玩家持有骑枪武器时向服务端发送刻末信号，确保停步后绝对速度即时归零。
     */
    @SubscribeEvent
    public static void onClientTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (mc.level == null || mc.player == null || connection == null || mc.isPaused()) {
            return;
        }
        if (LanceChargeEffect.isHoldingLance(mc.player)) {
            AoFPackets.sendToServer(new LanceClientTickEndC2SPacket());
        }
    }
}
