package dev.sapphirelogic.resonance.check;

import net.minecraft.server.MinecraftServer;

/** 同一个隔离客户端可以按任务选择验收方案，游戏渲染与结束流程只保留一份 */
interface TrialPlan {
    /** 传入本次试验的游戏刻，完成全部检查后返回真 */
    boolean advance(int tick);

    /** 返回需要记录的画面序号，零表示本帧无需保存 */
    int photo(int tick, int previous);

    /** 默认不连续录制，拍摄用例按时间给每段镜头编号 */
    default int film(int tick) {
        return 0;
    }

    /** 测试编号允许加后缀，用于区分同一套试验的多次截图 */
    static TrialPlan create(MinecraftServer server, String test, boolean reviewing) {
        if (test.isEmpty()) {
            return new Survey(server, reviewing);
        }
        if (test.startsWith("Calculator")) {
            return new CalculatorTrial(server, test, reviewing);
        }
        if (test.startsWith("Handbook")) {
            return new HandbookTrial(server, test);
        }
        if (test.startsWith("WorldText")) {
            return new WorldTextTrial(server);
        }
        if (test.startsWith("CircuitAlbum")) {
            return new CircuitAlbum(server);
        }
        if (test.startsWith("BenchAlbum")) {
            return new BenchAlbum(server);
        }
        if (test.startsWith("ViewerAlbum")) {
            return new ViewerAlbum(server);
        }
        if (test.startsWith("Viewer")) {
            return new ViewerTrial(server);
        }
        if (test.startsWith("Motion")) {
            return new MotionTrial(server);
        }
        if (test.startsWith("Power")) {
            return new PowerTrial(server, test, reviewing);
        }
        if (test.startsWith("WorkshopReview")) {
            return new WorkshopReview(server, reviewing);
        }
        if (test.startsWith("Workshop")) {
            return new WorkshopTour(server);
        }
        if (test.startsWith("Rooms")) {
            return new RoomTour(server);
        }
        if (test.startsWith("Mill")) {
            return new MillVisit(server);
        }
        if (test.startsWith("Lift")) {
            return new LiftTrial(server);
        }
        if (test.startsWith("Sluice")) {
            return new SluiceTrial(server);
        }
        if (test.startsWith("Delay")) {
            return new DelayTrial(server, reviewing);
        }
        if (test.startsWith("Memory")) {
            return new MemoryTrial(server, reviewing);
        }
        if (test.startsWith("ResonatorUpgrade")) {
            return new ResonatorUpgrade(server, reviewing);
        }
        if (test.startsWith("Resonator")) {
            return new ResonatorTrial(server);
        }
        if (test.startsWith("Drive")) {
            return new DriveTrial(server);
        }
        if (test.startsWith("Habitats")) {
            return new HabitatAlbum(server);
        }
        if (test.startsWith("Animals")) {
            return new WildlifeTrial(server);
        }
        if (test.startsWith("Frontier")) {
            return new FrontierWalk(server);
        }
        if (test.startsWith("Preview")) {
            return new PreviewTrial(server, test.equals("PreviewLogic"));
        }
        if (test.startsWith("PostEnds")) {
            return new PostEndsTrial(server);
        }
        if (test.startsWith("Post")) {
            return new PostTrial(server, reviewing);
        }
        if (test.startsWith("Crossing")) {
            return new CrossingTrial(server);
        }
        if (test.startsWith("Insulation")) {
            return new InsulationTrial(server);
        }
        if (test.startsWith("Arena")) {
            return new ArenaTrial(server, test.contains("Legacy"));
        }
        if (test.startsWith("ForgeClock")) {
            return new ForgeClockTrial(server, test.contains("Kiln"), test.contains("Delay"));
        }
        if (test.startsWith("ForgeProtection")) {
            return new ForgeProtectionTrial(server, test.contains("Old"));
        }
        if (test.startsWith("ForgeTimer")) {
            return new ForgeTimerTrial(server, test.contains("Resume"));
        }
        if (test.startsWith("ForgePlan")) {
            return new ForgePlan(server, test.contains("Kiln"));
        }
        if (test.startsWith("ForgePreview")) {
            return new ForgePreview(server, reviewing, test.contains("Kiln"));
        }
        if (test.startsWith("ForgeBattle")) {
            return new ForgeBattle(server, test);
        }
        if (test.startsWith("Rays")) {
            return new RayTrial(server);
        }
        if (test.startsWith("ClockSquad")) {
            return new SquadTrial(server, test.contains("Reopen"));
        }
        if (test.startsWith("ClockPreview")) {
            return new ClockPreview(server, reviewing);
        }
        if (test.startsWith("Clock")) {
            return new PendulumTrial(server, test.startsWith("ClockImpact"));
        }
        if (test.startsWith("Islands")) {
            return new IslandSample(server);
        }
        if (test.startsWith("Supplies")) {
            return new SupplyTour(server);
        }
        if (test.startsWith("Outpost")) {
            return new OutpostTour(server);
        }
        if (test.startsWith("Wild")) {
            return new WildTour(server);
        }
        if (test.startsWith("Survival")) {
            return new SurvivalTrial(server);
        }
        if (test.startsWith("Eggs")) {
            return new SpawnEggTrial(server);
        }
        if (test.startsWith("Reader")) {
            return new ReaderTrial(server, reviewing);
        }
        if (test.startsWith("Loft")) {
            return new LoftTrial(server, test, reviewing);
        }
        if (test.startsWith("Stairs")) {
            return new StairTrial(server);
        }
        if (test.startsWith("ReturnUpgrade")) {
            return new ReturnUpgradeTrial(server, reviewing);
        }
        if (test.startsWith("SpawnReturn")) {
            return new SpawnReturnTrial(server);
        }
        if (test.startsWith("Sanctum")) {
            return new SanctumTrial(server);
        }
        if (test.startsWith("Altar")) {
            return new AltarTour(server);
        }
        if (test.startsWith("Trip")) {
            return new TravelTrial(server, reviewing);
        }
        if (test.startsWith("Icons")) {
            return new InventoryTrial(server);
        }
        if (test.startsWith("Trade")) {
            return new TradeVisit(server);
        }
        if (test.startsWith("Dawn")) {
            return new DawnTrial(server, test);
        }
        if (test.startsWith("Soldier")) {
            return new SoldierTrial(server);
        }
        if (test.startsWith("Combat")) {
            return new CombatTrial(server);
        }
        if (test.equals("Album")) {
            return new ValleyAlbum(server);
        }
        return new FieldVisit(server, test.equals("Welcome"));
    }
}
