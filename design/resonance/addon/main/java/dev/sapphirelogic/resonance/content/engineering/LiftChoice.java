package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/** 把手动选层记在玩家存档中。相同坐标的不同维度、同一井道的不同机头分别记忆 */
final class LiftChoice {
    private static final int MAX_STATIONS = 64;
    private static final Codec<LiftChoice> CODEC = RecordCodecBuilder.create(LiftChoice::fields);
    private static AttachmentType<List<LiftChoice>> recent;
    private final GlobalPos station;
    private final int height;

    /** 保存实际楼层高度，增减中间站台时目的地不会跟着序号变化 */
    private LiftChoice(GlobalPos station, int height) {
        this.station = station;
        this.height = height;
    }

    /** 没有个人记录时继承旧存档里这个机头的选层 */
    static int selected(Player player, BlockPos control, int legacy) {
        GlobalPos key = GlobalPos.of(player.level().dimension(), control);
        for (LiftChoice choice : player.getAttachedOrElse(recent, List.of())) {
            if (choice.station.equals(key)) {
                return choice.height;
            }
        }
        return legacy;
    }

    /** 最近操作的机头排在最前，重复选层替换旧记录，不会给其他玩家发名单 */
    static void remember(Player player, BlockPos control, int height) {
        GlobalPos key = GlobalPos.of(player.level().dimension(), control.immutable());
        List<LiftChoice> choices = new ArrayList<>();
        choices.add(new LiftChoice(key, height));
        for (LiftChoice choice : player.getAttachedOrElse(recent, List.of())) {
            if (choices.size() >= MAX_STATIONS) {
                break;
            }
            if (!choice.station.equals(key)) {
                choices.add(choice);
            }
        }
        player.setAttached(recent, List.copyOf(choices));
    }

    /** 在服务器读取第一个玩家之前登记存档格式 */
    static void register() {
        recent = AttachmentRegistry.create(ValleyBlocks.id("lift_choices"), LiftChoice::persist);
    }

    /** 玩家死亡后继续保留手动选择，四角接线仍然优先 */
    private static void persist(AttachmentRegistry.Builder<List<LiftChoice>> builder) {
        builder.persistent(CODEC.listOf());
        builder.copyOnDeath();
    }

    /** 每项只保存机头和目的层，不保存玩家或区块对象 */
    private static App<RecordCodecBuilder.Mu<LiftChoice>, LiftChoice> fields(
            RecordCodecBuilder.Instance<LiftChoice> fields) {
        var point = GlobalPos.CODEC.fieldOf("station").forGetter(LiftChoice::station);
        var floor = Codec.INT.fieldOf("height").forGetter(LiftChoice::height);
        return fields.group(point, floor).apply(fields, LiftChoice::new);
    }

    /** 供存档编码器读取带维度的机头坐标 */
    private GlobalPos station() {
        return station;
    }

    /** 供存档编码器读取目的层高度 */
    private int height() {
        return height;
    }
}
