package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 直接沿用村民的寻床、认领工作站、集会、避险和交易行为，职业决定货单 */
public abstract class ValeMerchant extends Villager {
    private static final int CLOCK_DAY = 24000;
    private static final int RESTOCK_LIMIT = 2;
    private static final int RESTOCK_GAP = 2400;
    private final ResourceKey<VillagerProfession> job;
    private boolean needsSchedule = true;
    private long workday = -1;
    private long lastSupply;
    private int deliveries;

    /** 先让原版初始化村民，再绑定谷地职业 */
    protected ValeMerchant(EntityType<? extends ValeMerchant> type, Level level, ResourceKey<VillagerProfession> job) {
        super(type, level);
        this.job = job;
        setPersistenceRequired();
    }

    /** 各家店只维护自己的材料和价格 */
    protected abstract void stock(Market market);

    /** 使用谷地职业的本地化名称，保留原版命名牌的优先级 */
    @Override
    protected Component getTypeName() {
        return getType().getDescription();
    }

    /** 已有职业的工匠不因临时失去工作站而换行，仍要重新寻找合适的工作站 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (needsSchedule) {
            var role = getVillagerData().withProfession(level.registryAccess(), job);
            setVillagerData(role);
            if (getVillagerXp() == 0) {
                setVillagerXp(1);
            }
            refreshBrain(level);
            needsSchedule = false;
        }
        super.customServerAiStep(level);
    }

    /** 沿用原版的交易界面和存档格式，用蓝宝石作为当地货币 */
    @Override
    protected void updateTrades(ServerLevel level) {
        stock(new Market(getOffers()));
    }

    /** 工作站行为会调用此方法。原版计数固定读取主世界，这里按工匠所在维度跨日 */
    @Override
    public boolean shouldRestock(ServerLevel level) {
        var clock = level.dimensionType().defaultClock();
        if (clock.isEmpty()) {
            return super.shouldRestock(level);
        }
        long today = level.clockManager().getInstance(clock.get()).totalTicks() / CLOCK_DAY;
        if (workday != today) {
            workday = today;
            deliveries = 0;
        }
        if (deliveries >= RESTOCK_LIMIT || isTrading()) {
            return false;
        }
        if (deliveries > 0 && level.getGameTime() <= lastSupply + RESTOCK_GAP) {
            return false;
        }
        for (MerchantOffer offer : getOffers()) {
            if (offer.needsRestock()) {
                return true;
            }
        }
        return false;
    }

    /** 由原版结算供需和重置库存，记录本地工作日内的补货次数 */
    @Override
    public void restock() {
        super.restock();
        lastSupply = level().getGameTime();
        deliveries = deliveries + 1;
    }

    /** 两种职业有固定货单，省略升级进度 */
    @Override
    public boolean showProgressBar() {
        return false;
    }

    /** 保存本地工作日，商品本身由原版保存 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("ValeDay", workday);
        output.putLong("ValeSupply", lastSupply);
        output.putInt("ValeDeliveries", deliveries);
    }

    /** 旧版个人补货倒计时不再参与作息 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        workday = input.getLongOr("ValeDay", -1);
        lastSupply = input.getLongOr("ValeSupply", 0);
        deliveries = input.getIntOr("ValeDeliveries", 0);
        needsSchedule = true;
    }
}
