import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.TreeMap;

/** 读取 MotionTrial 保存的真实截图，按游戏时间比较连续三帧的亮度反复跳变 */
public final class FrameChanges {
    private static final int STAMPS_PER_TICK = 1000;
    private static final int MIN_JUMP = 12;
    private static final int[] DISTANCES = {20, 54, 98, 57};
    private static final int SAMPLES = 48;
    private final TreeMap<Long, Path> frames = new TreeMap<>();
    private long reversals;
    private long compared;
    private long amplitude;
    private int samples;

    /** 第一个参数为截图目录，其余为各次试验的名字 */
    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args[0]);
        for (int index = 1; index < args.length; index = index + 1) {
            for (int group = 0; group < DISTANCES.length; group = group + 1) {
                FrameChanges check = new FrameChanges();
                String prefix = String.format(Locale.ROOT, "%sClip%02d_", args[index], group + 1);
                check.collect(folder, prefix);
                check.measure(DISTANCES[group], group == 3);
                check.report(prefix);
            }
        }
    }

    /** 时间戳来自游戏世界，不根据磁盘写入顺序判断先后 */
    private void collect(Path folder, String prefix) throws IOException {
        try (var files = Files.newDirectoryStream(folder, prefix + "*.png")) {
            for (Path file : files) {
                var name = file.getFileName().toString();
                String stamp = name.substring(prefix.length(), name.length() - 4);
                frames.put(Long.parseLong(stamp), file);
            }
        }
        if (frames.size() < SAMPLES) {
            throw new IOException("可供比较的渲染帧不足 " + prefix);
        }
    }

    /** 取最接近目标时刻的帧，丢帧超过半个刻时断开序列 */
    private Path nearest(long target) {
        var earlier = frames.floorEntry(target);
        var later = frames.ceilingEntry(target);
        if (earlier == null || later == null) {
            return null;
        }
        var selected = earlier;
        if (later.getKey() - target < target - earlier.getKey()) {
            selected = later;
        }
        if (Math.abs(selected.getKey() - target) > STAMPS_PER_TICK / 2) {
            return null;
        }
        return selected.getValue();
    }

    /** 每游戏刻取一张图，跳过相机移动后的最初两刻 */
    private void measure(int distance, boolean bank) throws IOException {
        long begin = frames.firstKey() / STAMPS_PER_TICK + 3;
        int[] older = null;
        int[] last = null;
        for (int tick = 0; tick < SAMPLES; tick = tick + 1) {
            Path path = nearest((begin + tick) * STAMPS_PER_TICK);
            if (path == null) {
                older = null;
                last = null;
                continue;
            }
            int[] image = brightness(path, distance, bank);
            if (older != null && last != null) {
                compare(older, last, image);
            }
            older = last;
            last = image;
        }
    }

    /** 单轮取右半边排除左侧流水，成排水轮也仅取画面右半区 */
    private int[] brightness(Path path, int distance, boolean bank) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        int height = image.getHeight();
        int width = image.getWidth();
        int radius = (int) Math.ceil(height * 4.95 / distance);
        int right = radius;
        if (bank) {
            radius = height * 26 / 100;
            right = height * 39 / 100;
        }
        int[] values = image.getRGB(width / 2, height / 2 - radius, right, radius * 2, null, 0, right);
        for (int index = 0; index < values.length; index = index + 1) {
            int rgb = values[index];
            int red = rgb >> 16 & 255;
            int green = rgb >> 8 & 255;
            int blue = rgb & 255;
            values[index] = (red * 54 + green * 183 + blue * 19) / 256;
        }
        return values;
    }

    /** 两次变化方向相反才计入，单向匀速变亮或变暗都不算 */
    private void compare(int[] before, int[] middle, int[] after) {
        for (int pixel = 0; pixel < before.length; pixel = pixel + 1) {
            int rise = middle[pixel] - before[pixel];
            int fall = middle[pixel] - after[pixel];
            if (rise * fall > 0) {
                int strength = Math.min(Math.abs(rise), Math.abs(fall));
                amplitude = amplitude + strength;
                if (strength >= MIN_JUMP) {
                    reversals = reversals + 1;
                }
            }
        }
        compared = compared + before.length;
        samples = samples + 1;
    }

    /** 同样的运动和光照下才比较这个数值，转动的轮缘本身也会造成部分变化 */
    private void report(String label) {
        if (samples < SAMPLES / 2) {
            throw new IllegalStateException("连续画面太少 " + label);
        }
        double rate = reversals * 100.0 / compared;
        double strength = (double) amplitude / compared;
        System.out.printf(Locale.ROOT, "%s samples=%d jumps=%.4f%% amplitude=%.4f%n", label, samples, rate, strength);
    }
}
