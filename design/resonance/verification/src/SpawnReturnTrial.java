package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelData;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** 用同一名玩家逐次验证回程优先级，原入口、床和公共出生点相隔足够远 */
final class SpawnReturnTrial implements TrialPlan {
    private static final BlockPos GATE = new BlockPos(54, 180, 32);
    private static final BlockPos PERSONAL = new BlockPos(34, 181, 32);
    private static final BlockPos BED = new BlockPos(80, 181, 32);
    private static final BlockPos SHARED = new BlockPos(12, 181, 32);
    private static final BlockPos VALLEY = AltarFixture.RETURN;
    private final FieldVisit visit;
    private final ServerLevel home;
    private final ServerPlayer player;
    private final List<Supplier<BlockPos>> cases = List.of(
            this::noRecord, this::intact, this::broken, this::bed, this::removedBed,
            this::carpet, this::otherDimension, this::dangerousGround,
            this::creativeEntrance, this::creativeSpawn, this::sealed);
    private ServerPlayer.RespawnConfig remembered;
    private BlockPos expected;
    private int stage;
    private int next = 25;
    private boolean returning;
    private boolean command;

    /** 只在隔离世界设置测试用出生点 */
    SpawnReturnTrial(MinecraftServer server) {
        home = server.overworld();
        visit = new FieldVisit(server, false);
        player = visit.player;
    }

    /** 首次通过村庄命令进谷，之后用实体祭坛往返，另测创造命令的两种落点 */
    @Override
    public boolean advance(int tick) {
        if (tick > 3000) {
            throw new IllegalStateException("回程测试超时 " + stage + " " + player.position());
        }
        if (tick == 25) {
            prepare();
            visit.command("function sapphirelogic:resonance/land");
            next = tick + 100;
            return false;
        }
        if (tick < next) {
            return false;
        }
        if (returning && player.level() == home) {
            verify();
            returning = false;
            stage = stage + 1;
            next = tick + 15;
            if (stage == cases.size()) {
                return visit.report();
            }
        } else if (player.level() == visit.level && !returning) {
            if (!AltarPattern.isCore(visit.level, VALLEY)) {
                return false;
            }
            command = false;
            expected = cases.get(stage).get();
            remembered = player.getRespawnConfig();
            beginReturn();
            returning = true;
        } else if (player.level() == home && !returning && stage > 0 && tick == next) {
            visit.command("gamemode survival");
            AltarFixture.build(home, GATE, Direction.WEST);
            visit.command("tp @s 54.5 181.15 32.5 180 18");
            player.resetFallDistance();
        }
        return false;
    }

    /** 生存模式执行旧命令必须无效，创造模式则允许不经祭坛直接回程 */
    private void beginReturn() {
        String leave = "function sapphirelogic:resonance/leave";
        if (command) {
            visit.command("gamemode creative");
            visit.command(leave);
            return;
        }
        visit.command("gamemode survival");
        visit.command(leave);
        visit.expect(player.level() == visit.level && !player.entityTags().contains("sl_vale_return"),
                "生存模式绕过了祭坛");
        visit.command("tp @s -19.5 67.15 11.5 90 15");
    }

    /** 建三个地面标记，避免出生点本身处在不可落脚的位置 */
    private void prepare() {
        visit.command("difficulty peaceful");
        for (BlockPos center : new BlockPos[]{GATE, PERSONAL.below(), BED.below(), SHARED.below()}) {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, 0, -6), center.offset(6, 0, 6))) {
                home.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        }
        visit.command("setworldspawn 12 181 32");
        player.setRespawnPosition(null, false);
    }

    /** 未经门芯进入谐振界时没有原入口 */
    private BlockPos noRecord() {
        return SHARED;
    }

    /** 同时有个人出生点和完好的原入口，入口优先 */
    private BlockPos intact() {
        setSpawn(PERSONAL, true);
        return GATE;
    }

    /** 进谷后拆除主世界的门芯，只保留个人出生点 */
    private BlockPos broken() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        setSpawn(PERSONAL, true);
        return PERSONAL;
    }

    /** 有效床要落在原版认可的起床位置 */
    private BlockPos bed() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        BlockState bed = Blocks.BED.pick(DyeColor.RED).defaultBlockState();
        bed = bed.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        home.setBlock(BED, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        home.setBlock(BED.south(), bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT), Block.UPDATE_ALL);
        setSpawn(BED, false);
        return BED;
    }

    /** 只拆床不改个人记录，确认失效后能继续回到世界出生点 */
    private BlockPos removedBed() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        home.setBlockAndUpdate(BED, Blocks.AIR.defaultBlockState());
        return SHARED;
    }

    /** 家中铺了地毯，也应保留指定的那一格 */
    private BlockPos carpet() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        home.setBlockAndUpdate(PERSONAL, Blocks.CARPET.pick(DyeColor.BLUE).defaultBlockState());
        setSpawn(PERSONAL, true);
        return PERSONAL;
    }

    /** 在谷内设置过出生点也要能回主世界，且不覆盖谷内记录 */
    private BlockPos otherDimension() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        home.setBlockAndUpdate(PERSONAL, Blocks.AIR.defaultBlockState());
        var spawn = LevelData.RespawnData.of(visit.level.dimension(), VALLEY.east(5).above(2), 0, 0);
        player.setRespawnPosition(new ServerPlayer.RespawnConfig(spawn, true), false);
        return SHARED;
    }

    /** 世界出生点正下方有岩浆块时应落在旁边 */
    private BlockPos dangerousGround() {
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        home.setBlockAndUpdate(SHARED.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
        player.setRespawnPosition(null, false);
        return SHARED;
    }

    /** 创造模式的回程函数也应优先使用完好的原入口 */
    private BlockPos creativeEntrance() {
        command = true;
        return intact();
    }

    /** 通过原版命令指定主世界出生点，检查创造模式也能避开失效入口 */
    private BlockPos creativeSpawn() {
        command = true;
        home.setBlockAndUpdate(GATE, Blocks.AIR.defaultBlockState());
        visit.command("execute in minecraft:overworld run spawnpoint @s 34 181 32");
        return PERSONAL;
    }

    /** 结构本身完好但周边全封死时，不能把玩家送入墙中 */
    private BlockPos sealed() {
        setSpawn(PERSONAL, true);
        for (BlockPos pos : BlockPos.betweenClosed(GATE.offset(-6, 2, -6), GATE.offset(6, 6, 6))) {
            home.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        visit.expect(AltarPattern.problem(home, GATE).isEmpty(), "封住落点时意外拆坏了入口");
        return PERSONAL;
    }

    /** 对照原版的床和指定坐标两种重生记录 */
    private void setSpawn(BlockPos pos, boolean forced) {
        LevelData.RespawnData data = LevelData.RespawnData.of(Level.OVERWORLD, pos, 35, 0);
        player.setRespawnPosition(new ServerPlayer.RespawnConfig(data, forced), false);
    }

    /** 落点必须与预期一致，并且穿越不能重写原有的床或指定出生点 */
    private void verify() {
        visit.expect(!player.entityTags().contains("sl_vale_return"), "回程执行后还留有请求标记");
        if (expected.equals(PERSONAL)) {
            visit.expect(player.blockPosition().equals(PERSONAL), "指定出生点偏移 " + stage);
        }
        BlockPos ground = player.blockPosition().below();
        visit.expect(!home.getBlockState(ground).is(Blocks.MAGMA_BLOCK), "回程落在岩浆块上");
        visit.expect(expected.closerToCenterThan(player.position(), 4), "返回位置异常 " + stage);
        visit.expect(Objects.equals(remembered, player.getRespawnConfig()), "重生点被改写 " + stage);
        System.out.println("SPAWN RETURN case=" + stage + " expected=" + expected + " actual=" + player.position());
    }

    /** 所有断言都按真实方块位置检查 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
