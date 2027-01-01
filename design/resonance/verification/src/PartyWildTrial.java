package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.GaleKite;
import dev.sapphirelogic.resonance.content.creature.Reedback;
import dev.sapphirelogic.resonance.tools.combat.ChainArc;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 复查多人在同一时刻交易、投喂、采收和吸引敌对生物时的归属 */
final class PartyWildTrial implements TrialPlan {
    private static final BlockPos CENTER = new BlockPos(0, 161, 0);
    private static final AABB SPACE = new AABB(CENTER).inflate(14);
    private final WorksYard yard;
    private final FieldVisit visit;
    private TrialPlayer first;
    private TrialPlayer second;
    private TrialPlayer observer;
    private ValeMerchant miller;
    private GaleKite kite;
    private int changed;

    /** 只在临时的地面试验台放置普通生物 */
    PartyWildTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 测试读取真实交易格、物品耐久和玩家生命 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 分批测试居民与野生生物，避免其他生物误入电弧范围 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
            visit.command("difficulty normal");
        }
        if (tick == 100) {
            yard.floor();
            first = new TrialPlayer(visit.level, "FieldAda", GameType.SURVIVAL, CENTER.east());
            second = new TrialPlayer(visit.level, "FieldBo", GameType.SURVIVAL, CENTER.west());
            observer = new TrialPlayer(visit.level, "FieldCam", GameType.CREATIVE, CENTER.north());
            miller = (ValeMerchant) spawn("miller", 161);
        }
        if (tick < 100) {
            return false;
        }
        first.receive();
        second.receive();
        observer.receive();
        if (tick == 110) {
            trade();
        }
        if (tick == 115) {
            harvest();
        }
        if (tick == 130) {
            arc();
        }
        if (tick == 145) {
            kite = (GaleKite) spawn("gale_kite", 167);
            kite.setTarget(first.actor);
        }
        if (kite != null && changed == 0 && kite.isBright()) {
            changed = tick;
            if (kite.getTarget() == first.actor) {
                kite.setTarget(second.actor);
            } else {
                kite.setTarget(first.actor);
            }
        }
        if (changed > 0 && tick == changed + 3) {
            visit.expect(!kite.isBright(), "俯冲换人后没有取消原来的预警");
        }
        if (tick == 214) {
            visit.expect(changed != 0, "没有实际触发掠风隼示警");
            first.close();
            second.close();
            observer.close();
            System.out.println("PARTY trade, harvest, feeding, chain and dive checked");
            return visit.report();
        }
        return false;
    }

    /** 磨坊师同一时间只能接待一人，关窗后下一人可以继续交易 */
    private void trade() {
        first.actor.interactOn(miller, InteractionHand.MAIN_HAND, Vec3.ZERO);
        visit.expect(first.actor.containerMenu instanceof MerchantMenu, "第一人没有打开交易");
        second.actor.interactOn(miller, InteractionHand.MAIN_HAND, Vec3.ZERO);
        visit.expect(miller.getTradingPlayer() == first.actor, "第二人抢走了交易窗口");
        visit.expect(!(second.actor.containerMenu instanceof MerchantMenu), "两人同时收到了同一村民的交易菜单");
        first.actor.closeContainer();
        second.actor.interactOn(miller, InteractionHand.MAIN_HAND, Vec3.ZERO);
        visit.expect(miller.getTradingPlayer() == second.actor, "前一人离开后仍锁住村民");
        second.actor.closeContainer();
        miller.discard();
    }

    /** 同一只龟只消耗第一把刷子的一点耐久，同一只獭只收一份鱼 */
    private void harvest() {
        var turtle = (Reedback) spawn("reedback", 161);
        ItemStack left = new ItemStack(Items.BRUSH);
        ItemStack right = new ItemStack(Items.BRUSH);
        use(first, turtle, left);
        use(second, turtle, right);
        visit.expect(!turtle.hasHarvest() && left.getDamageValue() == 1 && right.getDamageValue() == 0, "刷取没有共用冷却");
        turtle.discard();
        visit.level.setBlockAndUpdate(CENTER.south().below(), Blocks.WATER.defaultBlockState());
        Mob otter = spawn("reed_otter", 161);
        var cod = new ItemStack(Items.COD, 2);
        var salmon = new ItemStack(Items.SALMON, 2);
        use(first, otter, cod);
        use(second, otter, salmon);
        visit.expect(cod.getCount() == 1 && salmon.getCount() == 2, "同时投喂重复收鱼");
        otter.discard();
    }

    /** 让最近的第三人用创造模式围观，检查电弧不会把他或上一位目标再算一次 */
    private void arc() {
        Mob warden = spawn("rust_warden", 161);
        warden.snapTo(0.5, 161, 4.5);
        int hits = new ChainArc(visit.level, warden).release(first.actor);
        visit.expect(hits == 2, "电弧应只命中两位玩家 " + hits);
        visit.expect(first.actor.getHealth() == 16 && second.actor.getHealth() == 17, "连锁伤害顺序不符");
        visit.expect(observer.actor.getHealth() == 20, "创造玩家被连锁电弧误伤");
        warden.discard();
    }

    /** 两人都使用各自的主手和原版生物交互入口 */
    private void use(TrialPlayer player, Mob animal, ItemStack item) {
        player.actor.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.actor.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    /** 使用真实注册的生物类型，不修改自然生成规则 */
    private Mob spawn(String name, int height) {
        visit.command("summon sapphirelogic_resonance:" + name + " 0.5 " + height + " 0.5");
        return visit.find(name, SPACE);
    }
}
