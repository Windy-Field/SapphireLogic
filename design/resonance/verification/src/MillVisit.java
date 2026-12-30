package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;

/** 从正常入口进入回声谷，检查引水、传动和磨坊窗口是否真的可用 */
final class MillVisit extends SiteFrame implements TrialPlan {
    private static final int[] SHOTS = {88, 144, 190, 243, 295, 348};
    private final MinecraftServer server;
    private final FieldVisit visit;
    private int opened;

    /** 把村庄街面作为本地坐标的零高度，野外村庄也能复用传动检查 */
    MillVisit(MinecraftServer server) {
        super(new BlockPos(0, 67, 0), Rotation.NONE);
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 拍摄时间以入口建完为准，避免把建造过程混进现场图 */
    @Override
    public int photo(int tick, int previous) {
        if (opened > 0) {
            for (int shot : SHOTS) {
                int moment = opened + shot;
                if (tick >= moment && previous < moment && tick <= moment + 9) {
                    return moment;
                }
            }
        }
        return 0;
    }

    /** 从水轮全景、轮缘到屋里的磨机依次取景 */
    @Override
    public int film(int tick) {
        int time = tick - opened;
        if (opened == 0) {
            return 0;
        }
        if (time >= 32 && time < 99) {
            return 1;
        }
        if (time >= 107 && time < 152) {
            return 2;
        }
        if (time >= 160 && time < 196) {
            return 3;
        }
        if (time >= 204 && time < 251) {
            return 4;
        }
        if (time >= 310 && time < 363) {
            return 5;
        }
        return 0;
    }

    /** 只从磨坊的原有进料口加入一份小麦，不在试验中补水或补建机器 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("function sapphirelogic:resonance/land");
        }
        if (opened == 0) {
            var storage = server.getCommandStorage().get(Identifier.parse("sapphirelogic:echo_vale"));
            if (storage.getBooleanOr("ready", false) && visit.player.level() == visit.level) {
                opened = tick;
                visit.command("gamemode spectator");
                if (Boolean.getBoolean("court.film")) {
                    visit.command("tick rate 8");
                }
                visit.command("time of sapphirelogic:resonance set 2000");
                visit.command("tp @s " + pose(-8, 9, 14, 4, 5, -8));
            } else if (tick > 400) {
                throw new IllegalStateException("磨坊生成超时");
            }
            return false;
        }
        int time = tick - opened;
        if (time == 100) {
            verifyPower(visit, this);
            if (visit.level.getBlockEntity(at(5, 3, -15)) instanceof Processor machine) {
                machine.setItem(Processor.INPUT, new ItemStack(Items.WHEAT));
            }
            visit.command("tp @s " + pose(5, 3, 3, 5, 3, -9));
        }
        if (time == 153) {
            visit.command("tp @s " + pose(-7, 3, -1, 4, 4, -9));
        }
        if (time == 198) {
            visit.command("tp @s " + pose(8, 2, -16, 5, 3, -15));
            var entity = visit.level.getBlockEntity(at(5, 3, -15));
            if (entity instanceof Processor machine) {
                var result = machine.getItem(Processor.OUTPUT);
                System.out.println("MILL PRODUCT " + result);
                visit.expect(!result.isEmpty(), "磨坊没有磨出面粉");
            } else {
                visit.expect(false, "磨坊内没有磨机");
            }
        }
        if (time == 252) {
            visit.command("tp @s " + pose(-10, 6, 31, 2, 4, -8));
        }
        if (time == 300) {
            visit.command("time of sapphirelogic:resonance set 11500");
            visit.command("tp @s " + pose(-8, 6, 12, 3, 5, -9));
        }
        if (time == 370) {
            visit.command("tick rate 20");
            verifyPower(visit, this);
            return visit.report();
        }
        return false;
    }

    /** 按旋转后的图纸坐标逐段核实动力，避免只检查水轮外观 */
    static void verifyPower(FieldVisit visit, SiteFrame site) {
        for (int z = -9; z >= -15; z = z - 1) {
            var pos = site.at(5, 3, z);
            var state = visit.level.getBlockState(pos);
            System.out.println("MILL POWER " + pos + " " + state);
            int speed = state.getValueOrElse(MachineBlock.STAGE, 0);
            visit.expect(speed >= MachineBlock.FORWARD, "磨坊传动中断 " + z);
        }
    }
}
