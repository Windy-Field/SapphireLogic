# 第一课 · 让自己的模组跑起来

今天只做一件事，亲自改一条日志，再让 Minecraft 把它打印出来。完成后，你就走通了编辑、编译、加载和验证这四步。

## 1　打开工程

在 IntelliJ IDEA 中选择「文件 → 打开」，选中包含 `settings.gradle` 的仓库根目录。看到 Gradle 导入提示时，选用项目自带的 Gradle Wrapper。等右下角的同步任务结束。若仅以普通文件夹打开，右键根目录的 build.gradle，选择「关联 Gradle 项目」或「导入 Gradle 项目」。

在「文件 → 项目结构 → 项目 → SDK」中选择 JDK 25，并将「设置 → 构建、执行、部署 → 构建工具 → Gradle → Gradle JVM」设为同一个 JDK。Windows 用户也可以把 JDK 25 放进项目下的 `.tools/jdk-25`，`gradlew.bat` 会优先使用它。

## 2　认识两个文件

先打开 [fabric.mod.json](../src/main/resources/fabric.mod.json)。在 entrypoints 的 main 下找到 dev.sapphirelogic.SapphireLogic。Fabric 通过这个名字找到我们的类。

再打开 [SapphireLogic.java](../src/main/java/dev/sapphirelogic/SapphireLogic.java)。类名后面的 implements ModInitializer 表示这个类遵守 Fabric 的初始化接口。游戏加载模组时会调用 onInitialize 方法。里面的 LOGGER.info 会把双引号中的文字写到控制台和日志文件中。

## 3　运行与验证

如果上一次测试的游戏还在运行，先正常退出那个窗口。以下两种方法选一种即可。

- 在 IDEA 顶部选择「SapphireLogic - Client」并点击绿色运行按钮。也可以在右侧 Gradle 面板中展开 Tasks → fabric → runClient，双击运行。
- 在项目根目录打开 PowerShell，运行下面这一行命令。

```powershell
.\gradlew.bat runClient
```

进入主菜单后，在 IDEA 运行窗口或本地日志 `run/logs/latest.log` 搜索 SapphireLogic loaded!。这是我们自己的模组打印的文字。在游戏聊天框里看不到它。客户端运行时，Gradle 会持续等待，正常退出游戏后任务才结束。

第一次练习可以把 SapphireLogic loaded! 改成 Hello Minecraft!，保留双引号和行末的分号。按 Ctrl + S，重新启动开发客户端。在最新日志中找到 Hello Minecraft! 即完成练习。

开发实例使用单独的 run 目录。使用单人模式就能测试。在线账号服务可能返回 401，开发启动不会自动登录你的正式账号。

## 4　生成自己的模组文件

在项目根目录打开 PowerShell 并执行下面的命令。

```powershell
.\gradlew.bat build
```

看到 BUILD SUCCESSFUL 后，在 `build/libs` 中选择名称带 `basic` 或 `combined` 的一个安装包。带 `-sources` 的是源码包。开发时 IDEA 自动加载组合版，不要再把安装包复制到 `run/mods`。正式游玩时，在 26.4 Fabric 实例的 `mods` 目录放入所选的一个安装包和对应的 Fabric API。

## 5　以后在哪里改东西

| 位置 | 用途 |
| --- | --- |
| src/main/java | 生物行为、物品注册、游戏规则等公共代码 |
| src/client/java | 渲染、按键、界面等客户端代码 |
| src/main/resources | 模组说明、贴图、语言文件和手写数据 |
| src/itemGenerator/java | 构建时生成模型、配方、掉落物和服务索引 |
| src/verification/java | 构建时执行的功能检查 |
| gradle.properties | 游戏、模组和依赖版本，以及 Gradle 参数 |
| build.gradle | 编译、依赖和打包规则 |
| run | 开发实例的设置、测试世界和日志 |
| vanilla | 本机可选的原版资料目录，未随仓库上传 |
| .tools | 本机可选的工具目录，未随仓库上传 |

工程固定使用 Minecraft 26.4、Fabric Loader 0.20.1、Fabric API 0.169.3+26.4、Loom 1.19.7 和 Gradle 9.8.0。首次联网构建完成后，如果只改了本地 Java 代码又遇到网络问题，可以在构建命令后加 --offline，使用已有的依赖缓存。

参考 [Fabric 26.4 开发说明](https://fabricmc.net/2026/12/08/264.html)、[官方示例工程](https://github.com/FabricMC/fabric-example-mod/tree/26.4) 和 [Fabric 中文打包指南](https://docs.fabricmc.net/zh_cn/develop/getting-started/building-a-mod)。
