package net.acetheeldritchking.art_of_forging.util;

import net.acetheeldritchking.art_of_forging.ArtOfForging;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 模组自定义伤害类型与伤害源构造工具类：
 * 统一管理横扫伤害类型（覆盖普通横扫、真实横扫及「截云」等横扫衍生效果）。
 */
public final class AoFDamageTypes {
    /** 统一的横扫伤害类型键（art_of_forging:sweeping） */
    public static final ResourceKey<DamageType> SWEEPING =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ArtOfForging.MOD_ID, "sweeping"));

    /** 横扫伤害类型标签（#art_of_forging:is_sweeping），供模组与数据包统一判定横扫类伤害 */
    public static final TagKey<DamageType> IS_SWEEPING =
            TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ArtOfForging.MOD_ID, "is_sweeping"));

    private AoFDamageTypes() {
    }

    /**
     * 为指定攻击者构造归属于其本人的横扫伤害源（directEntity 与 causingEntity 均为 attacker）。
     * 若数据包尚未注册该伤害类型则安全回退为原版近战攻击伤害源。
     */
    public static DamageSource sweeping(LivingEntity attacker) {
        Holder.Reference<DamageType> holder = attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(SWEEPING)
                .orElse(null);
        if (holder != null) {
            return new DamageSource(holder, attacker);
        }
        return attacker instanceof Player player
                ? attacker.damageSources().playerAttack(player)
                : attacker.damageSources().mobAttack(attacker);
    }

    /**
     * 判断指定伤害源是否属于横扫伤害类型或横扫伤害标签。
     */
    public static boolean isSweeping(DamageSource source) {
        return source.is(SWEEPING) || source.is(IS_SWEEPING);
    }
}
