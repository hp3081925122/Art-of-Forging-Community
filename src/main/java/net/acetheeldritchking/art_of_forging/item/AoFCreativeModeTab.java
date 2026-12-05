package net.acetheeldritchking.art_of_forging.item;

import net.acetheeldritchking.art_of_forging.AoFRegistry;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 锻造之艺创造模式物品栏注册类，负责创建并填充模组专属物品栏。
 */
public class AoFCreativeModeTab {
    // 创造模式物品栏延迟注册器
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArtOfForging.MOD_ID);

    // 锻造之艺专属创造模式物品栏注册对象
    public static final RegistryObject<CreativeModeTab> AOF_TAB = CREATIVE_MODE_TABS.register("art_of_forging",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(AoFRegistry.FORGED_STEEL_INGOT.get()))
                    .title(Component.translatable("creativetab.art_of_forging"))
                    .displayItems((pParameters, pOutput) -> {
                        // 遗物类基础物品、十字章项链、皮革拳套胚件与模块化锻造锤
                        pOutput.accept(AoFRegistry.CURIOUS_ARTIFACT.get());
                        pOutput.accept(AoFRegistry.CROSS_NECKLACE.get());
                        pOutput.accept(AoFRegistry.LEATHER_GAUNTLET.get());
                        pOutput.accept(AoFRegistry.MODULAR_HAMMER.get().getDefaultInstance());

                        // 金属锭与晶体材料
                        pOutput.accept(AoFRegistry.RESONANT_ALLOY.get());
                        pOutput.accept(AoFRegistry.FORGED_STEEL_INGOT.get());
                        pOutput.accept(AoFRegistry.VOBRITE_CRYSTAL.get());
                        pOutput.accept(AoFRegistry.VOBRIVIUM_INGOT.get());
                        pOutput.accept(AoFRegistry.ENDSTEEL_INGOT.get());

                        // 特殊材料、古旧兵器、恶魔兵器与片剪太刀组件
                        pOutput.accept(AoFRegistry.LIFE_FIBER.get());
                        pOutput.accept(AoFRegistry.FANG_CHARM.get());
                        pOutput.accept(AoFRegistry.SIGIL_OF_EDEN.get());
                        pOutput.accept(AoFRegistry.ENIGMATIC_CONSTRUCT.get());
                        pOutput.accept(AoFRegistry.ANCIENT_AXE.get());
                        pOutput.accept(AoFRegistry.ANCIENT_BLADE.get());
                        pOutput.accept(AoFRegistry.ANCIENT_FLAIL.get());
                        pOutput.accept(AoFRegistry.DEMONIC_AXE.get());
                        pOutput.accept(AoFRegistry.DEMONIC_BLADE.get());
                        pOutput.accept(AoFRegistry.DEMONIC_FLAIL.get());
                        pOutput.accept(AoFRegistry.DEVILS_SOUL_GEM.get());
                        pOutput.accept(AoFRegistry.RENDING_SCISSOR_RED.get());
                        pOutput.accept(AoFRegistry.RENDING_SCISSOR_PURPLE.get());
                        pOutput.accept(AoFRegistry.RENDING_SCISSOR_COMPLETE.get());

                        // 科技、秘典与特殊功能组件
                        pOutput.accept(AoFRegistry.NANO_INSECTOID.get());
                        pOutput.accept(AoFRegistry.SOUL_NANO_INSECTOID.get());
                        pOutput.accept(AoFRegistry.ENCODED_CANISTER.get());
                        pOutput.accept(AoFRegistry.ESOTERIC_CODEX.get());
                        pOutput.accept(AoFRegistry.MARK_OF_THE_ARCHITECT.get());
                        pOutput.accept(AoFRegistry.SHOCKWAVE_CHAMBER.get());

                        // 稀有掉落与核心锻造材料
                        pOutput.accept(AoFRegistry.DRAGON_SOUL.get());
                        pOutput.accept(AoFRegistry.SHARDS_OF_MALICE.get());
                        pOutput.accept(AoFRegistry.POTENT_MIXTURE.get());
                        pOutput.accept(AoFRegistry.HEART_OF_ENDER.get());
                        pOutput.accept(AoFRegistry.EERIE_SHARD.get());
                        pOutput.accept(AoFRegistry.SOUL_EMBER.get());
                        pOutput.accept(AoFRegistry.FRAGMENT_OF_EDEN.get());
                        pOutput.accept(AoFRegistry.BRUTE_WAR_EMBLEM.get());

                        // 本模组全部 Tetra 原理图卷轴
                        AoFScrolls.createAll().forEach(pOutput::accept);

                    })
                    .build());

    /**
     * 将创造模式物品栏延迟注册器挂载到模组事件总线。
     */
    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
