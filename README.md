# SapphireLogic · 蓝晶逻辑

用蓝晶粉铺一条不会衰减的线路，装配七种逻辑门，或把红石信号拆成四位二进制。蓝晶线只有通电和断电两种状态，可以独立控制机关，也可以通过转换器接入原有的红石电路。

**Minecraft Java 版 · Fabric**　[下载与安装](#下载与安装) · [玩家指南](docs/Playing.md) · [配方速查](docs/Playing.md#蓝晶电路的基础材料) · [更新记录](https://github.com/Windy-Field/SapphireLogic/releases)

## 游戏截图

| 材料与布线 | 装配与红石联动 |
| :---: | :---: |
| [![两种蓝晶矿石夹在原版红石矿石之间，敲击后亮起蓝光](docs/screenshots/ores.png)](docs/screenshots/ores.png)<br>用铁镐采集蓝晶矿石，每块掉落 4～5 份蓝晶粉。 | [![蓝晶装配台正在预览与门，右上角可查看真值表](docs/screenshots/assembly.png)](docs/screenshots/assembly.png)<br>在装配台选好逻辑门，点「真值表」查看它何时通电。 |
| [![蓝晶线沿两级台阶连接拉杆和与门，右侧的指示灯亮起](docs/screenshots/wiring.png)](docs/screenshots/wiring.png)<br>蓝晶线能沿台阶爬升，也能跨过空隙。 | [![编译码器周围三盏蓝晶指示灯亮起，右侧的转换器连接红石和蓝晶线](docs/screenshots/codec.png)](docs/screenshots/codec.png)<br>把强度 13 的红石信号拆成四路，标着 8、4、1 的三面会亮。 |
| [![JEI 展示用蓝晶粉合成指南针的配方](docs/screenshots/alternatives.png)](docs/screenshots/alternatives.png)<br>在「蓝晶替代合成」中查看哪些材料可以换成蓝晶粉或蓝晶火把。 | [![一键填料后，装配台已选中与非门并备好材料](docs/screenshots/auto-fill.png)](docs/screenshots/auto-fill.png)<br>从查看器一键补料，装配台自动切换到与非门。点击「装配」即可制作。 |

## 下载与安装

**只下载与你的游戏版本完全匹配的那一行。** 例如，玩 1.21.1 就选 1.21.1 版。

| Minecraft Java 版 | Java | Fabric API 测试版本 | 蓝晶逻辑 0.4.0 |
| :--- | :---: | :--- | :--- |
| **26.4** | 25 | `0.169.3+26.4` | [下载 26.4 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B26.4.jar) |
| **1.21.1** | 21 | `0.116.19+1.21.1` | [下载 1.21.1 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B1.21.1.jar) |
| **1.20.1** | 17 | `0.92.13+1.20.1` | [下载 1.20.1 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B1.20.1.jar) |
| **1.19.4** | 17 | `0.87.2+1.19.4` | [下载 1.19.4 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B1.19.4.jar) |
| **1.19.2** | 17 | `0.77.0+1.19.2` | [下载 1.19.2 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B1.19.2.jar) |
| **1.18.2** | 17 | `0.77.0+1.18.2` | [下载 1.18.2 版](https://github.com/Windy-Field/SapphireLogic/releases/download/v0.4.0/sapphirelogic-0.4.0%2B1.18.2.jar) |

1. 为对应的游戏版本安装 [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更高版本。
2. 将对应版本的 [Fabric API](https://modrinth.com/mod/fabric-api/versions) 和蓝晶逻辑两个 JAR 放进该实例的 `mods` 文件夹。想在游戏内修改设置，可以加装 [Mod Menu](https://modrinth.com/mod/modmenu/versions)。
3. 多人游戏请在客户端和服务端安装相同版本的蓝晶逻辑。升级前先备份存档，移除旧版 JAR。请勿用旧版游戏打开新版存档。

想要一键填料，可以任选 [JEI、REI 或 EMI](versions/README.md#可选配方查看器)。在 26.4 上选择 EMI 时，请安装 EMI Port Forward。先打开蓝晶装配台，再查成品配方，点击「+」补齐一份材料。[查看操作说明](docs/Playing.md#在查看器里查配方)

## 用两个拉杆控制一盏灯

在创造模式搜索「蓝晶」和「与门」，拿出两个蓝晶拉杆、一个与门、一些蓝晶粉和一盏蓝晶指示灯。

1. 放下与门，用两条互不接触的蓝晶粉线路，把两个拉杆分别接到与门左右两侧。
2. 在与门带小灯的一侧铺一格蓝晶粉，再紧挨着放蓝晶指示灯。
3. 依次打开两个拉杆。**只有两个都打开时，灯才会亮。** 换成或门后，打开任意一个拉杆就能点亮它。

生存模式可以去主世界新生成的区块挖矿，或用紫水晶碎片和红石粉各一份合成两份蓝晶粉。

[装配台配方](docs/Playing.md#蓝晶装配台) · [接线技巧](docs/Playing.md#插口接线) · [物品提示设置](docs/Playing.md#物品提示与设置) · [开发指南](lessons/Development.md) · [多版本构建](versions/README.md)
