package net.acetheeldritchking.art_of_forging.util;

/**
 * 玩家切枪动画进度访问接口（注入到 Player）。
 */
public interface LancePlayerAccess {
    /** 获取骑枪切换时的平滑举起进度（0.0 ~ 1.0）。 */
    float artOfForging$getItemSwapScale(float partialTick);
}
