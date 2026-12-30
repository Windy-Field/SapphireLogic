package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;

import java.util.Arrays;

/** 只在指定机位记录相邻渲染帧的时间间隔，测量期间不写图也不打印日志 */
final class FrameMeter implements LevelRenderEvents.AfterRenderPass {
    private static final int CAPACITY = 4096;
    private static final long[] GAPS = new long[CAPACITY];
    private static long last;
    private static int count;
    private static volatile boolean running;
    private boolean observed;

    /** 在新机位预热结束后才开始记录 */
    static synchronized void begin() {
        count = 0;
        last = 0;
        running = true;
    }

    /** 在原版完成场景绘制时取样，场景外不计入帧间隔 */
    @Override
    public void afterRenderPass(LevelTerrainRenderContext context) {
        if (!observed && Minecraft.getInstance().level != null) {
            var manager = Minecraft.getInstance().getTextureManager();
            var image = manager.getTexture(ValleyBlocks.id("textures/entity/works.png"));
            System.out.println("MOTION TEXTURE mips=" + image.textureView().mipLevels());
            observed = true;
        }
        if (running) {
            record();
        }
    }

    /** 客户端和测试服务器只在取样边界交接数据 */
    private static synchronized void record() {
        long now = System.nanoTime();
        if (running && last > 0 && count < CAPACITY) {
            GAPS[count] = now - last;
            count = count + 1;
        }
        last = now;
    }

    /** 汇报中位数与第九十五百分位，服务器和渲染线程分开统计 */
    static synchronized void report(String name, long[] serverTimes) {
        running = false;
        long[] frames = Arrays.copyOf(GAPS, count);
        long[] ticks = Arrays.copyOf(serverTimes, serverTimes.length);
        System.out.println("MOTION TIME " + name + " frames " + stats(frames) + " ticks " + stats(ticks));
    }

    /** 毫秒只保留两位小数，避免假装能在开发客户端精确到纳秒 */
    private static String stats(long[] samples) {
        if (samples.length == 0) {
            throw new IllegalStateException("没有收到场景渲染时间");
        }
        Arrays.sort(samples);
        long median = samples[samples.length / 2];
        long slow = samples[samples.length * 95 / 100];
        return samples.length + " median=" + Math.round(median / 10000.0) / 100.0
                + " p95=" + Math.round(slow / 10000.0) / 100.0;
    }
}
