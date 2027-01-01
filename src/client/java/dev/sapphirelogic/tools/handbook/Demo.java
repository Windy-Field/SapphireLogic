package dev.sapphirelogic.tools.handbook;

import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** 每一帧共用的书页信息。图和说明由同一步驱动，手动切换时保持同步 */
public final class Demo {
    static final int ARRIVAL = 9;
    public final Scene scene = new Scene();
    public final int step;
    public final int tick;
    public final float time;
    public final float age;
    final List<Choice> choices = new ArrayList<>();
    final Playback playback;
    private final GuideBook book;
    private final GuideBook.Part[] parts;
    String lead;
    String subject;
    String explanation;
    String status = "";

    /** 从此刻的播放进度和批准的文稿中生成当前画面 */
    Demo(GuideBook book, GuideBook.Page page, Playback animation, float partialTick) {
        this.book = book;
        playback = animation;
        parts = page.text.parts;
        step = animation.step;
        tick = animation.tick;
        float fraction = 0;
        if (animation.playing) {
            fraction = partialTick;
        }
        time = animation.elapsed + fraction;
        age = tick + fraction;
        explain(0, 1);
        animation.lesson.script.build(this);
        scene.yaw = scene.yaw + animation.turn;
        scene.pitch = Math.max(8, Math.min(84, scene.pitch + animation.tilt));
    }

    /** 根据游戏语言显示图注和操作按钮 */
    public String text(String chinese, String english) {
        return book.text(chinese, english);
    }

    /** 从原文中选定本步的补充说明 */
    public void explain(int part) {
        explain(0, part);
    }

    /** 生物和门型等有多种简介的条目可以换掉段首 */
    public void explain(int intro, int part) {
        lead = parts[intro].body;
        subject = parts[part].title;
        explanation = parts[part].body;
    }

    /** 只填入正文原来预留的周期变量 */
    public void period(int ticks) {
        explanation = explanation.replace("{period}", String.valueOf(ticks));
    }

    /** 适用于宝石交易等有版别区别的附注 */
    public void appendEdition(int basic, int combined) {
        int part = basic;
        if (book.combined()) {
            part = combined;
        }
        explanation = explanation + "\n" + parts[part].body;
    }

    /** 用本页的小标题作为当前展示对象 */
    public String label(int part) {
        return parts[part].title;
    }

    /** 提示当前读数或指出正在操作的器件 */
    public void status(String value) {
        status = value;
    }

    /** 演示中用预设值，手动改动后沿用玩家的选择 */
    public int value(int preset) {
        if (playback.custom >= 0) {
            return playback.custom;
        }
        return preset;
    }

    /** 点选指定样品后直达它所在的演示步骤 */
    public void jump(String label, int target) {
        choices.add(new Choice(label, target, true, target == step && playback.custom < 0));
    }

    /** 添加一个用于更改实验数据的开关 */
    public void control(String label, int result, boolean active) {
        choices.add(new Choice(label, result, false, active));
    }

    /** 将一个值拆成四盏灯的读数，最高位在左 */
    public static String binary(int value) {
        String bits = Integer.toBinaryString(value & 15);
        return "0000".substring(bits.length()) + bits;
    }

    /** 切换单个数位，不改变同一行中的其他开关 */
    public void weights(int value) {
        for (int weight = 8; weight > 0; weight = weight / 2) {
            control(String.valueOf(weight), value ^ weight, (value & weight) != 0);
        }
    }

    /** 新放的物件在前九刻落到目标位置 */
    public float drop() {
        float remaining = Math.max(0, 1 - age / ARRIVAL);
        return remaining * remaining * 0.72F;
    }

    /** 金色标记悬在当前操作的方块上方，跟着镜头旋转 */
    public void point(float x, float y, float z) {
        float offset = (float) Math.sin(time * 0.22) * 0.07F;
        float bottom = y + 0.12F + offset;
        var gold = Blocks.GOLD_BLOCK.defaultBlockState();
        scene.piece(x, bottom, z, 0.1F, 0.09F, 0.1F, gold);
        scene.piece(x, bottom + 0.09F, z, 0.22F, 0.08F, 0.22F, gold);
        scene.piece(x, bottom + 0.17F, z, 0.34F, 0.08F, 0.34F, gold);
        scene.piece(x, bottom + 0.25F, z, 0.12F, 0.2F, 0.12F, gold);
    }

    /** 每个可点位置只表示跳到某一步或写入一个实验值 */
    static final class Choice {
        final String label;
        final int result;
        final boolean jump;
        final boolean active;

        /** 把按钮上的文字、选中状态和触发动作需要的参数放在一起 */
        Choice(String label, int result, boolean jump, boolean active) {
            this.label = label;
            this.result = result;
            this.jump = jump;
            this.active = active;
        }
    }
}
