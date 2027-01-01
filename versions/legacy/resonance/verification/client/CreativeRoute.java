package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** 回声谷之外的三个创造入口分别测试潮汐站、主世界回程和完整演算庭 */
final class CreativeRoute {
    private static final int LIMIT = 2000;
    private static final int SETTLE = 15;
    private static final int STATUS_INTERVAL = 40;
    private static final int PRESS_DELAY = 30;
    private static final int RESET_TIME = 50;
    private static final int CIRCUIT_DELAY = 100;
    private static final String[] KEYS = {"C12+34=", "C99*99=", "C17/5=", "C12+34="};
    private static final String[] INPUTS = {"12|34", "99|99", "17| 5", "12|34"};
    private static final String[] RESULTS = {"46", "9801", "03:02", "46"};
    private static final BlockPos DECK = new BlockPos(256, 253, 43);
    private static final ResourceLocation STATION = ResourceLocation.tryParse("sapphirelogic:tide_station");
    private static final ResourceLocation COMPUTER = ResourceLocation.tryParse("sapphirelogic:tide_computer");
    private Step step = Step.START;
    private int elapsed;
    private int rest;
    private int test;
    private int next;
    private ArithmeticPanel panel;
    private long previous;
    private long longest;

    /** 每次只发一个玩家指令，等待游戏完成异步的区块加载和传送 */
    private enum Step {
        START, ARRIVE, RETURN, COMPUTER, CALCULATE
    }

    /** 每一站都检查实际落点、完成标志和当前玩家的等待标签 */
    boolean travel(ServerLevel valley, ServerPlayer player) {
        MinecraftServer server = valley.getServer();
        elapsed = elapsed + 1;
        long now = System.nanoTime();
        if (step == Step.COMPUTER && previous != 0) {
            longest = Math.max(longest, now - previous);
        }
        previous = now;
        if (elapsed > LIMIT) {
            throw new IllegalStateException("创造入口超时 " + step + " " + player.blockPosition());
        }
        if (rest > 0) {
            rest = rest - 1;
            return false;
        }
        if (step == Step.COMPUTER && elapsed % STATUS_INTERVAL == 0) {
            loading(valley, player);
        }
        if (step == Step.START) {
            use(server, player, "enter");
            step = Step.ARRIVE;
        } else if (step == Step.ARRIVE) {
            if (!ready(server, player, STATION, "sl_tide_visit")) {
                return false;
            }
            if (player.getY() < 200 || player.getY() >= 296) {
                throw new IllegalStateException("未落在潮汐站 " + player.blockPosition());
            }
            use(server, player, "leave");
            step = Step.RETURN;
        } else if (step == Step.RETURN) {
            if (server.overworld().getEntity(player.getUUID()) != player) {
                return false;
            }
            use(server, player, "computer");
            step = Step.COMPUTER;
        } else if (step == Step.CALCULATE) {
            return calculate(valley, player);
        } else if (ready(server, player, COMPUTER, "sl_cpu_visit")) {
            if (!valley.getBlockState(DECK).is(Blocks.SPRUCE_PLANKS) || player.getY() >= 294) {
                throw new IllegalStateException("演算庭缺少下层或未完成传送 " + player.blockPosition());
            }
            System.out.println("PORT TOUR OK " + player.blockPosition() + " longestMs=" + longest / 1000000L);
            panel = new ArithmeticPanel(valley, new BlockPos(256, 264, 0), Rotation.NONE);
            step = Step.CALCULATE;
            elapsed = 0;
            rest = CIRCUIT_DELAY;
        }
        return false;
    }

    /** 首次生成时区分地形缺失、光照队列和能正常接收预约刻的区块 */
    private void loading(ServerLevel level, ServerPlayer player) {
        int missing = 0;
        int pending = 0;
        String edge = "";
        for (int x = 10; x <= 21; x = x + 1) {
            for (int z = -5; z <= 4; z = z + 1) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    missing = missing + 1;
                    edge = x + "," + z;
                } else if (x >= 11 && z >= -4 && !level.isPositionEntityTicking(chunk.getPos().getWorldPosition())) {
                    pending = pending + 1;
                    edge = x + "," + z;
                }
            }
        }
        var progress = level.getServer().getCommandStorage().get(COMPUTER);
        boolean waiting = player.getTags().contains("sl_cpu_visit");
        String counts = " missing=" + missing + " pending=" + pending + " edge=" + edge;
        System.out.println("PORT LOADING wait=" + waiting + counts + " stored=" + progress.size());
        if (!waiting && !progress.getBoolean("ready")) {
            throw new IllegalStateException("演算庭在主板建好前已结束等待" + counts);
        }
    }

    /** 逐个操作下层的实物按钮，等到运算稳定后直接读数码屏上的灯 */
    private boolean calculate(ServerLevel valley, ServerPlayer player) {
        String keys = KEYS[test];
        if (next == keys.length()) {
            String input = panel.operands();
            String result = panel.display();
            int faults = panel.hardware();
            System.out.println("PORT PANEL faults=" + faults + " " + input + " " + result);
            if (faults != 0 || !INPUTS[test].equals(input) || !RESULTS[test].equals(result) || panel.busy()) {
                throw new IllegalStateException("演算庭按键或读数异常 " + keys + " " + input + " " + result);
            }
            System.out.println("PORT CALCULATOR " + keys.substring(1) + result);
            test = test + 1;
            next = 0;
            return test == KEYS.length;
        }
        char key = keys.charAt(next);
        if (key == 'C' && test == 0) {
            int initial = panel.hardware();
            System.out.println("PORT INITIAL faults=" + initial);
        }
        System.out.println("PORT KEY " + key + " before=" + panel.operands());
        BlockPos point = panel.button(key);
        Vec3 feet = Vec3.atBottomCenterOf(point.south());
        player.teleportTo(valley, feet.x, feet.y, feet.z, 180, 38);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var hit = new BlockHitResult(Vec3.atCenterOf(point), Direction.UP, point, false);
        player.gameMode.useItemOn(player, valley, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        if (!valley.getBlockState(point).getValue(BlockStateProperties.POWERED)) {
            throw new IllegalStateException("演算庭按钮未接通 " + key);
        }
        rest = PRESS_DELAY;
        if (key == 'C') {
            rest = RESET_TIME;
        } else if (key == '=') {
            rest = CIRCUIT_DELAY;
        }
        next = next + 1;
        return false;
    }

    /** 调用与聊天框相同的玩家入口，等待标签由游戏函数自行清除 */
    private void use(MinecraftServer server, ServerPlayer player, String name) {
        System.out.println("PORT TRAVEL " + name + " from " + player.blockPosition());
        var context = player.createCommandSourceStack().withPermission(2);
        server.getCommands().performPrefixedCommand(context, "function sapphirelogic:" + name);
        rest = SETTLE;
    }

    /** 区分全服共用的建筑进度和个人传送是否已完成 */
    private boolean ready(MinecraftServer server, ServerPlayer player, ResourceLocation id, String tag) {
        return server.getCommandStorage().get(id).getBoolean("ready") && !player.getTags().contains(tag);
    }
}
