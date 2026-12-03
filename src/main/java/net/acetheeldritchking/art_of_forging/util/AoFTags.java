package net.acetheeldritchking.art_of_forging.util;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 模组自定义标签定义类，集中管理本模组使用的游戏注册表标签键。
 */
public class AoFTags {
    /**
     * 实体类型标签分组。
     */
    public static class Entities {
        /** 首领实体标签，用于标识受巨兽克星等效果加成的首领生物 */
        public static final TagKey<EntityType<?>> BOSS_ENTITIES = TagKey.create
                (ForgeRegistries.ENTITY_TYPES.getRegistryKey(),
                        new ResourceLocation(ArtOfForging.MOD_ID, "bosses"));
    }
}
