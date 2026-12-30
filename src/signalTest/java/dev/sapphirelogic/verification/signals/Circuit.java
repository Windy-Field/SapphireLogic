package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 一份实物电路。用向前和向右的距离描述元件，旋转时整份电路一起转 */
final class Circuit {
    final ServerLevel level;
    final BlockPos center;
    final Direction front;
    private final Map<String, BlockPos> probes = new LinkedHashMap<>();
    private final Map<String, StringBuilder> traces = new LinkedHashMap<>();
    private final List<BlockPos> placed = new ArrayList<>();
    private final List<QueueReading> readings = new ArrayList<>();
    private final Set<String> chunks = new HashSet<>();

    /** 保存这份电路的原点和朝向 */
    Circuit(ServerLevel level, BlockPos center, Direction front) {
        this.level = level;
        this.center = center;
        this.front = front;
    }

    /** 将局部坐标转成同一测试世界内的方块位置 */
    BlockPos at(int forward, int right) {
        BlockPos middle = center.relative(front, forward);
        return middle.relative(front.getClockWise(), right);
    }

    /** 在电路安装前先放好承重面，不向其他试验区发送邻居更新 */
    void support(BlockPos pos) {
        BlockPos bottom = pos.below();
        level.setBlock(bottom, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        placed.add(bottom);
    }

    /** 正常放置方块并记录清理范围，同时统计电路跨越多少个区块 */
    void put(BlockPos pos, BlockState state) {
        if (Math.abs(pos.getX() - center.getX()) > 7 || Math.abs(pos.getZ() - center.getZ()) > 7) {
            throw new IllegalArgumentException("电路超出测试格 " + pos);
        }
        placed.add(pos);
        chunks.add((pos.getX() >> 4) + ":" + (pos.getZ() >> 4));
        level.setBlockAndUpdate(pos, state);
    }

    /** 粉线直接放在实体石块上 */
    void wire(int forward, int right) {
        wire(at(forward, right));
    }

    /** 台阶上可以单独指定高度 */
    void wire(BlockPos pos) {
        support(pos);
        put(pos, GameBridge.block("sapphire_dust").defaultBlockState());
    }

    /** 普通门默认朝整组电路的前方输出 */
    void gate(String name, int forward, int right) {
        gate(name, forward, right, front);
    }

    /** 放置朝指定方向输出的门。输入电平在正式测量之前用实际开关预热 */
    void gate(String name, int forward, int right, Direction output) {
        BlockPos pos = at(forward, right);
        support(pos);
        BlockState state = GameBridge.block(name + "_gate").defaultBlockState();
        put(pos, state.setValue(BlockStateProperties.HORIZONTAL_FACING, output));
        // 模板安装没有玩家放置事件，先让每个门按当前输入求值一次，再等十余刻开始测量
        level.scheduleTick(pos, state.getBlock(), 1);
    }

    /** 安装朝向随电路旋转的落地开关 */
    void control(String id, int forward, int right) {
        control(id, at(forward, right));
    }

    /** 四位编码器的输入按端口方向定位 */
    void control(String id, BlockPos pos) {
        support(pos);
        BlockState state = GameBridge.block(id).defaultBlockState();
        state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        put(pos, state.setValue(BlockStateProperties.HORIZONTAL_FACING, front));
    }

    /** 需要翻转时才拉动真实拉杆，重复设置同一状态不会产生额外通知 */
    void drive(int forward, int right, boolean on) {
        drive(at(forward, right), on);
    }

    /** 从给定位置读出实际拉杆并按需拨动 */
    void drive(BlockPos pos, boolean on) {
        BlockState state = level.getBlockState(pos);
        if (state.getValue(BlockStateProperties.POWERED) != on) {
            GameBridge.pull(level, pos);
        }
    }

    /** 以普通方块状态设置设备模式，不需要打开玩家的交互界面 */
    BlockState device(String id, Direction front, boolean encode) {
        BlockState state = GameBridge.block(id).defaultBlockState();
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, front);
        return flag(state, "encoding", encode);
    }

    /** 读取方块已有的属性，避免新建同名属性 */
    BlockState flag(BlockState state, String name, boolean value) {
        Block block = state.getBlock();
        BooleanProperty property = (BooleanProperty) block.getStateDefinition().getProperty(name);
        if (property == null) {
            throw new IllegalStateException("缺少开关属性 " + name);
        }
        return state.setValue(property, value);
    }

    /** 记录普通测点。每个测点只读自己所在格的方块状态 */
    void watch(String label, int forward, int right) {
        watch(label, at(forward, right));
    }

    /** 台阶、接线柱和多层线路用绝对坐标登记测点 */
    void watch(String label, BlockPos pos) {
        if (probes.put(label, pos) != null) {
            throw new IllegalArgumentException("测点重名 " + label);
        }
        traces.put(label, new StringBuilder());
    }

    /** 在同一时刻读回所有实际电平。十六级信号用单个十六进制数字表示 */
    void sample() {
        for (Map.Entry<String, BlockPos> probe : probes.entrySet()) {
            int value = read(probe.getValue());
            traces.get(probe.getKey()).append(Character.forDigit(value, 16));
        }
    }

    /** 记录可能发生竞争的两个任务，不修改服务器的预约刻队列 */
    void compare(String label, int tick, BlockPos first, BlockPos second) {
        readings.add(new QueueReading(level, label, tick, first, second));
    }

    /** 只在完整采集后写文件，避免每个游戏刻访问磁盘 */
    void save(Results results, String name) {
        for (QueueReading item : readings) {
            results.order(name, front, center, item);
        }
        for (Map.Entry<String, StringBuilder> trace : traces.entrySet()) {
            results.row(name, front, center, chunks.size(), trace.getKey(), trace.getValue().toString());
        }
    }

    /** 测试完成后仅移除本电路放置过的方块。禁止让拆除过程干扰下一项 */
    void clear() {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int index = placed.size() - 1; index >= 0; index = index - 1) {
            level.setBlock(placed.get(index), Blocks.AIR.defaultBlockState(), flags);
        }
    }

    /** 输入、门、线和灯分开读。测点不存在时立即报错，不能把缺件误记为低电平 */
    private int read(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.POWER)) {
            return state.getValue(BlockStateProperties.POWER);
        }
        if (state.hasProperty(BlockStateProperties.POWERED)) {
            return asBit(state.getValue(BlockStateProperties.POWERED));
        }
        if (state.hasProperty(BlockStateProperties.ENABLED)) {
            return asBit(state.getValue(BlockStateProperties.ENABLED));
        }
        if (state.hasProperty(BlockStateProperties.LIT)) {
            return asBit(state.getValue(BlockStateProperties.LIT));
        }
        throw new IllegalStateException("无法读取测点 " + pos + " " + state);
    }

    /** 统一将开关状态写成一位二进制数 */
    private int asBit(boolean active) {
        if (active) {
            return 1;
        }
        return 0;
    }
}
