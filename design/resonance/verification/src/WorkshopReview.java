package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

/** 只打开从试玩压缩包还原的世界，复查初始站位、机器、背包和已保存的电量 */
final class WorkshopReview implements TrialPlan {
    private static final int[] SHOTS = {82, 156, 215, 288, 346, 410};
    private final FieldVisit visit;
    private final WorksYard yard;
    private final LakeDeck deck;
    private final boolean verifyReload;
    private CompletableFuture<Void> reloading;
    private volatile boolean checked;

    /** 使用种子 1324 实测得到的湖面，不会在读档时重建工坊 */
    WorkshopReview(MinecraftServer server, boolean reviewing) {
        if (!reviewing) {
            throw new IllegalArgumentException("工坊复查需要试玩世界副本");
        }
        verifyReload = !Boolean.getBoolean("court.film");
        yard = new WorksYard(server);
        visit = yard.visit;
        deck = new LakeDeck(yard, new BlockPos(1693, 65, -1650));
    }

    /** 记录还原后再次发电的过程，镜头避开指示灯 */
    @Override
    public int film(int tick) {
        if (tick >= 103 && tick < 177) {
            return 1;
        }
        if (tick >= 193 && tick < 241) {
            return 2;
        }
        if (tick >= 257 && tick < 309) {
            return 3;
        }
        return 0;
    }

    /** 多角度拍摄电量刻度、铜插座和小磨坊 */
    @Override
    public int photo(int tick, int previous) {
        if (verifyReload && tick >= 92) {
            inspectReload();
        }
        for (int shot : SHOTS) {
            if (tick >= shot && previous < shot && tick <= shot + 10) {
                return shot;
            }
        }
        return 0;
    }

    /** 资源重载和纹理读取都在客户端执行，不能在服务端线程等待显卡 */
    private void inspectReload() {
        if (checked) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (reloading == null) {
            reloading = game.reloadResourcePacks();
            return;
        }
        if (reloading.isDone()) {
            reloading.join();
            var name = ValleyBlocks.id("textures/entity/works.png");
            var image = game.getTextureManager().getTexture(name).textureView();
            int expected = 1 + Math.min(4, game.options.mipmapLevels().get());
            System.out.println("WORKS TEXTURE width=" + image.getWidth(0) + " mips=" + image.mipLevels());
            checked = image.getWidth(0) == 512 && image.mipLevels() == expected;
        }
    }

    /** 先读回机器和库存，随后才调整时间和相机 */
    @Override
    public boolean advance(int tick) {
        if (tick == 50) {
            checkWorld();
        }
        if (tick == 90) {
            if (Boolean.getBoolean("court.film")) {
                visit.command("tick rate 8");
            }
            visit.command("gamemode spectator");
            visit.command("time of sapphirelogic:resonance set 2200");
            deck.view(-7, 2, 3, -8, 2, 0);
        }
        if (tick == 180) {
            deck.view(-9, 3, -4, -7, 2, 0);
        }
        if (tick == 245) {
            deck.view(-8, 3, 5, -7, 2, 0);
        }
        if (tick == 315) {
            visit.command("time of sapphirelogic:resonance set 12900");
            deck.view(-7, 2, 3, -8, 2, 0);
        }
        if (tick == 365) {
            deck.view(-13, 8, 15, 0, 5, -2);
        }
        if (tick >= 427 && (checked || !verifyReload || tick >= 1000)) {
            visit.expect(!verifyReload || checked, "资源重载后远景贴图不可用");
            visit.command("tick rate 20");
            return visit.report();
        }
        return false;
    }

    /** 开闸、停机、电量、面包、晶片和玩家的第一节电池都应随世界一起保存 */
    private void checkWorld() {
        var expected = Vec3.atBottomCenterOf(deck.at(1, 1, 6));
        System.out.println("WORKS PLAYER " + visit.player.position() + " level=" + visit.player.level().dimension());
        visit.expect(visit.player.level() == visit.level, "玩家未进入谐振界");
        var cabinet = deck.at(1, 2, -4);
        var chest = visit.level.getBlockState(cabinet);
        visit.expect(chest.getMenuProvider(visit.level, cabinet) != null, "重载后工具箱无法打开");
        visit.expect(visit.level.isEmptyBlock(cabinet.above()), "重载后工具箱上方被挡");
        visit.expect(visit.level.isEmptyBlock(deck.at(5, 1, 1)), "旧工具箱占用了升降台过道");
        visit.expect(visit.player.position().distanceToSqr(expected) < 4, "玩家没有从工坊甲板开始");
        var cell = new ItemStack(yard.product(CellMaterials.ID));
        visit.expect(visit.player.getInventory().contains(cell), "玩家背包没有电池");
        deck.inspect(true);
        deck.products();
        var generator = (PowerUnit) visit.level.getBlockEntity(deck.at(-8, 2, 0));
        var motor = (PowerUnit) visit.level.getBlockEntity(deck.at(6, 2, 5));
        var mill = (Processor) visit.level.getBlockEntity(deck.at(9, 2, 5));
        long available = generator.buffer().stored();
        long stored = motor.buffer().stored();
        System.out.println("WORKS RELOAD generator=" + available + " motor=" + stored + " mill=" + mill.elapsed());
        visit.expect(available > 720 && stored > 0, "机内余电没有保存");
        visit.expect(motor.stage() == MachineBlock.IDLE, "远端电动机读档后自行启动");
        visit.expect(mill.elapsed() > 0 && mill.getItem(Processor.INPUT).is(Items.WHEAT), "磨坊的半成品进度丢失");
    }
}
