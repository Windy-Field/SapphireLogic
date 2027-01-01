package dev.sapphirelogic.verification.signals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** 每个测试服务器单独输出逐刻记录，保留能直接复现的绝对坐标 */
final class Results {
    private static final String LOCATION = "version,scenario,front,x,y,z";
    private static final String SIGNAL_HEADER = LOCATION + ",chunks,probe,samples";
    private static final String QUEUE_HEADER = LOCATION + ",pair,tick,order,"
            + "firstDue,firstPriority,firstIndex,secondDue,secondPriority,secondIndex";
    private final String version = System.getProperty("signal.lab.version");
    private final Path folder = Path.of(System.getProperty("signal.lab.output"));
    private final BufferedWriter file;
    private final BufferedWriter queue;
    private int rows;

    /** 新一轮先清掉完成标记，不能误读上一次的成功记录 */
    Results() {
        try {
            Files.deleteIfExists(folder.resolve("complete.txt"));
            file = Files.newBufferedWriter(folder.resolve("signals.csv"), StandardCharsets.UTF_8);
            queue = Files.newBufferedWriter(folder.resolve("queue.csv"), StandardCharsets.UTF_8);
            queue.write(QUEUE_HEADER);
            queue.newLine();
            file.write(SIGNAL_HEADER);
            file.newLine();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** 一行记录同一个位置、方向和测点从第零刻起的每次读数 */
    void row(String name, Direction front, BlockPos center, int chunks, String probe, String levels) {
        String coordinates = center.getX() + "," + center.getY() + "," + center.getZ();
        String description = version + "," + name + "," + front.getName() + "," + coordinates;
        try {
            file.write(description + "," + chunks + "," + probe + "," + levels);
            file.newLine();
            rows = rows + 1;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** 预约顺序和逐刻电平分开保存，读波形时不需要解析内部队列 */
    void order(String name, Direction front, BlockPos center, QueueReading item) {
        String coordinates = center.getX() + "," + center.getY() + "," + center.getZ();
        String description = version + "," + name + "," + front.getName() + "," + coordinates;
        try {
            queue.write(description + "," + item.fields());
            queue.newLine();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** 报告完整写入后再留下版本号、用例总数和采样行数 */
    void finish(int cases, int ticks) {
        try {
            file.close();
            queue.close();
            String summary = version + " " + cases + " " + rows + " " + ticks;
            Files.writeString(folder.resolve("complete.txt"), summary, StandardCharsets.UTF_8);
            System.out.println("LAB COMPLETE " + summary);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
