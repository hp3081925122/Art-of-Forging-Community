package net.acetheeldritchking.art_of_forging.capabilities.devouring;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家吞噬诅咒能力提供者，负责按需创建能力实例并处理数据序列化与反序列化。
 */
public class PlayerDevouringProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    // ==================== 能力令牌与实例缓存 ====================
    /** 玩家吞噬诅咒能力静态引用令牌 */
    public static Capability<PlayerDevouring> PLAYER_DEVOURING =
            CapabilityManager.get(new CapabilityToken<PlayerDevouring>() {
                // 匿名子类仅用于向框架声明能力泛型类型，无需重写方法
            });

    /** 懒加载缓存的玩家吞噬能力实例 */
    private PlayerDevouring devouring = null;
    /** 对外暴露的懒加载能力包装对象 */
    private final LazyOptional<PlayerDevouring> optional = LazyOptional.of(this::createPlayerDevouring);

    /**
     * 获取或首次初始化玩家吞噬能力实例。
     */
    private PlayerDevouring createPlayerDevouring() {
        // 首次访问时再实例化数据对象，避免多余内存分配
        if (this.devouring == null) {
            this.devouring = new PlayerDevouring();
        }

        return this.devouring;
    }

    /**
     * 根据请求的能力类型返回对应的懒加载包装对象。
     */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        // 仅当请求匹配吞噬能力令牌时返回当前实例
        if (cap == PLAYER_DEVOURING) {
            return optional.cast();
        }

        return LazyOptional.empty();
    }

    /**
     * 将吞噬能力数据序列化为复合标签。
     */
    @Override
    public CompoundTag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        createPlayerDevouring().saveNBTdata(nbt);
        return nbt;
    }

    /**
     * 从复合标签反序列化恢复吞噬能力数据。
     */
    @Override
    public void deserializeNBT(CompoundTag nbt) {
        createPlayerDevouring().loadNBTdata(nbt);
    }
}
