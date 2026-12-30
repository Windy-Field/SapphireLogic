package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.memory.RegisterLinks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 使用正式的材料标签拍摄 Jade 悬停信息和查看器中的加工分类 */
final class ViewerAlbum implements TrialPlan {
    private static final BlockPos CELL = new BlockPos(48, 181, 32);
    private static final int[] PHOTOS = {125, 192, 260};
    private final FieldVisit visit;
    private final ViewerProbe viewer = ViewerProbe.active();
    private volatile int screens;
    private boolean cleared;

    /** 只在载有机器的组合版测试世界使用 */
    ViewerAlbum(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        if (viewer == null) {
            throw new IllegalStateException("拍摄配方需要安装查看器");
        }
    }

    /** 先实际写入一位，再让玩家对准存储单元 */
    @Override
    public boolean advance(int tick) {
        var level = visit.player.level();
        if (tick == 24) {
            visit.command("tp @s 48.5 181 34.5 180 34");
            visit.command("time set 3000");
            visit.command("weather clear");
            for (BlockPos pos : BlockPos.betweenClosed(CELL.offset(-6, -1, -6), CELL.offset(6, -1, 6))) {
                level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        if (tick == 52) {
            visit.command("tp @s 48.5 181 34.5 180 34");
            put(CELL, "memory_cell");
            put(CELL.east(), "memory_cell");
            RegisterLinks.toggle(level, CELL, CELL.east());
            put(CELL.south(), "sapphire_dust");
            put(CELL.south(2), "sapphire_dust");
            put(CELL.south(3), "sapphire_block");
            put(CELL.north(), "sapphire_lamp");
            put(CELL.east().north(), "sapphire_lamp");
            put(CELL.east().south(), "sapphire_dust");
            put(CELL.west(), "sapphire_dust");
        }
        if (tick == 67) {
            put(CELL.west(2), "sapphire_block");
        }
        if (tick == 82) {
            visit.expect(level.getBlockState(CELL).getValue(MemoryBoard.OUTPUT), "拍摄前没有完成写入");
            level.removeBlock(CELL.south(3), false);
            visit.command("tp @s 48.5 181 34.5 180 34");
        }
        if (tick == 290) {
            visit.expect(screens == 2, "查看器没有打开两个加工分类");
            return visit.report();
        }
        return false;
    }

    /** 查看器加载完成后逐页显示，让截图避开切换画面 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 100 && !cleared) {
            // 只清掉本次新建的测试世界里的传送提示，保留 Jade 的悬停信息
            var chat = Minecraft.getInstance().gui.hud.getChat();
            chat.clearMessages(false);
            cleared = true;
        }
        if (tick >= 150 && screens == 0 && viewer.count("resonance_kiln") > 0) {
            viewer.show("resonance_kiln");
            screens = 1;
        }
        if (tick >= 218 && screens == 1 && viewer.count("stone_mill") > 0) {
            viewer.show("stone_mill");
            screens = 2;
        }
        for (int frame : PHOTOS) {
            if (tick >= frame && previous < frame && tick < frame + 10) {
                return frame;
            }
        }
        return 0;
    }

    /** 使用本体中的实际方块，正常发送邻居更新 */
    private void put(BlockPos pos, String name) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
        visit.player.level().setBlockAndUpdate(pos, block.defaultBlockState());
    }
}
