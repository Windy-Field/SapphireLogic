package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 六个版本都用实际方块检查打孔、调速、输出方向和取带断电 */
final class ReaderCheck {
    private static final int[] PERIODS = {5, 10, 20, 40};
    private static final BlockPos POSITION = new BlockPos(48, 101, 48);
    private final Circuit circuit;
    private ReaderEntity reader;
    private int age;

    /** 在正式电路下方的空层搭一个独立的测试区 */
    ReaderCheck(ServerLevel level) {
        circuit = new Circuit(level, POSITION, Direction.NORTH);
    }

    /** 先检验所有档位，再让实体读带机在最快档连续运行一整圈 */
    boolean finished() {
        if (age == 0) {
            checkClock();
            install();
            program();
        }
        int period = PERIODS[0];
        boolean high = age < period || age >= period * TapeCode.LENGTH;
        checkOutput(high);
        if (age == period * TapeCode.LENGTH + 1) {
            ItemStack strip = reader.removeItem(0, 1);
            expect(TapeCode.read(strip) == 128, "取出后程序丢失");
            checkOutput(false);
            circuit.clear();
            System.out.println("LAB READER OK periods=5,10,20,40 pattern=10000000");
            return true;
        }
        age = age + 1;
        return false;
    }

    /** 存档恢复在每一拍的最后一刻，下一刻应回到第一拍 */
    private void checkClock() {
        for (int speed = 0; speed < PERIODS.length; speed = speed + 1) {
            Transport clock = new Transport();
            int ticks = PERIODS[speed];
            clock.restore(TapeCode.LENGTH - 1, Transport.PLAYING, speed, ticks - 1);
            expect(clock.tick() && clock.get(Transport.HEAD) == 0, "恢复后读头没有回卷");
            for (int elapsed = 1; elapsed < ticks; elapsed = elapsed + 1) {
                expect(!clock.tick(), "时钟提前跳拍");
            }
            expect(clock.tick() && clock.get(Transport.HEAD) == 1, "时钟跳拍时间不对");
        }
    }

    /** 正面和背面各放一份蓝晶粉，两段线路互不接触 */
    private void install() {
        circuit.support(POSITION);
        circuit.put(POSITION, ReaderModule.BLOCK.defaultBlockState());
        circuit.wire(1, 0);
        circuit.wire(-1, 0);
        reader = (ReaderEntity) circuit.level.getBlockEntity(POSITION);
        expect(reader != null, "读带机没有生成容器");
        expect(!reader.canPlaceItem(0, new ItemStack(Items.STONE)), "错误材料进入读带机");
    }

    /** 用生存模式的普通纸打一个孔，按键从默认 10 刻依次切到 20、40 和 5 刻 */
    private void program() {
        reader.setItem(0, new ItemStack(Items.PAPER));
        expect(reader.press(0), "无法给普通纸打孔");
        ItemStack strip = reader.getItem(0);
        expect(strip.is(ReaderModule.STRIP) && TapeCode.read(strip) == 128, "首拍写入错误");
        expect(reader.press(ReaderMenu.STEP), "无法单步");
        checkOutput(true);
        expect(reader.press(ReaderMenu.RESET), "无法复位");
        checkOutput(false);
        for (int step = 0; step < 3; step = step + 1) {
            expect(reader.press(ReaderMenu.SPEED), "无法调速");
        }
        expect(reader.press(ReaderMenu.PLAY), "无法播放");
        expect(!reader.press(1), "播放时仍可编辑");
    }

    /** 比较机身和前后两段真实线路，后方不能接收到电平 */
    private void checkOutput(boolean high) {
        BlockState machine = circuit.level.getBlockState(POSITION);
        BlockState front = circuit.level.getBlockState(circuit.at(1, 0));
        BlockState back = circuit.level.getBlockState(circuit.at(-1, 0));
        expect(machine.getValue(BlockStateProperties.POWERED) == high, "机身电平不符");
        expect(front.getValue(BlockStateProperties.POWERED) == high, "正面蓝晶线电平不符");
        expect(!back.getValue(BlockStateProperties.POWERED), "读带机向背面串电");
    }

    /** 给出误差出现的准确游戏刻 */
    private void expect(boolean valid, String reason) {
        if (!valid) {
            throw new IllegalStateException("读带机第 " + age + " 刻 " + reason);
        }
    }
}
