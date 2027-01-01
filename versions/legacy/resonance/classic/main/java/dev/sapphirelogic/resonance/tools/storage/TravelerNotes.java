package dev.sapphirelogic.resonance.tools.storage;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Optional;

/** 没有 Fabric 附件接口时，把回程点和各机头的选层按玩家账号保存在主世界 */
public final class TravelerNotes extends SavedData {
    private static final String FILE = "sapphirelogic_resonance_visitors";
    private final CompoundTag players;

    /** 新世界使用空名单 */
    private TravelerNotes() {
        this(new CompoundTag());
    }

    /** 重开存档时沿用以前的每人记录 */
    private TravelerNotes(CompoundTag players) {
        this.players = players;
    }

    /** 读取当前账号的一项记录。未曾操作过的机头沿用原有默认值 */
    public static <T> Optional<T> read(Player player, String key, Codec<T> codec) {
        var notes = storage(player);
        CompoundTag record = notes.players.getCompound(player.getStringUUID());
        return SavedTags.read(record, key, codec);
    }

    /** 只在目的地或回程点改变时标记存档需要更新 */
    public static <T> void write(Player player, String key, Codec<T> codec, T value) {
        var notes = storage(player);
        String account = player.getStringUUID();
        CompoundTag record = notes.players.getCompound(account);
        SavedTags.write(record, key, codec, value);
        notes.players.put(account, record);
        notes.setDirty();
    }

    /** 跨维度和重生时都从同一个世界读取，切换存档时自动隔离 */
    private static TravelerNotes storage(Player player) {
        var saved = player.getServer().overworld().getDataStorage();
        return saved.computeIfAbsent(TravelerNotes::new, TravelerNotes::new, FILE);
    }

    /** 保存玩家记录，不保存实体引用 */
    @Override
    public CompoundTag save(CompoundTag target) {
        return target.merge(players);
    }
}
