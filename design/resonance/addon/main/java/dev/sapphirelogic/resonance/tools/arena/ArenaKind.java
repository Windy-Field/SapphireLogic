package dev.sapphirelogic.resonance.tools.arena;

import net.minecraft.resources.Identifier;

/** 每种自然场地只接受与图纸配套的守卫，锻场的两种外观共用同一个结构注册名 */
public enum ArenaKind {
    CLOCK("clock_court", "pendulum_colossus"),
    FORGE("induction_forge", "copper_knight");

    private static final int ORIGINAL_FLOOR = 3;
    private static final int FORGE_ROOF = 26;
    private static final int WIRE_LEVEL = 2;
    public final Identifier structure;
    public final Identifier guardian;

    /** 锻场增加地下机房时屋顶和地坪都没移动，从模板顶部往回量，旧存档也能找到同一层 */
    public int floorIndex(int height) {
        if (this == FORGE) {
            return height - 1 - (FORGE_ROOF - WIRE_LEVEL);
        }
        return ORIGINAL_FLOOR;
    }

    /** 按结构和实体的注册名配对，改名或切换语言不影响归属 */
    ArenaKind(String structure, String guardian) {
        this.structure = Identifier.parse("sapphirelogic:ruins/" + structure);
        this.guardian = Identifier.parse("sapphirelogic_resonance:" + guardian);
    }
}
