package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.block.SapphireDelayBlocks;
import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.signal.DelayLine;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 在临时主世界合成并使用延时器，存档副本继续验证调档和断电 */
final class DelayTrial implements TrialPlan {
    private static final BlockPos CENTER = new BlockPos(16, 184, 16);
    private static final int[] SETTINGS = {1, 8, 14, 20};
    private static final int[] SHOTS = {91, 116, 181, 196};
    private static final int START = 100;
    private static final int WIDTH = 4;
    private static final int POWER = 145;
    private final FieldVisit visit;
    private final ServerLevel level;
    private final boolean reviewing;

    /** 使用真实安装包中的物品与方块，不在开发世界搭建 */
    DelayTrial(MinecraftServer server, boolean reviewing) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        level = server.overworld();
        this.reviewing = reviewing;
    }

    /** 分别在待机、短脉冲通过和稳定供电时观察数字与触点 */
    @Override
    public int photo(int tick, int previous) {
        if (!reviewing) {
            for (int shot : SHOTS) {
                if (tick >= shot && previous < shot) {
                    return shot;
                }
            }
        }
        return 0;
    }

    /** 测完一段四刻脉冲，再让各路保持通电，供第二次进入存档时检查 */
    @Override
    public boolean advance(int tick) {
        if (reviewing) {
            return reload(tick);
        }
        if (tick == 18) {
            visit.command("gamemode spectator");
            visit.command("time set 3000");
            visit.command("weather clear");
            visit.command("tp @s 16.5 184 19.4 180 36");
        }
        if (tick == 55) {
            install();
        }
        if (tick == 80) {
            visit.command("gamemode spectator");
            visit.command("tp @s 15.5 188.5 19.2 180 63");
        }
        if (tick == START || tick == POWER) {
            power(true);
        }
        if (tick == START + WIDTH) {
            power(false);
        }
        if (tick == START + 7) {
            roundTrip();
        }
        if (tick >= START && tick < POWER) {
            for (int column = 0; column < SETTINGS.length; column = column + 1) {
                int elapsed = tick - START - SETTINGS[column];
                expectOutput(column, elapsed >= 0 && elapsed < WIDTH, tick);
            }
        }
        if (tick == 169) {
            adjust(false, 15);
        }
        if (tick == 173) {
            adjust(true, 14);
        }
        if (tick >= 166) {
            for (int column = 0; column < SETTINGS.length; column = column + 1) {
                expectOutput(column, true, tick);
            }
        }
        if (tick == 185) {
            visit.command("tp @s 16.5 185.5 18.2 180 60");
        }
        if (tick == 205) {
            System.out.println("DELAY pulse=4 saved=7 stable=1,8,14,20");
            return visit.report();
        }
        return false;
    }

    /** 玩家亲手放下中央一块，其他三路用固定档位作对照 */
    private void install() {
        for (int x = -5; x <= 3; x = x + 1) {
            for (int z = -3; z <= 4; z = z + 1) {
                level.setBlockAndUpdate(CENTER.offset(x, -1, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        visit.command("gamemode survival");
        ItemStack plate = craft();
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, plate);
        var top = new BlockHitResult(Vec3.atBottomCenterOf(CENTER), Direction.UP, CENTER.below(), false);
        visit.player.gameMode.useItemOn(visit.player, level, plate, InteractionHand.MAIN_HAND, top);
        var state = level.getBlockState(CENTER);
        visit.expect(plate.isEmpty() && state.is(block(SapphireDelayBlocks.ID)), "生存放置失败");
        visit.expect(state.getValue(DelayBody.DELAY) == DelayLine.MIN, "默认延时错误");
        visit.expect(state.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH, "放置方向错误");
        adjust(true, 20);
        adjust(false, 1);
        for (int delay = 2; delay <= 14; delay = delay + 1) {
            adjust(false, delay);
        }
        for (int column = 0; column < SETTINGS.length; column = column + 1) {
            BlockPos pos = position(column);
            if (!pos.equals(CENTER)) {
                var control = state.setValue(DelayBody.DELAY, SETTINGS[column]);
                level.setBlockAndUpdate(pos, control);
            }
            level.setBlockAndUpdate(pos.south(), block("sapphire_dust").defaultBlockState());
            level.setBlockAndUpdate(pos.north(), block("sapphire_dust").defaultBlockState());
            level.setBlockAndUpdate(pos.north(2), block("sapphire_lamp").defaultBlockState());
        }
        System.out.println("DELAY craft placement orientation wrap OK");
    }

    /** 从配方管理器取得合成结果，再交给正常的放置流程 */
    private ItemStack craft() {
        ItemStack empty = ItemStack.EMPTY;
        ItemStack contact = WorkbenchMenu.stack("sapphire_contact", 1);
        ItemStack wire = WorkbenchMenu.stack("copper_wire", 1);
        ItemStack crystal = new ItemStack(Items.AMETHYST_SHARD);
        ItemStack stone = new ItemStack(Items.STONE);
        var grid = CraftingInput.of(3, 3, List.of(empty, crystal, empty, contact, wire, contact, stone, stone, stone));
        var recipes = level.getServer().getRecipeManager();
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        var result = recipe.value().assemble(grid);
        visit.expect(result.getCount() == 1 && result.is(block(SapphireDelayBlocks.ID).asItem()), "延时器配方错误");
        return result;
    }

    /** 用空手右键复核正反调档，不能改变已有输出 */
    private void adjust(boolean sneak, int expected) {
        var player = visit.player;
        player.setShiftKeyDown(sneak);
        var point = Vec3.atBottomCenterOf(CENTER).add(0, 0.14, 0);
        var hit = new BlockHitResult(point, Direction.UP, CENTER, false);
        level.getBlockState(CENTER).useWithoutItem(level, player, hit);
        player.setShiftKeyDown(false);
        int actual = level.getBlockState(CENTER).getValue(DelayBody.DELAY);
        visit.expect(actual == expected, "调档错误 " + actual + " / " + expected);
    }

    /** 脉冲已经离开输入端而尚未到达输出端时，通过原版存档格式重建方块实体 */
    private void roundTrip() {
        var original = level.getBlockEntity(CENTER);
        var saved = original.saveWithFullMetadata(level.registryAccess());
        var state = level.getBlockState(CENTER);
        var restored = BlockEntity.loadStatic(CENTER, state, saved, level.registryAccess());
        if (restored == null || restored == original) {
            throw new IllegalStateException("延时器的存档无法还原");
        }
        level.removeBlockEntity(CENTER);
        level.setBlockEntity(restored);
    }

    /** 整个世界重开后四条线应保持通电，移除电源后再按原档位依次熄灭 */
    private boolean reload(int tick) {
        int off = 50;
        if (tick == off) {
            power(false);
        }
        if (tick >= off && tick <= off + DelayLine.MAX + 2) {
            for (int column = 0; column < SETTINGS.length; column = column + 1) {
                int delay = level.getBlockState(position(column)).getValue(DelayBody.DELAY);
                visit.expect(delay == SETTINGS[column], "读档改变档位");
                expectOutput(column, tick - off < delay, tick);
            }
        }
        if (tick == 80) {
            var state = level.getBlockState(CENTER);
            var drops = Block.getDrops(state, level, CENTER, level.getBlockEntity(CENTER), visit.player, ItemStack.EMPTY);
            visit.expect(drops.size() == 1 && drops.getFirst().is(state.getBlock().asItem()), "掉落物错误 " + drops);
            level.setBlockAndUpdate(CENTER.below(), Blocks.AIR.defaultBlockState());
            visit.expect(level.isEmptyBlock(CENTER) && level.getBlockEntity(CENTER) == null, "拆除支撑后仍有残留");
            System.out.println("DELAY reload falling edges support drops OK");
            return visit.report();
        }
        return false;
    }

    /** 每路各有一块独立电源，操作时相邻线路互不连接 */
    private void power(boolean on) {
        BlockState supply = Blocks.AIR.defaultBlockState();
        if (on) {
            supply = block("sapphire_block").defaultBlockState();
        }
        for (int column = 0; column < SETTINGS.length; column = column + 1) {
            level.setBlockAndUpdate(position(column).south(2), supply);
        }
    }

    /** 比较前端和真实粉线，灯有余亮，不能用它测脉宽 */
    private void expectOutput(int column, boolean expected, int tick) {
        BlockPos pos = position(column);
        boolean output = level.getBlockState(pos).getValue(BlockStateProperties.POWERED);
        boolean wire = level.getBlockState(pos.north()).getValue(SapphireWireBlock.POWERED);
        visit.expect(output == expected && wire == expected, "延时不符 " + SETTINGS[column] + " 第 " + tick + " 刻");
    }

    /** 将中央的十四刻样品对准区块边缘 */
    private BlockPos position(int column) {
        return CENTER.east(2 * column - 4);
    }

    /** 读取安装包实际登记的蓝晶元件 */
    private Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
    }
}
