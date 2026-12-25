# SapphireLogic 多版本构建

## 一键构建六个版本

在 Windows 中双击项目根目录的 [buildAll.bat](../buildAll.bat)。也可以在项目根目录打开 PowerShell，运行下面的命令。

```powershell
.\gradlew.bat buildAll
```

先构建主工程 26.4，再依次构建 1.21.1、1.20.1、1.19.4、1.19.2 和 1.18.2。每个版本都会执行自己的检查。全部通过后，到 `build/releases` 取六个安装包。这个目录由 Gradle 同步管理，请将其他文件放在别处。构建失败时，目录中可能仍是上次成功的结果。

使用 JDK 25 启动 Gradle，并安装 JDK 21 和 17 供旧版工具链使用。Windows 启动脚本会优先使用项目内的 `.tools/jdk-25`。首次构建需要联网下载依赖。整套安装包使用根目录 `gradle.properties` 中的 `version`，不会自动发布到 GitHub。

## 选择安装包

26.4 使用 Java 25，1.21.1 使用 Java 21，其余四版使用 Java 17。测试环境使用 Fabric Loader 0.20.1。安装与游戏版本匹配的 Fabric API，只把对应版本的一个模组 JAR 放进 `mods`。Mod Menu 可选，用于从模组列表打开设置。

| Minecraft | Fabric API 测试版本 | Mod Menu 测试版本 | 安装包 |
| --- | --- | --- | --- |
| 26.4 | 0.169.3+26.4 | 22.0.0-rc.2 | `sapphirelogic-0.4.0+26.4.jar` |
| 1.21.1 | 0.116.19+1.21.1 | 11.0.5 | `sapphirelogic-0.4.0+1.21.1.jar` |
| 1.20.1 | 0.92.13+1.20.1 | 7.2.2 | `sapphirelogic-0.4.0+1.20.1.jar` |
| 1.19.4 | 0.87.2+1.19.4 | 6.3.1 | `sapphirelogic-0.4.0+1.19.4.jar` |
| 1.19.2 | 0.77.0+1.19.2 | 4.1.2 | `sapphirelogic-0.4.0+1.19.2.jar` |
| 1.18.2 | 0.77.0+1.18.2 | 3.2.5 | `sapphirelogic-0.4.0+1.18.2.jar` |

请用对应版本的新世界试用，不要用旧版游戏打开新版存档。已有世界中的蓝晶矿石需要去新生成的区块寻找。

## 可选配方查看器

表中列出开发时选用的 Fabric 版本。各列是可单独安装的选项，按下载页面要求一并安装前置。查看器只参与客户端编译，不会内嵌到 SapphireLogic 安装包。

| Minecraft | JEI | REI | EMI |
| --- | --- | --- | --- |
| 26.4 | [32.5.0.18](https://modrinth.com/mod/jei/version/91ezNmj9) | [26.4.827](https://modrinth.com/mod/rei/version/xV4m3YdH) | [Port Forward 0.1.0+26.4](https://modrinth.com/mod/pf-emi/version/GstwXIIa) |
| 1.21.1 | [19.76.1.484](https://modrinth.com/mod/jei/version/VCxABAyw) | [16.0.799](https://modrinth.com/mod/rei/version/aWzTESNC) | [1.1.24+1.21.1](https://modrinth.com/mod/emi/version/on5GT1qh) |
| 1.20.1 | [15.75.0.244](https://modrinth.com/mod/jei/version/XgC44Ayp) | [12.1.785](https://modrinth.com/mod/rei/version/nYcMSS03) | [1.1.24+1.20.1](https://modrinth.com/mod/emi/version/YbXDHf8W) |
| 1.19.4 | [13.1.0.19](https://modrinth.com/mod/jei/version/j7k624he) | [11.1.769](https://modrinth.com/mod/rei/version/KrS5QIqh) | [1.1.22+1.19.4](https://modrinth.com/mod/emi/version/blPrhgDm) |
| 1.19.2 | [11.81.0.1103](https://modrinth.com/mod/jei/version/rSM6hW4f) | [9.2.784](https://modrinth.com/mod/rei/version/7xl4YQUD) | [1.1.24+1.19.2](https://modrinth.com/mod/emi/version/fgTjvcl1) |
| 1.18.2 | [10.2.1.1002](https://modrinth.com/mod/jei/version/NVuQhfP5) | [8.4.778](https://modrinth.com/mod/rei/version/kNR86HLQ) | [0.7.3+1.18.2](https://modrinth.com/mod/emi/version/DDkCVTmY) |

查看器依赖在 [gradle/viewers.gradle](../gradle/viewers.gradle) 中按版本固定。[查看玩家使用说明](../docs/Playing.md#在查看器里查配方)。

## 改代码时先找哪一份

以[精铜丝配方](../src/main/java/dev/sapphirelogic/content/recipe/CopperWireRecipes.java)为例，六版都直接读主工程的这份文件。修改后运行 `buildAll` 即可。新增独立内容仍放在主工程 `content` 下，构建时自动收录。遇到版本特有的游戏接口时，把差异限制在对应的适配目录。

同一路径有多个文件时，构建按下表从上往下选择第一个符合条件的文件。

| 位置 | 适用范围 | 例子 |
| --- | --- | --- |
| `版本号/src` | 仅指定版本 | 1.19.2 的矿脉注册 |
| [legacy/early](legacy/early) | 1.18.2、1.19.2 | 旧创造栏和按钮 |
| [legacy/classic](legacy/classic) | 1.18.2、1.19.2、1.19.4 | 界面绘制和方块材质类型 |
| [legacy/java17](legacy/java17) | 1.18.2 到 1.20.1 中的四版 | 旧版配方格式和接线交互 |
| [legacy/src](legacy/src) | 五个旧版 | 蓝晶粉线路、矿石生成参数 |
| [主工程 src](../src) | 以上目录未覆盖的内容 | 逻辑门、精铜丝配方和通用贴图 |

[构建脚本](legacy/build.gradle)把选中的文件放到各旧版本的 `build/merged`。[名称适配脚本](legacy/names.gradle)只在这个目录转换旧接口的名字和方法签名。不要直接改生成目录，重新构建会覆盖它。调整绘制方法或注册表调用后，请检查各版编译结果。

1.18.2 和 1.19.2 使用随包提供的蓝晶矿石贴图。资源包若更换了原版石头底色，这两版还需要分别替换模组的两张矿石贴图。

## 单独构建或启动一个版本

以 1.20.1 为例，在项目根目录打开 PowerShell。

```powershell
.\gradlew.bat -p versions\1.20.1 check build
.\gradlew.bat -p versions\1.20.1 runClient
```

第一条命令检查物品、配方、模块索引、矿石和装配台，生成的安装包在 `versions/1.20.1/build/libs`。带 `-sources` 的文件供阅读源码使用。第二条命令启动开发客户端，游戏数据在 `versions/1.20.1/run`。换版本时替换命令中的版本号即可。

要构建或启动 26.4，去掉命令中的 `-p versions\1.20.1`。
