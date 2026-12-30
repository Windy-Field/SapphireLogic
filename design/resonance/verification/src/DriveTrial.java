package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.engineering.StoneMill;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import dev.sapphirelogic.resonance.tools.engineering.RotaryMotion;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 在生存试验台上让水真正流过轮缘，逐项验证传动与物品守恒 */
final class DriveTrial implements TrialPlan {
    private static final BlockPos WHEEL = new BlockPos(-4, 162, 0);
    private static final BlockPos AXLE = new BlockPos(-2, 162, 0);
    private static final BlockPos MILL = new BlockPos(0, 162, 0);
    private static final BlockPos SECOND_MILL = new BlockPos(3, 162, 0);
    private static final BlockPos SOURCE = new BlockPos(-4, 161, -5);
    private static final int[] PHOTOS = {143, 238, 355, 483, 575, 725};
    private final WorksYard yard;
    private final FieldVisit visit;
    private Processor mill;
    private Processor secondMill;
    private int initial;
    private int paused;

    /** 每轮从没有库存和动力的新世界开始 */
    DriveTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 轮缘与两座磨坊分别留近景 */
    @Override
    public int photo(int tick, int previous) {
        for (int time : PHOTOS) {
            if (tick >= time && previous < time && tick <= time + 8) {
                return time;
            }
        }
        return 0;
    }

    /** 从干燥水槽开始，依次投料、暂停、断轴、换料和换向 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
            continuity();
        }
        if (tick == 76) {
            build();
        }
        if (tick == 102) {
            visit.expect(yard.stage(WHEEL) == MachineBlock.IDLE, "无水时自行转动");
            visit.level.setBlock(SOURCE, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            visit.command("tp @s -8.6 163 4.7 -133 16");
        }
        if (tick == 150) {
            start();
        }
        if (tick >= 170 && tick <= 320) {
            interruptions(tick);
        }
        if (tick >= 321 && tick < 768) {
            finish(tick);
        }
        if (tick == 776) {
            return visit.report();
        }
        return false;
    }

    /** 将机身放在同一直线上，水槽与轴线垂直 */
    private void build() {
        yard.floor();
        yard.race(WHEEL);
        for (int x : new int[]{-3, -2, -1, 1, 2}) {
            yard.machine(new BlockPos(x, 162, 0), DriveShaft.ID, Direction.EAST);
        }
        yard.machine(MILL, StoneMill.ID, Direction.SOUTH);
        yard.machine(SECOND_MILL, StoneMill.ID, Direction.SOUTH);
        mill = (Processor) visit.level.getBlockEntity(MILL);
        secondMill = (Processor) visit.level.getBlockEntity(SECOND_MILL);
    }

    /** 在实际水流中读回方向，投入一份原料 */
    private void start() {
        initial = yard.stage(WHEEL);
        visit.expect(initial == MachineBlock.BACKWARD, "顺水转向不对");
        record("flow");
        visit.command("gamemode survival");
        visit.command("tp @s 0.5 163 3.5 180 26");
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 3);
        yard.click(MILL, stone, false);
        visit.expect(stone.getCount() == 2, "手持材料扣除错误");
        visit.expect(!mill.accepts(new ItemStack(Items.DIAMOND)), "磨坊收进不可加工的原料");
        visit.expect(!mill.accepts(new ItemStack(Items.AMETHYST_SHARD)), "磨坊仍在研磨紫水晶");
        yard.click(SECOND_MILL, new ItemStack(Items.GRAVEL, 2), false);
    }

    /** 分别检查红石、蓝晶和断轴，停机时保留已计入的工作量 */
    private void interruptions(int tick) {
        var level = visit.level;
        if (tick == 173) {
            level.setBlock(MILL.south(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (tick == 178) {
            paused = mill.elapsed();
            visit.expect(paused > 0 && !mill.processing(), "红石制动无效");
        }
        if (tick == 195) {
            visit.expect(mill.elapsed() == paused, "停机仍在消耗材料");
            var gem = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:sapphire_block"));
            level.setBlock(MILL.south(), gem.defaultBlockState(), Block.UPDATE_ALL);
            visit.command("gamemode spectator");
            visit.command("tp @s 4.9 162 3.02 151 19");
        }
        if (tick == 217) {
            visit.expect(mill.elapsed() == paused, "蓝晶制动无效");
            level.removeBlock(MILL.south(), false);
            level.removeBlock(AXLE, false);
        }
        if (tick == 235) {
            record("cut");
            visit.expect(yard.stage(MILL) == MachineBlock.IDLE, "断轴后磨坊仍转动");
            visit.expect(yard.stage(SECOND_MILL) == MachineBlock.IDLE, "断轴后第二座磨坊仍转动");
            yard.machine(AXLE, DriveShaft.ID, Direction.EAST);
        }
        if (tick == 305) {
            visit.expect(secondMill.getItem(Processor.OUTPUT).is(Items.SAND), "同轴磨坊未产出沙子");
            visit.expect(mill.getItem(Processor.OUTPUT).is(Items.GRAVEL), "断轴后没有继续磨制");
            secondMill.removeItem(Processor.OUTPUT, 1);
            var sapphire = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire"));
            secondMill.setItem(Processor.INPUT, new ItemStack(sapphire));
        }
    }

    /** 满仓检测、漏斗自动投料取出、水流反转与卡轮 */
    private void finish(int tick) {
        var level = visit.level;
        if (tick == 332) {
            mill.setItem(Processor.INPUT, new ItemStack(Items.WHEAT));
            visit.expect(mill.getItem(Processor.OUTPUT).is(Items.GRAVEL), "成品遭覆盖");
        }
        if (tick == 386) {
            visit.expect(mill.getItem(Processor.INPUT).is(Items.WHEAT), "堵塞时吞料");
            mill.removeItem(Processor.OUTPUT, 1);
        }
        if (tick == 410) {
            checkDust("sapphirelogic");
            if (FabricLoader.getInstance().isModLoaded("techreborn")) {
                secondMill.removeItem(Processor.OUTPUT, 6);
                var gem = BuiltInRegistries.ITEM.getValue(Identifier.parse("techreborn:sapphire_gem"));
                var input = new ItemStack(gem);
                visit.expect(secondMill.accepts(input), "磨坊拒收 Tech Reborn 蓝宝石");
                secondMill.setItem(Processor.INPUT, input);
            }
        }
        if (tick == 512 && FabricLoader.getInstance().isModLoaded("techreborn")) {
            checkDust("techreborn");
        }
        if (tick == 441) {
            visit.expect(mill.getItem(Processor.OUTPUT).is(yard.product(WorkshopMaterials.FLOUR)), "磨粉未完成");
            level.setBlock(MILL.below(), Blocks.HOPPER.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(MILL.above(), Blocks.HOPPER.defaultBlockState(), Block.UPDATE_ALL);
            var supply = (Container) level.getBlockEntity(MILL.above());
            supply.setItem(0, new ItemStack(Items.WHEAT));
            visit.command("tp @s -5.8 162 3.95 -35 19");
        }
        if (tick == 514) {
            Container lower = (Container) level.getBlockEntity(MILL.below());
            var flour = yard.product(WorkshopMaterials.FLOUR);
            System.out.println("DRIVE HOPPER flour=" + lower.countItem(flour));
            visit.expect(lower.countItem(flour) == 2, "漏斗未完成进出料");
            level.setBlock(new BlockPos(-4, 161, 5), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (tick == 610) {
            record("balanced");
            visit.expect(yard.stage(WHEEL) == MachineBlock.IDLE, "两侧相同水流未抵消");
            // removeBlock 会把当前位置的水源放回去，移走水源需要直接替换为空气
            level.setBlock(SOURCE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (tick == 711) {
            record("reverse");
            visit.expect(yard.stage(WHEEL) == MachineBlock.FORWARD, "水流换向没有反转");
            visit.command("tp @s -7.3 161.5 1.2 -74 12");
        }
        if (tick == 735) {
            level.setBlock(WHEEL.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (tick == 761) {
            visit.expect(yard.stage(WHEEL) == MachineBlock.INCOMPLETE, "轮缘被挡仍在工作");
            visit.expect(yard.stage(MILL) == MachineBlock.IDLE, "卡轮后动力未切断");
        }
    }

    /** 对每种蓝宝石分别检查消耗量和产量 */
    private void checkDust(String source) {
        var dust = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire_dust"));
        var result = secondMill.getItem(Processor.OUTPUT);
        visit.expect(secondMill.getItem(Processor.INPUT).isEmpty(), "磨坊未用掉蓝宝石 " + source);
        visit.expect(result.is(dust) && result.getCount() == 6, "蓝宝石没有产出六份蓝晶粉 " + source);
        System.out.println("DRIVE SAPPHIRE " + source + " " + result);
    }

    /** 记录同一条轴上的水轮和两座磨坊和轮心转角 */
    private void record(String reason) {
        var hub = (MachineEntity) visit.level.getBlockEntity(WHEEL);
        double phase = hub.motion().degrees(visit.level.getGameTime());
        for (int z = -1; z <= 1; z = z + 1) {
            var point = WHEEL.below().south(z);
            var fluid = visit.level.getFluidState(point);
            System.out.println("DRIVE WATER " + z + " " + fluid + " " + fluid.getFlow(visit.level, point));
        }
        System.out.println("DRIVE " + reason + " wheel=" + yard.stage(WHEEL) + " mill=" + yard.stage(MILL)
                + " secondMill=" + yard.stage(SECOND_MILL) + " angle=" + phase);
    }

    /** 验证帧间转角、半途反向和停止瞬间的连续性 */
    private void continuity() {
        RotaryMotion motion = new RotaryMotion();
        long now = 90000000;
        motion.turn(now, 1);
        visit.expect(motion.degrees(now + 9.5) > motion.degrees(now + 9.0), "未按帧间时间插值");
        double angle = motion.degrees(now + 10);
        double speed = motion.speed(now + 10);
        motion.turn(now + 10, -1);
        visit.expect(motion.degrees(now + 10) == angle && motion.speed(now + 10) == speed, "换向不连续");
        motion.turn(now + 18, 0);
        visit.expect(motion.speed(now + 50) == 0, "停止后仍然漂移");
    }
}
