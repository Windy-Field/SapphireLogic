package dev.sapphirelogic.resonance.tools.power;

import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import team.reborn.energy.api.EnergyStorage;

/** 正面蓝晶灯反馈运转状态，背面只通电，侧向比较器可以读出储量 */
final class PowerHousing extends AxleBlock {
    /** 轴承和机箱保留原有的放置和拆卸方式 */
    PowerHousing(PowerModule module, BlockBehaviour.Properties properties, Coupling bearing) {
        super(module, properties, bearing);
    }

    /** 蓝晶只接正面状态和竖直控制端，不沿转轴串线 */
    @Override
    public boolean connects(BlockState state, Direction side) {
        return side == state.getValue(FRONT) || side.getAxis().isVertical();
    }

    /** 正面转动指示灯是独立的单比特传感器 */
    @Override
    public boolean outputs(BlockState state, Direction side) {
        return side == state.getValue(FRONT) && state.getValue(STAGE) >= FORWARD;
    }

    /** 比较器从机壳读取电量，不向周围的红石粉直接输出 */
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** 自动化仓库可用十五级强度区分空、部分充电和满电 */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof PowerUnit machine) {
            return machine.buffer().comparator();
        }
        return 0;
    }

    /** 只有能源接口认可的手持物才会被当作电池，普通物品仍可用于搭建 */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isSpectator() && !stack.isEmpty() && level.getBlockEntity(pos) instanceof PowerUnit machine) {
            var context = ContainerItemContext.ofPlayerHand(player, hand);
            EnergyStorage held = context.find(EnergyStorage.ITEM);
            if (held != null) {
                if (!level.isClientSide()) {
                    machine.exchange(player, held);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
