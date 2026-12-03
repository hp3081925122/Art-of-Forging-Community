package net.acetheeldritchking.art_of_forging.client.holo;

/**
 * 为全息球属性统计栏暴露实际内容总高度的内部接口，供详情页动态调整下方按钮与改进列表位置。
 */
public interface HoloStatsLayoutAccess {
    /**
     * 返回当前可见主属性条与独立小词条区域合计占用的像素高度。
     */
    int artOfForging$getTotalContentHeight();
}
