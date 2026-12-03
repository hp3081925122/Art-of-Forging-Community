package net.acetheeldritchking.art_of_forging.capabilities.subjugation;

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
 * 玩家镇压连击能力提供者，负责按需创建能力实例并处理数据序列化与反序列化。
 */
public class PlayerSubjugationProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    // ==================== 能力令牌与实例缓存 ====================
    /** 玩家镇压连击能力静态引用令牌 */
    public static Capability<PlayerSubjugation> PLAYER_SUBJUGATION =
            CapabilityManager.get(new CapabilityToken<PlayerSubjugation>() {
                // 匿名子类仅用于向框架声明能力泛型类型，无需重写方法
            });

    /** 懒加载缓存的玩家镇压能力实例 */
    private PlayerSubjugation subjugation = null;
    /** 对外暴露的懒加载能力包装对象 */
    private final LazyOptional<PlayerSubjugation> optional = LazyOptional.of(this::createPlayerSubjugation);

    /**
     * 获取或首次初始化玩家镇压能力实例。
     */
    private PlayerSubjugation createPlayerSubjugation() {
        // 首次访问时再实例化数据对象，避免多余内存分配
        if (this.subjugation == null) {
            this.subjugation = new PlayerSubjugation();
        }

        return this.subjugation;
    }

    /**
     * 根据请求的能力类型返回对应的懒加载包装对象。
     */
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        // 仅当请求匹配镇压能力令牌时返回当前实例
        if (cap == PLAYER_SUBJUGATION) {
            return optional.cast();
        }

        return LazyOptional.empty();
    }

    /**
     * 将镇压能力数据序列化为复合标签。
     */
    @Override
    public CompoundTag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        createPlayerSubjugation().saveNBTdata(nbt);
        return nbt;
    }

    /**
     * 从复合标签反序列化恢复镇压能力数据。
     */
    @Override
    public void deserializeNBT(CompoundTag nbt) {
        createPlayerSubjugation().loadNBTdata(nbt);
    }
}
