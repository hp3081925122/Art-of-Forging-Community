package net.acetheeldritchking.art_of_forging.item.modular;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.client.GauntletClientHandler;
import net.acetheeldritchking.art_of_forging.effects.GauntletFlurryEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.ObjectHolder;
import se.mickelus.tetra.data.DataManager;
import se.mickelus.tetra.gui.GuiModuleOffsets;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemUpgradeRegistry;
import se.mickelus.tetra.module.SchematicRegistry;
import se.mickelus.tetra.module.data.VariantData;
import se.mickelus.tetra.module.model.AbstractTextureModelData;
import se.mickelus.tetra.module.model.IModuleModel;
import se.mickelus.tetra.module.schematic.RepairSchematic;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 模块化拳套武器物品类：
 * 包含「拳面（gauntlet/knuckle）」「护腕（gauntlet/cuff）」两个主模块槽位与「镶嵌（gauntlet/socket）」次槽位，
 * 物品栏、展示框、掉落物及第一/第三人称手持统一使用 3D 拳套模型并按模块材质动态染色。
 */
@ParametersAreNonnullByDefault
public class ModularGauntletItem extends ItemModularHandheld {
    // 主次模块槽位键名常量
    public static final String knuckleKey = "gauntlet/knuckle";
    public static final String cuffKey = "gauntlet/cuff";
    public static final String socketKey = "gauntlet/socket";

    // 模块化拳套注册标识符
    public static final String identifier = "modular_gauntlet";

    // 3D 模型与冲击波特效的默认回退色（银灰拳面、棕褐护腕、青蓝宝石）
    public static final int DEFAULT_KNUCKLE_TINT = 0xC8C8C8;
    public static final int DEFAULT_CUFF_TINT = 0x8B5A2B;
    public static final int DEFAULT_SOCKET_TINT = 0x72E8FF;

    // 工作台界面中主次模块槽位的渲染坐标偏移（右侧上下双主槽，左上斜边镶嵌次槽，与 Tetra 单头武器标准坐标一致避免与菱形框重叠）
    private static final GuiModuleOffsets majorOffsets = new GuiModuleOffsets(2, -1, 2, 19);
    private static final GuiModuleOffsets minorOffsets = new GuiModuleOffsets(-14, 0);

    // 物品注册表对象持有者静态实例
    @ObjectHolder(
            registryName = "item",
            value = "art_of_forging:modular_gauntlet"
    )
    public static ModularGauntletItem instance;

    /**
     * 构造模块化拳套实例，配置打磨参数与双主槽位结构。
     */
    public ModularGauntletItem() {
        super(new Item.Properties().stacksTo(1).fireResistant());

        // 启用打磨升级机制与近战耐久损耗基准
        this.canHone = true;
        this.honeBase = 450;
        this.honeIntegrityMultiplier = 200;
        this.entityHitDamage = 1;
        this.blockDestroyDamage = 1;

        this.majorModuleKeys = new String[]{knuckleKey, cuffKey};
        this.minorModuleKeys = new String[]{socketKey};
        this.requiredModules = new String[]{knuckleKey, cuffKey};
    }

    /**
     * 在通用初始化阶段挂载维修图纸与协同联动重载监听（确保 Tetra 注册中心已就绪）。
     */
    public static void initCommon() {
        if (AoFRegistry.MODULAR_GAUNTLET.get() instanceof ModularGauntletItem gauntlet) {
            if (SchematicRegistry.instance != null) {
                SchematicRegistry.instance.registerSchematic(new RepairSchematic(gauntlet, identifier));
            }
            if (DataManager.instance != null && DataManager.instance.synergyData != null) {
                DataManager.instance.synergyData.onReload(() ->
                        gauntlet.synergies = DataManager.instance.synergyData.getOrdered("gauntlet/"));
            }
        }
    }

    /**
     * 构造默认「皮革拳面 + 线绳护腕」的标准模块化拳套物品栈，供创造栏与全息球预览使用。
     */
    public static ItemStack createDefaultStack() {
        return createStack("leather", "string");
    }

    /**
     * 按指定拳面与护腕材质变体构造模块化拳套物品栈。
     */
    public static ItemStack createStack(String knuckleMaterial, String cuffMaterial) {
        ItemStack stack = new ItemStack(AoFRegistry.MODULAR_GAUNTLET.get());
        IModularItem.putModuleInSlot(stack, knuckleKey, "gauntlet/knuckle", "gauntlet/knuckle_material", "knuckle/" + knuckleMaterial);
        IModularItem.putModuleInSlot(stack, cuffKey, "gauntlet/cuff", "gauntlet/cuff_material", "cuff/" + cuffMaterial);
        IModularItem.updateIdentifier(stack);
        return stack;
    }

    /**
     * 读取指定模块槽位的 Tetra 材质染色 RGB 值，供 3D 拳套染色器与出拳冲击波特效复用。
     */
    public static int getModuleTintRgb(ItemStack stack, String slotKey, int fallbackRgb) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return fallbackRgb;
        }
        ItemModule module = modularItem.getModuleFromSlot(stack, slotKey);
        if (module == null) {
            return fallbackRgb;
        }
        return extractModelTintRgb(module.getModels(stack), fallbackRgb);
    }

    /**
     * 判断模块化拳套是否已安装镶嵌宝石次模块（用于 3D 手背宝石动态显隐）。
     */
    public static boolean hasSocketModule(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return false;
        }
        return modularItem.getModuleFromSlot(stack, socketKey) != null;
    }

    /**
     * 读取镶嵌宝石槽位的染色 RGB 值（兼容仅定义 glyph.tint 的彩绘特殊宝石如虚空蠕虫之眼、伊甸印记）。
     */
    public static int getSocketTintRgb(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModularItem modularItem)) {
            return DEFAULT_SOCKET_TINT;
        }
        ItemModule module = modularItem.getModuleFromSlot(stack, socketKey);
        if (module == null) {
            return DEFAULT_SOCKET_TINT;
        }
        int modelTint = extractModelTintRgb(module.getModels(stack), -1);
        if (modelTint != -1) {
            return modelTint;
        }
        VariantData variant = module.getVariantData(stack);
        if (variant != null && variant.glyph != null && variant.glyph.tint != 0 && variant.glyph.tint != -1) {
            return variant.glyph.tint & 0xFFFFFF;
        }
        return DEFAULT_SOCKET_TINT;
    }

    /**
     * 从 Tetra 6.17+ 的模块模型数组中提取首个有效的材质 RGB 染色值。
     */
    public static int extractModelTintRgb(IModuleModel[] models, int fallbackRgb) {
        if (models != null) {
            for (IModuleModel model : models) {
                if (model instanceof AbstractTextureModelData texModel && texModel.getTint() != null) {
                    int raw = texModel.getTint().getRaw();
                    if (raw != -1) {
                        return raw & 0xFFFFFF;
                    }
                }
                if (model != null && model.getOverlayTint() != null) {
                    int overlayRaw = model.getOverlayTint().getRaw();
                    if (overlayRaw != -1) {
                        return overlayRaw & 0xFFFFFF;
                    }
                }
            }
        }
        return fallbackRgb;
    }

    /**
     * 覆写默认物品实例，使全息球与指令获取的默认拳套已完整装配皮革拳面与线绳护腕。
     */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        IModularItem.putModuleInSlot(stack, knuckleKey, "gauntlet/knuckle", "gauntlet/knuckle_material", "knuckle/leather");
        IModularItem.putModuleInSlot(stack, cuffKey, "gauntlet/cuff", "gauntlet/cuff_material", "cuff/string");
        IModularItem.updateIdentifier(stack);
        return stack;
    }

    /**
     * 从物品堆的数据标签中解析并返回所有已安装的主次模块实例集合。
     */
    @Override
    public Collection<ItemModule> getAllModules(ItemStack stack) {
        CompoundTag stackTag = stack.getTag();
        if (stackTag != null) {
            return Stream.concat(Arrays.stream(getMajorModuleKeys(stack)), Arrays.stream(getMinorModuleKeys(stack)))
                    .map(stackTag::getString)
                    .map(ItemUpgradeRegistry.instance::getModule)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * 右键交互入口：若拳套打磨了「冲拳（gauntlet_dash）」词条且未处于冷却，则直接发动前冲重拳；
     * 否则交还父类处理原版/Tetra 默认右键技能。
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (GauntletFlurryEffect.tryTriggerDash(level, player, hand, stack)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }

    /**
     * 当拳套携带连拳词条时禁止左键挖掘方块，防止长按左键蓄力连拳时误敲方块。
     */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        if (GauntletFlurryEffect.hasGauntletFlurry(player.getMainHandItem())) {
            return false;
        }
        return super.canAttackBlock(state, level, pos, player);
    }

    /**
     * 避免连拳扣耐久或更新打磨进度时触发第一人称手臂反复下沉重置。
     */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    /**
     * 挂载客户端扩展，提供第一人称蓄力出拳手部动画与第三人称双拳格斗姿态。
     */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> consumer.accept(GauntletClientHandler.createClientExtensions()));
    }

    /**
     * 仅客户端调用，获取主模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMajorGuiOffsets(ItemStack itemStack) {
        return majorOffsets;
    }

    /**
     * 仅客户端调用，获取次模块槽位在工作台界面的显示偏移。
     */
    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMinorGuiOffsets(ItemStack itemStack) {
        return minorOffsets;
    }
}
