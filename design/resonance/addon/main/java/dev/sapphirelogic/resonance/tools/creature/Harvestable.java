package dev.sapphirelogic.resonance.tools.creature;

/** 保持游戏交互与身体上能看到的采收物一致 */
public interface Harvestable {
    /** 材料长成后才允许采集，同时通知模型画出采收物 */
    boolean hasHarvest();
}
