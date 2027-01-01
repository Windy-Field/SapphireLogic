package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.LiftCar;
import dev.sapphirelogic.resonance.content.engineering.LiftRoute;
import dev.sapphirelogic.resonance.content.engineering.StoneMill;
import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.content.power.SapphireDynamo;
import dev.sapphirelogic.resonance.tools.engineering.BatchMachine;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.memory.RegisterLinks;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

/** 两名生存玩家共用寄存器、磨坊、电池和三层升降台，按物品总数和实际站位验收 */
final class PartyWorksTrial implements TrialPlan {
    private static final BlockPos LOWER = new BlockPos(0, 161, 0);
    private static final BlockPos MIDDLE = LOWER.above(12);
    private static final BlockPos TOP = LOWER.above(24);
    private static final Direction FRONT = Direction.SOUTH;
    private static final BlockPos MILL = LOWER.west(6);
    private static final BlockPos DYNAMO = MILL.north(2);
    private static final BlockPos MEMORY = LOWER.east(5);
    private final WorksYard yard;
    private final FieldVisit visit;
    private TrialPlayer first;
    private TrialPlayer second;
    private BlockPos blocked;

    /** 两人共用与单人机械试验相同的原版平台和机器 */
    PartyWorksTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 直接读站台、背包和进度，不依赖截屏 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 同一刻连续提交两人的操作，电量、物料与可用吊篮都只能扣一次 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
            visit.command("difficulty normal");
        }
        if (tick == 90) {
            build();
        }
        if (tick < 90) {
            return false;
        }
        first.receive();
        second.receive();
        if (tick == 100) {
            mill();
            batteries();
        }
        if (tick == 110) {
            register();
        }
        if (tick == 120) {
            selectFloors();
        }
        if (tick == 125) {
            respawn();
        }
        if (tick == 130) {
            depart();
        }
        if (tick == 185) {
            arrive();
        }
        if (tick == 260) {
            visit.expect(second.actor.blockPosition().getY() == TOP.getY() + 1, "第二位的选层被覆盖");
            visit.expect(!LiftRoute.inUse(visit.level, TOP, FRONT), "吊篮没有释放井道");
            electricShock();
            first.close();
            second.close();
            System.out.println("PARTY lift floors=1,2 single car, exit, power, mill, register and shock checked");
            return visit.report();
        }
        return false;
    }

    /** 主客户端仅加载试验区，两名玩家独立登录 */
    private void build() {
        yard.floor();
        yard.lift(LOWER, FRONT);
        yard.lift(MIDDLE, FRONT);
        yard.lift(TOP, FRONT);
        yard.machine(MILL, StoneMill.ID, Direction.SOUTH);
        yard.machine(DYNAMO, SapphireDynamo.ID, Direction.SOUTH);
        first = new TrialPlayer(visit.level, "MillAda", GameType.SURVIVAL, MILL.south());
        second = new TrialPlayer(visit.level, "MillBo", GameType.SURVIVAL, MILL.south().east());
    }

    /** 两人投不同材料，第二份应留在手里。两人同取一槽时只能拿出一份 */
    private void mill() {
        var unit = (BatchMachine) visit.level.getBlockEntity(MILL);
        var grain = new ItemStack(Items.WHEAT);
        var gravel = new ItemStack(Items.GRAVEL);
        yard.click(first.actor, MILL, grain, false);
        yard.click(second.actor, MILL, gravel, false);
        visit.expect(grain.isEmpty() && gravel.getCount() == 1, "冲突投料扣错背包");
        visit.expect(unit.getItem(BatchMachine.INPUT).is(Items.WHEAT), "后到的玩家覆盖了原材料");
        unit.setItem(BatchMachine.OUTPUT, new ItemStack(Items.SAND, 3));
        yard.click(first.actor, MILL, ItemStack.EMPTY, false);
        yard.click(second.actor, MILL, ItemStack.EMPTY, false);
        int received = first.actor.getInventory().countItem(Items.SAND);
        int other = second.actor.getInventory().countItem(Items.SAND);
        visit.expect(received == 3 && other == 0 && unit.getItem(BatchMachine.OUTPUT).isEmpty(), "产物重复或丢失");
    }

    /** 先后给两节电池充电，两人手中和机内电量之和必须等于初始电量 */
    private void batteries() {
        first.stand(DYNAMO.east());
        second.stand(DYNAMO.west());
        var generator = (PowerUnit) visit.level.getBlockEntity(DYNAMO);
        long produced = generator.buffer().generate(9500);
        var battery = yard.product(CellMaterials.ID);
        yard.click(first.actor, DYNAMO, new ItemStack(battery), false);
        yard.click(second.actor, DYNAMO, new ItemStack(battery), false);
        long full = first.actor.getMainHandItem().getOrDefault(EnergyStorage.ENERGY_COMPONENT, 0L);
        long rest = second.actor.getMainHandItem().getOrDefault(EnergyStorage.ENERGY_COMPONENT, 0L);
        visit.expect(full == 8000 && rest == 1500, "两节电池的电量不正确");
        visit.expect(full + rest + generator.buffer().stored() == produced, "同时充电不守恒");
    }

    /** 共享同一个四位存储器，读数进度只给实际查看者 */
    private void register() {
        first.stand(MEMORY.south());
        second.stand(MEMORY.south().east());
        String bits = "1101";
        for (int index = 0; index < bits.length(); index = index + 1) {
            var state = AltarFixture.state("sapphirelogic:memory_cell");
            state = state.setValue(MemoryBoard.FRONT, Direction.NORTH);
            state = state.setValue(MemoryBoard.OUTPUT, bits.charAt(index) == '1');
            visit.level.setBlockAndUpdate(MEMORY.east(index), state);
            if (index != 0) {
                RegisterLinks.toggle(visit.level, MEMORY.east(index - 1), MEMORY.east(index));
            }
        }
        yard.click(first.actor, MEMORY, ItemStack.EMPTY, false);
        visit.expect(first.achieved("thirteen") && !second.achieved("thirteen"), "寄存器读数进度串号");
        yard.click(second.actor, MEMORY.east(), ItemStack.EMPTY, false);
        visit.expect(second.achieved("thirteen"), "同伴不能独立读出寄存器");
    }

    /** 第一人选中层，第二人选顶层。第二人读档后还应记得自己的选层和进度 */
    private void selectFloors() {
        first.stand(LOWER.above().north());
        second.stand(LOWER.above().north().east());
        yard.click(first.actor, LOWER, ItemStack.EMPTY, true);
        yard.click(second.actor, LOWER, ItemStack.EMPTY, true);
        yard.click(second.actor, LOWER, ItemStack.EMPTY, true);
        var account = second.actor.getUUID();
        second.close();
        second = new TrialPlayer(visit.level, "MillBo", account, GameType.SURVIVAL, LOWER.above().north().east());
        visit.expect(second.achieved("thirteen"), "重新登录后丢失了个人读数进度");
    }

    /** 旧角色的触电冷却不能借给新角色，选层和读数进度则应当随玩家保留 */
    private void respawn() {
        var previous = second.actor;
        visit.expect(WireShock.discharge(visit.level, previous, 2), "重生前未触电");
        second.respawn();
        boolean hit = WireShock.discharge(visit.level, second.actor, 2);
        visit.expect(hit && second.actor.getHealth() == 18, "重生继承了上一条命的触电冷却");
        visit.expect(previous.isRemoved() && second.achieved("thirteen"), "重生后的角色或进度不正确");
    }

    /** 同一游戏刻从另一个楼层呼叫，不能在同一井道里再生成一个吊篮 */
    private void depart() {
        blocked = LiftRoute.exit(visit.level, MIDDLE, FRONT);
        second.stand(blocked);
        yard.click(first.actor, LOWER, ItemStack.EMPTY, false);
        yard.click(second.actor, MIDDLE, ItemStack.EMPTY, false);
        visit.expect(first.actor.isPassenger() && !second.actor.isPassenger(), "两端同时发车");
        AABB shaft = new AABB(LOWER).expandTowards(0, 30, 0).inflate(4);
        visit.expect(visit.level.getEntitiesOfClass(LiftCar.class, shaft).size() == 1, "同井道出现重复吊篮");
    }

    /** 先到的玩家站在出口，乘客应落到旁边可站立的格子 */
    private void arrive() {
        BlockPos feet = first.actor.blockPosition();
        visit.expect(feet.getY() == MIDDLE.getY() + 1 && !first.actor.isPassenger(), "首位玩家没有抵达中层 " + feet);
        visit.expect(!feet.equals(blocked), "升降台把乘客送到了队友身上");
        second.stand(LOWER.above().north());
        yard.click(second.actor, LOWER, ItemStack.EMPTY, false);
        visit.expect(second.actor.isPassenger(), "井道释放后第二人不能出发");
    }

    /** 同一玩家同刻触电只扣一次，另一位玩家不能继承他的冷却 */
    private void electricShock() {
        float firstHealth = first.actor.getHealth();
        float secondHealth = second.actor.getHealth();
        boolean hit = WireShock.discharge(visit.level, first.actor, 2);
        boolean duplicate = WireShock.discharge(visit.level, first.actor, 2);
        boolean independent = WireShock.discharge(visit.level, second.actor, 2);
        visit.expect(hit && !duplicate && independent, "触电冷却没有按实体隔离");
        visit.expect(first.actor.getHealth() == firstHealth - 2, "第一人触电扣血错误");
        visit.expect(second.actor.getHealth() == secondHealth - 2, "第二人触电扣血错误");
    }
}
