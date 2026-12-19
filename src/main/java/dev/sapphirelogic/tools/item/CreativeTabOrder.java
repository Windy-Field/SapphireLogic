package dev.sapphirelogic.tools.item;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** 普通物品和方块物品共用一张创造栏清单，每个用到的栏只注册一次事件 */
public final class CreativeTabOrder {
    private final Map<ItemTab, TabContents> tabs = new EnumMap<>(ItemTab.class);

    /** 每个栏目引用同一个已注册物品，各自记录前后位置 */
    public void add(ItemDefinition definition, Item item) {
        for (TabPosition position : definition.getTabPositions()) {
            ItemTab tab = position.getTab();
            if (!tabs.containsKey(tab)) {
                tabs.put(tab, new TabContents());
            }
            TabContents contents = tabs.get(tab);
            contents.items.put(item, position);
        }
    }

    /** 物品和方块都注册完成后，告诉 Fabric 每个栏需要插入哪些物品 */
    public void register() {
        for (ItemTab tab : tabs.keySet()) {
            Identifier id = Identifier.withDefaultNamespace(tab.path);
            ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id);
            Event<CreativeModeTabEvents.ModifyOutput> event = CreativeModeTabEvents.modifyOutputEvent(key);
            event.register(tabs.get(tab));
        }
    }

    /** 保存一个创造栏的登记顺序，每次刷新时重新计算前后位置 */
    private static final class TabContents implements CreativeModeTabEvents.ModifyOutput {
        private final Map<Item, TabPosition> items = new LinkedHashMap<>();

        /** 参照物也在本模组的清单中时，等它先入栏再插入当前物品 */
        @Override
        public void modifyOutput(FabricCreativeModeTabOutput output) {
            Map<Item, TabPosition> pending = new LinkedHashMap<>(items);
            Map<Item, Item> lastAfter = new HashMap<>();
            while (!pending.isEmpty()) {
                int remaining = pending.size();
                // 用副本遍历，放好一件就可以从待处理清单移除一件
                for (Item item : new ArrayList<>(pending.keySet())) {
                    TabPosition position = pending.get(item);
                    Item anchor = findAnchor(position);
                    if (pending.containsKey(anchor)) {
                        continue;
                    }
                    insert(output, item, position, anchor, lastAfter);
                    pending.remove(item);
                }
                if (remaining == pending.size()) {
                    throw new IllegalArgumentException("创造栏中的物品互相引用，无法排序：" + pending.keySet());
                }
            }
        }

        /** 参照物所属的模组未安装时，仍然让当前物品出现在栏末尾 */
        private Item findAnchor(TabPosition position) {
            String name = position.getAnchor();
            if (name == null) {
                return null;
            }
            Identifier id = Identifier.parse(name);
            return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        }

        /** 多件物品都排在同一参照物后面时，接在上一件后面，避免顺序倒转 */
        private void insert(FabricCreativeModeTabOutput output, Item item, TabPosition position,
                            Item anchor, Map<Item, Item> lastAfter) {
            if (anchor == null) {
                output.accept(item);
            } else if (position.isBeforeAnchor()) {
                output.insertBefore(anchor, item);
            } else {
                Item previous = lastAfter.getOrDefault(anchor, anchor);
                output.insertAfter(previous, item);
                lastAfter.put(anchor, item);
            }
        }
    }
}
