package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.LiftCar;
import dev.sapphirelogic.resonance.content.engineering.LiftRoute;
import dev.sapphirelogic.resonance.content.engineering.ResonanceLift;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** 三个真实站台测试上下行、手选楼层、四路地址、拆站和中途下车 */
final class LiftTrial implements TrialPlan {
    private static final BlockPos BOTTOM = new BlockPos(0, 161, 0);
    private static final BlockPos MIDDLE = BOTTOM.above(12);
    private static final BlockPos TOP = BOTTOM.above(24);
    private static final BlockPos OBSTACLE = BOTTOM.south(2).above(7);
    private static final Direction FRONT = Direction.SOUTH;
    private static final int[] SHOTS = {138, 175, 206, 225, 248, 301, 343, 389, 542, 616};
    private final WorksYard yard;
    private final FieldVisit visit;
    private double previous;
    private int samples;

    /** 测试角色只使用新建存档 */
    LiftTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 切换第三人称记录吊篮，结束时恢复第一人称 */
    @Override
    public int photo(int tick, int last) {
        var options = Minecraft.getInstance().options;
        CameraType angle = CameraType.FIRST_PERSON;
        if (tick >= 183 && tick <= 388) {
            angle = CameraType.THIRD_PERSON_FRONT;
        }
        if (options.getCameraType() != angle) {
            options.setCameraType(angle);
        }
        for (int time : SHOTS) {
            if (last < time && tick >= time && tick < time + 6) {
                return time;
            }
        }
        return 0;
    }

    /** 通过正常控制器回调启动，不直接改变吊篮坐标 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
        }
        if (tick == 64) {
            build();
        }
        if (tick == 150) {
            visit.command("tp @s 0.5 162 -0.5 0 12");
            visit.command("gamemode survival");
            click(BOTTOM, true);
            click(BOTTOM, true);
        }
        if (tick == 164) {
            put(OBSTACLE, Blocks.STONE);
            click(BOTTOM, false);
            visit.expect(!yard.player.isPassenger(), "有障碍时仍然起飞");
            visit.level.removeBlock(OBSTACLE, false);
        }
        if (tick == 192) {
            click(BOTTOM, false);
            visit.expect(yard.player.getVehicle() instanceof LiftCar, "未登上吊篮");
            visit.expect(LiftRoute.inUse(visit.level, TOP, FRONT), "上方楼层没有识别下方的吊篮");
            if (yard.player.getVehicle() instanceof LiftCar lift) {
                visit.expect(lift.drumHeight() == TOP.getY() + 0.5, "绳索没有连在上层卷筒上");
            }
            previous = yard.player.getY();
        }
        if (tick > 193 && tick < 243 && yard.player.isPassenger()) {
            double pace = yard.player.getY() - previous;
            if (tick > 194) {
                visit.expect(pace > 0 && pace <= 0.56, "升降速度突变 " + pace);
            }
            previous = yard.player.getY();
            samples = samples + 1;
        }
        if (tick == 269) {
            atFloor(TOP, "manual up");
            visit.expect(samples > 38, "没有连续移动");
            click(TOP, false);
        }
        if (tick == 330) {
            atFloor(MIDDLE, "manual down");
            click(MIDDLE, false);
        }
        if (tick == 340) {
            visit.expect(yard.player.isPassenger(), "提前下车测试没有启动");
        }
        if (tick == 341) {
            yard.player.stopRiding();
        }
        if (tick == 360) {
            atFloor(MIDDLE, "cancel");
        }
        if (tick > 385) {
            addressAndSafety(tick);
        }
        if (tick == 713) {
            return visit.report();
        }
        return false;
    }

    /** 角点全低时发往第零层，近侧右角置一时发往第一层 */
    private void addressAndSafety(int tick) {
        if (tick == 390) {
            put(MIDDLE.east(2).above(), registered("sapphirelogic:sapphire_dust"));
            click(MIDDLE, false);
        }
        if (tick == 450) {
            atFloor(BOTTOM, "address 0");
            put(BOTTOM.east(2).above(), registered("sapphirelogic:sapphire_block"));
            visit.command("tp @s 0.5 162 0.5 0 4");
        }
        if (tick == 457) {
            put(BOTTOM.below(), registered("sapphirelogic:sapphire_block"));
        }
        if (tick == 470) {
            visit.expect(yard.player.isPassenger(), "信号未触发自动发车");
        }
        if (tick == 516) {
            atFloor(MIDDLE, "signal 1");
            visit.level.removeBlock(BOTTOM.below(), false);
            visit.level.removeBlock(MIDDLE.east(2).above(), false);
            visit.command("tp @s 0.5 174 -0.5 0 6");
        }
        if (tick == 550) {
            click(MIDDLE, false);
        }
        if (tick == 564) {
            visit.expect(yard.player.isPassenger(), "途中拆站测试没有启动");
            visit.level.removeBlock(TOP.west(2), false);
        }
        if (tick == 620) {
            atFloor(MIDDLE, "destroyed stop");
            visit.expect(!LiftRoute.complete(visit.level, TOP, FRONT), "缺铜角的站台仍然可用");
            put(TOP.west(2), registered("minecraft:cut_copper"));
            click(MIDDLE, false);
        }
        if (tick == 633) {
            visit.expect(yard.player.isPassenger(), "中途封井测试没有启动");
            put(MIDDLE.south(2).above(8), Blocks.STONE);
        }
        if (tick == 693) {
            atFloor(MIDDLE, "blocked in transit");
            visit.expect(yard.player.getHealth() == yard.player.getMaxHealth(), "中断时受伤");
        }
    }

    /** 构建三层竖直站台，试验区域额外摆放其余三个朝向 */
    private void build() {
        yard.floor();
        pad(BOTTOM, FRONT);
        pad(MIDDLE, FRONT);
        pad(TOP, FRONT);
        pad(BOTTOM.west(6), Direction.EAST);
        pad(BOTTOM.east(6), Direction.WEST);
        pad(BOTTOM.south(7), Direction.NORTH);
        visit.command("tp @s 6.5 168 8.5 144 36");
    }

    /** 站台前缘朝着外部井道，正中方块下放一块紫水晶 */
    private void pad(BlockPos station, Direction facing) {
        for (int back = 0; back <= 4; back = back + 1) {
            for (int right = -2; right <= 2; right = right + 1) {
                boolean side = Math.abs(right) == 2;
                boolean end = back == 0 || back == 4;
                Block tile = registered("minecraft:light_blue_stained_glass");
                if (side && end) {
                    tile = registered("minecraft:cut_copper");
                } else if (side || end) {
                    tile = Blocks.SMOOTH_STONE;
                }
                put(StructurePattern.at(station, facing, right, 0, back), tile);
            }
        }
        put(StructurePattern.at(station, facing, 0, -1, 2), Blocks.AMETHYST_BLOCK);
        yard.machine(station, ResonanceLift.ID, facing);
        visit.expect(LiftRoute.complete(visit.level, station, facing), "站台旋转失败 " + facing);
    }

    /** 读取真实注册表中的方块 */
    private Block registered(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
    }

    /** 触发正常邻居更新 */
    private void put(BlockPos pos, Block material) {
        visit.level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** 空手操作，不向机器塞入额外物品 */
    private void click(BlockPos station, boolean shift) {
        yard.click(station, ItemStack.EMPTY, shift);
    }

    /** 读回乘客与空车数量，确保没有在半空留下实体 */
    private void atFloor(BlockPos station, String name) {
        var box = new AABB(BOTTOM).expandTowards(0, 30, 0).inflate(4);
        int cars = visit.level.getEntitiesOfClass(LiftCar.class, box).size();
        System.out.println("LIFT " + name + " " + yard.player.position() + " cars=" + cars + " frames=" + samples);
        visit.expect(cars == 0 && !yard.player.isPassenger(), "下车后有残留 " + name);
        visit.expect(Math.abs(yard.player.getY() - station.getY() - 1) < 0.2, "没有安全回到站台 " + name);
    }
}
