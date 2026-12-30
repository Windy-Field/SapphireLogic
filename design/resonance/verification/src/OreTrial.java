package dev.sapphirelogic.resonance.check;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** 从运行中的服务器读取实际掉落表，覆盖两种矿石的工具、精准采集与时运 */
final class OreTrial {
    private static final int SAMPLES = 128;
    private final FieldVisit visit;
    private final ServerLevel level;
    private final Item gem = BuiltInRegistries.ITEM.getValue(Identifier.parse("sapphirelogic:sapphire"));
    private final ItemStack stone = new ItemStack(Items.STONE_PICKAXE);
    private final ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
    private final ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
    private final ItemStack fortune = new ItemStack(Items.DIAMOND_PICKAXE);

    /** 用当前存档的附魔注册表构造真实工具 */
    OreTrial(FieldVisit visit) {
        this.visit = visit;
        level = visit.player.level();
        HolderLookup.Provider registries = level.registryAccess();
        var enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
    }

    /** 普通和深层矿石使用相同规则，精准采集时仍应区分石质 */
    void check() {
        checkOre("sapphire_ore");
        checkOre("deepslate_sapphire_ore");
    }

    /** 检查合法取值范围，时运的概率公式由构建时与钻石矿对照的检查负责 */
    private void checkOre(String name) {
        Block ore = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
        BlockState state = ore.defaultBlockState();
        visit.expect(iron.isCorrectToolForDrops(state), "铁镐无法采集 " + name);
        visit.expect(!stone.isCorrectToolForDrops(state), "石镐可以采集 " + name);
        ItemStack preserved = drop(state, silk);
        visit.expect(preserved.is(ore.asItem()) && preserved.getCount() == 1, "精准采集错误 " + name);
        int best = 0;
        for (int sample = 0; sample < SAMPLES; sample = sample + 1) {
            ItemStack normal = drop(state, iron);
            visit.expect(normal.is(gem) && normal.getCount() == 1, "普通采掘错误 " + name);
            ItemStack bonus = drop(state, fortune);
            visit.expect(bonus.is(gem) && bonus.getCount() >= 1 && bonus.getCount() <= 4, "时运掉落错误 " + name);
            best = Math.max(best, bonus.getCount());
        }
        System.out.println("ORE CHECK " + name + " samples=" + SAMPLES + " fortuneMax=" + best);
    }

    /** 每次只应得到一叠宝石或当前矿石 */
    private ItemStack drop(BlockState state, ItemStack tool) {
        List<ItemStack> drops = Block.getDrops(state, level, visit.player.blockPosition(), null, visit.player, tool);
        if (drops.size() != 1) {
            throw new IllegalStateException("矿石掉落堆数不正确 " + drops);
        }
        return drops.getFirst();
    }
}
