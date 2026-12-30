package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import team.reborn.energy.api.EnergyStorage;

/** 试玩存档先经历一次开闸、加工和升降，再把玩家留在能直接操作机器的甲板上 */
final class WorkshopTour implements TrialPlan {
    private static final int[] PHOTOS = {
            217, 263, 295, 343, 405, 466, 474, 486, 536, 602, 665, 725, 795, 861, 909, 981, 1041, 1116
    };
    private static final int[][] CLIPS = {
            {180, 225}, {242, 314}, {326, 383}, {397, 450}, {459, 503}, {521, 570},
            {645, 690}, {775, 820}, {879, 929}, {940, 1017}, {1024, 1064}, {1079, 1130}
    };
    private final WorksYard yard;
    private final FieldVisit visit;
    private LakeDeck deck;
    private long carried;

    /** 在新的教学世界中搭建，绝不打开日常存档 */
    WorkshopTour(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 乘坐时从前上方看吊篮，到站切回第一人称 */
    @Override
    public int photo(int tick, int previous) {
        var options = Minecraft.getInstance().options;
        CameraType camera = CameraType.FIRST_PERSON;
        if (tick >= 636 && tick < 694 || tick >= 766 && tick < 825) {
            camera = CameraType.THIRD_PERSON_FRONT;
        }
        if (camera != options.getCameraType()) {
            options.setCameraType(camera);
        }
        for (int frame : PHOTOS) {
            if (tick >= frame && tick < frame + 8 && previous < frame) {
                return frame;
            }
        }
        return 0;
    }

    /** 留出相机传送和模型加载时间，水闸与升降的全过程连续拍摄 */
    @Override
    public int film(int tick) {
        for (int index = 0; index < CLIPS.length; index = index + 1) {
            int[] clip = CLIPS[index];
            if (tick >= clip[0] && tick < clip[1]) {
                return index + 1;
            }
        }
        return 0;
    }

    /** 先加载真实湖面，再放置独立模板和操作装置 */
    @Override
    public boolean advance(int tick) {
        if (tick == 18) {
            visit.command("gamemode spectator");
            visit.command("execute in sapphirelogic:resonance run tp @s 1668 96 -1669");
            visit.command("time of sapphirelogic:resonance set 1600");
            visit.command("weather clear");
        }
        if (tick == 114) {
            deck = LakeDeck.find(yard);
            deck.assemble();
            deck.view(-17, 12, 21, 1, 5, -2);
        }
        if (tick == 172 && Boolean.getBoolean("court.film")) {
            visit.command("tick rate 8");
        }
        if (tick >= 225 && tick < 620) {
            waterPower(tick);
        }
        if (tick >= 620) {
            tower(tick);
        }
        if (tick >= 866) {
            electricity(tick);
        }
        if (tick == 1160) {
            return visit.report();
        }
        return false;
    }

    /** 关闸时下游无水，打开闸后只有原版水流能够带动水轮 */
    private void waterPower(int tick) {
        if (tick == 225) {
            deck.inspect(false);
            deck.view(-7, 2, 1, -4, 2, -3);
        }
        if (tick == 260) {
            deck.switchGate();
        }
        if (tick == 315) {
            deck.inspect(true);
            deck.load(deck.mill, new ItemStack(Items.WHEAT, 7));
            deck.view(-8, 3, 3, -3, 2, 0);
        }
        if (tick == 385) {
            deck.view(-2, 3, 6, 0, 2, 0);
        }
        if (tick == 401) {
            deck.moveFlour();
        }
        if (tick == 451) {
            deck.view(3, 2, 3, 3, 2, 0);
        }
        if (tick == 509) {
            deck.products();
            deck.view(-8, 5, 6, 0, 2, 0);
        }
        if (tick == 530) {
            deck.switchGate();
        }
        if (tick == 579) {
            deck.view(4, 6, 7, 8, 5, -3);
        }
        if (tick == 615) {
            deck.inspect(false);
            deck.switchGate();
        }
    }

    /** 上下各乘一次，确认能正常下车并清点出发处的加工结果 */
    private void tower(int tick) {
        if (tick == 627) {
            visit.command("gamemode creative");
            board(deck.lower);
        }
        if (tick == 650) {
            yard.click(deck.lower, ItemStack.EMPTY, false);
        }
        if (tick == 700) {
            checkFloor(deck.upper);
            visit.command("gamemode spectator");
            deck.view(14, 15, 6, 8, 14, -4);
        }
        if (tick == 752) {
            visit.command("gamemode creative");
            board(deck.upper);
        }
        if (tick == 781) {
            yard.click(deck.upper, ItemStack.EMPTY, false);
        }
        if (tick == 831) {
            checkFloor(deck.lower);
            visit.command("gamemode spectator");
            deck.view(11, 8, 19, 0, 4, -2);
        }
    }

    /** 从西侧水轮旁的机身取电，沿甲板把电池送进没有水道的东侧磨坊 */
    private void electricity(int tick) {
        var generator = deck.at(-8, 2, 0);
        var motor = deck.at(6, 2, 5);
        var remote = deck.at(9, 2, 5);
        if (tick == 866) {
            deck.inspect(true);
            deck.products();
            deck.view(-7, 2, 3, -8, 2, 0);
        }
        if (tick == 930) {
            var dynamo = (PowerUnit) yard.level.getBlockEntity(generator);
            long available = dynamo.buffer().stored();
            visit.expect(available > 900, "演示发电机没有积蓄足够电量");
            deck.view(-8, 1, 3, -8, 2, 0);
            visit.command("gamemode survival");
            var battery = new ItemStack(yard.product(CellMaterials.ID));
            yard.click(generator, battery, false);
            var hand = InteractionHand.MAIN_HAND;
            var charged = yard.player.getItemInHand(hand);
            carried = charged.getOrDefault(EnergyStorage.ENERGY_COMPONENT, 0L);
            visit.expect(carried == available, "演示电池充电量有误");
            deck.view(8, 1, 7, 6, 2, 5);
            yard.click(motor, charged, false);
            var receiver = (PowerUnit) yard.level.getBlockEntity(motor);
            visit.expect(receiver.buffer().stored() == carried, "演示电动机未收到电量");
            deck.load(remote, new ItemStack(Items.WHEAT, 3));
            visit.command("gamemode spectator");
            deck.view(4, 3, 9, 7, 2, 5);
        }
        if (tick == 958) {
            visit.command("gamemode creative");
            yard.click(motor.above(), ItemStack.EMPTY, false);
            visit.command("gamemode spectator");
        }
        if (tick == 1018) {
            var mill = (Processor) yard.level.getBlockEntity(remote);
            visit.expect(mill.getItem(Processor.OUTPUT).is(yard.product(WorkshopMaterials.FLOUR)), "远端磨坊没有产出");
            System.out.println("WORKS ELECTRIC cell=" + carried + " product=" + mill.getItem(Processor.OUTPUT));
            deck.view(9, 2, 8, 7, 2, 5);
        }
        if (tick == 1065) {
            visit.command("gamemode creative");
            yard.click(motor.above(), ItemStack.EMPTY, false);
            visit.command("gamemode spectator");
            visit.command("time of sapphirelogic:resonance set 11400");
            deck.view(-15, 8, 17, 0, 5, -2);
        }
        if (tick == 1135) {
            visit.command("tick rate 20");
            visit.command("time of sapphirelogic:resonance set 2400");
            visit.command("gamemode creative");
            deck.view(1, 1, 6, 0, 2, 0);
            visit.command("give @s minecraft:wheat 16");
            visit.command("give @s minecraft:amethyst_shard 12");
            visit.command("give @s sapphirelogic_resonance:sapphire_cell");
        }
    }

    /** 站在机头正面，第三人称相机能看见整个平台 */
    private void board(BlockPos platform) {
        String feet = (platform.getX() + 0.5) + " " + (platform.getY() + 1) + " " + (platform.getZ() + 0.5);
        visit.command("tp @s " + feet + " -24 -18");
    }

    /** 从实际乘客坐标和载具状态核对到站 */
    private void checkFloor(BlockPos target) {
        System.out.println("WORKS LANDING " + yard.player.position());
        visit.expect(!yard.player.isPassenger(), "到站没有下车");
        visit.expect(Math.abs(yard.player.getY() - target.getY() - 1) < 0.2, "吊篮没有到达正确高度");
    }
}
