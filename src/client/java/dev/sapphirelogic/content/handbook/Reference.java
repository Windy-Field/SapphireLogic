package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.tools.handbook.Demo;
import dev.sapphirelogic.tools.handbook.Scene;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 用原版实物讲解替代配方、查看器和读数方式 */
final class Reference {
    private static final String[] PRODUCTS = {"minecraft:piston", "sapphire_lamp", "minecraft:repeater", "minecraft:potion"};

    /** 不能替代的中继器使用原版红石火把 */
    static void materials(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        String input = "sapphire_dust";
        var station = Blocks.CRAFTING_TABLE;
        if (demo.step == 2) {
            input = "minecraft:redstone_torch";
        } else if (demo.step == 3) {
            station = Blocks.BREWING_STAND;
        }
        scene.item(-2, 0.7F, 0, input);
        scene.block(0, 0, 0, station);
        scene.item(2, 0.75F + demo.drop(), 0, PRODUCTS[demo.step], 1.16F);
        demo.explain(demo.step + 1);
        demo.point(-2, 1, 0);
        demo.status(demo.label(demo.step + 1));
        for (int i = 0; i < PRODUCTS.length; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 物品先从背包移向材料槽，只有最后一步才演示成品 */
    static void transfer(Demo demo) {
        Scene scene = demo.scene;
        scene.floor(-2, 2, 0, 0);
        scene.block(-2, 0, 0, Blocks.BARREL);
        scene.block(0, 0, 0, "assembly_bench");
        if (demo.step < 3) {
            float x = -2;
            if (demo.step == 2) {
                x = -2 + 2 * Math.min(1, demo.age / 20);
            }
            scene.item(x, 1.47F, 0, "sapphire_contact", 0.7F);
        } else {
            scene.block(2, demo.drop(), 0, "memory_cell");
            demo.point(2, 0.33F, 0);
        }
        demo.explain(demo.step + 1);
        demo.status(demo.text("触点 ", "Contacts ") + Math.min(4, 3 + demo.step) + " / 4");
        for (int i = 0; i < 4; i = i + 1) {
            demo.jump(demo.label(i + 1), i);
        }
    }

    /** 展示已经保存的输出，数据端的粉保持断电 */
    static void reading(Demo demo) {
        Scene scene = demo.scene;
        scene.view(5, 4.2F, 0.4F);
        scene.floor(-1, 1, -1, 1);
        scene.wire(0, 1, false, false);
        scene.lamp(0, -1, true);
        var cell = Scene.state("memory_cell").setValue(BlockStateProperties.POWERED, true);
        scene.block(0, 0, 0, Scene.flag(cell, "clocked", true));
        demo.point(0, 0.45F, 0);
        demo.status("D = 0      CLK = 1      Q = 1");
        demo.explain(demo.step + 1);
        demo.jump("Jade", 0);
        demo.jump(demo.text("空手查看", "Empty hand"), 1);
        demo.jump(demo.text("显示设置", "Settings"), 2);
    }
}
