package net.acetheeldritchking.art_of_forging.util;

/**
 * 生物实体骑枪攻击冷却与命中回弹反馈访问接口（注入到 LivingEntity）。
 */
public interface LanceLivingEntityAccess {
    /** 获取当前攻击蓄力计时器数值。 */
    int artOfForging$getAttackStrengthTicker();

    /** 设置当前攻击蓄力计时器数值。 */
    void artOfForging$setAttackStrengthTicker(int value);

    /** 客户端记录一次骑枪冲锋命中反馈时间并触发本地命中音效。 */
    void artOfForging$triggerKineticHitFeedback();

    /** 获取距离上一次冲锋命中反馈已过去的游戏刻数（含帧插值）。 */
    float artOfForging$getTicksSinceKineticHitFeedback(float partialTick);
}
