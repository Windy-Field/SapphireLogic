package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.content.power.SapphireDynamo;
import dev.sapphirelogic.resonance.content.power.SapphireMotor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

/** 用真实工作台匹配器核对本体铜丝、外部铜线和混合绕组 */
final class WindingTrial {
    private final WorksYard yard;
    private final ItemStack copper = new ItemStack(Items.COPPER_INGOT);
    private final ItemStack iron = new ItemStack(Items.IRON_INGOT);
    private final ItemStack nativeWire = material("sapphirelogic:copper_wire");
    private final ItemStack crystal = material("sapphirelogic:sapphire");
    private final ItemStack contact = material("sapphirelogic:sapphire_contact");
    private final ItemStack axle;

    /** 测试使用当前世界的实际注册表和配方 */
    WindingTrial(WorksYard yard) {
        this.yard = yard;
        axle = new ItemStack(yard.product(DriveShaft.ID));
    }

    /** 没有外部模组时仍然检查本体铜丝 */
    void check() {
        checkWire(nativeWire);
        if (FabricLoader.getInstance().isModLoaded("energizedpower")) {
            checkWire(material("energizedpower:copper_wire"));
        }
    }

    /** 电池和电动机用同一种铜线，发电机混用外部铜线和本体精铜丝 */
    private void checkWire(ItemStack wire) {
        var empty = ItemStack.EMPTY;
        match(CellMaterials.ID, List.of(empty, copper, empty, wire, crystal, wire, empty, copper, empty));
        match(SapphireDynamo.ID, List.of(iron, wire, iron, axle, crystal, axle, nativeWire, copper, wire));
        match(SapphireMotor.ID, List.of(wire, crystal, wire, axle, copper, axle, iron, contact, iron));
        System.out.println("POWER RECIPES " + wire + " cell dynamo motor");
    }

    /** 同时核对配方优先级和最终成品，避免其他模组抢占相同摆法 */
    private void match(String name, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var manager = yard.level.getServer().getRecipeManager();
        var selected = manager.getRecipeFor(RecipeType.CRAFTING, input, yard.level);
        if (selected.isEmpty()) {
            throw new IllegalStateException("没有匹配到绕组配方 " + name);
        }
        var recipe = selected.get().value();
        ItemStack result = recipe.assemble(input);
        yard.visit.expect(result.is(yard.product(name)) && result.getCount() == 1, "绕组产物错误 " + name);
    }

    /** 未注册的材料不能被当作空格 */
    private ItemStack material(String name) {
        var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(name));
        if (item == null || item == Items.AIR) {
            throw new IllegalStateException("找不到绕组材料 " + name);
        }
        return new ItemStack(item);
    }
}
