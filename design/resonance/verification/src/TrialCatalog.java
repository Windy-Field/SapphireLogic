package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import net.minecraft.server.MinecraftServer;

import java.util.function.BiFunction;
import java.util.function.Function;

/** 按测试名创建一个场景，名称后缀可以区分种子、拍摄版本和专项检查 */
final class TrialCatalog {
    private final MinecraftServer server;
    private final String test;
    private final boolean reviewing;
    private TrialPlan selected;

    /** 每次新建或重开一个测试存档时，只使用这一次的参数 */
    TrialCatalog(MinecraftServer server, String test, boolean reviewing) {
        this.server = server;
        this.test = test;
        this.reviewing = reviewing;
    }

    /** 基础版也能运行的背包、手册和电路测试先匹配，避免加载组合版独有的守卫 */
    private void circuits() {
        choose("Handbook", test, HandbookTrial::new);
        choose("Icons", InventoryTrial::new);
        choose("CircuitAlbum", CircuitAlbum::new);
        choose("BenchAlbum", BenchAlbum::new);
        choose("ViewerAlbum", ViewerAlbum::new);
        choose("Viewer", ViewerTrial::new);
        choose("Progress", ProgressTrial::new);
        choose("Delay", reviewing, DelayTrial::new);
        choose("Memory", reviewing, MemoryTrial::new);
        choose("PostEnds", PostEndsTrial::new);
        choose("Post", reviewing, PostTrial::new);
        choose("Crossing", CrossingTrial::new);
        choose("Insulation", InsulationTrial::new);
        choose("Reader", reviewing, ReaderTrial::new);
    }

    /** 多人场景用同一个入口选择战斗地点、结局和请求视距 */
    private void party() {
        choose("PartyTargets", PartyTargetsTrial::new);
        choose("PartyWild", PartyWildTrial::new);
        choose("PartyAlbum", test.contains("Volley"), PartyAlbumTrial::new);
        if (matches("PartyClockCrowd")) {
            selected = new PartyGuardianTrial(server, ArenaKind.CLOCK, true);
        }
        choose("PartyClock", ArenaKind.CLOCK, PartyGuardianTrial::new);
        choose("PartyForge", ArenaKind.FORGE, PartyGuardianTrial::new);
        choose("PartyTravel", PartyTravelTrial::new);
        choose("PartyPreview", test.contains("Mixed"), PartyPreviewTrial::new);
        choose("PartyStation", test.contains("Rescue"), PartyStationTrial::new);
        choose("PartyFactory", PartyWorksTrial::new);
        choose("PartyWorkshop", PartyWorkshopTrial::new);
    }

    /** 先判断带具体技能或场地的名称，再判断通用战斗名称 */
    private void guardians() {
        choose("VenueHints", VenueHintsTrial::new);
        choose("ListenerRun", ListenerRunTrial::new);
        choose("ListenerHook", ListenerHookTrial::new);
        choose("ListenerGuard", reviewing, StationGuardTrial::new);
        choose("ListenerMotion", ListenerMotionTrial::new);
        choose("ListenerStation", ListenerStationTrial::new);
        choose("ListenerBlast", ListenerBlastTrial::new);
        choose("Listener", test, ListenerTrial::new);
        choose("Arena", test.contains("Legacy"), ArenaTrial::new);
        if (matches("ForgeClock")) {
            selected = new ForgeClockTrial(server, test.contains("Kiln"), test.contains("Delay"));
        }
        choose("ForgeProtection", test.contains("Old"), ForgeProtectionTrial::new);
        choose("ForgeTimer", test.contains("Resume"), ForgeTimerTrial::new);
        choose("ForgePlan", test.contains("Kiln"), ForgePlan::new);
        if (matches("ForgePreview")) {
            selected = new ForgePreview(server, reviewing, test.contains("Kiln"));
        }
        choose("ForgeBattle", test, ForgeBattle::new);
        choose("ClockSquad", test.contains("Reopen"), SquadTrial::new);
        choose("ClockPreview", reviewing, ClockPreview::new);
        choose("Clock", test.startsWith("ClockImpact"), PendulumTrial::new);
        choose("Soldier", SoldierTrial::new);
        choose("Combat", CombatTrial::new);
    }

    /** 工坊巡检和设备试验共用同一套运行与读档参数 */
    private void machines() {
        if (matches("Calculator")) {
            selected = new CalculatorTrial(server, test, reviewing);
        }
        choose("Motion", MotionTrial::new);
        if (matches("Power")) {
            selected = new PowerTrial(server, test, reviewing);
        }
        choose("WorkshopReview", reviewing, WorkshopReview::new);
        choose("Workshop", WorkshopTour::new);
        choose("Rooms", RoomTour::new);
        choose("Mill", MillVisit::new);
        choose("Lift", LiftTrial::new);
        choose("Sluice", SluiceTrial::new);
        choose("ResonatorUpgrade", reviewing, ResonatorUpgrade::new);
        choose("Resonator", ResonatorTrial::new);
        choose("Drive", DriveTrial::new);
    }

    /** 地标、旅行、生态与语言环境分别选择自己的场景 */
    private void world() {
        choose("Journey", JourneyTrial::new);
        choose("WorldText", WorldTextTrial::new);
        choose("Habitats", HabitatAlbum::new);
        choose("Animals", WildlifeTrial::new);
        choose("Frontier", FrontierWalk::new);
        choose("Preview", test.equals("PreviewLogic"), PreviewTrial::new);
        choose("Rays", RayTrial::new);
        choose("Islands", IslandSample::new);
        choose("Supplies", SupplyTour::new);
        choose("Outpost", OutpostTour::new);
        choose("Wild", WildTour::new);
        choose("Survival", SurvivalTrial::new);
        choose("Eggs", SpawnEggTrial::new);
        if (matches("Loft")) {
            selected = new LoftTrial(server, test, reviewing);
        }
        choose("Stairs", StairTrial::new);
        choose("ReturnUpgrade", reviewing, ReturnUpgradeTrial::new);
        choose("SpawnReturn", SpawnReturnTrial::new);
        choose("Sanctum", SanctumTrial::new);
        choose("Altar", AltarTour::new);
        choose("Trip", reviewing, TravelTrial::new);
        choose("Trade", TradeVisit::new);
        choose("Dawn", test, DawnTrial::new);
    }

    /** 普通场景沿用原有入口，只有带 Party 前缀时才会建立多条玩家连接 */
    TrialPlan create() {
        if (test.isEmpty()) {
            return new Survey(server, reviewing);
        }
        if (test.equals("Album")) {
            return new ValleyAlbum(server);
        }
        circuits();
        if (selected != null) {
            return selected;
        }
        if (test.startsWith("PartyHost")) {
            return new PartyHostTrial(server);
        }
        if (test.startsWith("Party")) {
            party();
        } else {
            guardians();
            machines();
            world();
        }
        if (selected == null) {
            return new FieldVisit(server, test.equals("Welcome"));
        }
        return selected;
    }

    /** 同一名称只创建一个测试，防止长前缀匹配后又启动通用场景 */
    private boolean matches(String prefix) {
        return selected == null && test.startsWith(prefix);
    }

    /** 大多数场景只需要服务器，匹配后才会调用构造方法 */
    private void choose(String prefix, Function<MinecraftServer, TrialPlan> constructor) {
        if (matches(prefix)) {
            selected = constructor.apply(server);
        }
    }

    /** 特殊场景再传一个参数，例如读档开关、场地类型或带后缀的测试名 */
    private <Option> void choose(String prefix, Option option, BiFunction<MinecraftServer, Option, TrialPlan> constructor) {
        if (matches(prefix)) {
            selected = constructor.apply(server, option);
        }
    }
}
