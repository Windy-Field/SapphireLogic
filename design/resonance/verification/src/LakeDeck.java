package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.LiftRoute;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.BatchMachine;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

/** 在琥珀苇泽的湖面选一处能落下整座工坊的空地，只用于新建的教学存档 */
final class LakeDeck extends SiteFrame {
    static final BlockPos BANK = new BlockPos(1668, 67, -1669);
    private static final BlockPos CORNER = new BlockPos(-11, -9, -9);
    private final WorksYard yard;
    private final FieldVisit visit;
    final BlockPos gate;
    final BlockPos wheel;
    final BlockPos mill;
    private final BlockPos smoker;
    private final BlockPos resonator;
    final BlockPos lower;
    final BlockPos upper;

    /** 记录图纸内各个独立工位的位置 */
    LakeDeck(WorksYard yard, BlockPos origin) {
        super(origin, Rotation.NONE);
        this.yard = yard;
        visit = yard.visit;
        gate = at(-4, 3, -3);
        wheel = at(-4, 2, 0);
        mill = at(0, 2, 0);
        smoker = at(1, 2, 0);
        resonator = at(4, 2, 0);
        lower = at(8, 1, -2);
        upper = at(8, 13, -2);
    }

    /** 优先选岸边的水面，支柱会一直伸到河床 */
    static LakeDeck find(WorksYard yard) {
        int waterline = yard.level.getSeaLevel() - 1;
        for (var column : BlockPos.spiralAround(BANK, 85, Direction.EAST, Direction.SOUTH)) {
            BlockPos center = column.atY(waterline);
            if (lake(yard, center)) {
                return new LakeDeck(yard, center.above(2));
            }
        }
        throw new IllegalStateException("没有找到足够宽敞的湖面，高度 " + waterline);
    }

    /** 跳过小水洼、岸上地形和树木，不平整任何原有建筑 */
    private static boolean lake(WorksYard yard, BlockPos center) {
        if (!yard.level.getBlockState(center).is(Blocks.WATER)) {
            return false;
        }
        for (int x = -12; x <= 12; x = x + 2) {
            for (int z = -10; z <= 10; z = z + 2) {
                var point = center.offset(x, 0, z);
                if (!yard.level.getBlockState(point).is(Blocks.WATER)) {
                    return false;
                }
                if (!yard.level.isEmptyBlock(point.above(3))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 用游戏自带的模板放置命令，只把坐标记在演示世界 */
    void assemble() {
        var start = origin.offset(CORNER);
        visit.command("place template sapphirelogic:examples/waterworks " + start.toShortString().replace(",", ""));
        System.out.println("WORKS ORIGIN " + origin);
    }

    /** 操作蓝晶拉杆，不能直接改控制器的内部状态 */
    void switchGate() {
        yard.click(gate.above(), ItemStack.EMPTY, false);
    }

    /** 记录一条轴上的全部动力状态，不把轴旁的装饰柱当作设备 */
    void inspect(boolean running) {
        for (int x = -4; x <= 0; x = x + 1) {
            var pos = at(x, 2, 0);
            var state = visit.level.getBlockState(pos);
            int stage = state.getValueOrElse(MachineBlock.STAGE, 0);
            boolean moving = stage >= MachineBlock.FORWARD;
            System.out.println("WORKS SHAFT " + x + " " + state);
            visit.expect(stage > 0 && moving == running, "水工坊动力错误 " + pos);
        }
        visit.expect(LiftRoute.complete(visit.level, lower, Direction.SOUTH), "下层站台不完整");
        visit.expect(LiftRoute.complete(visit.level, upper, Direction.SOUTH), "上层站台不完整");
        System.out.println("WORKS GATE " + visit.level.getBlockState(gate) + " " + visit.level.getBlockState(gate.above()));
        System.out.println("WORKS WATER " + visit.level.getBlockState(wheel.below()));
    }

    /** 给指定的磨坊投入小麦用于实机演示 */
    void load(BlockPos pos, ItemStack stack) {
        Processor processor = (Processor) visit.level.getBlockEntity(pos);
        processor.setItem(Processor.INPUT, stack);
    }

    /** 把磨出的面粉和燃料交给原版烟熏炉，同时启动独立的晶体加工 */
    void moveFlour() {
        Processor grinder = (Processor) visit.level.getBlockEntity(mill);
        ItemStack flour = grinder.removeItem(Processor.OUTPUT, 2);
        System.out.println("WORKS FLOUR " + flour);
        visit.expect(flour.getCount() > 0, "水流没有带动磨机");
        var oven = (Container) visit.level.getBlockEntity(smoker);
        oven.setItem(0, flour);
        oven.setItem(1, new ItemStack(Items.COAL));
        var machine = (BatchMachine) visit.level.getBlockEntity(resonator);
        machine.setItem(BatchMachine.INPUT, new ItemStack(Items.AMETHYST_SHARD, 2));
        yard.click(resonator.west(2), ItemStack.EMPTY, true);
    }

    /** 检查烟熏炉和谐振器的产物，留在工位供玩家取出 */
    void products() {
        var oven = (Container) visit.level.getBlockEntity(smoker);
        ItemStack bread = oven.getItem(2);
        System.out.println("WORKS BREAD " + bread);
        visit.expect(bread.is(Items.BREAD), "烟熏炉没有烤出面包");
        var machine = (BatchMachine) visit.level.getBlockEntity(resonator);
        ItemStack wafer = machine.getItem(BatchMachine.OUTPUT);
        System.out.println("WORKS WAFER " + wafer);
        visit.expect(wafer.is(yard.product(WorkshopMaterials.WAFER)), "振荡器未带动晶体加工");
    }

    /** 相机用本地图纸定位，不依赖工坊在世界中的绝对坐标 */
    void view(int x, int y, int z, int aimX, int aimY, int aimZ) {
        visit.command("tp @s " + pose(x, y, z, aimX, aimY, aimZ));
    }
}
