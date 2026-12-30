package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.resonance.content.creature.ColossusView;
import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.model.Appearance;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.handbook.ScenePainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Pose;

/** 只创建渲染状态，不实例化生物，不调用生成、掉落和交易逻辑 */
final class Specimen implements Scene.Part {
    private final EntityRenderState state;
    private final float x;
    private final float y;
    private final float z;

    /** 使用当前资源包里的生物或吊篮外观 */
    Specimen(Scene scene, String name, EntityRenderState state, float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.state = state;
        state.entityType = BuiltInRegistries.ENTITY_TYPE.getValue(ValleyBlocks.id(name));
        state.lightCoords = ScenePainter.LIGHT;
        scene.add(this);
    }

    /** 用实际的步态和头部朝向接近玩家手里的物品 */
    static void animal(Scene scene, String name, float x, float y, float time, boolean bright) {
        Appearance state = new Appearance();
        state.bright = bright;
        state.harvest = !bright;
        animate(state, time);
        new Specimen(scene, name, state, x, y, 0);
    }

    /** 巨像的抬臂与开甲由手册自己的时钟推进，暂停翻页时动作也停下 */
    static void colossus(Scene scene, Phase phase, float time, float poseTime, int period, int saved, int locks) {
        ColossusView.Pose state = new ColossusView.Pose();
        animate(state, time);
        state.scale = PendulumColossus.SCALE;
        state.beatLength = period;
        state.savedBeat = saved;
        state.brokenLocks = locks;
        state.clock = phase;
        state.poseTime = poseTime;
        state.walkAnimationSpeed = 0;
        new Specimen(scene, "pendulum_colossus", state, -2.1F, 0, 0);
    }

    /** 冲锋只改变演示中的位置，铜甲亮纹和关节沿用实机模型 */
    static void knight(Scene scene, Phase phase, float time, float age, float x, boolean charged) {
        Appearance state = new Appearance();
        animate(state, time);
        state.scale = CopperKnight.SCALE;
        state.clock = phase;
        state.poseTime = age;
        state.bright = charged;
        if (phase != Phase.RUSH && phase != Phase.EVADE) {
            state.walkAnimationSpeed = 0;
        }
        new Specimen(scene, "copper_knight", state, x, 0, 0);
    }

    /** 保留职业衣饰和原版村民动作 */
    static void merchant(Scene scene, String name, float time) {
        VillagerRenderState state = new VillagerRenderState();
        animate(state, time);
        state.walkAnimationSpeed = 0;
        new Specimen(scene, name, state, 0, 0, 0);
    }

    /** 模型的移动和关节转动都按手册的时间推进 */
    private static void animate(LivingEntityRenderState state, float time) {
        state.pose = Pose.STANDING;
        state.ageInTicks = time;
        state.ageScale = 1;
        state.scale = 1;
        state.bodyRot = -38;
        state.yRot = (float) Math.sin(time * 0.08) * 12;
        state.walkAnimationPos = time * 0.35F;
        state.walkAnimationSpeed = 0.35F;
    }

    /** 将模型交给注册时绑定的实体渲染器 */
    @Override
    public void draw(ScenePainter painter) {
        var entities = Minecraft.getInstance().getEntityRenderDispatcher();
        entities.submit(state, painter.camera(), x, y, z, painter.pose(), painter.collector());
    }
}
