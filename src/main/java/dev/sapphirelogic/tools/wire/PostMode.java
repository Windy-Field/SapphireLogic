package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.content.converter.SignalPost;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** 一根柱子至多有一个外接端，另一个接头留给相邻柱子或编译码器 */
public enum PostMode implements StringRepresentable {
    BUS("bus", false),
    BLUE_IN("blue_in", true),
    BLUE_OUT("blue_out", false),
    RED_IN("red_in", true),
    RED_OUT("red_out", false);

    public static final EnumProperty<PostMode> MODE = EnumProperty.create("mode", PostMode.class);
    public static final BooleanProperty FIRST = BooleanProperty.create("first");
    public final boolean input;
    private final String name;

    /** 名称供存档、模型和操作提示共用 */
    PostMode(String name, boolean input) {
        this.name = name;
        this.input = input;
    }

    /** 同色粉末依次选输入、输出、恢复通用接头。换颜色时始终从输入开始 */
    static PostMode next(PostMode current, ItemStack held) {
        PostMode input = BLUE_IN;
        PostMode output = BLUE_OUT;
        if (held.is(Items.REDSTONE)) {
            input = RED_IN;
            output = RED_OUT;
        }
        if (current == input) {
            return output;
        }
        if (current == output) {
            return BUS;
        }
        return input;
    }

    /** 只有被指定的外端改成粉线接头，另一端的四位传输不变 */
    public static PostMode at(BlockState state, Direction side) {
        if (state.getValue(MODE) == BUS || side != tip(state)) {
            return BUS;
        }
        return state.getValue(MODE);
    }

    /** 两个接头按路线名称的先后排列，转动结构后要重新找出外端 */
    public static Direction tip(BlockState state) {
        PostRoute route = state.getValue(SignalPost.ROUTE);
        if (state.getValue(FIRST)) {
            return route.first;
        }
        return route.second;
    }

    /** 设置外端时丢弃旧读数，交给本轮线路更新重算 */
    public static BlockState configure(BlockState state, PostMode mode, Direction side) {
        boolean first = mode != BUS && state.getValue(SignalPost.ROUTE).first == side;
        BlockState changed = state.setValue(FIRST, first).setValue(MODE, mode);
        return changed.setValue(SignalPost.VALUE, 0);
    }

    /** 蓝晶输入和输出都能接蓝晶粉，红石则只接红色套环 */
    public boolean blue() {
        return this == BLUE_IN || this == BLUE_OUT;
    }

    /** 只允许红石粉连接到朝向它的红色接头 */
    public static boolean redPort(BlockState state, Direction side) {
        PostMode mode = at(state, side);
        return mode == RED_IN || mode == RED_OUT;
    }

    /** 两种粉线之间仍需要转换器，不能用一对接线柱绕过转换 */
    boolean accepts(PostMode source) {
        return this == BUS || source == BUS || blue() == source.blue();
    }

    /** 游戏把这个名字写入方块状态 */
    @Override
    public String getSerializedName() {
        return name;
    }
}
