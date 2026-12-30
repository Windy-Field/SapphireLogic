# 模组设计与试玩

基础版和组合版共享[读带机资源](reader/resources.py)、[像素绘图工具](common/pixels.py)和电路。26.4 组合版还会构建[谐振界](resonance/README.md)，包含维度、机械、能源和生物。可安装的成品在 `build/releases`，详见[两版构建说明](../versions/README.md)。

## 建筑范围

- 村庄和中型建筑沿用自己的地形、建筑构件与动线设计。已有的回声谷和十三号潮汐站保留独立生成器。
- [演算庭](resonance/computer/README.md) 的大型中庭参考了 [PixelBuilder Building Design](https://github.com/zpp520-freeman/pixelbuilder-building-design) 的分层构造与多视角验收方法。游戏运行和构建无需安装它。
- 更新建筑时只在独立测试世界里验证。检查出入口、楼梯和通道、箱盖空间、材料清单和实机画面。
