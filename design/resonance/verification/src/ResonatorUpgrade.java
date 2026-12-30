package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.ResonatorUnit;
import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.BatchMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 从旧版水工坊试玩包的副本读取真实的炉子、面包和朝向 */
final class ResonatorUpgrade implements TrialPlan {
    private static final BlockPos OLD_KILN = new BlockPos(1696, 67, -1650);
    private final WorksYard yard;

    /** 旧炉子位于甲板中心以东三格，不在新世界创建替身 */
    ResonatorUpgrade(MinecraftServer server, boolean reviewing) {
        if (!reviewing) {
            throw new IllegalArgumentException("请指定旧版水工坊的测试副本");
        }
        yard = new WorksYard(server);
    }

    /** 原地检查旧的成品，再接振荡器试制一片晶片 */
    @Override
    public boolean advance(int tick) {
        if (tick == 50) {
            inspect();
        }
        if (tick == 145) {
            var unit = (ResonatorUnit) yard.level.getBlockEntity(OLD_KILN);
            ItemStack result = unit.getItem(BatchMachine.OUTPUT);
            System.out.println("RESONATOR UPGRADE result=" + result);
            yard.visit.expect(result.is(yard.product(WorkshopMaterials.WAFER)), "读档后不能加工晶片");
            return yard.visit.report();
        }
        return false;
    }

    /** 只调整测试副本中的一格轴，把振荡器放在原来的侧面接口 */
    private void inspect() {
        var unit = (ResonatorUnit) yard.level.getBlockEntity(OLD_KILN);
        var bread = unit.getItem(BatchMachine.OUTPUT);
        System.out.println("RESONATOR UPGRADE front=" + unit.front() + " old=" + bread);
        yard.visit.expect(unit.front() == Direction.SOUTH, "旧机身朝向变化");
        yard.visit.expect(bread.is(Items.BREAD) && bread.getCount() == 2, "旧成品没有完整保留");
        yard.click(OLD_KILN, ItemStack.EMPTY, false);
        yard.visit.expect(unit.getItem(BatchMachine.OUTPUT).isEmpty(), "无法正常领取旧产物");
        var clock = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:amethyst_oscillator"));
        var source = clock.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        yard.level.setBlock(OLD_KILN.west(), source, Block.UPDATE_ALL);
        yard.click(OLD_KILN, new ItemStack(Items.AMETHYST_SHARD), false);
        yard.click(OLD_KILN.west(), ItemStack.EMPTY, true);
    }

    /** 本次只核对方块和库存，无需截图 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
