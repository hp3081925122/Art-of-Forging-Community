package net.acetheeldritchking.art_of_forging.util;

import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * 创造模式 Tetra 工作台免除工具与经验限制的通用辅助工具类。
 * 仅依赖服务端与客户端共有类型，确保在专用服务端环境下安全加载。
 */
public final class CreativeWorkbenchHelper {
    private CreativeWorkbenchHelper() {
    }

    /**
     * 判断指定玩家当前是否处于创造模式。
     */
    public static boolean isCreative(@Nullable Player player) {
        return player != null && player.isCreative();
    }
}
