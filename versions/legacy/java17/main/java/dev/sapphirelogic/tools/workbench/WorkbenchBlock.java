package dev.sapphirelogic.tools.workbench;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 共享工作台方块，每位玩家打开独立的菜单，方块本身不保存原料 */
public final class WorkbenchBlock extends Block implements MenuType.MenuSupplier<WorkbenchMenu> {
    public final MenuType<WorkbenchMenu> menuType;
    final List<WorkbenchPlan> plans;
    final int initial;

    /** 为不同的工作台分配各自的菜单类型，客户端按同一个 ID 选择界面 */
    WorkbenchBlock(BlockBehaviour.Properties properties, ResourceLocation id,
                   List<WorkbenchPlan> plans, int initial) {
        super(properties);
        this.plans = plans;
        this.initial = initial;
        menuType = new MenuType<>(this, FeatureFlags.VANILLA_SET);
        Registry.register(BuiltInRegistries.MENU, id, menuType);
    }

    /** 只由服务端打开窗口，避免客户端重复创建 */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(getMenuProvider(state, level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** 保存工作台位置，以便服务端检查玩家距离和工作台是否还在 */
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        return new SimpleMenuProvider(new OpenMenu(access), getName());
    }

    /** 客户端收到打开窗口的消息后，创建相同的槽位布局 */
    @Override
    public WorkbenchMenu create(int id, Inventory inventory) {
        return new WorkbenchMenu(this, id, inventory, ContainerLevelAccess.NULL);
    }

    /** 每次打开菜单使用独立的位置，避免多个装配台互相影响 */
    private final class OpenMenu implements MenuConstructor {
        private final ContainerLevelAccess access;

        /** 记录本次右键点击的位置 */
        private OpenMenu(ContainerLevelAccess access) {
            this.access = access;
        }

        /** 创建有位置校验的服务端菜单 */
        @Override
        public WorkbenchMenu createMenu(int id, Inventory inventory, Player player) {
            return new WorkbenchMenu(WorkbenchBlock.this, id, inventory, access);
        }
    }
}
