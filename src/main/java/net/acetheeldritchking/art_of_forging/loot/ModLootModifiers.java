package net.acetheeldritchking.art_of_forging.loot;

import com.mojang.serialization.Codec;
import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组全局战利品修改器注册类，负责声明并向模组事件总线注册修改器序列化器。
 */
public class ModLootModifiers {
    // ==================== 战利品修改器注册表与注册项 ====================
    /** 全局战利品修改器序列化器延迟注册器 */
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ArtOfForging.MOD_ID);

    /** 向原战利品表追加另一张战利品表内容的修改器序列化器注册项 */
    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> ADD_ITEM =
            LOOT_MODIFIER_SERIALIZERS.register("add_to_table", AddItemModifier.CODEC);

    /**
     * 将战利品修改器延迟注册器挂载到指定的模组事件总线。
     */
    public static void register(IEventBus eventBus) {
        LOOT_MODIFIER_SERIALIZERS.register(eventBus);
    }
}