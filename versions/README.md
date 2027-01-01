# SapphireLogic 多版本构建

## 一键构建两个版别

在 Windows 中双击项目根目录的 [buildAll.bat](../buildAll.bat)。也可以在项目根目录打开 PowerShell，运行下面的命令。

```powershell
.\gradlew.bat buildAll
```

先构建 26.4 的两个版别，再按 [版本清单](../packaging/versions.json) 逐个构建旧版。全部通过后，`build/releases/basic` 中有六个基础版 JAR，`build/releases/combined` 中有六个组合版 JAR。Gradle 只在验证成功后同步目录。不要在其中存放其他文件。

准备 Python 3.10 或更新版本，使用 JDK 25 启动 Gradle，并安装 JDK 21 和 17 供旧版工具链使用。Windows 启动脚本会优先使用项目内的 `.tools/jdk-25`。首次构建需要联网下载依赖。整套安装包使用根目录 `gradle.properties` 中的 `version`，不会自动发布到 GitHub。

默认工作区为 **26.4 组合版**。电路、读带机、纸带及其资源只编译一次。组合版将谐振界和 Team Reborn Energy API 打进同一个 JAR，基础版可以单独构建，不需要能源库。

| 想做什么 | 在根目录运行 |
| --- | --- |
| 构建当前游戏的两种安装包 | `.\gradlew.bat check buildEditions` |
| 只检查并构建基础版 | `.\gradlew.bat -Pedition=basic check build` |
| 启动组合版或基础版 | `.\gradlew.bat runClient` 或 `.\gradlew.bat -Pedition=basic runClient` |
| 一次构建所有安装包 | `.\gradlew.bat buildAll` |
| 仅在本地演练发布 | `.\gradlew.bat prepareRelease` |

## 同时发布两个版别

准备发布时先把代码提交并推送到 GitHub。在根目录执行 `.\gradlew.bat publishRelease`。这个任务会构建全套安装包，并用 GitHub CLI 在同一个版本的草稿中上传两版。它会核对文件名、大小和下载内容，全部一致才公开。上传中途出错时请先检查 GitHub 的草稿。普通构建和本地演练不会发布。

[发布流程与本地检查](../packaging/README.md)

## 旧版组合版实机画面

| Minecraft 1.18.2 · 末班站与报务员 | Minecraft 1.21.1 · 回声谷水轮 |
| :---: | :---: |
| [![末班站中央的报务员与两侧廊桥](../docs/screenshots/compat/station-1.18.2.png)](../docs/screenshots/compat/station-1.18.2.png) | [![磨坊外的水轮与铜顶屋舍](../docs/screenshots/compat/valley-1.21.1.png)](../docs/screenshots/compat/valley-1.21.1.png) |

## 选择安装包

26.4 使用 Java 25，1.21.1 使用 Java 21，其余四版使用 Java 17。测试环境使用 Fabric Loader 0.20.1。安装与游戏版本匹配的 Fabric API，只把对应版本的一个模组 JAR 放进 `mods`。Mod Menu 可选，用于从模组列表打开设置。

| Minecraft | Fabric API 测试版本 | Mod Menu 测试版本 | 安装包 |
| --- | --- | --- | --- |
| 26.4 | 0.169.3+26.4 | 22.0.0-rc.2 | `sapphirelogic-basic-1.21.1+26.4.jar` 或 `sapphirelogic-combined-1.21.1+26.4.jar` |
| 1.21.1 | 0.116.19+1.21.1 | 11.0.5 | `sapphirelogic-basic-1.21.1+1.21.1.jar` 或 `sapphirelogic-combined-1.21.1+1.21.1.jar` |
| 1.20.1 | 0.92.13+1.20.1 | 7.2.2 | `sapphirelogic-basic-1.21.1+1.20.1.jar` 或 `sapphirelogic-combined-1.21.1+1.20.1.jar` |
| 1.19.4 | 0.87.2+1.19.4 | 6.3.1 | `sapphirelogic-basic-1.21.1+1.19.4.jar` 或 `sapphirelogic-combined-1.21.1+1.19.4.jar` |
| 1.19.2 | 0.77.0+1.19.2 | 4.1.2 | `sapphirelogic-basic-1.21.1+1.19.2.jar` 或 `sapphirelogic-combined-1.21.1+1.19.2.jar` |
| 1.18.2 | 0.77.0+1.18.2 | 3.2.5 | `sapphirelogic-basic-1.21.1+1.18.2.jar` 或 `sapphirelogic-combined-1.21.1+1.18.2.jar` |

请用对应版本的新世界试用，不要用旧版游戏打开新版存档。已有世界中的蓝晶矿石需要去新生成的区块寻找。

## 可选配方查看器和 Jade

表中列出开发时选用的 Fabric 版本。各列是可单独安装的选项，按下载页面要求一并安装前置。配方查看器只参与客户端编译，Jade 的插件入口可在两端加载。它们都不内嵌到 SapphireLogic 安装包。

| Minecraft | JEI | REI | EMI | Jade |
| --- | --- | --- | --- | --- |
| 26.4 | [32.5.0.18](https://modrinth.com/mod/jei/version/91ezNmj9) | [26.4.827](https://modrinth.com/mod/rei/version/xV4m3YdH) | [Port Forward 0.1.0+26.4](https://modrinth.com/mod/pf-emi/version/GstwXIIa) | [26.4.3](https://modrinth.com/mod/jade/version/cyoM09gp) |
| 1.21.1 | [19.76.1.484](https://modrinth.com/mod/jei/version/VCxABAyw) | [16.0.799](https://modrinth.com/mod/rei/version/aWzTESNC) | [1.1.24+1.21.1](https://modrinth.com/mod/emi/version/on5GT1qh) | [15.10.6](https://modrinth.com/mod/jade/version/adpNvTZS) |
| 1.20.1 | [15.75.0.244](https://modrinth.com/mod/jei/version/XgC44Ayp) | [12.1.785](https://modrinth.com/mod/rei/version/nYcMSS03) | [1.1.24+1.20.1](https://modrinth.com/mod/emi/version/YbXDHf8W) | [11.13.3](https://modrinth.com/mod/jade/version/ahavHbAT) |
| 1.19.4 | [13.1.0.19](https://modrinth.com/mod/jei/version/j7k624he) | [11.1.769](https://modrinth.com/mod/rei/version/KrS5QIqh) | [1.1.22+1.19.4](https://modrinth.com/mod/emi/version/blPrhgDm) | [10.4.0](https://modrinth.com/mod/jade/version/4bCqgRsR) |
| 1.19.2 | [11.81.0.1103](https://modrinth.com/mod/jei/version/rSM6hW4f) | [9.2.784](https://modrinth.com/mod/rei/version/7xl4YQUD) | [1.1.24+1.19.2](https://modrinth.com/mod/emi/version/fgTjvcl1) | [8.7.3](https://modrinth.com/mod/jade/version/ZASePpsm) |
| 1.18.2 | [10.2.1.1002](https://modrinth.com/mod/jei/version/NVuQhfP5) | [8.4.778](https://modrinth.com/mod/rei/version/kNR86HLQ) | [0.7.3+1.18.2](https://modrinth.com/mod/emi/version/DDkCVTmY) | [5.100.0](https://modrinth.com/mod/jade/version/MSJGBHIo) |

查看器依赖在 [gradle/viewers.gradle](../gradle/viewers.gradle) 中按版本固定。[查看玩家使用说明](../docs/Playing.md#在查看器里查配方)。

## 改代码时先找哪一份

以[精铜丝配方](../src/main/java/dev/sapphirelogic/content/recipe/CopperWireRecipes.java)为例，六版都直接读主工程的这份文件。修改后运行 `buildAll` 即可。新增独立内容仍放在主工程 `content` 下，构建时自动收录。遇到版本特有的游戏接口时，把差异限制在对应的适配目录。

六版共用[蓝晶粉](../src/main/java/dev/sapphirelogic/tools/wire/SapphireWireBlock.java)、[交叉线](../src/main/java/dev/sapphirelogic/tools/wire/CrossingBlock.java)和[四位接线柱](../src/main/java/dev/sapphirelogic/tools/wire/PostLine.java)。调整接线或触电规则时先改主工程。版本间的邻居通知和中键选取差异分别由 `WireEvents`、`PostPlatform` 和 `WirePlatform` 处理。

同一路径有多个文件时，构建按下表从上往下选择第一个符合条件的文件。

| 位置 | 适用范围 | 例子 |
| --- | --- | --- |
| `版本号/src` | 仅指定版本 | 1.19.2 的矿脉注册 |
| [legacy/early](legacy/early) | 1.18.2、1.19.2 | 旧创造栏和按钮 |
| [legacy/classic](legacy/classic) | 1.18.2、1.19.2、1.19.4 | 界面绘制和方块材质类型 |
| [legacy/java17](legacy/java17) | 1.18.2 到 1.20.1 中的四版 | 旧版配方格式、接线包和存档接口 |
| [legacy/resonance](legacy/resonance) | 五个旧版的组合版 | 共用谐振界内容及按版本转换的渲染、存档、结构和资源 |
| [legacy/src](legacy/src) | 五个旧版 | 方块事件、粒子和矿石生成参数 |
| [主工程 src](../src) | 以上目录未覆盖的内容 | 蓝晶线、触电、四位接线柱、配方和贴图 |

[构建脚本](legacy/build.gradle)把选中的文件放到各旧版本的 `build/merged`。[名称适配脚本](legacy/names.gradle)只在这个目录转换旧接口的名字和方法签名。不要直接改生成目录，重新构建会覆盖它。调整绘制方法或注册表调用后，请检查各版编译结果。

1.18.2 和 1.19.2 使用随包提供的蓝晶矿石贴图。资源包若更换了原版石头底色，这两版还需要分别替换模组的两张矿石贴图。

## 单独构建或启动一个版本

以 1.20.1 为例，在项目根目录打开 PowerShell。

```powershell
.\gradlew.bat -p versions\1.20.1 check build
.\gradlew.bat -p versions\1.20.1 runClient
```

第一条命令检查物品、配方、模块索引、矿石和装配台，生成的安装包在 `versions/1.20.1/build/libs`。带 `-sources` 的文件供阅读源码使用。第二条命令启动开发客户端，游戏数据在 `versions/1.20.1/run`。换版本时替换命令中的版本号即可。

旧版单独开发默认运行基础版。添加 `-Pedition=combined` 可构建含谐振界的组合版，并自动从主工程生成所需的地形和模板。

```powershell
.\gradlew.bat -p versions\1.20.1 -Pedition=combined check build
.\gradlew.bat -p versions\1.20.1 -Pedition=combined runClient
```

旧版组合版沿用同一套机器、守卫、手册和进度定义。缺少的原版建材会换成本版本可用的材料，例如老版本使用铁链和普通灯笼。1.18.2 和 1.19.2 的钟针使用独立的无碰撞实体。水轮、发电机和电机在背包里使用旧版支持的旋转角度，放置后仍由机械模型驱动。

独立验证使用 `build/resonance/verification` 下的新世界，测试模组不会进入安装包。

```powershell
.\gradlew.bat -p versions\1.20.1 -Pedition=combined -PexpeditionCheck runServer
.\gradlew.bat -p versions\1.20.1 -Pedition=combined -PexpeditionClient runClient
```

服务端检查回声谷建造、昼夜、能源接口、三座自然场地及其守卫。客户端检查普通世界进入谐振界的流程并保存三张截图，完成后自动退出。加上 `-PexpeditionTour` 可额外检查潮汐站、主世界回程和演算庭的按键与灯屏。给客户端命令加上 `-PexpeditionReopen`，会先退出再重进这个测试世界，检查时钟和原生守卫是否保持一致。加上 `-PexpeditionBattle`，测试玩家会在自然生成的末班站操作报台，验证重试、十八轮限伤、SOS 和击败进度。改为 `-PexpeditionRescue` 则会从名册箱取出纸带，补孔并通过读带机完成接回路线。

26.4 的开发任务默认加载组合版，每次启动都使用独立的谐振界运行副本。基础版开发客户端使用 `run/basic-client`，服务器使用 `run/basic-server`。面向玩家的文件请从 `build/releases` 获取，`build/editions/shared` 和 `build/resonance` 中的 JAR 都是内部构建产物。
