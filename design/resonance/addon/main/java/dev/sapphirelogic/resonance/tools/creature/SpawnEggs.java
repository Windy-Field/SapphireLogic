package dev.sapphirelogic.resonance.tools.creature;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 每个物种随实体注册一枚原版行为的刷怪蛋，不参与生存合成 */
public final class SpawnEggs {
    private static final Map<MobCategory, List<Item>> GROUPS = new EnumMap<>(MobCategory.class);
    private static final List<MobCategory> ORDER = List.of(MobCategory.CREATURE, MobCategory.MISC, MobCategory.MONSTER);

    /** 继承实体的可用条件，并允许发射器像使用原版刷怪蛋一样使用它 */
    static void register(Identifier species, EntityType<?> type) {
        Identifier name = Identifier.fromNamespaceAndPath(species.getNamespace(), species.getPath() + "_spawn_egg");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, name);
        Item.Properties properties = new Item.Properties();
        properties.setId(key);
        properties.spawns(type);
        properties.dispensed(DispenseBehaviorIds.SPAWN_EGG);
        Item egg = Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(properties));
        MobCategory category = type.getCategory();
        if (!GROUPS.containsKey(category)) {
            GROUPS.put(category, new ArrayList<>());
        }
        GROUPS.get(category).add(egg);
    }

    /** 动物、村民和敌对生物依次排列，只由自然与装饰栏调用 */
    public static void append(FabricCreativeModeTabOutput output) {
        for (MobCategory category : ORDER) {
            for (Item egg : GROUPS.getOrDefault(category, List.of())) {
                output.accept(egg);
            }
        }
    }
}
