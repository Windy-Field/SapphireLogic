package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** 用服务器实际加载的配方和标签，从可采原料开始推导各版的生存获取路径 */
final class SurvivalTrial implements TrialPlan {
    private static final String CORE = "sapphirelogic:";
    private static final String VALLEY = "sapphirelogic_resonance:";
    private final FieldVisit visit;
    private final ServerLevel level;
    private final RecipeManager recipes;
    private final Set<Item> available = new HashSet<>();
    private final List<WorkbenchPlan> assembly = AssemblyRecipe.load();

    /** 使用本次启动的注册表，基础版没有谐振界时不假定能够获得谷内材料 */
    SurvivalTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        level = server.overworld();
        recipes = server.getRecipeManager();
    }

    /** 每轮只允许使用已经能够取得的材料，依赖闭环或失效配方会留下缺失项 */
    @Override
    public boolean advance(int tick) {
        if (tick < 25) {
            return false;
        }
        new OreTrial(visit).check();
        add(CORE + "sapphire");
        add(CORE + "sapphire_ore");
        add(CORE + "deepslate_sapphire_ore");
        if (visit.level != null) {
            // 遗迹保底物品可在进维度之前获得，真实铜箱另由遗迹试验核对
            add(VALLEY + "core_fragment");
        }
        int previous;
        do {
            previous = available.size();
            craft();
            assemble();
            if (visit.level != null) {
                valleyProducts();
            }
        } while (previous != available.size());
        int eggs = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (!belongs(id)) {
                continue;
            }
            if (item instanceof SpawnEggItem) {
                eggs = eggs + 1;
                visit.expect(!available.contains(item), "生存配方意外产出刷怪蛋 " + id);
            } else {
                visit.expect(available.contains(item), "生存缺少获取途径 " + id);
            }
        }
        System.out.println("SURVIVAL CHECK reachable=" + available.size() + " eggs=" + eggs);
        return visit.report();
    }

    /** 交给真正的合成匹配器选择配方，检测其他配方抢占相同摆法的情况 */
    private void craft() {
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            if (!belongs(holder.id().identifier()) || !(holder.value() instanceof CraftingRecipe recipe)) {
                continue;
            }
            CraftingInput input = grid(recipe);
            if (input == null || !recipe.matches(input, level)) {
                continue;
            }
            var selected = recipes.getRecipeFor(RecipeType.CRAFTING, input, level);
            if (selected.isEmpty()) {
                continue;
            }
            ItemStack output = selected.get().value().assemble(input);
            if (belongs(BuiltInRegistries.ITEM.getKey(output.getItem()))) {
                available.add(output.getItem());
            }
        }
    }

    /** 装配台需要先能合成台子，再逐项核对门电路和转换器的材料槽 */
    private void assemble() {
        if (has(CORE + "assembly_bench")) {
            for (WorkbenchPlan plan : assembly) {
                boolean ready = true;
                for (WorkbenchPlan.Material material : plan.materials()) {
                    if (!has(CORE + material.item)) {
                        ready = false;
                        break;
                    }
                }
                if (ready) {
                    add(CORE + plan.result);
                }
            }
        }
        if (has(VALLEY + "tape_reader")) {
            ItemStack program = TapeCode.punch(new ItemStack(Items.PAPER), ReaderModule.STRIP, 0);
            available.add(program.getItem());
        }
    }

    /** 只有能从主世界建祭坛时才开放采集，实际加工另在水工坊和谐振器试验中验证 */
    private void valleyProducts() {
        if (!has(CORE + "amethyst_oscillator") || !has(CORE + "sapphire_torch")
                || !has(VALLEY + "resonance_core")) {
            return;
        }
        add(VALLEY + "amber_reed");
        add(VALLEY + "dusk_bell");
        add(VALLEY + "windplume");
        if (has(VALLEY + "water_wheel") && has(VALLEY + "drive_shaft") && has(VALLEY + "stone_mill")) {
            add(VALLEY + "flour");
        }
        if (has(VALLEY + "resonance_kiln")) {
            add(VALLEY + "amethyst_grit");
            add(VALLEY + "resonant_sapphire");
        }
        if (has(VALLEY + "resonance_kiln") && has(VALLEY + "tape_reader")) {
            add(VALLEY + "resonant_lens");
        }
    }

    /** 有序配方保留原来的空格，无序配方从第一格开始摆放 */
    private CraftingInput grid(CraftingRecipe recipe) {
        List<ItemStack> cells = new ArrayList<>();
        if (recipe instanceof ShapedRecipe shaped) {
            for (Optional<Ingredient> slot : shaped.getIngredients()) {
                if (slot.isEmpty()) {
                    cells.add(ItemStack.EMPTY);
                } else {
                    ItemStack input = choose(slot.get());
                    if (input.isEmpty()) {
                        return null;
                    }
                    cells.add(input);
                }
            }
            return CraftingInput.of(shaped.getWidth(), shaped.getHeight(), cells);
        }
        for (Ingredient material : recipe.placementInfo().ingredients()) {
            ItemStack input = choose(material);
            if (input.isEmpty()) {
                return null;
            }
            cells.add(input);
        }
        while (cells.size() < 9) {
            cells.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, cells);
    }

    /** 原版基础原料可以直接取用，模组原料必须已有上游来源 */
    private ItemStack choose(Ingredient ingredient) {
        for (Holder<Item> choice : ingredient.items().toList()) {
            Item item = choice.value();
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("minecraft") || available.contains(item)) {
                return new ItemStack(item);
            }
        }
        return ItemStack.EMPTY;
    }

    /** 不让不存在的注册名被默认为空气 */
    private void add(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        if (item == null || item == Items.AIR) {
            throw new IllegalStateException("原料或产物未注册 " + id);
        }
        available.add(item);
    }

    /** 查询某件装置是否已经解锁 */
    private boolean has(String id) {
        return available.contains(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    /** 剔除整合包中其他模组的物品 */
    private boolean belongs(Identifier id) {
        return id.getNamespace().equals("sapphirelogic") || id.getNamespace().equals("sapphirelogic_resonance");
    }

    /** 此项只核对配方，不需要客户端截图 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
