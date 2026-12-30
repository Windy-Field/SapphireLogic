package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** 抽样已加载的十六个区块，只读真实方块，不下放置矿石指令 */
final class MineralSurvey {
    private static final int LOW = -60;
    private static final int HIGH = 67;

    /** 输出按注册名分组的矿石数量，确保原版和蓝晶两条生成路径都生效 */
    static boolean check(ServerLevel level) {
        Map<Block, Integer> counts = new HashMap<>();
        BlockPos.MutableBlockPos point = new BlockPos.MutableBlockPos();
        for (int x = -32; x < 32; x = x + 1) {
            for (int z = -32; z < 32; z = z + 1) {
                for (int y = LOW; y <= HIGH; y = y + 1) {
                    point.set(x, y, z);
                    Block block = level.getBlockState(point).getBlock();
                    counts.put(block, counts.getOrDefault(block, 0) + 1);
                }
            }
        }
        Map<String, Integer> minerals = new TreeMap<>();
        for (var entry : counts.entrySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath();
            if (name.endsWith("_ore")) {
                minerals.put(name, entry.getValue());
            }
        }
        System.out.println("DAWN ORES " + minerals);
        boolean blue = minerals.containsKey("sapphire_ore") || minerals.containsKey("deepslate_sapphire_ore");
        return blue && minerals.containsKey("deepslate_diamond_ore")
                && minerals.containsKey("iron_ore") && minerals.containsKey("deepslate_redstone_ore");
    }
}
