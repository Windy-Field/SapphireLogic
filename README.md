# 蓝晶逻辑 · SapphireLogic

基于 Fabric 的 Minecraft Java 版数字电路模组，当前版本 `1.19.0`。

[下载与安装](#安装与版本) · [玩家指南](docs/Playing.md) · [谐振界](design/resonance/README.md) · [更新记录](docs/Versions.md) · [English](docs/Compatibility.en.md)

蓝晶信号只分 `1` 和 `0`，沿途区块保持加载时不会随距离衰减，和原版红石线紧挨着铺设也不会串电。模组同时支持用蓝晶粉、蓝晶火把直接替换部分原版配方中的红石材料。

| 四位寄存器与上升沿锁存 | 云上双层演算庭 |
| :---: | :---: |
| [![四位寄存器保持 1101，输入已改为 0010](docs/screenshots/memory/hold.png)](docs/screenshots/memory/hold.png) | [![双塔、算盘与中央电路板](docs/screenshots/arithmetic-court.png)](docs/screenshots/arithmetic-court.png) |

## 版本区别

模组分为**基础版**和**组合版**，安装时二选一。

| 版本 | 支持游戏版本 | 内容 |
| --- | --- | --- |
| 基础版 | 1.18.2 – 26.4 | 蓝晶电路、逻辑门、存储器、读带机、接线柱、延时器、绝缘盖板与游戏内手册 |
| 组合版 | 26.4 | 包含全部基础版内容，另加谐振界维度、村落、水力与电力机械、双层演算庭及两场 Boss 战 |

## 主要内容

### 蓝晶电路（两版通用）

- **信号与布线**：蓝晶矿石开采出蓝宝石，磨粉后可铺线或制作开关；通电蓝晶粉会造成触电伤害，穿皮革靴或覆盖[绝缘盖板](docs/Playing.md#触电和绝缘)可以防电，盖板上层还能铺设蓝晶粉或红石粉实现[双层交叉](docs/Playing.md#交叉接线)。
- **逻辑与转换**：在[蓝晶装配台](docs/Playing.md#蓝晶装配台)制作七种逻辑门、单比特[红蓝转换器](docs/Playing.md#红石与蓝晶互转)与四位编译码器；红石灯等红石专用方块通过转换器接入，活塞、铁门、漏斗等原版机械可直接接收蓝晶信号。
- **时序与存储**：紫晶振荡器（2～160 刻共八档）、八拍打孔读带机（5 / 10 / 20 / 40 刻）和[蓝晶延时器](docs/Playing.md#蓝晶延时器)（1～20 刻）；[存储单元](docs/Playing.md#蓝晶存储单元)支持上升沿写入和复位，同向并排可拼成多位寄存器。
- **远距离传输**：使用[四位接线柱](docs/Playing.md#四位接线柱)在两台编译码器之间逐格传输四路信号，整条线路只占一格宽。
- **游戏内手册**：一颗蓝宝石配一本书能合成《蓝晶逻辑手册》，内置 3D 交互演示。

| 与门电路 | 绝缘盖板双层交叉 | 编译码器与接线柱 |
| :---: | :---: | :---: |
| [![蓝晶粉接入与门两侧输入](docs/screenshots/wiring.png)](docs/screenshots/wiring.png) | [![蓝晶粉从盖板上方交叉通过](docs/screenshots/crossing.png)](docs/screenshots/crossing.png) | [![编译码器用 D 表示 13](docs/screenshots/codec.png)](docs/screenshots/codec.png) |

### 谐振界（26.4 组合版）

在主世界平原、森林或热带草原找到四柱[共鸣遗迹](docs/Playing.md#共鸣祭坛)，用铜匣中的门芯碎片合成共鸣门芯并搭配紫晶振荡器启动，就能前往谐振界。

- **回声谷与水力机械**：沿河分布着回声村（磨坊师、校钟师、农夫、渔夫、织工五种商人）、水轮磨坊、机械水闸、蓝晶发电机 / 电动机 / 电池以及[晶体谐振器](design/resonance/machine/Waterworks.md#晶体谐振器)。
- **探索与生态**：包含多种新群系、可采收移栽的暮铃花 / 琥珀芦 / 风羽草，以及辉角鹿、铜背甲虫、灯绒蛾、苇尾獭、暮铃雀、芦背龟、掠风隼、鸣晶蝠、铜钟守卫等生物。
- **十三号潮汐站与演算庭**：高空生成由三座桥连接的[潮汐站](design/resonance/README.md#从三处野外站点找出十三)和双塔结构的[演算庭](design/resonance/computer/README.md)。演算庭上层是用蓝晶门搭建的四位程序机，下层是支持四则运算、平方、开方、正弦和余弦的十进制计算器。
- **首领挑战**：[引电锻场](design/resonance/README.md#引电锻场)的铜甲骑士仅受触电伤害，需要控制机柜与裸线陷阱；[钟庭](design/resonance/README.md#钟庭)的钟摆巨像结合了钟面节拍、存储单元反击与发条兵波次。和平难度下两者保持沉睡。

| 水轮磨坊 | 十三号潮汐站 | 引电锻场与钟庭 |
| :---: | :---: | :---: |
| [![回声谷水轮磨坊与石桥](docs/screenshots/works/water-mill.jpg)](docs/screenshots/works/water-mill.jpg) | [![完整潮汐站俯瞰](docs/screenshots/station.png)](docs/screenshots/station.png) | [![钟庭双塔和钟摆巨像](docs/screenshots/clock-court.png)](docs/screenshots/clock-court.png) |

## 安装与版本

需要 [Fabric Loader](https://fabricmc.net/use/installer/) `0.20.1` 或更高版本，以及对应游戏版本的 [Fabric API](https://modrinth.com/mod/fabric-api/versions)。从下表或 [1.19.0 Release](https://github.com/Windy-Field/SapphireLogic/releases/tag/v1.19.0) 下载一个 JAR 放入 `mods` 目录：

| Minecraft Java 版 | Java | 基础版 | 组合版 |
| --- | --- | --- | --- |
| 26.4 | 25 | [基础版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B26.4.jar) | [组合版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-combined-1.19.0%2B26.4.jar) |
| 1.21.1 | 21 | [基础版 1.21.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.21.1.jar) | — |
| 1.20.1 | 17 | [基础版 1.20.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.20.1.jar) | — |
| 1.19.4 | 17 | [基础版 1.19.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.4.jar) | — |
| 1.19.2 | 17 | [基础版 1.19.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.2.jar) | — |
| 1.18.2 | 17 | [基础版 1.18.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.18.2.jar) | — |

联机时客户端和服务端须使用同一版本。

**升级提醒**
- 升级前请先备份存档，移出旧版 JAR 与独立的谐振界数据包；已进入过谐振界的存档需继续使用组合版。
- 早期版本的旧接线端子和飞线已移除，原有连线需用[四位接线柱](docs/Playing.md#四位接线柱)逐格重接。
- 新版演算庭和锻场布局仅在开启结构生成后的新区块中生效，不会改动已生成建筑。更多迁移细节见[从旧版升级](docs/Versions.md#从旧版升级)。

## 可选联动

- [Jade](https://modrinth.com/mod/jade)：直接查看存储单元的 Q / CLK 状态、振荡器周期及读带机拍位。
- **JEI / REI / EMI**：查询装配台、机械磨坊、晶体谐振器配方与红蓝替代合成，装配台支持一键填料。
- **Tech Reborn / Energized Power**：组合版发电机和电动机背面铜口兼容外部电缆，支持加工 Tech Reborn 蓝宝石及使用通用铜线标签。

完整说明见[模组联动](docs/Compatibility.md)。

## 文档与开发

- 玩家文档：[玩家指南](docs/Playing.md) · [谐振界与地标](design/resonance/README.md) · [演算庭接线与程序](design/resonance/computer/README.md) · [读带机说明](design/resonance/machine/README.md) · [战利品扩展](design/resonance/treasure/README.md)
- 版本与验证：[更新记录](docs/Versions.md) · [多版本构建](versions/README.md) · [信号测试](src/signalTest/README.md) · [实机验证](design/resonance/verification/README.md)
- 许可证：[LICENSE](LICENSE)
