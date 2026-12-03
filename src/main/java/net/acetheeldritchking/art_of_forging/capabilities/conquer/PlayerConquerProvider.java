package net.acetheeldritchking.art_of_forging.capabilities.conquer;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家征服层数能力提供者，负责按需创建能力实例并提供标签序列化接口。
 */
public class PlayerConquerProvider implements ICapabilityProvider, INBTSerializable {
    // ==================== 能力令牌与实例缓存 ====================
    /** 玩家征服层数能力静态引用令牌 */
    public static Capability<PlayerConquer> PLAYER_CONQUER =
            CapabilityManager.get(new CapabilityToken<PlayerConquer>() {
                // 匿名子类仅用于向框架声明能力泛型类型，无需重写方法
            });

    /** 懒加载缓存的玩家征服能力实例 */
    private PlayerConquer conquer = null;
    /** 对外暴露的懒加载能力包装对象 */
    private final LazyOptional<PlayerConquer> optional = LazyOptional.of(this::createPlayerConquer);

    /**
     * 获取或首次初始化玩家征服能力实例。
     */
    private PlayerConquer createPlayerConquer() {
        // 首次访问时再实例化数据对象，避免多余内存分配
        if (this.conquer == null) {
            this.conquer = new PlayerConquer();
        }

        return this.conquer;
    }

    /**
     * 根据请求的能力类型返回对应的懒加载包装对象。
     */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        // 仅当请求匹配征服能力令牌时返回当前实例
        if (cap == PLAYER_CONQUER) {
            return optional.cast();
        }

        return LazyOptional.empty();
    }

    /**
     * 将征服能力数据序列化为复合标签。
     */
    @Override
    public Tag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        createPlayerConquer().saveNBTdata(nbt);
        return nbt;
    }

    /**
     * 反序列化回调，当前实现留空未读取标签数据。
     */
    @Override
    public void deserializeNBT(Tag nbt) {

    }
}
