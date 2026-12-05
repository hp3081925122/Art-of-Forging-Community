package net.acetheeldritchking.art_of_forging.item.modular;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.acetheeldritchking.art_of_forging.effects.gui.EffectGuiStats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import se.mickelus.tetra.TetraToolActions;
import se.mickelus.tetra.gui.GuiModuleOffsets;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.VariantData;

import java.util.List;

/**
 * 模块化锻造锤物品。
 * 支持在 Tetra 加工台中自由更换底座材质、锤头材质以及双强化槽组件，并可放置在加工台上方作为可定制锻造锤使用。
 */
public final class ModularHammerItem extends ModularItem {
    public static final String BASIS = "hammer_basis";
    public static final String HEAD = "hammer_head";
    public static final String REINFORCEMENT_LEFT = "reinforcement_slot_1";
    public static final String REINFORCEMENT_RIGHT = "reinforcement_slot_2";
    public static final String USAGE = "tooltip.art_of_forging.modular_hammer.usage";
    public static final String LEVEL = "tooltip.art_of_forging.modular_hammer.level";
    public static final String JAM_CHANCE = "tooltip.art_of_forging.modular_hammer.jam_chance";
    /** 物品级持久化卡锤标记键，防止挖掉重放绕过 4 级锤解卡机制 */
    public static final String JAMMED_TAG = "AoFHammerJammed";

    private static final GuiModuleOffsets OFFSETS = new GuiModuleOffsets(-13, -1, 3, -1, 3, 19, -13, 19);
    private static final GuiModuleOffsets NO_OFFSETS = new GuiModuleOffsets();

    public ModularHammerItem() {
        super(new Properties().stacksTo(1));
        canHone = false;
        majorModuleKeys = new String[]{REINFORCEMENT_LEFT, BASIS, REINFORCEMENT_RIGHT, HEAD};
        minorModuleKeys = new String[0];
        requiredModules = new String[]{BASIS, HEAD};
    }

    /**
     * 构造默认锻造钢配置的模块化锻造锤实例（供创造物品栏、全息球与指令获取使用）。
     */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        IModularItem.putModuleInSlot(stack, BASIS, "hammer_modular/hammer_basis", "hammer_basis/forged_steel_ingot");
        IModularItem.putModuleInSlot(stack, HEAD, "hammer_modular/hammer_head", "hammer_head/forged_steel_ingot");
        IModularItem.putModuleInSlot(stack, REINFORCEMENT_LEFT, "hammer_modular/reinforcement_slot/reinforcement_slot_1",
                "reinforcement_slot_1/forged_steel_ingot");
        IModularItem.putModuleInSlot(stack, REINFORCEMENT_RIGHT, "hammer_modular/reinforcement_slot/reinforcement_slot_2",
                "reinforcement_slot_2/forged_steel_ingot");
        IModularItem.updateIdentifier(stack);
        return stack;
    }

    /**
     * 模块化锻造锤需放置于世界方可使用，手持在背包中不直接充当便携工具。
     */
    @Override
    public boolean canProvideTools(ItemStack stack) {
        return false;
    }

    /**
     * 判断物品上是否持久化记录了卡锤状态。
     */
    public static boolean isJammed(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(JAMMED_TAG);
    }

    /**
     * 写入或清除物品上的持久化卡锤标记。
     */
    public static void setJammed(ItemStack stack, boolean jammed) {
        if (jammed) {
            stack.getOrCreateTag().putBoolean(JAMMED_TAG, true);
        } else {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(JAMMED_TAG);
            }
        }
    }

    /**
     * 判断锻造锤是否同时具备有效的底座与锤头核心部件。
     */
    public boolean hasMainParts(ItemStack stack) {
        return getModuleFromSlot(stack, BASIS) != null && headLevel(stack) > 0;
    }

    /**
     * 计算锻造锤最终锤等级（锤头基础等级 + 燃烧室数量）。
     */
    public int hammerLevel(ItemStack stack) {
        return headLevel(stack) + countReinforcement(stack, "combustion_chamber");
    }

    /**
     * 计算锻造锤单次锤击的总耗电量（基础 5 点，每个燃烧室额外 +4 点）。
     */
    public int fuelCost(ItemStack stack) {
        return 5 + 4 * countReinforcement(stack, "combustion_chamber");
    }

    private int headLevel(ItemStack stack) {
        ItemModule module = getModuleFromSlot(stack, HEAD);
        VariantData variant = module != null ? module.getVariantData(stack) : null;
        return variant != null && variant.tools != null ? Math.max(0, variant.tools.getLevel(TetraToolActions.hammer)) : 0;
    }

    /**
     * 计算实际卡锤概率（范围 0.0 ~ 1.0）。
     */
    public float jamChance(ItemStack stack) {
        int rawPercent = getEffectLevel(stack, EffectGuiStats.hammerJamRiskEffect)
                - getEffectLevel(stack, EffectGuiStats.hammerReliabilityEffect);
        return Math.max(0, Math.min(100, rawPercent)) / 100.0f;
    }

    /**
     * 统计左右两个强化槽中装有指定强化的总数量（0 ~ 2）。
     */
    public int countReinforcement(ItemStack stack, String improvement) {
        return (hasImprovement(stack, REINFORCEMENT_LEFT, improvement) ? 1 : 0)
                + (hasImprovement(stack, REINFORCEMENT_RIGHT, improvement) ? 1 : 0);
    }

    /**
     * 判断指定主模块槽位是否安装了目标改进。
     */
    public boolean hasImprovement(ItemStack stack, String slot, String improvement) {
        return getModuleFromSlot(stack, slot) instanceof ItemModuleMajor module
                && module.getImprovementLevel(stack, improvement) >= 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (hasMainParts(stack)) {
            tooltip.add(Component.translatable(LEVEL, hammerLevel(stack)).withStyle(ChatFormatting.GRAY));
            int jamPercent = Math.round(jamChance(stack) * 100f);
            tooltip.add(Component.translatable(JAM_CHANCE, jamPercent).withStyle(ChatFormatting.GRAY));
        }
        if (isJammed(stack)) {
            tooltip.add(Component.translatable("tooltip.art_of_forging.modular_hammer.jammed").withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable(USAGE).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.art_of_forging.modular_hammer.place").withStyle(ChatFormatting.GRAY));
    }

    /**
     * 将模块化锻造锤以 1×2×1 结构（上底座 + 下锤头）放置到世界中，兼容草、雪等可替换方块并播放放置音效。
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!hasMainParts(stack)) {
            return InteractionResult.FAIL;
        }

        Level level = context.getLevel();
        Player player = context.getPlayer();
        Direction face = context.getClickedFace();
        BlockPos basePos = context.getClickedPos().relative(face);
        if (face == Direction.UP) {
            basePos = basePos.above();
        }
        BlockPos headPos = basePos.below();
        Direction facing = context.getHorizontalDirection();
        BlockState base = AoFRegistry.MODULAR_HAMMER_BASE.get().defaultBlockState()
                .setValue(ModularHammerBaseBlock.FACING, facing);
        BlockState head = AoFRegistry.MODULAR_HAMMER_HEAD.get().defaultBlockState();
        if (!canPlace(level, player, face, stack, headPos, head) || !canPlace(level, player, face, stack, basePos, base)) {
            if (player != null && !level.isClientSide) {
                player.displayClientMessage(Component.translatable("tooltip.art_of_forging.modular_hammer.blocked"), true);
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            if (!level.setBlock(headPos, head, Block.UPDATE_ALL)) {
                return InteractionResult.FAIL;
            }
            if (!level.setBlock(basePos, base, Block.UPDATE_ALL)
                    || !(level.getBlockEntity(basePos) instanceof ModularHammerBlockEntity hammer)) {
                level.removeBlock(headPos, false);
                return InteractionResult.FAIL;
            }
            hammer.install(stack);
            level.playSound(null, basePos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0f, 0.85f);
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * 校验目标格是否允许放置指定锻造锤方块（允许覆盖草、雪等可替换方块且不与实体碰撞）。
     */
    private static boolean canPlace(Level level, Player player, Direction face, ItemStack stack, BlockPos pos, BlockState state) {
        return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
                && (player == null || (level.mayInteract(player, pos) && player.mayUseItemAt(pos, face, stack)))
                && level.getBlockState(pos).canBeReplaced()
                && level.isUnobstructed(state, pos, CollisionContext.empty());
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMajorGuiOffsets(ItemStack stack) {
        return OFFSETS;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public GuiModuleOffsets getMinorGuiOffsets(ItemStack stack) {
        return NO_OFFSETS;
    }
}
