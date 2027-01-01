package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** 用独立客户端新建普通世界。通过玩家入口造访村落，检查机器和自然生成的报务员 */
public final class ValleyVisit implements ClientModInitializer {
    private static final boolean TOUR = Boolean.getBoolean("sapphirelogic.expeditionTour");
    private static final boolean REOPEN = Boolean.getBoolean("sapphirelogic.expeditionReopen");
    private static final boolean BATTLE = Boolean.getBoolean("sapphirelogic.expeditionBattle");
    private static final int TIMEOUT_SECONDS = 420;
    private static final int BATTLE_TIMEOUT = 1050;
    private static final int SEARCH_RADIUS = 20;
    private static final int SETTLE_TICKS = 80;
    private static final int STATION_TICKS = 210;
    private static final int DISPLAY_HEIGHT = 105;
    private static final String[] MACHINES = {"sapphire_motor", "water_wheel", "stone_mill", "sapphire_dynamo"};
    private static final String WORLD = "ResonanceCheck" + System.currentTimeMillis();
    private static final ResourceLocation VALLEY_DATA = ResourceLocation.tryParse("sapphirelogic:echo_vale");

    private final long start = System.nanoTime();
    private volatile Stage stage = Stage.START;
    private int wait;
    private String lastScreen = "";
    private BlockPos station;
    private Listener guardian;
    private SignalTrial battle;
    private ReturnVisit saved;
    private final CreativeRoute route = new CreativeRoute();

    /** 只有客户端确认画面已保存后，服务端才开始下一个场景 */
    private enum Stage {
        START, OPEN, ENTER, VALLEY, VILLAGE, TO_WORKS, WORKS, TRAVEL, LOCATE,
        ARRIVE, STATION, SAVING, CLOSE, MENU, RESTORING, FIGHT, DONE
    }

    /** 同一个测试实例分别在服务器和客户端线程接收事件 */
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::client);
        ServerTickEvents.END_SERVER_TICK.register(this::server);
    }

    /** 单独的游戏目录不会读取玩家的存档、配置或服务器列表 */
    private void open(Minecraft game) {
        game.options.pauseOnLostFocus = false;
        game.options.hideGui = true;
        game.options.renderDistance().set(6);
        var level = new LevelSettings(WORLD, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL,
                true, new GameRules(), WorldDataConfiguration.DEFAULT);
        var options = new WorldOptions(0L, true, false);
        game.createWorldOpenFlows().createFreshLevel(WORLD, level, options, WorldPresets::createNormalWorldDimensions, game.screen);
    }

    /** 仅隐藏此次隔离测试窗口。加载失败时输出当前界面和阶段，避免一直占用显卡 */
    private void client(Minecraft game) {
        if (stage == Stage.START) {
            GLFW.glfwHideWindow(game.getWindow().getWindow());
            stage = Stage.OPEN;
        }
        int seconds = TIMEOUT_SECONDS;
        if (BATTLE) {
            seconds = BATTLE_TIMEOUT;
        }
        if (System.nanoTime() - start > seconds * 1000000000L) {
            throw new IllegalStateException("客户端超时 " + stage + " " + lastScreen);
        }
        if (game.screen != null) {
            String screen = game.screen.getClass().getName();
            if (!screen.equals(lastScreen)) {
                lastScreen = screen;
                System.out.println("PORT SCREEN " + screen + " " + game.screen.getTitle().getString());
            }
        }
        if (stage == Stage.OPEN && game.screen instanceof TitleScreen && game.getOverlay() == null) {
            stage = Stage.ENTER;
            open(game);
            return;
        }
        if (stage == Stage.CLOSE) {
            stage = Stage.MENU;
            game.level.disconnect();
            game.disconnect(new TitleScreen());
            return;
        }
        if (stage == Stage.MENU && game.screen instanceof TitleScreen && game.getOverlay() == null) {
            stage = Stage.RESTORING;
            game.createWorldOpenFlows().openWorld(WORLD, game::stop);
            return;
        }
        if (stage == Stage.RESTORING && game.screen instanceof BackupConfirmScreen prompt) {
            for (var child : prompt.children()) {
                if (child instanceof Button button && button.active
                        && button.getMessage().getString().equals(I18n.get("selectWorld.backupJoinSkipButton"))) {
                    button.onPress();
                    return;
                }
            }
        }
        if ((stage == Stage.ENTER || stage == Stage.RESTORING)
                && game.player == null && game.screen instanceof ConfirmScreen warning) {
            acceptWorld(warning);
            return;
        }
        if (stage == Stage.DONE) {
            System.out.println("PORT CLIENT OK");
            game.stop();
            return;
        }
        if (game.level == null || game.player == null || game.screen != null || game.getOverlay() != null) {
            return;
        }
        if (game.level.dimension() != Passage.VALLEY) {
            return;
        }
        if (stage == Stage.VILLAGE || stage == Stage.WORKS || stage == Stage.STATION) {
            wait = wait + 1;
            int settle = SETTLE_TICKS;
            if (stage == Stage.STATION) {
                settle = STATION_TICKS;
            }
            if (wait >= settle) {
                capture(game, stage);
            }
        }
    }

    /** 只在自动新建的测试存档里确认早期版本添加维度时的世界生成提示 */
    private void acceptWorld(ConfirmScreen screen) {
        String title = screen.getTitle().getString();
        if (!title.equals(I18n.get("selectWorld.backupQuestion.experimental"))
                && !title.equals(I18n.get("selectWorld.import_worldgen_settings.experimental.title"))) {
            throw new IllegalStateException("未预期的世界提示 " + title);
        }
        for (var child : screen.children()) {
            if (child instanceof Button button && button.active) {
                button.onPress();
                return;
            }
        }
    }

    /** 图片只保存在本次构建的验证目录，插件回调确认写入完成后再移动玩家 */
    private void capture(Minecraft game, Stage view) {
        wait = 0;
        stage = Stage.SAVING;
        var finish = new Picture(view);
        String name = view.name().toLowerCase(java.util.Locale.ROOT) + ".png";
        Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(), finish::saved);
    }

    /** 所有世界操作都在单人游戏内置服务器上执行 */
    private void server(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(0);
        ServerLevel level = server.getLevel(Passage.VALLEY);
        if (level == null) {
            throw new IllegalStateException("普通世界没有加载谐振界");
        }
        if (stage == Stage.ENTER) {
            stage = Stage.VALLEY;
            var context = player.createCommandSourceStack().withPermission(2);
            server.getCommands().performPrefixedCommand(context, "function sapphirelogic:land");
            System.out.println("PORT ENTER " + player.blockPosition());
        } else if (stage == Stage.VALLEY) {
            var village = server.getCommandStorage().get(VALLEY_DATA);
            if (village.getBoolean("ready") && !player.getTags().contains("sl_vale_visit")) {
                System.out.println("PORT ARRIVAL " + player.blockPosition());
                stage = Stage.VILLAGE;
            }
        } else if (stage == Stage.TO_WORKS) {
            machines(level, player);
            stage = Stage.WORKS;
        } else if (stage == Stage.TRAVEL) {
            if (route.travel(level, player)) {
                stage = Stage.LOCATE;
            }
        } else if (stage == Stage.LOCATE) {
            station = locate(level);
            fly(player, level, Vec3.atCenterOf(station).add(0, 115, 0), 0, 70);
            stage = Stage.ARRIVE;
        } else if (stage == Stage.ARRIVE) {
            observe(level, player);
        } else if (stage == Stage.RESTORING) {
            guardian = saved.restored(level, player);
            if (guardian != null) {
                finish();
            }
        } else if (stage == Stage.FIGHT) {
            if (battle == null) {
                battle = new SignalTrial(guardian, level, player);
            }
            if (battle.advance()) {
                stage = Stage.DONE;
            }
        }
    }

    /** 同一排机器分别走发电、耗电和水轮渲染路径 */
    private void machines(ServerLevel level, ServerPlayer player) {
        for (int index = 0; index < MACHINES.length; index = index + 1) {
            var name = ResourceLocation.tryParse("sapphirelogic_resonance:" + MACHINES[index]);
            Block machine = BuiltInRegistries.BLOCK.get(name);
            BlockPos pos = new BlockPos((index * 3) - 5, DISPLAY_HEIGHT, 0);
            level.setBlockAndUpdate(pos.below(), Blocks.CUT_COPPER.defaultBlockState());
            level.setBlockAndUpdate(pos, machine.defaultBlockState());
            if (machine == Blocks.AIR || level.getBlockEntity(pos) == null) {
                throw new IllegalStateException("机器缺少方块实体 " + name);
            }
        }
        var dynamo = (PowerUnit) level.getBlockEntity(new BlockPos(4, DISPLAY_HEIGHT, 0));
        var motor = (PowerUnit) level.getBlockEntity(new BlockPos(-5, DISPLAY_HEIGHT, 0));
        PowerCheck.exchange(level, dynamo, motor);
        fly(player, level, new Vec3(0, DISPLAY_HEIGHT + 1, 7.5), 180, 16);
        System.out.println("PORT MACHINES ready");
    }

    /** 查的是自然建筑记录，测试过程中不会手动召唤守卫 */
    private BlockPos locate(ServerLevel level) {
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.tryParse("sapphirelogic:last_station"));
        var site = structures.getHolderOrThrow(key);
        var generator = level.getChunkSource().getGenerator();
        var result = generator.findNearestMapStructure(level, HolderSet.direct(site), BlockPos.ZERO, SEARCH_RADIUS, false);
        if (result == null) {
            throw new IllegalStateException("找不到自然生成的末班站");
        }
        System.out.println("PORT LOCATE " + result.getFirst());
        return result.getFirst();
    }

    /** 等自然生成完成且守卫拿到真实的场地凭据，再从其正前方检查模型 */
    private void observe(ServerLevel level, ServerPlayer player) {
        var nearby = level.getEntitiesOfClass(Listener.class, new AABB(station).inflate(40, 380, 40));
        if (nearby.size() != 1) {
            return;
        }
        Listener boss = nearby.get(0);
        if (!boss.binding().official() || boss.getHealth() != Listener.HEALTH || boss.isInvisible()) {
            return;
        }
        var site = dev.sapphirelogic.resonance.tools.arena.ArenaSite.at(level, boss.blockPosition());
        StationWalls.check(level, site);
        float heading = boss.getYRot();
        Vec3 facing = Vec3.directionFromRotation(0, heading);
        Vec3 view = boss.position().add(facing.scale(14)).add(0, 2.0, 0);
        fly(player, level, view, heading + 180, 3);
        System.out.println("PORT LISTENER " + boss.blockPosition() + " " + boss.getHealth());
        if (REOPEN) {
            saved = new ReturnVisit(level, boss);
        } else {
            guardian = boss;
        }
        stage = Stage.STATION;
    }

    /** 在隔离的创造存档里悬停，避免拍摄时视角落回地面 */
    private void fly(ServerPlayer player, ServerLevel level, Vec3 point, float yaw, float pitch) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, point.x, point.y, point.z, yaw, pitch);
    }

    /** 仅在指定完整实战检查时才唤醒报务员 */
    private void finish() {
        if (BATTLE) {
            stage = Stage.FIGHT;
        } else {
            stage = Stage.DONE;
        }
    }

    /** 截图写入线程只负责通知下一阶段，不跨线程改动世界 */
    private final class Picture {
        private final Stage view;

        /** 保存本次拍摄的场景名 */
        private Picture(Stage view) {
            this.view = view;
        }

        /** 只有实际产生截图的客户端才算完成测试 */
        private void saved(Component status) {
            System.out.println("PORT FRAME " + view + " " + status.getString());
            if (view == Stage.VILLAGE) {
                stage = Stage.TO_WORKS;
            } else if (view == Stage.WORKS && TOUR) {
                stage = Stage.TRAVEL;
            } else if (view == Stage.WORKS) {
                stage = Stage.LOCATE;
            } else if (REOPEN) {
                stage = Stage.CLOSE;
            } else {
                finish();
            }
        }
    }
}
