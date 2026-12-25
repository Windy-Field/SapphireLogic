# SapphireLogic · 蓝晶逻辑

蓝晶逻辑为 Minecraft 加入了一套独立的蓝色电路。蓝晶粉铺得再远，信号也不会变弱。用七种逻辑门控制机关，或用转换器接入已有的红石电路。

**Minecraft Java 版 26.4 · Fabric**　[下载最新版](https://github.com/Windy-Field/SapphireLogic/releases/latest) · [玩家指南](docs/Playing.md) · [配方速查](docs/Playing.md#蓝晶电路的基础材料)

## 游戏截图

| 采矿与布线 | 逻辑门与红石联动 |
| :---: | :---: |
| [![两种蓝晶矿石夹在原版红石矿石之间，敲击后亮起蓝光](docs/screenshots/ores.png)](docs/screenshots/ores.png)<br>用铁镐采集蓝晶矿石，每块掉落 4～5 份蓝晶粉。 | [![蓝晶装配台正在预览与门，右上角可查看真值表](docs/screenshots/assembly.png)](docs/screenshots/assembly.png)<br>在装配台选好逻辑门，点「真值表」查看它何时通电。 |
| [![蓝晶线沿两级台阶连接拉杆和与门，右侧的指示灯亮起](docs/screenshots/wiring.png)](docs/screenshots/wiring.png)<br>蓝晶线能沿台阶爬升，也能跨过空隙。 | [![编译码器周围三盏蓝晶指示灯亮起，右侧的转换器连接红石和蓝晶线](docs/screenshots/codec.png)](docs/screenshots/codec.png)<br>把强度 13 的红石信号拆成四路，标着 8、4、1 的三面会亮。 |

## 安装

1. 使用 Java 25 或更高版本，为 Minecraft 26.4 安装 [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更高版本。
2. 下载适用于 26.4 的 [Fabric API](https://modrinth.com/mod/fabric-api) 和 [蓝晶逻辑](https://github.com/Windy-Field/SapphireLogic/releases/latest)，将两个 `.jar` 文件放进游戏实例的 `mods` 文件夹。
3. 多人游戏请在客户端和服务端安装相同版本。升级时移除旧版 JAR，并先备份存档。

## 用两个拉杆控制一盏灯

在创造模式的「红石方块」栏拿出两个蓝晶拉杆、一个与门、一些蓝晶粉和一盏蓝晶指示灯。

1. 放下与门，用两条互不接触的蓝晶粉线路，把两个拉杆分别接到与门左右两侧。
2. 在与门带小灯的一侧铺一格蓝晶粉，再紧挨着放蓝晶指示灯。
3. 依次打开两个拉杆。**只有两个都打开时，灯才会亮。** 换成或门后，打开任意一个拉杆就能点亮它。

生存模式可以去主世界新生成的区块挖矿，或用紫水晶碎片和红石粉各一份合成两份蓝晶粉。

[装配台配方](docs/Playing.md#蓝晶装配台) · [接线技巧](docs/Playing.md#插口接线) · [物品提示设置](docs/Playing.md#物品提示与设置) · [开发指南](lessons/Development.md)
