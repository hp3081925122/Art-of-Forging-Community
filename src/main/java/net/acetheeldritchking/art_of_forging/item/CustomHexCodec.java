package net.acetheeldritchking.art_of_forging.item;


import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.PrimitiveCodec;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * 自定义十六进制整数编解码器，用于在序列化格式中读写十六进制颜色或数值字符串。
 */
@ParametersAreNonnullByDefault
public class CustomHexCodec implements PrimitiveCodec<Integer> {
    // 复用的底层十六进制编解码器静态实例
    public static final se.mickelus.mutil.util.HexCodec instance = new se.mickelus.mutil.util.HexCodec();

    /**
     * 默认无参构造方法。
     */
    public CustomHexCodec() {
    }

    /**
     * 从动态序列化输入读取十六进制字符串并解析为整型数值。
     */
    public <T> DataResult<Integer> read(DynamicOps<T> ops, T input) {
        // 先提取字符串内容，再按十六进制基数解析并截断为整型
        return ops.getStringValue(input).map((val) -> {
            return (int) Long.parseLong(val, 16);
        });
    }

    /**
     * 将整型数值编码为无前缀的十六进制字符串并写入动态格式。
     */
    public <T> T write(DynamicOps<T> ops, Integer value) {
        return ops.createString(Integer.toHexString(value));
    }

    /**
     * 返回当前编解码器的文本名称标识。
     */
    public String toString() {
        return "mutil-hex";
    }
}
