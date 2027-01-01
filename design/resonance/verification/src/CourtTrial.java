package dev.sapphirelogic.resonance.check;

import org.lwjgl.sdl.SDLVideo;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** 在隔离的测试客户端中新建普通世界，所有电路操作使用真实服务端游戏刻 */
public final class CourtTrial implements ClientModInitializer, ClientTickEvents.EndTick, ServerTickEvents.EndTick {
    private static final long SEED = Long.getLong("court.seed", 1324L);
    private static final String REVIEW = System.getProperty("court.review", "");
    private static final String FIELD = System.getProperty("vale.life", "");
    // 普通战斗检查只保留关键画面，专门录动作时才逐刻保存
    static final boolean REEL = FIELD.contains("Reel");
    private boolean started;
    private boolean confirmed;
    private int nextMovieTick = 620;
    private boolean closing;
    private volatile boolean finished;
    private volatile int frame;
    private int elapsed;
    private int lastPhoto;
    private volatile TrialPlan survey;
    private TourRecorder recorder;
    private PartyClient party;
    private boolean cameraReady;

    /** 客户端负责存档和截图，服务端负责查找原版结构并读回信号 */
    @Override
    public void onInitializeClient() {
        if (Boolean.getBoolean("court.loopback")) {
            party = new PartyClient(FIELD.startsWith("PartyGuest"));
        }
        ClientTickEvents.END_CLIENT_TICK.register(this);
        ServerTickEvents.END_SERVER_TICK.register(this);
        if (FIELD.startsWith("Motion")) {
            LevelRenderEvents.AFTER_RENDER_PASS.register(new FrameMeter());
        }
        if (Boolean.getBoolean("court.film")) {
            recorder = new TourRecorder(FIELD);
            LevelRenderEvents.AFTER_RENDER_PASS.register(recorder);
        }
    }

    /** 每次新建测试存档，或按指定名称打开刚解压的副本 */
    @Override
    public void onEndTick(Minecraft game) {
        if (!game.isGameLoadFinished() || closing) {
            return;
        }
        if (!started) {
            started = true;
            // 后台测试只隐藏这个隔离客户端的窗口，不接收桌面上正在使用的按键
            if (Boolean.getBoolean("court.background")) {
                long handle = game.getWindow().handle();
                SDLVideo.SDL_SetWindowFocusable(handle, false);
                SDLVideo.SDL_HideWindow(handle);
            }
            System.out.println("COMPAT LANGUAGE " + game.getLanguageManager().getSelected());
            if (party != null && party.join(game)) {
                return;
            }
            if (!REVIEW.isEmpty()) {
                if (!REVIEW.matches("CloudReview[0-9]+") && !REVIEW.matches("ValleyReview[0-9]+")) {
                    throw new IllegalArgumentException("读档检查只允许指定测试副本");
                }
                game.createWorldOpenFlows().openWorld(REVIEW, new CancelReview());
                return;
            }
            String name = "谐振界 · 云上演算庭";
            if (!FIELD.isEmpty()) {
                name = "谐振界 · 谷地来客";
            }
            if (FIELD.startsWith("Calculator")) {
                name = "谐振界 · 云上演算庭";
            }
            if (FIELD.startsWith("Memory")) {
                name = "蓝晶逻辑 · 四位寄存器";
            }
            if (FIELD.startsWith("ForgePreview")) {
                name = "谐振界 · 引电锻场 · 穹顶";
                if (FIELD.contains("Kiln")) {
                    name = "谐振界 · 引电锻场 · 高炉";
                }
            }
            if (FIELD.startsWith("ClockPreview")) {
                name = "谐振界 · 钟庭";
            }
            if (FIELD.startsWith("Workshop")) {
                name = "谐振界 · 湖畔水工坊";
            }
            LevelSettings settings = new LevelSettings(name, GameType.CREATIVE,
                    LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
            WorldOptions options = new WorldOptions(SEED, true, false);
            String folder = "CloudCourt" + System.currentTimeMillis();
            if (!FIELD.isEmpty()) {
                folder = "Valley" + System.currentTimeMillis();
            }
            System.out.println("COURT WORLD " + folder + " SEED " + SEED);
            game.createWorldOpenFlows().createFreshLevel(folder, settings, options, new Terrain(), new TitleScreen());
            return;
        }
        if (party != null && party.update(game)) {
            return;
        }
        if (!REVIEW.isEmpty() && !confirmed && game.gui.screen() instanceof BackupConfirmScreen) {
            confirmCopy((BackupConfirmScreen) game.gui.screen());
        }
        elapsed = elapsed + 1;
        if (elapsed > 11000) {
            System.out.println("COURT TIMEOUT");
            finished = true;
        }
        if (finished) {
            closing = true;
            game.stop();
            return;
        }
        if (game.player == null || game.level == null) {
            return;
        }
        if (game.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen) {
            game.gui.setScreen(null);
        }
        boolean capture = recorder != null || FIELD.startsWith("Sanctum") || FIELD.startsWith("Altar")
                || FIELD.startsWith("SpawnReturn") || FIELD.startsWith("ReturnUpgrade");
        boolean arena = FIELD.startsWith("VenueHints") || FIELD.startsWith("Party") || FIELD.startsWith("Listener")
                || FIELD.startsWith("Clock") || FIELD.startsWith("Forge") || FIELD.startsWith("Soldier")
                || FIELD.startsWith("Insulation") || FIELD.startsWith("Crossing");
        if (party == null && (capture || arena) && !cameraReady && game.gui.screen() == null && frame > 30) {
            game.gui.setScreen(new CameraScreen());
            cameraReady = true;
        }
        boolean showBar = FIELD.startsWith("Progress") || FIELD.startsWith("ViewerAlbum")
                || FIELD.startsWith("HandbookMotion")
                || FIELD.startsWith("ClockBattle") || FIELD.contains("Hud");
        if (REEL || FIELD.contains("Hud") || FIELD.startsWith("ViewerAlbum")) {
            // 截图时避开传送回显和新手教程，仍保留真实血条和查看器界面
            game.gui.hud.getChat().clearMessages(false);
            game.gui.toastManager().clear();
        }
        if (!showBar && !game.gui.hud.isHidden()) {
            game.gui.hud.toggle();
        }
        if (survey == null) {
            return;
        }
        int now = frame;
        if (FIELD.isEmpty() && !REVIEW.isEmpty()) {
            record(game, now);
            return;
        }
        int shot = survey.photo(now, lastPhoto);
        if (shot > 0) {
            lastPhoto = shot;
            String prefix = FIELD;
            if (FIELD.isEmpty()) {
                prefix = "Court" + SEED;
            }
            String name = prefix + "_" + shot + ".png";
            Screenshot.grab(game.gameDirectory, name, game.gameRenderer.mainRenderTarget(), 1, new Saved());
        }
    }

    /** 游戏询问是否再备份演示副本时，只在独立验证目录跳过一次 */
    private void confirmCopy(BackupConfirmScreen prompt) {
        String skip = Component.translatable("selectWorld.backupJoinSkipButton").getString();
        for (var widget : prompt.children()) {
            if (widget instanceof Button) {
                Button button = (Button) widget;
                if (button.getMessage().getString().equals(skip)) {
                    confirmed = true;
                    button.onPress(null);
                    return;
                }
            }
        }
    }

    /** 读档试验里每两游戏刻保存一次屏幕，录制窗口覆盖自动杆启动到最后停机 */
    private void record(Minecraft game, int now) {
        if (now < nextMovieTick || now >= 1000) {
            return;
        }
        int number = (now - 620) / 2;
        nextMovieTick = 620 + 2 * (number + 1);
        String name = String.format(Locale.ROOT, "Cycle%03d.png", number);
        Screenshot.grab(game.gameDirectory, name, game.gameRenderer.mainRenderTarget(), 1, new Saved());
    }

    /** 在自动检查中，取消加载副本也应当作为错误报告 */
    private static final class CancelReview implements Runnable {
        /** 让 Gradle 从日志识别失败的读档 */
        @Override
        public void run() {
            System.out.println("COURT FAIL 无法重新载入测试副本");
            Minecraft.getInstance().stop();
        }
    }

    /** 任何缺失的元件或错误的读数都要写入日志 */
    @Override
    public void onEndTick(MinecraftServer server) {
        if (!started || finished || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        try {
            if (survey == null) {
                var catalog = new TrialCatalog(server, FIELD, !REVIEW.isEmpty());
                survey = catalog.create();
            }
            int next = frame + 1;
            finished = survey.advance(next);
            if (recorder != null) {
                recorder.select(survey.film(next));
            }
            frame = next;
        } catch (Throwable problem) {
            System.out.println("COURT FAIL " + problem);
            problem.printStackTrace();
            finished = true;
        }
    }

    /** 保留原版世界生成设置和模组数据包，允许自然结构生成 */
    private static final class Terrain implements Function<HolderLookup.Provider, WorldDimensions> {
        /** 不使用预制的结构测试模板 */
        @Override
        public WorldDimensions apply(HolderLookup.Provider registries) {
            return WorldPresets.createNormalWorldDimensions(registries);
        }
    }

    /** 核实实际落盘的画面 */
    private static final class Saved implements Consumer<Component> {
        /** 记录游戏返回的文件名 */
        @Override
        public void accept(Component message) {
            System.out.println("COURT PHOTO " + message.getString());
        }
    }
}
