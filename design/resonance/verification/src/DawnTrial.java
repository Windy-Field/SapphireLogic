package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 独立客户端验收：从主世界的实体机关开始，全程不调用创造模式进村函数 */
final class DawnTrial implements TrialPlan {
    private static final int[] SHOTS = {
            88, 168, 272, 382, 484, 568, 755, 898, 1120, 1330,
            1460, 1630, 1820, 1985, 2076, 2234, 2432, 2590, 2695
    };
    private static final int WORK_WINDOW = 1500;
    private static final int WALK_HOME = 980;
    private final FarmTrial farm;
    private final ClockTrial oscillators;
    private static final BlockPos BASE = new BlockPos(0, 180, 0);
    private static final BlockPos RETURN = AltarFixture.RETURN;
    private static final BlockPos BED = new BlockPos(5, 100, 4);
    private final MinecraftServer server;
    private final ServerLevel home;
    private final ServerLevel valley;
    private final ServerPlayer player;
    private final String label;
    private long before;
    private long away;
    private int arrival;
    private int differences;
    private volatile int cameraTick;
    private final AABB town = new AABB(-45, 59, -42, 60, 96, 55);

    /** 取得当前存档的两个维度 */
    DawnTrial(MinecraftServer server, String label) {
        this.server = server;
        this.label = label;
        home = server.overworld();
        valley = server.getLevel(Passage.VALLEY);
        player = server.getPlayerList().getPlayers().getFirst();
        if (valley == null) {
            throw new IllegalStateException("谐振界未载入");
        }
        farm = new FarmTrial(valley);
        oscillators = new ClockTrial(valley, player);
    }

    /** 传送是异步的，截图时间使用到达后的游戏刻 */
    @Override
    public int photo(int frame, int previous) {
        for (int shot : SHOTS) {
            if (previous < shot && cameraTick >= shot && cameraTick < shot + 10) {
                return shot;
            }
        }
        return 0;
    }

    /** 先验证传送和两个时钟，再检查村民、睡眠与返回 */
    @Override
    public boolean advance(int tick) {
        if (arrival == 0) {
            entry(tick);
            return false;
        }
        int elapsed = tick - arrival;
        cameraTick = elapsed;
        if (elapsed >= WORK_WINDOW + 935 + WALK_HOME) {
            cameraTick = elapsed - WALK_HOME;
        }
        if (elapsed >= 16 && elapsed <= 458) {
            oscillators.measure(elapsed - 16);
        }
        if (elapsed == 459) {
            expect(oscillators.complete(), "wave");
        }
        if (elapsed < 510 + WORK_WINDOW) {
            farm.observe(elapsed);
        }
        if (elapsed >= 510 && elapsed < 510 + WORK_WINDOW) {
            farmViews(elapsed);
            return false;
        }
        int time = elapsed;
        if (elapsed >= 510 + WORK_WINDOW) {
            time = time - WORK_WINDOW;
        }
        if (time >= 935 && time < 935 + WALK_HOME) {
            if (time % 200 == 0) {
                sleepCount(time);
            }
            return false;
        }
        if (time >= 935 + WALK_HOME) {
            time = time - WALK_HOME;
        }
        if (time < 510) {
            daytime(time);
        } else if (time < 1220) {
            night(time);
        } else if (time == 1220) {
            command("gamemode survival");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            command("tp @s -19.5 67 11.5 90 15");
        } else if (time > 1220 && player.level() == home) {
            expect(BASE.closerToCenterThan(player.position(), 8), "return position");
            System.out.println("DAWN RETURN " + player.position());
            System.out.println("VALLEY FINISHED failures=" + differences);
            return true;
        } else if (time > 1650) {
            throw new IllegalStateException("返回主世界超时");
        }
        return false;
    }

    /** 白天留出完整的工作时段，跟踪村民真实的收获和补种 */
    private void farmViews(int time) {
        if (time == 510) {
            command("tp @s 25 81 55 -166 31");
        }
        if (time == 620) {
            command("tp @s 29.5 70 43.5 180 14");
        }
        if (time == 799) {
            command("tp @s 10.5 72 41.5 -149 19");
        }
        if (time == 930) {
            command("tp @s 42.5 71 43.5 -166 17");
        }
        if (time == 1150) {
            command("tp @s 47.5 83 57.5 145 30");
        }
        if (time == 1380) {
            command("tp @s 30.5 70 43.5 180 11");
        }
        if (time == 1500) {
            setTime(9000);
            command("tp @s -23 79 20 -136 18");
        }
        if (time == 1690) {
            command("tp @s 7 74 4 -125 13");
        }
        if (time == 1860) {
            command("tp @s 0 78 20 180 16");
        }
        if (time == 2000) {
            expect(farm.complete(), "crop cycle");
        }
    }

    /** 在测试主世界建立两格结构，切换为生存模式，再通过真实右键事件触发 */
    private void entry(int tick) {
        if (tick == 20) {
            command("difficulty peaceful");
            command("tp @s 0.5 180 2.5 180 12");
            command("fill -4 179 -4 4 179 4 minecraft:stone");
            AltarFixture.build(home, BASE, Direction.EAST);
            command("gamemode survival");
        }
        if (tick == 40) {
            var local = clock(valley);
            var main = clock(home);
            System.out.println("DAWN RATE " + local.rate() + " main=" + main.rate());
            expect(local.rate() == 2 && main.rate() == 1, "clock rate");
            command("tp @s 0.5 181 0.5 180 20");
        }
        if (player.level() == valley) {
            arrival = tick;
            System.out.println("DAWN ARRIVED " + player.position() + " tick=" + tick);
            expect(RETURN.closerToCenterThan(player.position(), 8), "arrival position");
            expect(dev.sapphirelogic.resonance.tools.travel.AltarPattern.isCore(valley, RETURN), "return base");
            before = clock(home).totalTicks();
            away = clock(valley).totalTicks();
        }
        if (tick > 455) {
            throw new IllegalStateException("进入回声谷超时");
        }
    }

    /** 采集同步时钟长度、白天床的行为与工作站记忆 */
    private void daytime(int time) {
        if (time == 10) {
            command("gamemode creative");
            command("tp @s -17 79 20 -142 21");
        }
        if (time == 100) {
            long surfaceTicks = clock(home).totalTicks() - before;
            long valleyTicks = clock(valley).totalTicks() - away;
            System.out.println("DAWN RATIO " + surfaceTicks + " " + valleyTicks);
            expect(valleyTicks == surfaceTicks * 2 && surfaceTicks == 100, "clock drift");
            setTime(2400);
            command("tp @s -13.5 68 11.6 -166 8");
        }
        if (time == 151) {
            expect(MineralSurvey.check(valley), "mineral samples");
        }
        if (time == 183) {
            command("tp @s 6 100 5.5 135 15");
            command("fill 2 99 0 9 99 10 minecraft:stone");
            placeBed();
            useBed();
            expect(!player.isSleeping(), "day sleep");
        }
        if (time == 210) {
            command("gamemode spectator");
            command("tp @s -23 82 22 -138 23");
        }
        if (time == 300) {
            command("tp @s -9 72 17 -148 10");
        }
        if (time == 412) {
            villagers("work");
            command("tp @s -14 82 -8 -91 17");
        }
    }

    /** 在夜间等待村民回家，通过玩家睡眠观察第二天的日出 */
    private void night(int time) {
        if (time == 510) {
            setTime(13000);
            command("tp @s 0.5 79 32 -180 16");
        }
        if (time == 625) {
            command("tp @s -14 74 11 -124 12");
        }
        if (time == 840) {
            command("tp @s -21 81 19 -134 24");
        }
        if (time == 948) {
            villagers("rest");
            command("tp @s 6 100 5.5 135 15");
            command("gamemode survival");
        }
        if (time == 965) {
            before = clock(home).totalTicks();
            useBed();
            expect(player.isSleeping(), "night sleep");
        }
        if (time > 965 && time <= 1080 && time % 10 == 0) {
            System.out.println("DAWN SLEEP tick=" + time + " rest=" + player.getSleepTimer()
                    + " sleeping=" + player.isSleeping() + " player=" + player.position()
                    + " clock=" + clock(valley).totalTicks() + " bed=" + valley.getBlockState(BED));
        }
        if (time == 1080) {
            long after = clock(valley).totalTicks() % 24000;
            System.out.println("DAWN WAKE time=" + after + " mainElapsed=" + (clock(home).totalTicks() - before));
            expect(!player.isSleeping() && after < 1000, "wake up");
            expect(clock(home).totalTicks() - before == 115, "sleep affected overworld");
            command("gamemode spectator");
            command("tp @s -19 78 16 -104 11");
        }
        if (time == 1110) {
            command("tp @s -13.5 68 11.5 -168 8");
        }
    }

    /** 记录村民沿路回家时的进度，给远处的工匠预留行走时间 */
    private void sleepCount(int time) {
        int asleep = 0;
        for (Villager resident : valley.getEntitiesOfClass(Villager.class, town)) {
            if (resident.isSleeping()) {
                asleep = asleep + 1;
            }
        }
        System.out.println("DAWN BEDS " + time + " sleeping=" + asleep);
    }

    /** 五位商人都要能找到工作方块和床 */
    private void villagers(String stage) {
        int count = 0;
        for (Villager resident : valley.getEntitiesOfClass(Villager.class, town)) {
            var type = BuiltInRegistries.ENTITY_TYPE.getKey(resident.getType());
            if (!type.getNamespace().equals("sapphirelogic_resonance")) {
                continue;
            }
            count = count + 1;
            var brain = resident.getBrain();
            System.out.println("DAWN VILLAGER " + stage + " " + type + " " + resident.position()
                    + " activity=" + brain.getActiveNonCoreActivity() + " job=" + brain.getMemory(MemoryModuleType.JOB_SITE)
                    + " home=" + brain.getMemory(MemoryModuleType.HOME) + " sleeping=" + resident.isSleeping());
            if (stage.equals("rest")) {
                expect(resident.isSleeping(), "bed " + type);
            } else {
                expect(brain.isActive(Activity.WORK), "work " + type);
            }
        }
        expect(count == 5, "residents " + count);
    }

    /** 只在隔离平台临时摆放玩家自己的测试床 */
    private void placeBed() {
        BlockState bed = Blocks.BED.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState();
        bed = bed.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        valley.setBlock(BED, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        valley.setBlock(BED.south(), bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT), Block.UPDATE_ALL);
    }

    /** 使用床本身的交互逻辑检查原版睡眠条件 */
    private void useBed() {
        var hit = new BlockHitResult(Vec3.atCenterOf(BED), Direction.UP, BED, false);
        valley.getBlockState(BED).useWithoutItem(valley, player, hit);
        System.out.println("DAWN BED " + clock(valley).totalTicks() + " sleeping=" + player.isSleeping());
    }

    /** 按维度取得原版世界时钟 */
    private ClockInstance clock(ServerLevel level) {
        return server.clockManager().getInstance(level.dimensionType().defaultClock().orElseThrow());
    }

    /** 调整谐振界时刻，不动主世界 */
    private void setTime(long value) {
        server.clockManager().setTotalTicks(valley.dimensionType().defaultClock().orElseThrow(), value);
    }

    /** 记下失败项，尽量完成其余互不依赖的现场检查 */
    private void expect(boolean ok, String description) {
        if (!ok) {
            differences = differences + 1;
            System.out.println("DAWN ERROR " + label + " " + description);
        }
    }

    /** 用服务端指令切换测试地点 */
    private void command(String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute as @a at @s run " + command);
    }
}
