package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.LiftRoute;
import dev.sapphirelogic.resonance.content.engineering.ResonanceLift;
import dev.sapphirelogic.resonance.content.engineering.WaterWheel;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 所有装置试验共用的隔离场地，只在新世界的高空搭建 */
final class WorksYard {
    final FieldVisit visit;
    final ServerLevel level;
    final Player player;

    /** 取得本机玩家，其他测试玩家按需要单独加入 */
    WorksYard(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        level = visit.level;
        player = visit.player;
    }

    /** 将玩家带到远离入口村屋的空中，停用天气变化 */
    void arrive() {
        visit.command("gamemode spectator");
        visit.command("execute in sapphirelogic:resonance run tp @s 0.5 166 13.5 180 23");
        visit.command("time of sapphirelogic:resonance set 2850");
        visit.command("weather clear");
    }

    /** 木制试验台上铺两道铜线，分辨机器相对位置 */
    void floor() {
        visit.command("fill -12 160 -12 12 160 12 minecraft:spruce_planks");
        visit.command("fill -12 160 -8 12 160 -8 minecraft:waxed_cut_copper");
        visit.command("fill -12 160 5 12 160 5 minecraft:waxed_cut_copper");
    }

    /** 站台前缘朝着外部井道，正中方块下放一块紫水晶 */
    void lift(BlockPos station, Direction facing) {
        for (int back = 0; back <= 4; back = back + 1) {
            for (int right = -2; right <= 2; right = right + 1) {
                boolean side = Math.abs(right) == 2;
                boolean end = back == 0 || back == 4;
                Block tile = AltarFixture.state("minecraft:light_blue_stained_glass").getBlock();
                if (side && end) {
                    tile = AltarFixture.state("minecraft:cut_copper").getBlock();
                } else if (side || end) {
                    tile = Blocks.SMOOTH_STONE;
                }
                BlockPos point = StructurePattern.at(station, facing, right, 0, back);
                level.setBlockAndUpdate(point, tile.defaultBlockState());
            }
        }
        BlockPos base = StructurePattern.at(station, facing, 0, -1, 2);
        level.setBlockAndUpdate(base, Blocks.AMETHYST_BLOCK.defaultBlockState());
        machine(station, ResonanceLift.ID, facing);
        visit.expect(LiftRoute.complete(visit.level, station, facing), "站台旋转失败 " + facing);
    }

    /** 传动和发电试验都使用同一段空水道，水源由各自的试验放置 */
    void race(BlockPos wheel) {
        visit.command("fill -5 161 -6 -5 161 8 minecraft:stone_bricks");
        visit.command("fill -3 161 -6 -3 161 8 minecraft:stone_bricks");
        visit.command("fill -5 161 -6 -3 161 -6 minecraft:stone_bricks");
        visit.command("fill -5 161 8 -3 161 8 minecraft:stone_bricks");
        visit.command("fill -2 161 0 4 161 0 minecraft:dark_oak_planks");
        machine(wheel, WaterWheel.ID, Direction.EAST);
    }

    /** 按照要求的正面放置机器，所有检查都读回实际方块实体 */
    void machine(BlockPos pos, String name, Direction front) {
        var block = BuiltInRegistries.BLOCK.getValue(ValleyBlocks.id(name));
        var state = block.defaultBlockState().setValue(MachineBlock.FRONT, front);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        visit.expect(level.getBlockEntity(pos) instanceof MachineEntity, "方块实体没有创建 " + name);
    }

    /** 模拟手持物品或空手使用方块，沿用实际交互回调 */
    void click(BlockPos pos, ItemStack stack, boolean shift) {
        click(player, pos, stack, shift);
    }

    /** 指定本次操作者，每次按键只改动他手里的物品 */
    void click(Player actor, BlockPos pos, ItemStack stack, boolean shift) {
        var hand = InteractionHand.MAIN_HAND;
        var state = level.getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        actor.setItemInHand(hand, stack);
        actor.setShiftKeyDown(shift);
        if (stack.isEmpty()) {
            state.useWithoutItem(level, actor, hit);
        } else {
            state.useItemOn(stack, level, actor, hand, hit);
        }
        actor.setShiftKeyDown(false);
    }

    /** 取得安装包实际登记的材料 */
    Item product(String name) {
        return BuiltInRegistries.ITEM.getValue(ValleyBlocks.id(name));
    }

    /** 返回服务器认可的运转档位 */
    int stage(BlockPos pos) {
        return level.getBlockState(pos).getValue(MachineBlock.STAGE);
    }
}
