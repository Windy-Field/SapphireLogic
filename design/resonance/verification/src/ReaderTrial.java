package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 从客户端真实右键放下机器，验证容器、读头、存档和拆机掉落 */
final class ReaderTrial implements TrialPlan {
    private static final BlockPos MACHINE = new BlockPos(48, 181, 32);
    private static final BlockPos LOOP = MACHINE.offset(3, 0, 0);
    private static final int PLACE_TICK = 100;
    private final FieldVisit visit;
    private final boolean reviewing;
    private volatile boolean placed;
    private int readyAt;
    private volatile boolean clientReady;
    private int opened;
    private int restoredHead;

    /** 新建世界放置读带机，重开隔离副本后回收同一台机器 */
    ReaderTrial(MinecraftServer server, boolean reviewing) {
        visit = new FieldVisit(server, false);
        this.reviewing = reviewing;
        EditionTrial.check(visit);
        new OreTrial(visit).check();
    }

    /** 服务端等客户端完成预测后再检查，不能用 setblock 跳过物品放置 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20 && !reviewing) {
            platform();
        }
        if (tick == 30 && reviewing) {
            restoredHead = readLoop();
        }
        if (tick == 50 && reviewing) {
            int expected = (restoredHead + 1) % TapeCode.LENGTH;
            visit.expect(readLoop() == expected, "重载后没有按 20 刻一拍继续播放");
            recover();
            return visit.report();
        }
        if (reviewing) {
            return false;
        }

        var level = visit.player.level();
        if (placed && opened == 0 && level.getBlockEntity(MACHINE) instanceof ReaderEntity reader) {
            opened = tick;
            program(reader);
        }
        if (opened != 0 && tick == opened + 36) {
            visit.player.closeContainer();
        }
        if (opened != 0 && tick == opened + 75) {
            visit.expect(clientReady, "客户端没有同步读带机");
            verify();
            startLoop();
            return visit.report();
        }
        if (tick > 420) {
            throw new IllegalStateException("读带机放置超时");
        }
        return false;
    }

    /** 把玩家放到一块空地上并选中机器 */
    private void platform() {
        for (BlockPos pos : BlockPos.betweenClosed(MACHINE.offset(-4, -1, -4), MACHINE.offset(4, -1, 4))) {
            visit.player.level().setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        visit.command("tp @s 48.5 181 35.5 180 24");
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ReaderModule.BLOCK));
        System.out.println("READER WAITING " + ReaderModule.class.getProtectionDomain().getCodeSource().getLocation());
    }

    /** 写入首拍，调到每拍 20 刻并保持首拍输出 */
    private void program(ReaderEntity reader) {
        reader.setItem(0, new ItemStack(Items.PAPER));
        visit.player.openMenu(reader);
        ReaderMenu menu = (ReaderMenu) visit.player.containerMenu;
        visit.expect(menu.clickMenuButton(visit.player, 0), "无法打孔");
        visit.expect(menu.clickMenuButton(visit.player, ReaderMenu.SPEED), "无法调速");
        visit.expect(menu.clickMenuButton(visit.player, ReaderMenu.STEP), "无法单步");
        System.out.println("READER PLACED period=" + menu.period() + " code=" + menu.code());
    }

    /** 检查纸带物品、使用者设定和机身上的输出状态 */
    private void verify() {
        var level = visit.player.level();
        ReaderEntity reader = (ReaderEntity) level.getBlockEntity(MACHINE);
        visit.expect(reader.getItem(0).is(ReaderModule.STRIP), "纸带丢失");
        visit.expect(level.getBlockState(MACHINE).getValue(BlockStateProperties.POWERED), "首拍输出丢失");
        visit.player.openMenu(reader);
        ReaderMenu menu = (ReaderMenu) visit.player.containerMenu;
        visit.expect(menu.period() == 20 && menu.head() == 0, "读头或速度错误");
        visit.player.closeContainer();
    }

    /** 另一台机器在存档时保持播放，检查它与单步机器的状态相互独立 */
    private void startLoop() {
        var level = visit.player.level();
        level.setBlock(LOOP, ReaderModule.BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        ReaderEntity reader = (ReaderEntity) level.getBlockEntity(LOOP);
        reader.setItem(0, new ItemStack(Items.PAPER));
        visit.expect(reader.press(2) && reader.press(4), "第二台机器打孔失败");
        visit.expect(reader.press(ReaderMenu.SPEED), "第二台机器调速失败");
        visit.expect(reader.press(ReaderMenu.PLAY), "第二台机器启动失败");
    }

    /** 用原版菜单读取独立机器保存的播放模式、程序和当前拍号 */
    private int readLoop() {
        ReaderEntity reader = (ReaderEntity) visit.player.level().getBlockEntity(LOOP);
        visit.player.openMenu(reader);
        ReaderMenu menu = (ReaderMenu) visit.player.containerMenu;
        visit.expect(menu.mode() == Transport.PLAYING && menu.period() == 20, "自动播放设置丢失");
        visit.expect(menu.code() == 40, "自动播放程序丢失");
        int head = menu.head();
        System.out.println("READER LOOP head=" + head);
        visit.player.closeContainer();
        return head;
    }

    /** 装着纸带重进世界，确认机器可拆且只掉一张纸带 */
    private void recover() {
        verify();
        var level = visit.player.level();
        visit.expect(level.destroyBlock(MACHINE, true, visit.player), "拆除读带机失败");
        int tapes = 0;
        var room = new AABB(MACHINE).inflate(2);
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, room)) {
            if (drop.getItem().is(ReaderModule.STRIP)) {
                tapes = tapes + drop.getItem().getCount();
            }
        }
        visit.expect(tapes == 1, "拆机掉落纸带数量异常");
        System.out.println("READER REOPENED tapes=" + tapes);
    }

    /** 从原版客户端走右键路径，和手持方块点击地面的操作一致 */
    @Override
    public int photo(int tick, int previous) {
        if (reviewing || tick < PLACE_TICK) {
            return 0;
        }
        Minecraft game = Minecraft.getInstance();
        if (!placed && game.player.getMainHandItem().is(ReaderModule.BLOCK.asItem())) {
            BlockPos base = MACHINE.below();
            if (!game.level.getBlockState(base).is(Blocks.STONE)) {
                return 0;
            }
            Vec3 point = Vec3.atBottomCenterOf(MACHINE);
            var hit = new BlockHitResult(point, Direction.UP, base, false);
            var result = game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, hit);
            placed = result.consumesAction();
        }
        if (game.level.getBlockEntity(MACHINE) instanceof ReaderEntity) {
            clientReady = true;
        }
        if (clientReady && readyAt == 0 && game.player.containerMenu instanceof ReaderMenu menu && menu.ready()) {
            readyAt = tick;
        }
        if (readyAt > 0 && previous == 0 && tick >= readyAt + 10) {
            return tick;
        }
        if (previous > 0 && tick > previous + 50 && tick < previous + 60) {
            return tick;
        }
        return 0;
    }
}
