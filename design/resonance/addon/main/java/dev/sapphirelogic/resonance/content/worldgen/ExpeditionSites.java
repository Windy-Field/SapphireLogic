package dev.sapphirelogic.resonance.content.worldgen;

import dev.sapphirelogic.resonance.tools.worldgen.Foundation;
import dev.sapphirelogic.resonance.tools.worldgen.Landmark;
import dev.sapphirelogic.resonance.tools.worldgen.MillLoftUpgrade;
import dev.sapphirelogic.resonance.tools.worldgen.OutsideBuildings;
import dev.sapphirelogic.resonance.tools.worldgen.StructureNames;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** 在世界加载前注册谐振界的选址、地基和植被避让规则 */
public final class ExpeditionSites implements ModInitializer {
    private static final String NAMESPACE = "sapphirelogic_resonance";

    /** 具体建筑、群系和间距由数据包决定 */
    @Override
    public void onInitialize() {
        StructureNames.register();
        MillLoftUpgrade.register();
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, id("landmark"), Landmark.TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, id("foundation"), Foundation.TYPE);
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, id("outside_buildings"), OutsideBuildings.CODEC);
    }

    /** 使用附加模组自己的命名空间，避免覆盖原版或整合包的同名规则 */
    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, name);
    }
}
