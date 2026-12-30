package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.resonance.content.engineering.CrystalResonator;
import dev.sapphirelogic.resonance.content.engineering.ResonatorUnit;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.BatchMachine;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** 用真实的振荡器、蓝晶粉、读带机和漏斗分别验证三条谐振配方 */
final class ResonatorTrial implements TrialPlan {
    private static final BlockPos WAFER = new BlockPos(0, 162, 0);
    private static final BlockPos GEM = new BlockPos(0, 162, -4);
    private static final BlockPos LENS = new BlockPos(0, 162, 4);
    private static final BlockPos LEGACY = new BlockPos(6, 162, 0);
    private static final BlockPos OVEN = new BlockPos(6, 162, -4);
    private static final BlockPos SMOKER = OVEN.east();
    private static final int[] PHOTOS = {122, 158, 372, 403};
    private final WorksYard yard;
    private final FieldVisit visit;
    private final Item sapphire = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire"));

    /** 本次测试只运行在独立新世界的空中平台 */
    ResonatorTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 同时观察三条互不相连的线路，先给错误信号再切换到正确节拍 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
        }
        if (tick == 75) {
            build();
        }
        if (tick == 119) {
            unchanged(WAFER, Items.AMETHYST_SHARD, "不足三个周期就出料");
        }
        checkBakingTime(tick);
        interruptSignal(tick);
        if (tick == 170) {
            checkFirstBatch();
        }
        if (tick == 227) {
            checkNewSpeed();
        }
        if (tick == 300) {
            checkHoppers();
            visit.command("tp @s -0.4 161.7 7.6 180 19");
        }
        if (tick == 420) {
            product(LENS, WorkshopMaterials.LENS);
            checkDrop();
        }
        if (tick == 445) {
            return visit.report();
        }
        return false;
    }

    /** 烟熏炉和普通熔炉分别在投入后约一百刻和两百刻烤好 */
    private void checkBakingTime(int tick) {
        if (tick == 173) {
            visit.expect(container(SMOKER).getItem(2).isEmpty(), "烟熏炉早于一百刻烤好");
        }
        if (tick == 177) {
            visit.expect(container(SMOKER).getItem(2).is(Items.BREAD), "烟熏炉一百刻后仍未烤好");
        }
        if (tick == 273) {
            visit.expect(container(OVEN).getItem(2).isEmpty(), "熔炉早于两百刻烤好");
        }
        if (tick == 277) {
            visit.expect(container(OVEN).getItem(2).is(Items.BREAD), "熔炉两百刻后仍未烤好");
        }
    }

    /** 切断即将完成的节拍后重启，重启必须重新收满三个周期 */
    private void interruptSignal(int tick) {
        BlockPos source = LEGACY.west();
        if (tick == 174) {
            var clock = block("amethyst_oscillator").defaultBlockState();
            clock = clock.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
            yard.level.setBlock(source, clock, Block.UPDATE_ALL);
            yard.click(source, ItemStack.EMPTY, true);
        }
        if (tick == 225 || tick == 259) {
            yard.click(source, ItemStack.EMPTY, true);
        }
        if (tick == 302) {
            unchanged(LEGACY, Items.AMETHYST_SHARD, "断线后沿用了旧进度");
        }
        if (tick == 345) {
            product(LEGACY, WorkshopMaterials.WAFER);
        }
    }

    /** 分别记录方波响应和读带机驱动的光环 */
    @Override
    public int photo(int tick, int previous) {
        for (int frame : PHOTOS) {
            if (previous < frame && tick >= frame && tick < frame + 6) {
                return frame;
            }
        }
        return 0;
    }

    /** 三台机器都没有传动轴和炉墙，第二台从相反的一侧送入信号 */
    private void build() {
        yard.floor();
        visit.command("fill -3 161 -6 8 161 5 minecraft:polished_deepslate");
        visit.command("gamemode survival");
        visit.command("tp @s -0.4 162 3.5 180 24");
        connect(WAFER, Direction.WEST, 0);
        connect(GEM, Direction.EAST, 0);
        connect(LENS, Direction.WEST, 1);
        ItemStack shards = new ItemStack(Items.AMETHYST_SHARD, 2);
        yard.click(WAFER, shards, false);
        visit.expect(shards.getCount() == 1, "投料没有扣除一份紫水晶");
        yard.click(GEM, new ItemStack(sapphire), false);
        yard.click(LENS, new ItemStack(Items.GLASS_PANE), false);
        checkPorts();
        bake(OVEN, Blocks.FURNACE);
        bake(SMOKER, Blocks.SMOKER);
        checkOldSlots();
        visit.command("gamemode spectator");
    }

    /** 从默认二十刻档位开始，玩家右键调速后再启动 */
    private void connect(BlockPos pos, Direction side, int clicks) {
        yard.machine(pos, CrystalResonator.ID, Direction.SOUTH);
        BlockPos clock = pos.relative(side, 2);
        var face = BlockStateProperties.HORIZONTAL_FACING;
        var source = block("amethyst_oscillator").defaultBlockState().setValue(face, side.getOpposite());
        yard.level.setBlock(clock, source, Block.UPDATE_ALL);
        yard.level.setBlock(pos.relative(side), block("sapphire_dust").defaultBlockState(), Block.UPDATE_ALL);
        for (int index = 0; index < clicks; index = index + 1) {
            yard.click(clock, ItemStack.EMPTY, false);
        }
        yard.click(clock, ItemStack.EMPTY, true);
    }

    /** 检查四种朝向的接线面和旧工业原料拒收 */
    private void checkPorts() {
        var state = yard.level.getBlockState(GEM);
        var block = (MachineBlock) state.getBlock();
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var turned = state.setValue(MachineBlock.FRONT, front);
            for (Direction side : Direction.values()) {
                boolean expected = side == front.getClockWise() || side == front.getCounterClockWise();
                visit.expect(block.connects(turned, side) == expected, "触点方向错误 " + front + " " + side);
                visit.expect(!block.outputs(turned, side), "谐振器反向输出信号");
            }
        }
        for (Item item : new Item[]{Items.SAND, Items.CLAY_BALL, yard.product(WorkshopMaterials.FLOUR)}) {
            visit.expect(!machine(GEM).accepts(new ItemStack(item)), "仍在接受旧炉料 " + item);
        }
    }

    /** 在原版设备的原料格、燃料格各放一件物品 */
    private void bake(BlockPos pos, Block block) {
        yard.level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
        Container oven = (Container) yard.level.getBlockEntity(pos);
        oven.setItem(0, new ItemStack(yard.product(WorkshopMaterials.FLOUR)));
        oven.setItem(1, new ItemStack(Items.COAL));
    }

    /** 模拟旧炉子中留下的沙子和玻璃，潜行取回原料后再领取成品 */
    private void checkOldSlots() {
        yard.machine(LEGACY, "resonance_kiln", Direction.NORTH);
        var unit = machine(LEGACY);
        unit.setItem(BatchMachine.INPUT, new ItemStack(Items.SAND, 3));
        unit.setItem(BatchMachine.OUTPUT, new ItemStack(Items.GLASS, 2));
        yard.click(LEGACY, ItemStack.EMPTY, true);
        visit.expect(yard.player.getInventory().countItem(Items.SAND) == 3, "旧原料无法取回");
        yard.click(LEGACY, ItemStack.EMPTY, false);
        visit.expect(yard.player.getInventory().countItem(Items.GLASS) == 2, "旧成品无法取回");
        visit.expect(unit.isEmpty(), "取料后旧库存没有清空");
        unit.setItem(BatchMachine.INPUT, new ItemStack(Items.AMETHYST_SHARD));
        yard.level.setBlock(LEGACY.west(), block("sapphire_block").defaultBlockState(), Block.UPDATE_ALL);
    }

    /** 在持续通电、错误周期和正确周期三种情况下核对库存 */
    private void checkFirstBatch() {
        product(WAFER, WorkshopMaterials.WAFER);
        unchanged(GEM, sapphire, "二十刻信号加工了蓝宝石");
        unchanged(LEGACY, Items.AMETHYST_SHARD, "常亮信号造成加工");
        var wafer = machine(WAFER);
        wafer.setItem(BatchMachine.OUTPUT, new ItemStack(yard.product(WorkshopMaterials.WAFER), 64));
        wafer.setItem(BatchMachine.INPUT, new ItemStack(Items.AMETHYST_SHARD));
        // 默认档位向后循环七次，到达十刻档
        for (int index = 0; index < 7; index = index + 1) {
            yard.click(GEM.east(2), ItemStack.EMPTY, false);
        }
    }

    /** 试验同样四十刻的方波与不等长纸带，确认机器核对亮灭时长 */
    private void checkNewSpeed() {
        product(GEM, WorkshopMaterials.GEM);
        unchanged(LENS, Items.GLASS_PANE, "普通四十刻方波代替了纸带");
        var readerPos = LENS.west(2);
        var readerState = ReaderModule.BLOCK.defaultBlockState();
        readerState = readerState.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        yard.level.setBlock(readerPos, readerState, Block.UPDATE_ALL);
        var reader = (ReaderEntity) yard.level.getBlockEntity(readerPos);
        reader.setItem(0, new ItemStack(Items.PAPER));
        for (int hole : new int[]{0, 1, 3, 4, 5, 7}) {
            visit.expect(reader.press(hole), "实际读带机打孔失败");
        }
        visit.expect(reader.press(ReaderMenu.PLAY), "无法播放中央断环的节拍");
        var hopper = Blocks.HOPPER.defaultBlockState();
        yard.level.setBlock(GEM.below(), hopper, Block.UPDATE_ALL);
        yard.level.setBlock(GEM.above(), hopper, Block.UPDATE_ALL);
        Item input = sapphire;
        if (FabricLoader.getInstance().isModLoaded("techreborn")) {
            input = BuiltInRegistries.ITEM.getValue(Identifier.parse("techreborn:sapphire_gem"));
        }
        System.out.println("RESONATOR HOPPER " + BuiltInRegistries.ITEM.getKey(input));
        container(GEM.above()).setItem(0, new ItemStack(input));
    }

    /** 取出前一件成品，同时检查漏斗自动投入的新一件 */
    private void checkHoppers() {
        Item product = yard.product(WorkshopMaterials.GEM);
        visit.expect(container(GEM.below()).countItem(product) == 2, "漏斗未完成蓝宝石进出料");
        visit.expect(machine(WAFER).getItem(BatchMachine.OUTPUT).getCount() == 64, "满仓后产物被改动");
        visit.expect(machine(WAFER).getItem(BatchMachine.INPUT).getCount() == 1, "满仓仍消耗原料");
    }

    /** 拆下装满原料和成品的谐振器，核对两格库存和方块掉落 */
    private void checkDrop() {
        Item machine = yard.level.getBlockState(WAFER).getBlock().asItem();
        yard.level.destroyBlock(WAFER, true);
        var area = new AABB(WAFER).inflate(2);
        var drops = yard.level.getEntitiesOfClass(ItemEntity.class, area);
        int shards = 0;
        int wafers = 0;
        int blocks = 0;
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            if (stack.is(Items.AMETHYST_SHARD)) {
                shards = shards + stack.getCount();
            }
            if (stack.is(yard.product(WorkshopMaterials.WAFER))) {
                wafers = wafers + stack.getCount();
            }
            if (stack.is(machine)) {
                blocks = blocks + stack.getCount();
            }
        }
        visit.expect(shards == 1 && wafers == 64 && blocks == 1, "拆机物品不守恒");
        System.out.println("RESONATOR DROP " + shards + " " + wafers + " " + blocks);
    }

    /** 错误信号不应消耗原料，也不应提前发放成品 */
    private void unchanged(BlockPos pos, Item input, String reason) {
        var unit = machine(pos);
        visit.expect(unit.getItem(BatchMachine.INPUT).is(input) && unit.getItem(BatchMachine.OUTPUT).isEmpty(), reason);
    }

    /** 每批只应得到一件对应产物 */
    private void product(BlockPos pos, String name) {
        var unit = machine(pos);
        var result = unit.getItem(BatchMachine.OUTPUT);
        visit.expect(unit.getItem(BatchMachine.INPUT).isEmpty(), "原料未消耗 " + name);
        visit.expect(result.is(yard.product(name)) && result.getCount() == 1, "产物出错 " + name);
        System.out.println("RESONATOR RESULT " + pos + " " + result);
    }

    /** 通过本体注册表查找振荡器、蓝晶粉或蓝宝石块 */
    private Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
    }

    /** 读取当前坐标所属的谐振器 */
    private ResonatorUnit machine(BlockPos pos) {
        return (ResonatorUnit) yard.level.getBlockEntity(pos);
    }

    /** 读取原版漏斗或炉子的物品槽 */
    private Container container(BlockPos pos) {
        return (Container) yard.level.getBlockEntity(pos);
    }
}
