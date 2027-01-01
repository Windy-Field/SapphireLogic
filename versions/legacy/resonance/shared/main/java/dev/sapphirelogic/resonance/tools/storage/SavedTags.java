package dev.sapphirelogic.resonance.tools.storage;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

import java.util.Optional;

/** 旧存档缺字段时沿用原来的默认值，坐标和守卫名单按原版编码器读写 */
public final class SavedTags {
    /** 取出整型楼层、段数和加工进度 */
    public static int readInt(CompoundTag tag, String name, int fallback) {
        if (tag.contains(name, Tag.TAG_ANY_NUMERIC)) {
            return tag.getInt(name);
        }
        return fallback;
    }

    /** 记录游戏刻时使用长整数，避免读档后提前结束计时 */
    public static long readLong(CompoundTag tag, String name, long fallback) {
        if (tag.contains(name, Tag.TAG_ANY_NUMERIC)) {
            return tag.getLong(name);
        }
        return fallback;
    }

    /** 恢复升降装置的高度 */
    public static float readFloat(CompoundTag tag, String name, float fallback) {
        if (tag.contains(name, Tag.TAG_ANY_NUMERIC)) {
            return tag.getFloat(name);
        }
        return fallback;
    }

    /** 读取轴角和速度的小数部分 */
    public static double readDouble(CompoundTag tag, String name, double fallback) {
        if (tag.contains(name, Tag.TAG_ANY_NUMERIC)) {
            return tag.getDouble(name);
        }
        return fallback;
    }

    /** 兼容尚未保存开关状态的旧机器 */
    public static boolean readBoolean(CompoundTag tag, String name, boolean fallback) {
        if (tag.contains(name, Tag.TAG_ANY_NUMERIC)) {
            return tag.getBoolean(name);
        }
        return fallback;
    }

    /** 方向和角色名称缺失时使用调用者指定的默认名称 */
    public static String readString(CompoundTag tag, String name, String fallback) {
        if (tag.contains(name, Tag.TAG_STRING)) {
            return tag.getString(name);
        }
        return fallback;
    }

    /** 坐标或名单缺失时交给调用者决定恢复办法 */
    public static <T> Optional<T> read(CompoundTag tag, String name, Codec<T> codec) {
        Tag value = tag.get(name);
        if (value == null) {
            return Optional.empty();
        }
        return codec.parse(NbtOps.INSTANCE, value).result();
    }

    /** 只保存实际存在的记录，编码失败时给出字段名 */
    public static <T> void write(CompoundTag tag, String name, Codec<T> codec, T value) {
        if (value != null) {
            var encoded = codec.encodeStart(NbtOps.INSTANCE, value).result();
            if (encoded.isEmpty()) {
                throw new IllegalStateException("无法保存 " + name);
            }
            tag.put(name, encoded.get());
        }
    }
}
