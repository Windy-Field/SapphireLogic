package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.machine.Transport;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.inventory.ContainerInput;

/** 两端都通过自己的客户端窗口发包，只按本端确实收到的状态推进下一步 */
final class PartyClient {
    static final int BOTH_ENDS = 0b10000001;
    private static final int FIRST = 0b10000000;
    private static final int MAX_WAIT = 4800;
    private final boolean guest;
    private final PartySignalView station;
    private final String product;
    private boolean punched;
    private boolean action;
    private boolean tape;
    private boolean filled;
    private boolean assembled;
    private boolean taken;
    private boolean bench;
    private boolean complete;
    private int ticks;

    /** 没有端口参数的是房主，访客只能连接本机提供的测试端口 */
    PartyClient(boolean guest) {
        this.guest = guest;
        if (guest) {
            product = PartyBench.GUEST_GATE;
        } else {
            product = PartyBench.HOST_GATE;
        }
        if (Boolean.getBoolean("court.station")) {
            station = new PartySignalView(guest);
        } else {
            station = null;
        }
    }

    /** 访客直接进入临时世界，房主沿用原来的新建存档流程 */
    boolean join(Minecraft game) {
        if (!guest) {
            return false;
        }
        int port = Integer.getInteger("court.port", 0);
        if (port < 1024 || port > 65535) {
            throw new IllegalArgumentException("只接受本机隔离测试分配的端口");
        }
        String location = "127.0.0.1:" + port;
        var address = ServerAddress.parseString(location);
        var info = new ServerData("SapphireLogic", location, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(new TitleScreen(), game, address, info, true, null);
        return true;
    }

    /** 房主还要继续运行服务端检查，访客只等待自己的画面与网络消息 */
    boolean update(Minecraft game) {
        ticks = ticks + 1;
        if (complete) {
            return guest;
        }
        if (ticks > MAX_WAIT) {
            System.out.println("COURT TIMEOUT local link");
            game.stop();
            return true;
        }
        if (game.player == null || game.level == null || game.gameMode == null) {
            return guest;
        }
        if (!tape && game.player.containerMenu instanceof ReaderMenu menu) {
            if (guest) {
                guestTape(game, menu);
            } else {
                hostTape(game, menu);
            }
        } else if (tape && !bench && game.player.containerMenu instanceof WorkbenchMenu menu) {
            assemble(game, menu);
        } else if (bench && (station == null || station.opened(game))) {
            complete = true;
            if (guest) {
                System.out.println("VALLEY FINISHED failures=0");
                game.stop();
            }
        }
        return guest;
    }

    /** 访客先打第一孔，收到房主补孔的结果再播放，最后等房主调到二十刻档 */
    private void guestTape(Minecraft game, ReaderMenu menu) {
        if (!punched && menu.loaded() && menu.code() == 0) {
            punched = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        } else if (punched && !action && menu.code() == BOTH_ENDS) {
            action = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, ReaderMenu.PLAY);
        } else if (action && changed(menu)) {
            tape = true;
            System.out.println("PARTY LINK guest saw both punches, playback and speed");
            game.player.closeContainer();
        }
    }

    /** 房主等第一孔同步，再补最后一孔。播放状态来自另一条连接 */
    private void hostTape(Minecraft game, ReaderMenu menu) {
        if (!punched && menu.code() == FIRST) {
            punched = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, TapeCode.LENGTH - 1);
        } else if (punched && !action && menu.code() == BOTH_ENDS && menu.mode() == Transport.PLAYING) {
            action = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, ReaderMenu.SPEED);
        } else if (action && changed(menu)) {
            tape = true;
            System.out.println("PARTY LINK host saw both punches, playback and speed");
            game.player.closeContainer();
        }
    }

    /** 两个窗口都要收到同一张纸带、播放模式和改变后的节拍 */
    private boolean changed(ReaderMenu menu) {
        return menu.code() == BOTH_ENDS && menu.mode() == Transport.PLAYING && menu.period() == 20;
    }

    /** 每人通过自己的窗口一键补料、装配和快速取物，收到正确成品再关闭菜单 */
    private void assemble(Minecraft game, WorkbenchMenu menu) {
        int plan = menu.planIndex(product);
        if (plan < 0) {
            throw new IllegalStateException("找不到装配方案 " + product);
        }
        if (!filled) {
            filled = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, menu.fillButton(plan));
            return;
        }
        if (menu.selection() != plan) {
            return;
        }
        if (!assembled && menu.canAssemble()) {
            assembled = true;
            game.gameMode.handleInventoryButtonClick(menu.containerId, WorkbenchMenu.ASSEMBLE);
            return;
        }
        int slot = menu.inputCount();
        var result = WorkbenchMenu.stack(product, 1).getItem();
        if (assembled && !taken && menu.getSlot(slot).getItem().is(result)) {
            taken = true;
            game.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.QUICK_MOVE, game.player);
            return;
        }
        if (taken && game.player.getInventory().countItem(result) == 1) {
            bench = true;
            System.out.println("PARTY LINK assembled " + product);
            game.player.closeContainer();
        }
    }
}
