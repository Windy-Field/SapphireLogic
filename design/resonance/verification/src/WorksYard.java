package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.WaterWheel;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 所有装置试验共用的隔离场地，只在新世界的高空搭建 */
final class WorksYard {
    final FieldVisit visit;
    final ServerLevel level;
    final Player player;

    /** 取得本次隔离游戏的唯一玩家 */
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
        var hand = InteractionHand.MAIN_HAND;
        var state = level.getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setItemInHand(hand, stack);
        player.setShiftKeyDown(shift);
        if (stack.isEmpty()) {
            state.useWithoutItem(level, player, hit);
        } else {
            state.useItemOn(stack, level, player, hand, hit);
        }
        player.setShiftKeyDown(false);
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
