package dev.sapphirelogic.resonance.check;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 从正常入口进村，在独立世界里检查交易、重复到访和野外行为 */
final class FieldVisit implements TrialPlan {
    private static final String NAMESPACE = "sapphirelogic_resonance:";
    private static final String GEM = "sapphirelogic:sapphire";
    private static final String DUST = "sapphirelogic:sapphire_dust";
    private static final AABB TOWN = new AABB(-46, 52, -43, 64, 96, 60);
    private static final int[] SHOTS = {133, 190, 242, 324, 372, 490, 563, 635, 712, 777, 840, 915};
    private final MinecraftServer server;
    final ServerLevel level;
    final ServerPlayer player;
    private final FieldBehavior behavior;
    private final boolean welcome;
    private int loadedAt;
    private int failures;

    /** 只使用刚创建的测试世界 */
    FieldVisit(MinecraftServer server, boolean welcome) {
        this.server = server;
        this.welcome = welcome;
        level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse("sapphirelogic:resonance")));
        player = server.getPlayerList().getPlayers().getFirst();
        behavior = new FieldBehavior(this);
    }

    /** 客户端稍有卡顿时仍可记录操作后的第一幅画面 */
    @Override
    public int photo(int now, int previous) {
        for (int shot : SHOTS) {
            if (previous < shot && now >= shot && now < shot + 12) {
                return shot;
            }
        }
        return 0;
    }

    /** 先查真实村庄，再在测试区单独复核战斗与喂食 */
    @Override
    public boolean advance(int elapsed) {
        if (elapsed == 15) {
            command("function sapphirelogic:land");
        }
        if (loadedAt == 0) {
            var state = server.getCommandStorage().get(Identifier.parse("sapphirelogic:echo_vale"));
            if (state.getBooleanOr("ready", false) && player.level() == level) {
                loadedAt = elapsed;
            } else if (elapsed > 380) {
                throw new IllegalStateException("回声谷入口未完成建村");
            }
            return false;
        }
        int tick = elapsed - loadedAt;
        if (tick == 407 && !welcome) {
            command("function sapphirelogic:land");
        }
        if (tick == 138 || tick == 475) {
            census();
        }
        if (welcome) {
            if (tick == 138) {
                return report();
            }
            return false;
        }
        if (tick < 410) {
            market(tick);
        }
        if (tick >= 500 && tick <= 950) {
            portraits(tick);
        }
        if (tick >= 960 && tick < 1520) {
            behavior.test(tick - 960);
        }
        if (tick == 1520) {
            command("gamemode creative");
            checkHabitat("chime_ram", "chime_ridges", false);
        }
        if (tick == 1550) {
            checkHabitat("reed_otter", "mirror_shoals", false);
            command("time of sapphirelogic:resonance set 18000");
        }
        if (tick == 1580) {
            checkHabitat("rust_warden", "verdigris_flats", false);
        }
        if (tick == 1610) {
            checkHabitat("echo_prowler", "silent_depths", true);
        }
        if (tick == 1630) {
            return report();
        }
        return false;
    }

    /** 当前试验全部结束后才输出完成标记 */
    boolean report() {
        System.out.println("VALLEY FINISHED failures=" + failures);
        return true;
    }

    /** 核实真实生成候选点，村民或拍摄使用的召唤不计数 */
    private void checkHabitat(String name, String region, boolean underground) {
        HabitatSurvey survey = new HabitatSurvey(level, name, region, underground);
        expect(survey.inspect(), "no habitat " + name);
    }

    /** 校验初次入住和重访后的实有数量 */
    void census() {
        for (String id : new String[]{"miller", "clockmaker", "field_farmer", "river_fisher", "indigo_weaver", "reed_otter", "chime_ram"}) {
            int count = 0;
            for (Mob resident : level.getEntitiesOfClass(Mob.class, TOWN)) {
                if (matches(resident, id)) {
                    count = count + 1;
                    System.out.println("VALLEY RESIDENT " + id + " " + resident.position());
                }
            }
            expect(count == 1, id + " count=" + count);
        }
    }

    /** 使用村里已经存在的居民，核实实际打开的界面 */
    private void market(int tick) {
        if (tick == 145) {
            face("miller", 4.2);
        }
        if (tick == 204) {
            open("miller");
        }
        if (tick == 248) {
            exchange(Items.WHEAT, 18, 4, Items.BREAD);
        }
        if (tick == 268) {
            player.closeContainer();
            face("clockmaker", 4.2);
        }
        if (tick == 335) {
            open("clockmaker");
        }
        if (tick == 380) {
            exchange(Items.AMETHYST_SHARD, 8, 4, item("sapphirelogic:copper_wire"));
        }
        if (tick == 402) {
            player.closeContainer();
        }
    }

    /** 从居民正前方观察工作装束 */
    private void face(String id, double distance) {
        Mob resident = find(id, TOWN);
        resident.setNoAi(true);
        resident.setYRot(0);
        resident.setYHeadRot(0);
        resident.yBodyRot = 0;
        command("tp @s " + resident.getX() + " " + resident.getY() + " " + (resident.getZ() + distance) + " 180 9");
    }

    /** 同一窗口里先收货再售货，逐笔检查扣款、货品和限次 */
    private void open(String id) {
        AbstractVillager merchant = (AbstractVillager) find(id, TOWN);
        command("tp @s " + merchant.getX() + " " + merchant.getY() + " " + (merchant.getZ() + 2) + " 180 10");
        merchant.setNoAi(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.interactOn(merchant, InteractionHand.MAIN_HAND, Vec3.ZERO);
        MerchantMenu menu = (MerchantMenu) player.containerMenu;
        ItemStack invalid = new ItemStack(item(DUST), 64);
        for (var offer : menu.getOffers()) {
            boolean pays = offer.getResult().is(item(GEM));
            boolean charges = offer.getBaseCostA().is(item(GEM));
            expect(pays != charges, id + " currency");
            expect(!offer.satisfiedBy(invalid, ItemStack.EMPTY), id + " accepted dust");
        }
        System.out.println("VALLEY MARKET " + id + " size=" + menu.getOffers().size());
    }

    /** 按下交易界面的结果格，不用命令发放成品 */
    private void exchange(Item goods, int amount, int quantity, Item product) {
        MerchantMenu menu = (MerchantMenu) player.containerMenu;
        buy(menu, 0, new ItemStack(goods, amount), item(GEM), 1);
        buy(menu, 2, new ItemStack(item(GEM)), product, quantity);
    }

    /** 空料槽、一次交易次数和真实产物需要同时满足 */
    private void buy(MerchantMenu menu, int index, ItemStack payment, Item target, int expected) {
        var offer = menu.getOffers().get(index);
        int before = offer.getUses();
        menu.setSelectionHint(index);
        menu.getSlot(0).set(payment);
        menu.updateSellItem();
        ItemStack result = menu.quickMoveStack(player, 2);
        System.out.println("VALLEY SOLD " + result + " uses=" + offer.getUses());
        expect(result.is(target) && result.getCount() == expected, "Wrong product " + target);
        expect(offer.getUses() == before + 1 && menu.getSlot(0).getItem().isEmpty(), "Wrong payment " + index);
    }

    /** 拍摄时单独摆放观察对象，交易与入住数量已提前核实 */
    private void portraits(int tick) {
        if (tick == 500) {
            command("tp @s 15.5 68 11.5 180 9");
            pose("miller", 14.5, 68, 7.5, -10);
            pose("clockmaker", 16.5, 68, 7.5, 10);
        }
        if (tick == 580) {
            command("tp @s -17.5 68 11.5 180 13");
            pose("chime_ram", -17.5, 68, 7.5, -38);
        }
        if (tick == 655) {
            command("gamemode spectator");
            command("tp @s -0.8 64.2 6.8 130 18");
            pose("reed_otter", -3.5, 64.5, 4.5, -8);
        }
        if (tick == 730) {
            command("tp @s -17.5 68.2 11.7 180 13");
            pose("echo_prowler", -17.5, 68, 7.5, -39);
        }
        if (tick == 792) {
            command("tp @s 23.5 68.2 -2.5 180 10");
            pose("rust_warden", 23.5, 68, -6.5, -26);
        }
        if (tick == 855) {
            command("tp @s 0.5 71 15.5 180 16");
            pose("rust_warden", -0.9, 72, 10.5, -20);
            pose("echo_prowler", 1.9, 72, 10.5, 30);
        }
        if (tick == 575 || tick == 646 || tick == 721 || tick == 785 || tick == 848 || tick == 940) {
            for (Mob actor : level.getEntitiesOfClass(Mob.class, TOWN)) {
                if (actor.entityTags().contains("vale_photo")) {
                    actor.discard();
                }
            }
        }
    }

    /** 标记摄影对象，避免影响后续行为试验 */
    void pose(String id, double x, double y, double z, int angle) {
        String position = x + " " + y + " " + z;
        String state = "{NoAI:1b,Invulnerable:1b,Tags:[vale_photo],Rotation:[" + angle + "f,0f]}";
        command("summon " + NAMESPACE + id + " " + position + " " + state);
    }

    /** 在指定区域按完整注册名找生物 */
    Mob find(String id, AABB area) {
        for (Mob animal : level.getEntitiesOfClass(Mob.class, area)) {
            if (animal.isAlive() && matches(animal, id)) {
                return animal;
            }
        }
        throw new IllegalStateException("找不到 " + id);
    }

    /** 不依赖当前客户端语言 */
    private boolean matches(Mob mob, String id) {
        var name = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return name.toString().equals(NAMESPACE + id);
    }

    /** 取得实际装载的物品 */
    private Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(name));
    }

    /** 从当前玩家的进度存档确认正式胜利和管理员清除走了不同的结算路径 */
    void checkProgress(String name, boolean expected) {
        checkProgress(player, name, expected);
    }

    /** 同一个服务器的两位玩家可以分别完成或尚未完成同一条进度 */
    void checkProgress(ServerPlayer owner, String name, boolean expected) {
        Identifier id = Identifier.parse("sapphirelogic:" + name);
        var entry = server.getAdvancements().get(id);
        expect(entry != null, "找不到进度 " + name);
        if (entry != null) {
            var progress = owner.getAdvancements().getOrStartProgress(entry);
            expect(progress.isDone() == expected, "进度结算不符 " + name);
            System.out.println("VALLEY PROGRESS " + name + " completed=" + progress.isDone()
                    + " player=" + owner.getScoreboardName());
        }
    }

    /** 累积差异，最后统一决定测试结果 */
    void expect(boolean correct, String reason) {
        if (!correct) {
            failures = failures + 1;
            System.out.println("VALLEY ERROR " + reason);
        }
    }

    /** 测试入口始终以当前玩家为原点 */
    void command(String action) {
        // 观察者移动镜头时，已经进场的队友不能跟着一起传送或换模式
        String asViewer = "execute as " + player.getUUID() + " at @s run ";
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), asViewer + action);
    }
}
