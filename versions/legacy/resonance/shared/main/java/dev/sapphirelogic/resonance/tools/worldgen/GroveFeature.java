package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.List;

/** 旧版用小型模板放置花树、风孔和浅滩上的晶体，避免在建筑或区块边界强行写入 */
public final class GroveFeature extends Feature<GroveFeature.Trees> {
    private static final ResourceLocation PRESERVE = ResourceLocation.parse("sapphirelogic:vale/preserve");

    /** 模板按原清单等概率挑选 */
    public GroveFeature() {
        super(Trees.CODEC);
    }

    /** 旋转后以原点对准树冠中心，先核对整个占地是否能写入 */
    @Override
    public boolean place(FeaturePlaceContext<Trees> context) {
        var level = context.level();
        var random = context.random();
        List<ResourceLocation> names = context.config().templates;
        ResourceLocation name = names.get(random.nextInt(names.size()));
        var model = level.getLevel().getStructureManager().get(name);
        if (model.isEmpty()) {
            return false;
        }
        var tree = model.get();
        Rotation turn = Rotation.getRandom(random);
        var size = tree.getSize();
        BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        BlockPos corner = context.origin().subtract(pivot);
        var settings = new StructurePlaceSettings().setRotationPivot(pivot).setRotation(turn);
        var space = tree.getBoundingBox(settings, corner);
        if (!level.ensureCanWrite(new BlockPos(space.minX(), space.minY(), space.minZ()))) {
            return false;
        }
        if (!level.ensureCanWrite(new BlockPos(space.maxX(), space.maxY(), space.maxZ()))) {
            return false;
        }
        var registry = level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST);
        var protections = registry.get(PRESERVE);
        if (protections != null) {
            for (var processor : protections.list()) {
                settings.addProcessor(processor);
            }
        }
        return tree.placeInWorld(level, corner, corner, settings, random, 2);
    }

    /** 每一类小型地标的候选模板 */
    public static final class Trees implements FeatureConfiguration {
        private static final Codec<Trees> CODEC = ResourceLocation.CODEC.listOf().fieldOf("templates")
                .xmap(Trees::new, Trees::names).codec();
        private final List<ResourceLocation> templates;

        /** 空清单无法抽签，数据包加载时直接给出原因 */
        private Trees(List<ResourceLocation> templates) {
            if (templates.isEmpty()) {
                throw new IllegalArgumentException("树木清单至少要有一个模板");
            }
            this.templates = List.copyOf(templates);
        }

        /** 给存档编码器读取原始清单 */
        private List<ResourceLocation> names() {
            return templates;
        }
    }
}
