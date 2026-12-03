package net.acetheeldritchking.art_of_forging.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.acetheeldritchking.art_of_forging.item.modular.ModularGauntletItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Map;

/**
 * 模块化拳套客户端 3D 模型与动态材质染色处理器：
 * 1. 物品栏（GUI）、展示框（FIXED）、掉落物及第一/第三人称手持全部统一使用 3D 拳套模型（左右手镜像对称），
 *    并在安装镶嵌模块时动态切换为带手背 3D 宝石的模型。
 * 2. 通过独立染色通道 tintindex 100（拳面）、101（护腕）与 102（镶嵌宝石）实时套用 Tetra 模块材质色，
 *    同时为未改装的皮革拳套胚件提供一致的 3D 模型与默认皮革/丝线染色。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = ArtOfForging.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModularGauntletModelHandler {
    // 独立烘焙的无宝石/带宝石右手与左手 3D 拳套模型资源路径
    public static final ResourceLocation MODEL_3D_RIGHT =
            new ResourceLocation(ArtOfForging.MOD_ID, "item/modular_gauntlet_3d_right");
    public static final ResourceLocation MODEL_3D_LEFT =
            new ResourceLocation(ArtOfForging.MOD_ID, "item/modular_gauntlet_3d_left");
    public static final ResourceLocation MODEL_3D_RIGHT_SOCKET =
            new ResourceLocation(ArtOfForging.MOD_ID, "item/modular_gauntlet_3d_right_socket");
    public static final ResourceLocation MODEL_3D_LEFT_SOCKET =
            new ResourceLocation(ArtOfForging.MOD_ID, "item/modular_gauntlet_3d_left_socket");

    // 3D 拳套面染色通道编号（避开 Tetra 2D 图层使用的 0..N 区间）
    private static final int TINT_INDEX_KNUCKLE = 100;
    private static final int TINT_INDEX_CUFF = 101;
    private static final int TINT_INDEX_SOCKET = 102;

    // 皮革拳套胚件默认配色（与 Tetra 皮革拳面 + 线绳护腕保持一致）
    private static final int LEATHER_KNUCKLE_RGB = 0xC67B48;
    private static final int STRING_CUFF_RGB = 0xDED8CC;

    private static final Logger LOGGER = LogUtils.getLogger();

    private ModularGauntletModelHandler() {
    }

    /**
     * 声明需要额外烘焙的无宝石与带宝石四套 3D 拳套模型。
     */
    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(MODEL_3D_RIGHT);
        event.register(MODEL_3D_LEFT);
        event.register(MODEL_3D_RIGHT_SOCKET);
        event.register(MODEL_3D_LEFT_SOCKET);
    }

    /**
     * 将模块化拳套的物品烘焙模型替换为全视角 3D 模型（支持左右手镜像与镶嵌宝石动态显隐）。
     */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        ModelResourceLocation itemKey = new ModelResourceLocation(AoFRegistry.MODULAR_GAUNTLET.getId(), "inventory");
        BakedModel right3dModel = models.get(MODEL_3D_RIGHT);
        BakedModel left3dModel = models.get(MODEL_3D_LEFT);
        BakedModel rightSocketModel = models.get(MODEL_3D_RIGHT_SOCKET);
        BakedModel leftSocketModel = models.get(MODEL_3D_LEFT_SOCKET);

        if (right3dModel == null || left3dModel == null) {
            LOGGER.warn("Failed to wrap modular gauntlet 3D model: right3d={}, left3d={}",
                    right3dModel != null, left3dModel != null);
            return;
        }
        if (rightSocketModel == null) {
            rightSocketModel = right3dModel;
        }
        if (leftSocketModel == null) {
            leftSocketModel = left3dModel;
        }

        models.put(itemKey, new ModularGauntletBakedModel(
                right3dModel, left3dModel, rightSocketModel, leftSocketModel));
        LOGGER.info("Wrapped modular gauntlet item model with full-perspective 3D model and socket switcher");
    }

    /**
     * 为模块化拳套及皮革拳套胚件注册 3D 模型的拳面、护腕与镶嵌宝石三通道材质染色器。
     */
    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex == TINT_INDEX_KNUCKLE) {
                return 0xFF000000 | ModularGauntletItem.getModuleTintRgb(
                        stack, ModularGauntletItem.knuckleKey, ModularGauntletItem.DEFAULT_KNUCKLE_TINT);
            }
            if (tintIndex == TINT_INDEX_CUFF) {
                return 0xFF000000 | ModularGauntletItem.getModuleTintRgb(
                        stack, ModularGauntletItem.cuffKey, ModularGauntletItem.DEFAULT_CUFF_TINT);
            }
            if (tintIndex == TINT_INDEX_SOCKET) {
                return 0xFF000000 | ModularGauntletItem.getSocketTintRgb(stack);
            }
            return 0xFFFFFFFF;
        }, AoFRegistry.MODULAR_GAUNTLET.get());

        // 皮革拳套胚件同步使用 3D 模型并赋予默认皮革拳面与线绳护腕着色
        event.register((stack, tintIndex) -> {
            if (tintIndex == TINT_INDEX_KNUCKLE) {
                return 0xFF000000 | LEATHER_KNUCKLE_RGB;
            }
            if (tintIndex == TINT_INDEX_CUFF) {
                return 0xFF000000 | STRING_CUFF_RGB;
            }
            return 0xFFFFFFFF;
        }, AoFRegistry.LEATHER_GAUNTLET.get());
    }

    /**
     * 顶层模块化拳套烘焙模型包装器：拦截 ItemOverrides，按是否镶嵌宝石分派对应的 3D 模型。
     * 直接继承右手 3D 模型，确保 GUI 物品栏与工作台预览具备正确的 isGui3d() 与 usesBlockLight() 立体光照。
     */
    private static final class ModularGauntletBakedModel extends BakedModelWrapper<BakedModel> {
        private final PerspectiveBakedModel plainModel;
        private final PerspectiveBakedModel socketModel;
        private final ItemOverrides overrides;

        ModularGauntletBakedModel(BakedModel right3d, BakedModel left3d,
                                  BakedModel right3dSocket, BakedModel left3dSocket) {
            super(right3d);
            this.plainModel = new PerspectiveBakedModel(right3d, left3d);
            this.socketModel = new PerspectiveBakedModel(right3dSocket, left3dSocket);
            this.overrides = new ItemOverrides() {
                @Override
                public @Nullable BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                                    @Nullable LivingEntity entity, int seed) {
                    return ModularGauntletItem.hasSocketModule(stack) ? socketModel : plainModel;
                }
            };
        }

        @Override
        public ItemOverrides getOverrides() {
            return this.overrides;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext displayContext, PoseStack poseStack, boolean applyLeftHandTransform) {
            return plainModel.applyTransform(displayContext, poseStack, applyLeftHandTransform);
        }
    }

    /**
     * 已按物品栈解析完毕的全视角 3D 视图分发模型：
     * 左手持握使用镜像左手 3D 模型，右手持握、物品栏（GUI）、工作台、展示框与掉落物统一使用右手 3D 模型。
     */
    private static final class PerspectiveBakedModel extends BakedModelWrapper<BakedModel> {
        private final BakedModel right3d;
        private final BakedModel left3d;

        PerspectiveBakedModel(BakedModel right3d, BakedModel left3d) {
            super(right3d);
            this.right3d = right3d;
            this.left3d = left3d;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext displayContext, PoseStack poseStack, boolean applyLeftHandTransform) {
            BakedModel target = (displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    || displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                    ? left3d
                    : right3d;
            return target.applyTransform(displayContext, poseStack, applyLeftHandTransform);
        }
    }
}
