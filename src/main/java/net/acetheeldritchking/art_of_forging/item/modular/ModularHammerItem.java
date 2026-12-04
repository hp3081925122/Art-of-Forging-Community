package net.acetheeldritchking.art_of_forging.item.modular;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBaseBlock;
import net.acetheeldritchking.art_of_forging.block.hammer.ModularHammerBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.gui.GuiModuleOffsets;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.VariantData;

import java.util.List;

public final class ModularHammerItem extends ModularItem {
    public static final String BASIS = "hammer_basis";
    public static final String HEAD = "hammer_head";
    public static final String USAGE = "tooltip.art_of_forging.modular_hammer.usage";
    public static final String LEVEL = "tooltip.art_of_forging.modular_hammer.level";
    private static final String REINFORCEMENT_LEFT = "reinforcement_slot_1";
    private static final String REINFORCEMENT_RIGHT = "reinforcement_slot_2";
    private static final GuiModuleOffsets OFFSETS = new GuiModuleOffsets(-13, -1, 3, -1, 3, 19, -13, 19);
    private static final GuiModuleOffsets NO_OFFSETS = new GuiModuleOffsets();
    private static final ItemEffect JAM_RISK = ItemEffect.get("art_of_forging:hammer_jam_risk");
    private static final ItemEffect RELIABILITY = ItemEffect.get("art_of_forging:hammer_reliability");

    public ModularHammerItem() {
        super(new Properties().stacksTo(1));
        canHone = false;
        majorModuleKeys = new String[]{REINFORCEMENT_LEFT, BASIS, REINFORCEMENT_RIGHT, HEAD};
        minorModuleKeys = new String[0];
        requiredModules = new String[]{BASIS, HEAD};
    }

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

    @Override
    public boolean canProvideTools(ItemStack stack) {
        return false;
    }

    public boolean hasMainParts(ItemStack stack) {
        return getModuleFromSlot(stack, BASIS) != null && headLevel(stack) > 0;
    }

    public int hammerLevel(ItemStack stack) {
        return headLevel(stack) + countReinforcement(stack, "combustion_chamber");
    }

    private int headLevel(ItemStack stack) {
        ItemModule module = getModuleFromSlot(stack, HEAD);
        VariantData variant = module != null ? module.getVariantData(stack) : null;
        return variant != null && variant.tools != null ? Math.max(0, variant.tools.getLevel(TetraToolActions.hammer)) : 0;
    }

    public float jamChance(ItemStack stack) {
        return Math.max(0, getEffectLevel(stack, JAM_RISK) - getEffectLevel(stack, RELIABILITY)) / 100.0f;
    }

    public int countReinforcement(ItemStack stack, String improvement) {
        return (hasImprovement(stack, REINFORCEMENT_LEFT, improvement) ? 1 : 0)
                + (hasImprovement(stack, REINFORCEMENT_RIGHT, improvement) ? 1 : 0);
    }

    public boolean hasImprovement(ItemStack stack, String slot, String improvement) {
        return getModuleFromSlot(stack, slot) instanceof ItemModuleMajor module
                && module.getImprovementLevel(stack, improvement) >= 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (hasMainParts(stack)) {
            tooltip.add(Component.translatable(LEVEL, hammerLevel(stack)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(USAGE).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.art_of_forging.modular_hammer.place").withStyle(ChatFormatting.GRAY));
    }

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
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean canPlace(Level level, Player player, Direction face, ItemStack stack, BlockPos pos, BlockState state) {
        return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
                && (player == null || (level.mayInteract(player, pos) && player.mayUseItemAt(pos, face, stack)))
                && level.isEmptyBlock(pos)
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
