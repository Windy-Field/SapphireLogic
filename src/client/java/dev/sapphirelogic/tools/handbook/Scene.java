package dev.sapphirelogic.tools.handbook;

import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 仅保存这帧要画的模型。坐标按方块中心计，Y 是方块底面高度 */
public final class Scene {
    // 两盏灯从对角上方照向展示台，让顶面、正面和侧面依次保留约 100%、80% 和 60% 的亮度
    static final Vector3f FRONT_LIGHT = new Vector3f(1.0F / 3, 2.0F / 3, 2.0F / 3);
    static final Vector3f BACK_LIGHT = new Vector3f(-1.0F / 3, 2.0F / 3, -2.0F / 3);
    private static final Map<String, Block> BLOCKS = new HashMap<>();
    final List<Part> parts = new ArrayList<>();
    float span = 7;
    float rise = 3.6F;
    float focus = 0.25F;
    float yaw = -24;
    float pitch = 29;

    /** 以方块为单位指定镜头的宽高和中心高度 */
    public void view(float width, float height, float center) {
        span = width;
        rise = height;
        focus = center;
    }

    /** 横向旋转和俯视角由场景决定，玩家拖动时在此基础上旋转 */
    public void angle(float turn, float elevation) {
        yaw = turn;
        pitch = elevation;
    }

    /** 放置一块与世界中相同的模型 */
    public void block(float x, float y, float z, Block block) {
        block(x, y, z, block.defaultBlockState());
    }

    /** 用注册名选择模组方块 */
    public void block(float x, float y, float z, String name) {
        block(x, y, z, state(name));
    }

    /** 传入完整的方块状态，保留朝向、亮灭和接线外观 */
    public void block(float x, float y, float z, BlockState state) {
        piece(x, y, z, 1, 1, 1, state);
    }

    /** 在预览中用真实方块模型表示细线、刻度和机件 */
    public void piece(float x, float y, float z, float width, float height, float depth, BlockState state) {
        parts.add(new Cube(x, y, z, width, height, depth, state));
    }

    /** 在讲解位置显示真实物品，不向世界生成掉落物 */
    public void item(float x, float y, float z, String name) {
        item(x, y, z, name, 1);
    }

    /** 缩放只影响本帧的显示 */
    public void item(float x, float y, float z, String name, float size) {
        parts.add(new ModelItem(x, y, z, size, GuideBook.item(name)));
    }

    /** 让附加册提交自己拥有的移动部件和生物模型 */
    public void add(Part part) {
        parts.add(part);
    }

    /** 铺一层带铜角的石质展示台 */
    public void floor(int left, int right, int back, int front) {
        for (int x = left; x <= right; x = x + 1) {
            for (int z = back; z <= front; z = z + 1) {
                Block tile = Blocks.SMOOTH_STONE;
                if ((x == left || x == right) && (z == back || z == front)) {
                    tile = state("minecraft:cut_copper").getBlock();
                }
                piece(x, -0.42F, z, 1, 0.42F, 1, tile.defaultBlockState());
            }
        }
    }

    /** 直线铺粉时，指定沿东西或南北走线 */
    public void wire(float x, float z, boolean powered, boolean alongX) {
        wire(x, z, powered, alongX, false);
    }

    /** 画出装在同一格里的绝缘盖板，保留粉线方向和供电状态 */
    public void wire(float x, float z, boolean powered, boolean alongX, boolean covered) {
        BlockState dust = state("sapphire_dust").setValue(SapphireWireBlock.POWERED, powered);
        dust = dust.setValue(SapphireWireBlock.COVERED, covered);
        if (alongX) {
            dust = dust.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE);
            dust = dust.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
        } else {
            dust = dust.setValue(RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
            dust = dust.setValue(RedstoneWireBlock.SOUTH, RedstoneSide.SIDE);
        }
        block(x, 0, z, dust);
    }

    /** 拉杆平放在支撑面上，朝向会随通电状态改变 */
    public void lever(float x, float z, boolean powered) {
        BlockState lever = state("sapphire_lever");
        lever = lever.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        lever = lever.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        block(x, 0, z, lever.setValue(BlockStateProperties.POWERED, powered));
    }

    /** 指示灯的余亮由教学页的时钟决定 */
    public void lamp(float x, float z, boolean on) {
        block(x, 0, z, state("sapphire_lamp").setValue(BlockStateProperties.LIT, on));
    }

    /** 在预览副本中改变机型专用的开关，不调用放置和邻居更新逻辑 */
    public static BlockState flag(BlockState state, String key, boolean value) {
        var property = state.getBlock().getStateDefinition().getProperty(key);
        if (!(property instanceof BooleanProperty flag)) {
            throw new IllegalArgumentException("手册方块缺少开关 " + state + " " + key);
        }
        return state.setValue(flag, value);
    }

    /** 只缓存方块本身，具体的亮灭和朝向每次独立设置 */
    public static BlockState state(String name) {
        Block block = BLOCKS.get(name);
        if (block == null) {
            var item = GuideBook.item(name).getItem();
            if (!(item instanceof BlockItem blockItem)) {
                throw new IllegalArgumentException("演示需要方块物品 " + name);
            }
            block = blockItem.getBlock();
            BLOCKS.put(name, block);
        }
        return block.defaultBlockState();
    }

    /** 模型自己选择绘制方法，页面无需接触不同版本的顶点接口 */
    public interface Part {
        /** 在当前小场景的坐标系中绘制一次 */
        void draw(ScenePainter painter);
    }

    /** 一块可缩放的方块模型 */
    static final class Cube implements Part {
        final float x;
        final float y;
        final float z;
        final float width;
        final float height;
        final float depth;
        final BlockState state;

        /** 用中心、三边长度和方块状态描述画面里的一块模型 */
        Cube(float x, float y, float z, float width, float height, float depth, BlockState state) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.state = state;
        }

        /** 将方块状态交给当前游戏版本 */
        @Override
        public void draw(ScenePainter painter) {
            painter.block(this);
        }
    }

    /** 一件悬浮的配方原料或成品 */
    static final class ModelItem implements Part {
        final float x;
        final float y;
        final float z;
        final float size;
        final ItemStack stack;

        /** 把示例物品固定在场景的指定位置，显示大小与背包中的数量无关 */
        ModelItem(float x, float y, float z, float size, ItemStack stack) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.stack = stack;
        }

        /** 使用原版物品模型及其材质 */
        @Override
        public void draw(ScenePainter painter) {
            painter.item(this);
        }
    }
}
