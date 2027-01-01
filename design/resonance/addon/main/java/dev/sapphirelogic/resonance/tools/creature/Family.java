package dev.sapphirelogic.resonance.tools.creature;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/** 装配一种谷地生物的尺寸、属性和自然生成条件 */
public final class Family {
    private static final String NAMESPACE = "sapphirelogic_resonance";
    private static final List<Identifier> MERCHANTS = new ArrayList<>();
    private final String name;
    private final float width;
    private final float height;
    private final float eyeLevel;

    /** 碰撞箱用方块作单位，鹿角和翅膀不挡住其他生物 */
    public Family(String name, float width, float height, float eyeLevel) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.eyeLevel = eyeLevel;
    }

    /** 注册一种被动生物，群系和权重由数据包决定 */
    public <T extends ValeAnimal> void register(EntityType.EntityFactory<T> factory, double health, double speed) {
        animal(factory, health, speed, 0, Family::allowsGrass);
    }

    /** 动物只在受击后使用攻击力，具体落点由各自的栖息地决定 */
    public <T extends ValeAnimal> void animal(EntityType.EntityFactory<T> factory, double health, double speed,
                                             double damage, SpawnPlacements.SpawnPredicate<T> ground) {
        AttributeSupplier.Builder attributes = Mob.createMobAttributes();
        attributes.add(Attributes.TEMPT_RANGE, 12.0);
        if (damage > 0) {
            attributes.add(Attributes.ATTACK_DAMAGE, damage);
        }
        EntityType<T> type = create(factory, MobCategory.CREATURE, attributes, health, speed);
        placement(type, ground);
    }

    /** 居民由回声谷安置，各自在店铺附近活动，不占野外动物名额 */
    public <T extends Villager> void villager(EntityType.EntityFactory<T> factory) {
        create(factory, MobCategory.MISC, Villager.createAttributes(), 20, 0.5);
        MERCHANTS.add(Identifier.fromNamespaceAndPath(NAMESPACE, name));
    }

    /** 客户端只读村民类型清单，注册新行当时不需要再改渲染器 */
    public static List<Identifier> merchants() {
        return List.copyOf(MERCHANTS);
    }

    /** 敌对生物使用怪物上限和各自的光照规则，返回已登记的种类供机关召唤 */
    public <T extends Monster> EntityType<T> monster(EntityType.EntityFactory<T> factory, double health, double speed,
                                                    double damage, SpawnPlacements.SpawnPredicate<T> ground) {
        AttributeSupplier.Builder attributes = Monster.createMonsterAttributes();
        attributes.add(Attributes.ATTACK_DAMAGE, damage);
        EntityType<T> type = create(factory, MobCategory.MONSTER, attributes, health, speed);
        placement(type, ground);
        return type;
    }

    /** 与原版地表怪物共用黑暗检查，只在露天荒野出现，不在人工地板和高空站上生成 */
    public static <T extends Monster> boolean exposed(EntityType<T> type, ServerLevelAccessor level,
                                                      EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.canSeeSky(pos) || level.getBrightness(LightLayer.BLOCK, pos) > 0) {
            return false;
        }
        var ground = level.getBlockState(pos.below());
        if (!ground.is(Blocks.STONE) && !ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.TUFF)) {
            return false;
        }
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    /** 遗迹守卫只随建筑出现，不参与普通刷怪，保留独立的击败奖励 */
    public <T extends Mob> void guardian(EntityType.EntityFactory<T> factory, double health, double scale) {
        AttributeSupplier.Builder attributes = Mob.createMobAttributes();
        // 原版体型属性同时缩放模型、眼高和碰撞箱
        attributes.add(Attributes.SCALE, scale);
        attributes.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
        attributes.add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
        create(factory, MobCategory.MISC, attributes, health, 0, true);
    }

    /** 普通物种沿用原来的掉落规则 */
    private <T extends Mob> EntityType<T> create(EntityType.EntityFactory<T> factory, MobCategory category,
                                                AttributeSupplier.Builder attributes, double health, double speed) {
        return create(factory, category, attributes, health, speed, category == MobCategory.MONSTER);
    }

    /** 同一套注册流程给生物设置体型、视线高度和基础属性 */
    private <T extends Mob> EntityType<T> create(EntityType.EntityFactory<T> factory, MobCategory category,
                                                AttributeSupplier.Builder attributes, double health, double speed,
                                                boolean drops) {
        Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, name);
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        EntityType.Builder<T> builder = EntityType.Builder.of(factory, category);
        builder.sized(width, height);
        builder.eyeHeight(eyeLevel);
        builder.clientTrackingRange(10);
        builder.updateInterval(2);
        boolean manual = ArenaKind.allowsManual(id);
        if (!manual) {
            builder.noSummon();
        }
        if (!drops) {
            builder.noLootTable();
        }
        EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));

        attributes.add(Attributes.MAX_HEALTH, health);
        attributes.add(Attributes.MOVEMENT_SPEED, speed);
        attributes.add(Attributes.STEP_HEIGHT, 1.0);
        FabricDefaultAttributeRegistry.register(type, attributes);
        if (manual) {
            SpawnEggs.register(id, type);
        }
        return type;
    }

    /** 地面落点先通过原版空间检查，再交给物种判断 */
    private <T extends Mob> void placement(EntityType<T> type, SpawnPlacements.SpawnPredicate<T> ground) {
        SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground);
    }

    /** 野外只从地表草地起步，避免在屋顶或岩洞里成群出现 */
    private static boolean allowsGrass(EntityType<?> type, ServerLevelAccessor level,
                                       EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        boolean bright = EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8;
        return bright && level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON);
    }
}
