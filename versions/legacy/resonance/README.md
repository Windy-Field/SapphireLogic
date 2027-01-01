# 谐振界旧版适配

先在[主工程](../../../design/resonance/addon)修改玩法。五个旧版沿用同一份机器、守卫、攻击和多人结算代码。这里保存旧版接口差异，生成的 Java 和资源分别写入各版本的 `build/resonance/src` 与 `build/resonance/resources`。

## 选择修改位置

| 需要调整的内容 | 文件 |
| --- | --- |
| 版本范围、源码覆盖顺序 | [prepare.py](prepare.py) |
| 新旧实体、战斗与设备接口 | [creatures.py](creatures.py)、[machines.py](machines.py)、[worlds.py](worlds.py) |
| 模型、界面、手册中的实物预览 | [render.py](render.py)、[drawing.py](drawing.py)、[gui.py](gui.py) |
| 建筑、地形、群系与自然补给 | [templates.py](templates.py)、[land.py](land.py)、[terrain.py](terrain.py) |
| 物品模型、配方、战利品与进度 | [inventory.py](inventory.py)、[supplies.py](supplies.py) |
| 旧指令与演算庭分批放置 | [commands.py](commands.py)、[court.py](court.py) |
| Loom 映射、内嵌能源库与组合版打包 | [resonance.gradle](resonance.gradle) |

通用差异放在 `shared`。Java 17 的四个版本共用 `java17`，1.19.4 及更早版本再应用 `classic`，1.19.2 和 1.18.2 继续应用 `early`。1.18.2 的额外接口由 [caves.py](caves.py) 处理。只在某个游戏版本中生效的 Java 类直接放进同名版本目录，按目标版本编写，生成器会原样复制。

## 保持各版行为一致

- 物品需要同时检查背包模型与放置后的方块。旧版没有独立的物品定义目录，背包模型通过父模型引用机械外壳。
- 结构模板保留原坐标、方块顺序和物品数据。几种铜箱改用普通箱后，回声村和潮汐站的随机替换规则按原始朝向区分，固定补给不参与抽样。
- 演算庭按模板的完成标记继续建造。旧版只在放置模板时暂缓线路传播，新装上的端口会通知相邻模板。教学区有人操作时续用短期区块票，离场后自动释放。
- 版本独立的时钟只加快日月和村民作息。改动后同时检查暂停昼夜、重进存档和游戏计时。
- 测试入口与实际安装模块使用不同的 JAR。独立启动方法和验证项目见[六版构建说明](../../README.md#单独构建或启动一个版本)。
