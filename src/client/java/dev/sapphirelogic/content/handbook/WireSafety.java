package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.world.level.block.Blocks;

/** 用同一条通电线路比较护甲、绝缘靴和盖板，演示不扣除读者的生命值 */
final class WireSafety {
    private static final String[] ARMOR = {
            "minecraft:iron_helmet", "minecraft:iron_chestplate",
            "minecraft:iron_leggings", "minecraft:iron_boots"
    };

    /** 先给线路通电，最后两步保留电平并单独改变盖板 */
    static void show(Demo demo) {
        Scene scene = demo.scene;
        scene.view(8.5F, 5.4F, 1.1F);
        scene.floor(-3, 3, -1, 1);
        boolean installed = demo.tick >= 18;
        boolean covered = demo.step == 3 && installed || demo.step == 4 && !installed;
        scene.lever(-3, 0, true);
        for (int x = -2; x <= 2; x = x + 1) {
            scene.wire(x, 0, true, true, x == 0 && covered);
        }
        scene.lamp(3, 0, true);
        if (demo.step == 0) {
            sparks(scene, demo.tick);
            int ticks = WireShock.INTERVAL;
            demo.status(demo.text("每 " + ticks + " 刻  ·  1 点", "1 damage every " + ticks + " ticks"));
        } else if (demo.step == 1) {
            armor(demo);
        } else if (demo.step == 2) {
            scene.item(0, 1.4F, 0, "minecraft:leather_boots", 1.9F);
            demo.status(demo.text("皮革靴  ·  免疫触电", "Leather boots  ·  No shock"));
        } else {
            cover(demo, covered);
        }
        demo.explain(demo.step + 1);
        for (int step = 0; step < 5; step = step + 1) {
            demo.jump(demo.label(step + 1), step);
        }
    }

    /** 与实际触电频率相同，电火花沿接触点向外散开 */
    private static void sparks(Scene scene, int tick) {
        float progress = (tick % WireShock.INTERVAL) / (float) WireShock.INTERVAL;
        for (int index = 0; index < 6; index = index + 1) {
            double angle = index * Math.PI / 3;
            float x = (float) Math.cos(angle) * progress;
            float z = (float) Math.sin(angle) * progress;
            float size = 0.19F * (1 - progress);
            scene.piece(x, progress * 1.6F, z, size, size, size, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    /** 用各版本都有的铁甲示范，铜甲和混穿使用相同加成 */
    private static void armor(Demo demo) {
        int count = Math.min(4, 1 + demo.tick / WireShock.INTERVAL);
        for (int index = 0; index < count; index = index + 1) {
            demo.scene.item(index * 1.25F - 1.875F, 1.7F, 0, ARMOR[index], 1.1F);
        }
        sparks(demo.scene, demo.tick);
        demo.status("+" + count * WireShock.METAL_PERCENT + "%");
    }

    /** 盖板在原方块内出现和消失，上下两格和相邻粉线保持不变 */
    private static void cover(Demo demo, boolean covered) {
        if (demo.step == 3) {
            demo.scene.item(-1.4F, 1.7F, 0, "minecraft:leather");
            demo.scene.item(0, 1.7F, 0, "minecraft:glass_pane");
            demo.scene.item(1.4F, 1.7F, 0, "insulating_cover");
            demo.status(demo.text("皮革 + 玻璃板 → 4 块盖板", "Leather + Glass Pane → 4 covers"));
        } else if (!covered) {
            float height = Math.min(1.6F, (demo.tick - 18) * 0.12F);
            demo.scene.item(0, height, 0, "insulating_cover", 1.3F);
        }
        demo.point(0, 0.28F, 0);
    }
}
