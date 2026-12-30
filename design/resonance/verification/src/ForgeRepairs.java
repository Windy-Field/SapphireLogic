package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** 复现旧存档已经缺线的情况，继续验证半场上限和替换门的有效性 */
final class ForgeRepairs {
    private static final int HALF = 213;
    private final ForgeFloor floor;
    private final FieldVisit visit;
    private final List<BlockPos> removable = new ArrayList<>();
    private final BlockPos socket;
    private final BlockPos last;

    /** 选取远左回纹中的十三格暗线，让中柜能从正好半场再多出一格 */
    ForgeRepairs(ForgeFloor floor) {
        this.floor = floor;
        visit = floor.visit;
        socket = floor.at(0, 2, ForgeFloor.SOCKET);
        for (int x = -19; x <= -9; x = x + 1) {
            for (int z = -16; z <= -6; z = z + 1) {
                BlockPos point = floor.at(x, 2, z);
                if (floor.wire(point)) {
                    removable.add(point);
                }
            }
        }
        last = removable.get(12);
    }

    /** 每轮先接通左右两路，再用中柜测试半场边界和门的工作状态 */
    void inspect(int tick) {
        int elapsed = tick - 860;
        int round = elapsed / 125;
        int age = elapsed % 125;
        if (age == 0) {
            visit.command("gamemode creative");
            if (round > 0) {
                for (int index = 0; index < 12; index = index + 1) {
                    floor.place(removable.get(index), "sapphire_dust");
                }
            }
            floor.panel(-14, true);
        }
        if (age == 25) {
            floor.panel(14, true);
        }
        if (age == 50) {
            floor.panel(14, false);
        }
        if (age == 73) {
            for (int index = 0; index < 12; index = index + 1) {
                simulateOldGap(removable.get(index));
            }
            if (round == 1) {
                simulateOldGap(last);
            }
            if (round == 2) {
                swap("nor_gate");
            }
            floor.panel(0, true);
        }
        if (age == 89) {
            if (round == 0) {
                expectPower(426, HALF);
                verifyOriginal(last);
                floor.panel(0, false);
            } else {
                correctCircuit(round);
            }
        }
        if (age == 105 && round > 0) {
            expectPower(426, HALF);
            floor.panel(0, false);
        }
        if (age == 116) {
            expectPower(426, 0);
        }
    }

    /** 负荷超标或门型不对时不扣次数，修好后可以立即使用同一机柜 */
    private void correctCircuit(int round) {
        if (round == 1) {
            expectPower(425, 0);
            floor.place(last, "sapphire_dust");
        } else {
            expectPower(426, 0);
            swap("xnor_gate");
        }
        floor.panel(0, true);
    }

    /** 只有试验夹具直接构造旧世界里的缺口，新版玩家不能再这样拆线 */
    private void simulateOldGap(BlockPos point) {
        visit.level.setBlockAndUpdate(point, Blocks.AIR.defaultBlockState());
        visit.expect(!floor.wire(point), "旧存档缺口没有准备好");
    }

    /** 第一次敲击只取走盖板，第二次也不能移除原装线 */
    private void verifyOriginal(BlockPos point) {
        if (visit.level.getBlockState(point).getValue(SapphireWireBlock.COVERED)) {
            visit.player.gameMode.destroyBlock(point);
            visit.expect(floor.wire(point), "揭盖误拆了粉线");
        }
        visit.player.gameMode.destroyBlock(point);
        visit.expect(floor.wire(point), "本区断电时拆掉了原装粉线");
    }

    /** 新装的门正对入口，接到机柜左右两个触点 */
    private void swap(String name) {
        visit.player.gameMode.destroyBlock(socket);
        visit.expect(visit.level.isEmptyBlock(socket), "机柜未断电");
        visit.player.setYRot(floor.turn.rotate(Direction.SOUTH).toYRot());
        floor.place(socket, name);
        var state = visit.level.getBlockState(socket);
        visit.expect(!state.isAir() && !state.getValue(BlockStateProperties.POWERED), "无法装回逻辑门 " + name);
    }

    /** 不读取保护代码的计数，重新从现场方块核实亮线比例 */
    private void expectPower(int expectedTotal, int expectedLive) {
        int total = 0;
        int live = 0;
        for (int x = -27; x <= 27; x = x + 1) {
            for (int row = -27; row <= 28; row = row + 1) {
                var state = visit.level.getBlockState(floor.at(x, 2, row));
                if (state.getBlock() instanceof SapphireWireBlock) {
                    total = total + 1;
                    if (state.getValue(SapphireWireBlock.POWERED)) {
                        live = live + 1;
                    }
                }
            }
        }
        visit.expect(total == expectedTotal && live == expectedLive, "改线后电平错误 " + live + "/" + total);
        System.out.println("FORGE REPAIR " + live + "/" + total);
    }
}
