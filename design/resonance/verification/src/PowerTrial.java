package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.engineering.StoneMill;
import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.content.power.SapphireDynamo;
import dev.sapphirelogic.resonance.content.power.SapphireMotor;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import dev.sapphirelogic.resonance.tools.power.PowerBuffer;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import team.reborn.energy.api.EnergyStorage;

/** 活水发电、储电、异地取力和外部供电在同一个隔离世界中连续完成 */
final class PowerTrial implements TrialPlan {
    private static final BlockPos WHEEL = new BlockPos(-4, 162, 0);
    private static final BlockPos DYNAMO = new BlockPos(0, 162, 0);
    private static final BlockPos SECOND = DYNAMO.east(2);
    private static final BlockPos MOTOR = DYNAMO.south(6);
    private static final BlockPos REMOTE = MOTOR.east(2);
    private static final BlockPos LOOP = MOTOR.east(4);
    private static final int[] SHOTS = {143, 212, 317, 370, 463, 513, 593, 642, 731};
    private final WorksYard yard;
    private final FieldVisit visit;
    private final GuestGrid grid;
    private final boolean review;
    private long balance;
    private long extra;
    private long carried;

    /** 按测试编号检查外部模组是否齐全，读档检查只打开专用副本 */
    PowerTrial(MinecraftServer server, String label, boolean review) {
        yard = new WorksYard(server);
        visit = yard.visit;
        grid = new GuestGrid(yard, DYNAMO);
        grid.requireMods(label);
        this.review = review;
    }

    /** 发电机、远处的电动机和两款第三方电池箱分别留图 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : SHOTS) {
            if (previous < shot && tick >= shot && tick < shot + 8) {
                return shot;
            }
        }
        return 0;
    }

    /** 使用真实水流和方块更新产生电量，最后拆下传动轴再存盘 */
    @Override
    public boolean advance(int tick) {
        if (review) {
            if (tick == 98) {
                verifySaved();
                return visit.report();
            }
            return false;
        }
        if (tick == 15) {
            yard.arrive();
        }
        if (tick == 82) {
            build();
        }
        if (tick >= 140 && tick < 250) {
            meter(tick);
        }
        if (tick >= 250 && tick < 377) {
            remote(tick);
        }
        if (tick >= 377 && tick <= 555) {
            exchange(tick);
        }
        if (tick == 560 || tick == 664) {
            visit.command("gamemode creative");
            visit.command("tp @s 4.5 162 -4.5 53 12");
            if (tick == 560) {
                grid.wire(GuestGrid.TECH);
            } else {
                grid.wire(GuestGrid.ENERGIZED);
                new WindingTrial(yard).check();
            }
        }
        if (tick == 620 || tick == 720) {
            grid.output();
        }
        if (tick == 651 || tick == 756) {
            grid.unplug();
        }
        if (tick == 773) {
            visit.command("gamemode spectator");
            visit.command("tp @s 2.4 163.2 3.8 150 22");
            yard.level.removeBlock(DYNAMO.west(), false);
        }
        if (tick == 805) {
            var buffer = power(DYNAMO).buffer();
            balance = buffer.stored();
            visit.expect(yard.stage(DYNAMO) < MachineBlock.FORWARD, "断轴后仍然运动");
        }
        if (tick == 825) {
            visit.expect(balance == power(DYNAMO).buffer().stored(), "断轴后仍然发电");
            checkLimits();
        }
        if (tick == 866) {
            verifySaved();
            return visit.report();
        }
        return false;
    }

    /** 水轮旁放发电机，远处单独用电动机带动一台磨坊和一台空载发电机 */
    private void build() {
        yard.floor();
        yard.race(WHEEL);
        visit.command("fill 0 161 1 0 161 2 minecraft:smooth_stone");
        visit.command("fill 0 161 6 4 161 6 minecraft:dark_oak_planks");
        for (int x = -3; x <= -1; x = x + 1) {
            yard.machine(DYNAMO.offset(x, 0, 0), DriveShaft.ID, Direction.EAST);
        }
        yard.machine(DYNAMO, SapphireDynamo.ID, Direction.SOUTH);
        yard.machine(MOTOR, SapphireMotor.ID, Direction.SOUTH);
        yard.machine(MOTOR.east(), DriveShaft.ID, Direction.EAST);
        yard.machine(REMOTE, StoneMill.ID, Direction.SOUTH);
        yard.machine(REMOTE.east(), DriveShaft.ID, Direction.EAST);
        yard.machine(LOOP, SapphireDynamo.ID, Direction.SOUTH);
        var wire = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:sapphire_dust"));
        place(DYNAMO.south(), wire);
        place(DYNAMO.south(2), Blocks.REDSTONE_WIRE);
        place(WHEEL.below().north(5), Blocks.WATER);
        visit.command("tp @s 1.64 162.1 3.7 160 20");
    }

    /** 先验证信号与电网分开，再核对同一水轮带两台发电机的功率 */
    private void meter(int tick) {
        if (tick == 140) {
            visit.expect(power(DYNAMO).buffer().stored() > 32, "发电机没电");
            testPort();
            var blue = yard.level.getBlockState(DYNAMO.south());
            var red = yard.level.getBlockState(DYNAMO.south(2));
            visit.expect(blue.getValueOrElse(SapphireWireBlock.POWERED, false), "运转信号没有到蓝晶线");
            visit.expect(red.getValueOrElse(BlockStateProperties.POWER, -1) == 0, "运转信号泄漏到红石线");
        }
        if (tick == 146) {
            place(DYNAMO.above(), Blocks.REDSTONE_BLOCK);
        }
        if (tick == 156) {
            balance = power(DYNAMO).buffer().stored();
            visit.expect(yard.stage(DYNAMO) == MachineBlock.IDLE, "红石未制动");
        }
        if (tick == 166) {
            visit.expect(balance == power(DYNAMO).buffer().stored(), "制动中仍有发电");
            yard.level.removeBlock(DYNAMO.above(), false);
            yard.machine(DYNAMO.east(), DriveShaft.ID, Direction.EAST);
            yard.machine(SECOND, SapphireDynamo.ID, Direction.SOUTH);
            visit.command("tp @s 4.2 163.2 4.8 146 19");
        }
        if (tick == 188) {
            balance = power(DYNAMO).buffer().stored();
            extra = power(SECOND).buffer().stored();
        }
        if (tick == 228) {
            long left = power(DYNAMO).buffer().stored() - balance;
            long right = power(SECOND).buffer().stored() - extra;
            System.out.println("POWER SPLIT " + left + " + " + right);
            visit.expect(left == 160 && right == 160, "一条轴叠加发电");
            extra = power(SECOND).buffer().stored();
            yard.level.removeBlock(DYNAMO.east(), false);
        }
        if (tick == 234) {
            visit.expect(extra == power(SECOND).buffer().stored(), "拆开轴后缓存仍在发电");
        }
    }

    /** 取消传输后电量和额度都应恢复，同一刻多次取电不能绕过上限 */
    private void testPort() {
        for (Direction side : Direction.values()) {
            var external = EnergyStorage.SIDED.find(yard.level, DYNAMO, side);
            visit.expect((external != null) == (side == Direction.NORTH), "发电铜口方向错误 " + side);
        }
        var out = EnergyStorage.SIDED.find(yard.level, DYNAMO, Direction.NORTH);
        long before = out.getAmount();
        try (var probe = Transaction.openOuter()) {
            visit.expect(out.insert(80, probe) == 0, "发电机接受了倒灌");
            visit.expect(out.extract(24, probe) == 24, "无法试取电量");
        }
        visit.expect(out.getAmount() == before, "回滚后漏电");
        try (var transfer = Transaction.openOuter()) {
            long first = out.extract(17, transfer);
            long second = out.extract(900, transfer);
            visit.expect(first + second == PowerBuffer.GRID_LIMIT, "网口限流失效");
            transfer.commit();
        }
        visit.expect(out.getAmount() == before - PowerBuffer.GRID_LIMIT, "提交后的电量不正确");
        System.out.println("POWER TRANSACTION before=" + before + " after=" + out.getAmount());
    }

    /** 手持电池在两台不同设备间搬运能量，反向接回发电机不能自行增电 */
    private void remote(int tick) {
        if (tick == 250) {
            visit.command("tp @s 3.5 161 3.5 150 10");
            visit.command("gamemode survival");
            long stored = power(DYNAMO).buffer().stored();
            var battery = new ItemStack(yard.product(CellMaterials.ID));
            yard.click(DYNAMO, battery, false);
            ItemStack held = yard.player.getItemInHand(InteractionHand.MAIN_HAND);
            carried = held.getOrDefault(EnergyStorage.ENERGY_COMPONENT, 0L);
            visit.expect(carried > 600 && carried == stored, "蓝晶电池没有充满可用电量");
            visit.expect(power(DYNAMO).buffer().stored() == 0, "充电后机内余量不正确");
            yard.click(MOTOR, held, false);
            visit.expect(power(MOTOR).buffer().stored() == carried, "电动机未收到电池能量");
            var empty = yard.player.getItemInHand(InteractionHand.MAIN_HAND);
            visit.expect(empty.getOrDefault(EnergyStorage.ENERGY_COMPONENT, 0L) == 0, "放电后电池有残留");
            var grinder = (Processor) yard.level.getBlockEntity(REMOTE);
            grinder.setItem(Processor.INPUT, new ItemStack(Items.WHEAT));
            var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:sapphire_block"));
            place(MOTOR.above(), block);
            visit.command("gamemode spectator");
            visit.command("tp @s 4.3 163.2 11.3 158 20");
        }
        if (tick == 320) {
            var grinder = (Processor) yard.level.getBlockEntity(REMOTE);
            var result = grinder.getItem(Processor.OUTPUT);
            long spent = carried - power(MOTOR).buffer().stored();
            System.out.println("POWER REMOTE cell=" + carried + " spent=" + spent + " product=" + result);
            visit.expect(result.is(yard.product(WorkshopMaterials.FLOUR)), "电动机未带动磨机");
            visit.expect(power(LOOP).buffer().stored() == 0, "电动机循环发电");
            visit.expect(spent >= 8 * 60 && spent <= 8 * 70, "电动机扣电异常");
            yard.level.removeBlock(MOTOR.above(), false);
            visit.command("tp @s -0.8 162 8.6 -153 20");
        }
        if (tick == 338) {
            balance = power(MOTOR).buffer().stored();
        }
        if (tick == 361) {
            visit.expect(balance == power(MOTOR).buffer().stored(), "停转后仍消耗电能");
            visit.command("tp @s 3.5 161 3.5 150 10");
            visit.command("gamemode survival");
        }
    }

    /** 轮流测试实际安装的储能设备，独立安装时走蓝晶机组背靠背供电 */
    private void exchange(int tick) {
        if (tick == 377) {
            grid.connect(GuestGrid.TECH);
            visit.command("gamemode spectator");
            visit.command("tp @s 3.45 162.7 -3.9 42 19");
        }
        if (tick == 397 || tick == 493) {
            grid.measure();
        }
        if (tick == 467 || tick == 540) {
            visit.command("tp @s 3.5 161 3.5 150 10");
            visit.command("gamemode survival");
            grid.disconnect();
        }
        if (tick == 475 || tick == 545) {
            // 拆下满负载的外部箱子后，给轮轴几刻时间为手持电池积攒电量
            grid.checkBattery();
        }
        if (tick == 477) {
            grid.connect(GuestGrid.ENERGIZED);
            visit.command("gamemode spectator");
            visit.command("tp @s 3.45 162.7 -3.9 42 19");
        }
        if (tick == 546) {
            yard.machine(DYNAMO.north(), SapphireMotor.ID, Direction.NORTH);
        }
        if (tick == 555) {
            visit.expect(power(DYNAMO.north()).buffer().stored() > 0, "直连未送电");
            yard.level.removeBlock(DYNAMO.north(), false);
        }
    }

    /** 断轴后将机内充满，比较器读数与限流在存档前后都要一致 */
    private void checkLimits() {
        var buffer = power(DYNAMO).buffer();
        long free = PowerBuffer.CAPACITY - buffer.stored();
        visit.expect(buffer.generate(Long.MAX_VALUE) == free, "超过缓存上限");
        visit.expect(buffer.generate(1) == 0, "满电仍可继续写入");
        power(DYNAMO).setChanged();
    }

    /** 留下固定的满电缓存，为专用副本重新进服的试验提供依据 */
    private void verifySaved() {
        var unit = power(DYNAMO);
        System.out.println("POWER SAVED energy=" + unit.buffer().stored() + " signal=" + unit.meter());
        visit.expect(unit.buffer().stored() == PowerBuffer.CAPACITY, "存档中的电量异常");
        var state = yard.level.getBlockState(DYNAMO);
        int strength = state.getAnalogOutputSignal(yard.level, DYNAMO, Direction.WEST);
        visit.expect(strength == 15, "比较器未能读出满电");
    }

    /** 每次重查实体，避免拿到已拆除机身的缓存 */
    private PowerUnit power(BlockPos pos) {
        return (PowerUnit) yard.level.getBlockEntity(pos);
    }

    /** 使用普通邻居更新调用，让线路和流体自行传播 */
    private void place(BlockPos pos, Block block) {
        yard.level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
    }
}
