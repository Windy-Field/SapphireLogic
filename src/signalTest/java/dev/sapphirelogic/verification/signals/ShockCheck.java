package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 用真实生物从接触到断电逐刻检查伤害，不直接调用电击方法 */
final class ShockCheck {
    private static final int POWER_AT = 8;
    private static final int STOP_AT = 63;
    private static final int EXPECTED_INTERVAL = 10;
    private static final int EXPECTED_HITS = 6;
    private static final int END = 88;
    private static final int NEW_CONTACT_LIMIT = 3;
    private final ServerLevel level;
    private final List<Line> lines = new ArrayList<>();
    private int age;

    /** 与原有时钟、读带机和存储测试用的线路分开 */
    ShockCheck(ServerLevel level) {
        this.level = level;
    }

    /** 同时比较裸线、防护、金属加伤、断电和跳过导线 */
    boolean finished() {
        if (age > END) {
            return true;
        }
        if (age == 0) {
            lines.add(new Line("bare", -24, 1, 0, false));
            lines.add(new Line("helmet", -18, 1.08F, 1, false));
            lines.add(new Line("iron", -12, 1.32F, 4, false));
            lines.add(new Line("leather", -6, 0, 3, false));
            lines.add(new Line("golem", 0, 1.32F, 0, true));
            lines.add(new Line("cover", 6, 0, 0, false));
            lines.add(new Line("air", 12, 0, 0, false));
            lines.add(new Line("fatal", 18, 1, 0, false));
            lines.add(new Line("respawn", 24, 1, 0, false));
        }
        for (Line line : lines) {
            line.inspect();
        }
        age = age + 1;
        return false;
    }

    /** 同一只生物的伤害间隔由生命值实际变化的时刻计算 */
    private final class Line {
        private final String name;
        private final Circuit board;
        private Mob mob;
        private Mob original;
        private final Vec3 contact;
        private final float damage;
        private float health;
        private int hits;
        private int previous;

        /** 三格相连的粉线为宽体生物提供跨格接触的条件 */
        Line(String name, int x, float damage, int iron, boolean golem) {
            this.name = name;
            this.damage = damage;
            BlockPos center = new BlockPos(x, 108, 8);
            board = new Circuit(level, center, Direction.NORTH);
            board.control("sapphire_lever", -2, 0);
            for (int step = -1; step <= 1; step = step + 1) {
                board.wire(step, 0);
            }
            if (name.equals("cover")) {
                var state = level.getBlockState(center).setValue(SapphireWireBlock.COVERED, true);
                var turned = state.rotate(Rotation.CLOCKWISE_90).mirror(Mirror.LEFT_RIGHT);
                if (!turned.getValue(SapphireWireBlock.COVERED)) {
                    throw new IllegalStateException("旋转或镜像丢失盖板");
                }
                level.setBlock(center, state, Block.UPDATE_CLIENTS);
            }
            mob = GameBridge.subject(level, golem);
            // 旧版关闭 AI 后还会跳过移动碰撞。保留正常接触判定，只把自主行走速度设为零
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            double y = center.getY();
            if (name.equals("cover")) {
                y = y + 0.125;
            }
            if (name.equals("air")) {
                mob.setNoGravity(true);
                y = y + 0.6;
            }
            contact = new Vec3(center.getX() + 0.5, y, center.getZ() + 0.5);
            mob.setPos(contact.x, contact.y, contact.z);
            if (name.equals("fatal")) {
                mob.setHealth(1);
            }
            health = mob.getHealth();
            equip(iron);
            if (name.equals("iron")) {
                GameBridge.resist(mob);
            }
            if (!level.addFreshEntity(mob)) {
                throw new IllegalStateException("测试生物生成失败 " + name);
            }
        }

        /** 保留前三件铁甲，仅在脚部改用皮革靴 */
        private void equip(int iron) {
            if (iron >= 1) {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            }
            if (iron >= 3) {
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            }
            if (iron == 4) {
                mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            }
            if (name.equals("leather")) {
                mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            }
        }

        /** 检查每次伤害，并确认盖板下方仍有电平 */
        void inspect() {
            if (age == POWER_AT || age == STOP_AT) {
                GameBridge.pull(level, board.at(-2, 0));
            }
            if (age == POWER_AT + 3) {
                var state = level.getBlockState(board.at(0, 0));
                if (!state.getValue(SapphireWireBlock.POWERED)) {
                    throw new IllegalStateException("通电失败 " + name);
                }
                checkHeight(state);
            }
            float current = mob.getHealth();
            if (current != health) {
                if (mob.position().subtract(contact).horizontalDistance() > 0.05) {
                    throw new IllegalStateException("触电引起击退 " + name + " " + mob.position());
                }
                checkHit(health - current);
                health = current;
            }
            if (name.equals("respawn") && hits == 1 && original == null) {
                replaceSubject();
            }
            if (age == END) {
                int expected = EXPECTED_HITS;
                if (original != null) {
                    expected = expected + 1;
                }
                if (damage == 0) {
                    expected = 0;
                } else if (name.equals("fatal")) {
                    expected = 1;
                }
                if (hits != expected) {
                    throw new IllegalStateException("触电次数 " + name + " 预期 " + expected + " 实际 " + hits
                            + " 生物位置 " + mob.position() + " 生物年龄 " + mob.tickCount);
                }
                System.out.println("SHOCK CHECK " + name + " hits=" + hits + " damage=" + damage);
                mob.discard();
                board.clear();
            }
        }

        /** 模拟重生时沿用旧编号。保留旧对象到试验结束，排除垃圾回收碰巧清空冷却的影响 */
        private void replaceSubject() {
            original = mob;
            original.discard();
            mob = GameBridge.subject(level, false);
            mob.setId(original.getId());
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            mob.setPos(contact.x, contact.y, contact.z);
            health = mob.getHealth();
            if (!level.addFreshEntity(mob)) {
                throw new IllegalStateException("不能在旧位置加入同编号的新生物");
            }
        }

        /** 裸线允许穿过，盖板承担八分之一格高的碰撞，通电不改变高度 */
        private void checkHeight(BlockState state) {
            var shape = state.getCollisionShape(level, board.at(0, 0));
            if (name.equals("cover")) {
                if (shape.isEmpty() || shape.max(Direction.Axis.Y) != 0.125) {
                    throw new IllegalStateException("绝缘盖板高度错误 " + shape);
                }
            } else if (!shape.isEmpty()) {
                throw new IllegalStateException("裸线不应有碰撞 " + shape);
            }
        }

        /** 用实测的扣血时刻检查十刻间隔，允许生命值有少量浮点舍入误差 */
        private void checkHit(float lost) {
            if (age < POWER_AT || age >= STOP_AT || Math.abs(lost - damage) > 0.0001F) {
                throw new IllegalStateException("触电伤害错误 " + name + " tick=" + age + " lost=" + lost);
            }
            if (original != null && hits == 1) {
                if (age - previous > NEW_CONTACT_LIMIT) {
                    throw new IllegalStateException("同编号的新角色继承了旧触电冷却");
                }
            } else if (hits > 0 && age - previous != EXPECTED_INTERVAL) {
                throw new IllegalStateException("触电间隔错误 " + name + " " + (age - previous));
            }
            previous = age;
            hits = hits + 1;
        }
    }
}
