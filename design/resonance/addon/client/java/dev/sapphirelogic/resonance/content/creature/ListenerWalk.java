package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.model.Keyframes;

/** 每只机器单独保留六个世界落脚点，机身转动时支撑脚仍留在原地 */
final class ListenerWalk {
    private static final float STEP_TICKS = 4.5F;
    private static final float STEP_HEIGHT = 2.35F;
    private static final double MIN_SHIFT = 0.15;
    private static final double MAX_LEAD = 1.12;
    private static final double TELEPORT = 4;
    private final Foot[] feet = new Foot[ListenerLeg.COUNT];
    private float previous = -100;
    private float began = -100;
    private int group;

    /** 只在第一次看见这只机器时分配踏步记录 */
    ListenerWalk() {
        for (int index = 0; index < feet.length; index = index + 1) {
            feet[index] = new Foot();
        }
    }

    /** 把世界里的落脚点转回模型空间，交给各条腿求出关节角度 */
    void follow(ListenerView.Pose pose) {
        double yaw = Math.toRadians(pose.bodyRot);
        double cosine = Math.cos(yaw);
        double sine = Math.sin(yaw);
        double unit = pose.scale / 16;
        float now = pose.ageInTicks;
        float elapsed = now - previous;
        boolean reset = elapsed < 0 || elapsed > STEP_TICKS * 2;
        for (int index = 0; index < feet.length; index = index + 1) {
            double across = ListenerLeg.restX(index) * unit;
            double along = ListenerLeg.restZ(index) * unit;
            double east = pose.x + across * cosine + along * sine;
            double south = pose.z + across * sine - along * cosine;
            Foot foot = feet[index];
            foot.aim(east, south, elapsed);
            if (foot.distance() > TELEPORT) {
                reset = true;
            }
        }
        if (reset) {
            for (Foot foot : feet) {
                foot.plant();
            }
            began = now - STEP_TICKS;
        }
        if (now - began >= STEP_TICKS) {
            nextStep(now);
        }
        float part = Keyframes.ease(now - began, 0, STEP_TICKS);
        float lift = STEP_HEIGHT * 4 * part * (1 - part);
        for (int index = 0; index < feet.length; index = index + 1) {
            Foot foot = feet[index];
            pose.lift[index] = 0;
            if (index % 2 == group) {
                foot.move(part);
                pose.lift[index] = lift;
            }
            double east = foot.east - pose.x;
            double south = foot.south - pose.z;
            pose.across[index] = (east * cosine + south * sine) / unit;
            pose.along[index] = (east * sine - south * cosine) / unit;
        }
        previous = now;
    }

    /** 一组三脚全部落地后，另一组才可离地。停车时只做一次短距离归位 */
    private void nextStep(float now) {
        for (int index = group; index < feet.length; index = index + 2) {
            feet[index].move(1);
        }
        int next = 1 - group;
        if (!needsStep(next)) {
            if (!needsStep(group)) {
                return;
            }
            next = group;
        }
        group = next;
        began = now;
        for (int index = group; index < feet.length; index = index + 2) {
            feet[index].begin();
        }
    }

    /** 同组任意一足接近伸展边界时整组迈步 */
    private boolean needsStep(int next) {
        for (int index = next; index < feet.length; index = index + 2) {
            if (feet[index].distance() > MIN_SHIFT) {
                return true;
            }
        }
        return false;
    }

    /** 单足同时记下当前承重点、机身下的理想位置和这一步的目标 */
    private static final class Foot {
        private double east;
        private double south;
        private double idealX;
        private double idealZ;
        private double leadX;
        private double leadZ;
        private double startX;
        private double startZ;
        private double endX;
        private double endZ;

        /** 根据前进和原地转向的实际位移估计下一步，避免一次迈得太远 */
        void aim(double nextX, double nextZ, float elapsed) {
            if (elapsed > 0) {
                double advance = STEP_TICKS / elapsed;
                leadX = (nextX - idealX) * advance;
                leadZ = (nextZ - idealZ) * advance;
                double length = Math.hypot(leadX, leadZ);
                if (length > MAX_LEAD) {
                    leadX = leadX * MAX_LEAD / length;
                    leadZ = leadZ * MAX_LEAD / length;
                }
            }
            idealX = nextX;
            idealZ = nextZ;
        }

        /** 新加载或远距离传送后直接站稳，不让连杆跨过整座站台 */
        void plant() {
            east = idealX;
            south = idealZ;
            leadX = 0;
            leadZ = 0;
            begin();
        }

        /** 只在抬足时选择落点，踏出后不随镜头刷新率反复改变目标 */
        void begin() {
            startX = east;
            startZ = south;
            endX = idealX + leadX;
            endZ = idealZ + leadZ;
        }

        /** 踏步进度已按游戏刻平滑，水平位移和抬足共用同一节奏 */
        void move(float part) {
            east = startX + (endX - startX) * part;
            south = startZ + (endZ - startZ) * part;
        }

        /** 计算脚掌离开自然站姿位置的世界距离 */
        double distance() {
            return Math.hypot(east - idealX, south - idealZ);
        }
    }
}
