package net.acetheeldritchking.art_of_forging.client.holo;

/**
 * 为全息球改进列表暴露动态基准纵坐标更新能力的内部接口，
 * 避免展开或收起动画把列表重新拉回固定高度而遮挡属性条与小词条。
 */
public interface HoloImprovementListPositionAccess {
    /**
     * 更新改进列表的基准纵坐标并同步重建显示/隐藏位移动画。
     */
    void artOfForging$setDynamicBaseY(int targetY);
}
