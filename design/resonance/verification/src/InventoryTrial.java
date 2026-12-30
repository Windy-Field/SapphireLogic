package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.item.CreativeCategory;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 在原版创造界面切换三栏，检查两种安装包的全部物品去向 */
final class InventoryTrial implements TrialPlan {
    private static final CreativeCategory[] TABS = CreativeCategory.values();
    // 创造栏每行九格，第二行先放读带机和纸带，余下七格刚好并排放完所有门
    private static final List<String> CIRCUITS = List.of(
            "sapphire_dust", "insulating_cover", "sapphire_block", "sapphire_torch", "sapphire_lever",
            "sapphire_button", "sapphire_lamp", "amethyst_oscillator", "sapphire_delay",
            "tape_reader", "punched_tape", "not_gate", "and_gate", "nand_gate", "or_gate", "nor_gate",
            "xor_gate", "xnor_gate", "memory_cell", "signal_post", "signal_bridge", "sapphire_codec",
            "copper_wire", "sapphire_contact");
    private static final List<String> MACHINES = List.of("handbook", "assembly_bench");
    private static final List<String> MINERALS = List.of("sapphire_ore", "deepslate_sapphire_ore", "sapphire");
    private static final List<String> WORKSHOP = List.of(
            "drive_shaft", "water_wheel", "mill_wheel", "stone_mill", "resonance_kiln",
            "sluice_gate", "resonance_lift", "sapphire_dynamo", "sapphire_cell", "sapphire_motor");
    private static final List<String> NATURE = List.of(
            "amethyst_grit", "resonant_sapphire", "resonant_lens", "dusk_bell", "amber_reed",
            "windplume", "flour", "core_fragment", "resonance_core");
    private static final int OPEN = 80;
    private static final int INTERVAL = 55;
    private final Set<String> names = new HashSet<>();
    private FabricCreativeModeInventoryScreen screen;
    private volatile int selected;
    private int eggs;

    /** 测试只在临时世界进行，统一视角以便比较两版物品栏 */
    InventoryTrial(MinecraftServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "tp @s 0 130 0 135 -10");
    }

    /** 到达预定拍摄时间后确认客户端已经核对每个栏目 */
    @Override
    public boolean advance(int tick) {
        if (tick < OPEN + INTERVAL * TABS.length + 10) {
            return false;
        }
        if (selected != TABS.length) {
            throw new IllegalStateException("创造栏没有完整打开");
        }
        System.out.println("VALLEY FINISHED failures=0");
        return true;
    }

    /** 等翻页动画结束再截图，游戏中的鼠标悬停位置避开物品 */
    @Override
    public int photo(int tick, int previous) {
        Minecraft game = Minecraft.getInstance();
        if (tick < OPEN) {
            return 0;
        }
        if (screen == null) {
            var enabled = game.player.connection.enabledFeatures();
            var inventory = new CreativeModeInventoryScreen(game.player, enabled, false);
            game.gui.setScreen(inventory);
            screen = (FabricCreativeModeInventoryScreen) inventory;
        }
        if (selected < TABS.length && tick >= OPEN + INTERVAL * selected) {
            inspect(TABS[selected]);
            selected = selected + 1;
            if (selected == TABS.length) {
                checkRegistries();
            }
        }
        game.mouseHandler.onMove(game.getWindow().handle(), 4, 4, 0, 0);
        int shot = OPEN + (selected - 1) * INTERVAL + 35;
        if (tick >= shot && previous < shot) {
            return shot;
        }
        return 0;
    }

    /** 每件物品只能出现一次，刷怪蛋必须集中在自然栏末尾 */
    private void inspect(CreativeCategory category) {
        Identifier id = Identifier.fromNamespaceAndPath("sapphirelogic", category.path);
        CreativeModeTab group = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(id);
        screen.switchToPage(screen.getPage(group));
        screen.setSelectedTab(group);
        if (screen.getSelectedTab() != group) {
            throw new IllegalStateException("创造栏未切换 " + id);
        }
        List<String> order = new ArrayList<>();
        boolean reachedEggs = false;
        for (ItemStack stack : group.getDisplayItems()) {
            Identifier item = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (item == null || !names.add(item.toString())) {
                throw new IllegalStateException("创造栏存在未注册或重复的物品 " + item);
            }
            if (stack.getItem() instanceof SpawnEggItem) {
                if (category != CreativeCategory.NATURE) {
                    throw new IllegalStateException("刷怪蛋出现在其他栏 " + item);
                }
                reachedEggs = true;
                eggs = eggs + 1;
            } else if (reachedEggs) {
                throw new IllegalStateException("刷怪蛋之后还有其他物品 " + item);
            } else {
                order.add(item.getPath());
            }
        }
        if (!order.equals(expectedOrder(category))) {
            throw new IllegalStateException("物品分类或顺序有误 " + id + " " + order);
        }
        System.out.println("TAB " + group.getDisplayName().getString() + " items=" + group.getDisplayItems().size());
    }

    /** 两版的整栏电路相同，组合版只追加机械、材料和刷怪蛋 */
    private List<String> expectedOrder(CreativeCategory category) {
        if (category == CreativeCategory.CIRCUITS) {
            return CIRCUITS;
        }
        boolean combined = System.getProperty("trial.edition", "").equals("Combined");
        if (category == CreativeCategory.MACHINES) {
            List<String> items = new ArrayList<>(MACHINES);
            if (combined) {
                items.addAll(WORKSHOP);
            }
            return items;
        }
        List<String> items = new ArrayList<>(MINERALS);
        if (combined) {
            items.addAll(NATURE);
        }
        return items;
    }

    /** 与物品注册表交叉验证，原版的分类栏里不应出现任何本模组物品 */
    private void checkRegistries() {
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (belongs(id) && !names.contains(id.toString())) {
                throw new IllegalStateException("物品遗漏 " + id);
            }
        }
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (!id.getNamespace().equals("minecraft") || tab.getType() != CreativeModeTab.Type.CATEGORY) {
                continue;
            }
            for (ItemStack item : tab.getDisplayItems()) {
                if (belongs(BuiltInRegistries.ITEM.getKey(item.getItem()))) {
                    throw new IllegalStateException("模组物品进入原版分类 " + id + " " + item);
                }
            }
        }
        String expected = System.getProperty("trial.edition", "");
        boolean incorrectBasic = expected.equals("Basic") && eggs != 0;
        boolean incorrectCombined = expected.equals("Combined") && eggs != SpawnEggTrial.SPECIES;
        if (incorrectBasic || incorrectCombined) {
            throw new IllegalStateException("刷怪蛋数量不符 " + eggs);
        }
        // 读带机和纸带使用独立注册域，同样必须随基础版出现在实际的创造栏
        int basics = 0;
        for (String id : names) {
            if (id.startsWith("sapphirelogic:") || id.equals("sapphirelogic_resonance:tape_reader")
                    || id.equals("sapphirelogic_resonance:punched_tape")) {
                basics = basics + 1;
            }
        }
        int expectedCount = CIRCUITS.size() + MACHINES.size() + MINERALS.size();
        if (basics != expectedCount) {
            throw new IllegalStateException("基础装置清单与登记物品不符 " + names);
        }
        System.out.println("CORE INVENTORY " + basics + " " + names);
        System.out.println("TABS CHECK items=" + names.size() + " eggs=" + eggs + " vanilla=0");
    }

    /** 两版共用两个历史命名空间 */
    private boolean belongs(Identifier id) {
        return id.getNamespace().equals("sapphirelogic") || id.getNamespace().equals("sapphirelogic_resonance");
    }
}
