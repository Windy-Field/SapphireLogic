package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import java.util.List;

/** 一种电路测试只需说明怎样搭建、何时改变输入和测到第几刻 */
abstract class Scenario {
    final String name;
    final int lastTick;
    final BlockPos shift;

    /** 第零刻是输入变化之前的基线，最后一刻也会采样 */
    Scenario(String name, int lastTick) {
        this(name, lastTick, BlockPos.ZERO);
    }

    /** 平移向量使用固定世界坐标，与电路的正面朝向无关 */
    Scenario(String name, int lastTick, BlockPos shift) {
        this.name = name;
        this.lastTick = lastTick;
        this.shift = shift;
    }

    /** 安装元件并登记测点 */
    abstract void build(Circuit board);

    /** 输入改变后立即在同一游戏刻读数 */
    abstract void change(Circuit board, int tick);

    /** 先施加输入再采集同一刻的信号。批量地形对照可以在整组输入前后插入操作 */
    void sampleAll(List<Circuit> boards, int tick) {
        for (Circuit board : boards) {
            change(board, tick);
            board.sample();
        }
    }

    /** 每组测量结束后清理本轮搭建的电路 */
    void remove(Circuit board) {
        board.clear();
    }
}
