# RubyLogic · 红晶逻辑

从一颗红晶开始，合成电路零件，铺设独立的红晶线路。工程适用于 Minecraft Java 版 26.4、Fabric 和 Java 25。

## 快速开始

准备 JDK 25，将 `JAVA_HOME` 指向 JDK 根目录。在仓库根目录执行以下命令，首次构建需要联网下载依赖。

| 操作 | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| 检查并打包 | `.\gradlew.bat check build` | `./gradlew check build` |
| 启动开发客户端 | `.\gradlew.bat runClient` | `./gradlew runClient` |

生成的模组在 `build/libs/rubylogic-0.1.0+26.4.jar`。在普通游戏实例中安装对应版本的 Fabric Loader 和 Fabric API，再将模组放进 `mods` 目录。Mod Menu 可选。

## 从旧版升级

- 使用启动器时，先备份旧世界，退出游戏后用 `rubylogic-0.1.0+26.4.jar` 替换 `firstmod-0.1.0.jar`。同一实例里只保留新版。用 IDEA 开发时无需复制 JAR，重新加载 Gradle 工程后运行 **RubyLogic - Client**。
- Java 根包改为 `dev.rubylogic`。新命令和数据包请使用 `rubylogic:`，例如 `/give @s rubylogic:ruby_dust 16`。
- [旧存档兼容](src/main/java/dev/rubylogic/compat/LegacyContent.java) 为旧版的五个物品和两种方块登记别名。加载旧世界后请用新版继续游玩。需要退回旧版时，请使用升级前的备份。
- 首次启动时，如果游戏目录中只有 `config/firstmod-client.json`，会将它复制到 `config/rubylogic-client.json`。已经存在的新配置优先。旧文件保持不变。
- 自制资源包、数据包和命令方块中写死的旧命名空间需要单独更新。[配方书迁移](src/main/java/dev/rubylogic/compat/LegacyRecipes.java) 会把已有的六种配方解锁记录映射到新 ID。

## Mod Menu 和物品提示

1. 在 IDEA 的 Gradle 面板重新加载工程，再运行 **RubyLogic - Client**。开发客户端会自动加载 Mod Menu，避免在 `run/mods` 里再放一份。
2. 在主菜单点「模组」，搜索 **红晶逻辑** 或 **RubyLogic**，选中后点击配置按钮。进入世界后也可以输入 `/rubylogic config`，这个入口无需安装 Mod Menu。
3. 打开「通用标签」并保存，把鼠标移到红晶上，就能看到 `#c:gems/ruby`。四项额外提示默认全部关闭，物品名称和自定义说明仍然保留。
4. 「恢复默认」只改当前页面的草稿，点「保存」才生效。「取消」或 Esc 会放弃本次改动。设置存放在游戏目录下的 `config/rubylogic-client.json`，开发时在 `run/config/`。

按 `F3 + H` 控制原版高级提示里的物品 ID 和组件数量。硬度、爆炸抗性、亮度和堆叠上限由模组自己的开关控制。如果旧版已经保存了开启状态，在 `/rubylogic config` 中关闭「方块属性」和「堆叠上限」并保存即可。

这些开关只改变本机物品提示，服务器上的配方、挖掘条件和堆叠数量保持原样。发布包不内置 Mod Menu，玩家可自行选装。开发时可以用 `.\gradlew.bat runClient -PwithModMenu=false` 测试无菜单环境。

### 新增提示开关

在客户端的 [content/config](src/client/java/dev/rubylogic/content/config) 目录复制 [StackLimit.java](src/client/java/dev/rubylogic/content/config/StackLimit.java)，改文件名和类名，保留 `implements TooltipFeature`。修改以下三个方法。

| 方法 | 要填的内容 |
| --- | --- |
| `key()` | 唯一且稳定的英文设置名，例如 `stack_limit` |
| `defaultEnabled()` | 首次运行时是否开启 |
| `append(...)` | 开启时追加到物品上的文字 |

在 [语言文件](src/main/resources/assets/rubylogic/lang) 中为新键补上中英文标题和说明，例如 `rubylogic.config.stack_limit` 和 `rubylogic.config.stack_limit.hint`。重新构建后按类名排序，每页四项，超出自动分页。复用的界面和存储工具位于 `src/client/java/dev/rubylogic/tools/config`，Mod Menu 的接口单独放在 `compat/modmenu`。

## 创造栏的类型与位置

每个栏写一行。用 `inTab(栏)` 放到栏尾，或用 `beforeItem(栏, 物品ID)`、`afterItem(栏, 物品ID)` 指定位置。例如 [RubyLogicItems.java](src/main/java/dev/rubylogic/content/item/RubyLogicItems.java) 的 `dust.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone");` 把红晶粉排在红石粉后面。多栏示例见[物品属性速查表](src/main/java/dev/rubylogic/content/item/ItemProperties.md)。

注册表负责保存物品 ID。[CreativeTabOrder.java](src/main/java/dev/rubylogic/tools/item/CreativeTabOrder.java) 单独对创造栏排序。默认先按模块完整类名排序，再按每个模块调用 `items.add(...)` 的顺序排列。显式指定位置时，以指定位置为准。

## 红晶电路的基础材料

创造模式下打开「红石方块」，原版红石粉后面依次是红晶粉、精铜丝、红晶触点、红晶和红晶块。红晶还在「原材料」栏的钻石之后，红晶块还在「建筑方块」栏的钻石块之后。红晶粉可以右键铺在地上，精铜丝用于合成红晶触点。触点目前没有下游配方。

| 产物 | 背包 2×2 合成栏中的摆法 |
| --- | --- |
| 红晶粉 ×4 | 一颗红晶放在任意一格 |
| 红晶粉 ×2 | 紫水晶碎片和红石粉各一份，任意摆放 |
| 精铜丝 ×6 | 两块铜锭放在对角的两格里 |
| 红晶触点 ×1 | 红晶粉在上，精铜丝在同一列的下方 |

改名称、贴图、堆叠和说明时看 [RubyLogicItems.java](src/main/java/dev/rubylogic/content/item/RubyLogicItems.java)。改材料数量和摆法时看 [RubyLogicRecipes.java](src/main/java/dev/rubylogic/content/recipe/RubyLogicRecipes.java)。通用材料标签在 [RubyLogicTags.java](src/main/java/dev/rubylogic/content/tag/RubyLogicTags.java) 中设置。

### 红晶粉如何复用原版红石线

1. 在 [RubyLogicItems.java](src/main/java/dev/rubylogic/content/item/RubyLogicItems.java) 里看 `dust.placeAs(new RubyWireFactory());`。它为原有物品指定放置方式，物品和地面线路分别登记在各自的注册表，沿用同一个 ID `rubylogic:ruby_dust`。
2. [RubyWireBlock.java](src/main/java/dev/rubylogic/tools/wire/RubyWireBlock.java) 使用 `Blocks.REDSTONE_WIRE` 判断底面能否支撑粉末。计算选框、旋转和镜像时，把四个连接方向临时交给原版红石线计算，世界里的线路仍然属于本模组。
3. [WireLayout.java](src/main/java/dev/rubylogic/tools/wire/WireLayout.java) 负责同类连线。试着在地面摆一个十字，拆掉一边，再沿一级台阶铺上去。拆掉支撑后粉末会脱落。

### 红晶线只有 0 和 1

[红晶线方块](src/main/java/dev/rubylogic/tools/wire/RubyWireBlock.java) 用 `powered` 保存一位逻辑值。新铺的红晶线默认为 0。连接方向和开关分开保存，改变朝向时保留原来的开关。

| 值 | 方块状态 | 外观 |
| --- | --- | --- |
| 0 | `powered=false` | 暗酒红，不产生粒子 |
| 1 | `powered=true` | 亮晶红，端点和分支露出浅色晶粒，偶尔扬起细粉 |

要试看单格激活效果，在有命令权限的测试世界里站到平坦的空地上，对着脚下的支撑方块使用 `/setblock ~ ~ ~ rubylogic:ruby_dust[powered=true]`，然后退后观察。选择没有其他方块占用的落点。这条命令只设置一格，尚未实现信号传播，也不会由旁边的原版红石自动激活。

在 [RubyDustAppearance.java](src/main/java/dev/rubylogic/tools/wire/RubyDustAppearance.java) 中调整 `OFF_COLOR` 和 `ON_COLOR` 两种颜色。`CHANCE` 控制客户端随机选中已激活线路后扬起细粉的概率。[RubyDustTint.java](src/client/java/dev/rubylogic/tools/wire/RubyDustTint.java) 根据开关选择颜色。

## 新增一个系列

在 `src/main/java/dev/rubylogic/content/` 下新建实现对应接口的 Java 类，Gradle 会在构建时自动登记。完整示例见[不改旧清单添加蓝宝石](lessons/Modules.md)。现有红晶系列的属性、贴图和配方仍在各自的文件中维护。

## 第三课 · 红晶块

打开 [RubyBlocks.java](src/main/java/dev/rubylogic/content/block/RubyBlocks.java) 设置方块。背包堆叠用 `rubyBlock.item.stacksTo(16);`，放置后发光用 `rubyBlock.lightLevel(12);`。把贴图放进 `src/main/resources/assets/rubylogic/textures/block/`，同一个方块不用再到物品清单登记。见[第三课讲义](lessons/RubyBlock.md)。

查看[方块属性速查表](src/main/java/dev/rubylogic/content/block/BlockProperties.md)，可以设置弹跳、滑动、下落、活塞反应、采集等级等属性。

## 自定义工作台和熔炉配方

打开 [RubyRecipes.java](src/main/java/dev/rubylogic/content/recipe/RubyRecipes.java) 查看红晶块的压缩与拆解。其他系列可以单独实现 RecipeModule。详见[配方教程](src/main/java/dev/rubylogic/content/recipe/Recipes.md)。

运行开发客户端后，用 `/give @s rubylogic:ruby_block 1` 获取方块，或者在工作台放满九颗红晶。生存模式用铁镐或更高级的镐采集。

## 在一个地方设置物品的贴图、名称和属性

查看 [物品属性速查表](src/main/java/dev/rubylogic/content/item/ItemProperties.md)，可以直接复制闪光、说明、食物、耐久和攻击等设置。

1. 把 PNG 放进 `src/main/resources/assets/rubylogic/textures/item/`，例如 `sapphire.png`。
2. 参考 [RubyItems.java](src/main/java/dev/rubylogic/content/item/RubyItems.java) 新建 SapphireItems.java。保留包名和接口，在 define 方法里写 `items.add("sapphire.png", "蓝宝石", "Sapphire");`。不要复制红晶的登记语句。
3. 保存后重新运行 **RubyLogic - Client** 或执行 `.\gradlew.bat build`。进入创造模式「原材料」栏，或用 `/give @s rubylogic:sapphire 1` 验证。

不同模块按完整类名排序，模块内按 `add` 顺序排列。红晶的上限由 `ruby.stacksTo(64);` 设置。普通材料的注册、模型和翻译都会自动完成，不用再改 ModItems。详见[第二课讲义](lessons/Ruby.md)。

## 在 IDEA 里找代码

在 `src/main/java/dev/rubylogic/` 下，日常添加内容进 `content`，查看工具实现进 `tools`。两个目录都按功能分类。

| 想做的事 | 打开哪个文件 |
| --- | --- |
| 自定义工作台和熔炉配方 | [content/recipe/RubyRecipes.java](src/main/java/dev/rubylogic/content/recipe/RubyRecipes.java) |
| 添加方块、改硬度和亮度、设置压缩材料 | [content/block/RubyBlocks.java](src/main/java/dev/rubylogic/content/block/RubyBlocks.java) |
| 看方块属性的可选范围 | [tools/block/BlockDefinition.java](src/main/java/dev/rubylogic/tools/block/BlockDefinition.java) |
| 看世界方块与背包物品的注册过程 | [tools/block/ModBlocks.java](src/main/java/dev/rubylogic/tools/block/ModBlocks.java) |
| 添加材料、改贴图或属性、调整创造栏顺序 | [content/item/RubyItems.java](src/main/java/dev/rubylogic/content/item/RubyItems.java) |
| 查有哪些属性可以设置，数值有什么限制 | [tools/item/ItemDefinition.java](src/main/java/dev/rubylogic/tools/item/ItemDefinition.java) |
| 查看游戏怎么注册物品 | [tools/item/ModItems.java](src/main/java/dev/rubylogic/tools/item/ModItems.java) |
| 查模组启动时调用了哪些模块 | [RubyLogic.java](src/main/java/dev/rubylogic/RubyLogic.java) |

[ResourceGenerator.java](src/itemGenerator/java/dev/rubylogic/tools/ResourceGenerator.java) 负责模型和翻译，[BlockDataGenerator.java](src/itemGenerator/java/dev/rubylogic/tools/block/BlockDataGenerator.java) 负责掉落和挖掘要求，[TagGenerator.java](src/itemGenerator/java/dev/rubylogic/tools/tag/TagGenerator.java) 统一写出物品和方块标签，[RecipeGenerator.java](src/itemGenerator/java/dev/rubylogic/tools/recipe/RecipeGenerator.java) 负责配方和解锁条件。它们只在构建时运行。

## 第二课 · 添加红晶

工程已经包含第二课的示例。在 [红晶讲义](lessons/Ruby.md) 里，从原版钻石开始读，跟着注册过程找到物品栏、名称和贴图。用创造模式测试后，再尝试修改堆叠上限。第一课的启动和打包步骤仍然适用。

## 第一课 · 让自己的模组跑起来

今天只做一件事，亲自改一条日志，再让 Minecraft 把它打印出来。完成后，你就走通了编辑、编译、加载和验证这四步。

### 1　打开工程

在 IntelliJ IDEA 中选择「文件 → 打开」，选中包含 `settings.gradle` 的仓库根目录。看到 Gradle 导入提示时，选用项目自带的 Gradle Wrapper。等右下角的同步任务结束。若仅以普通文件夹打开，右键根目录的 build.gradle，选择「关联 Gradle 项目」或「导入 Gradle 项目」。

在「文件 → 项目结构 → 项目 → SDK」中选择 JDK 25，并将「设置 → 构建、执行、部署 → 构建工具 → Gradle → Gradle JVM」设为同一个 JDK。Windows 用户也可以把 JDK 25 放进项目下的 `.tools/jdk-25`，`gradlew.bat` 会优先使用它。

### 2　认识两个文件

先打开 [fabric.mod.json](src/main/resources/fabric.mod.json)。在 entrypoints 的 main 下找到 dev.rubylogic.RubyLogic。Fabric 通过这个名字找到我们的类。

再打开 [RubyLogic.java](src/main/java/dev/rubylogic/RubyLogic.java)。类名后面的 implements ModInitializer 表示这个类遵守 Fabric 的初始化接口。游戏加载模组时会调用 onInitialize 方法。里面的 LOGGER.info 会把双引号中的文字写到控制台和日志文件中。

### 3　运行与验证

如果上一次测试的游戏还在运行，先正常退出那个窗口。以下两种方法选一种即可。

- 在 IDEA 顶部选择「RubyLogic - Client」并点击绿色运行按钮。也可以在右侧 Gradle 面板中展开 Tasks → fabric → runClient，双击运行。
- 在项目根目录打开 PowerShell，运行下面这一行命令。

```powershell
.\gradlew.bat runClient
```

进入主菜单后，在 IDEA 运行窗口或 本地日志 `run/logs/latest.log` 搜索 RubyLogic loaded!。这是我们自己的模组打印的文字。在游戏聊天框里看不到它。客户端运行时，Gradle 会持续等待，正常退出游戏后任务才结束。

第一次练习：把 RubyLogic loaded! 改成 Hello Minecraft!，保留双引号和行末的分号。按 Ctrl + S，重新启动开发客户端。在最新日志中找到 Hello Minecraft! 即完成练习。

开发实例使用单独的 run 目录。使用单人模式就能测试。在线账号服务可能返回 401，开发启动不会自动登录你的正式账号。客户端专用代码和资源还没有添加时，也可能看到关于 build/classes/java/client 和 build/resources/client 目录不存在的警告。

### 4　生成自己的模组文件

在项目根目录打开 PowerShell 并执行下面的命令。

```powershell
.\gradlew.bat build
```

看到 BUILD SUCCESSFUL 后，在 build\libs 里找 rubylogic-0.1.0+26.4.jar。带 -sources 的是源码包。调试时工程会自动加载模组，不要把生成的 JAR 再复制进 run\mods。正式游戏里测试时，选用 26.4 的 Fabric 实例，并在其 mods 目录放入模组和兼容的 Fabric API。

### 5　以后在哪里改东西

| 位置 | 用途 |
| --- | --- |
| src/main/java | 生物行为、物品注册、游戏规则等公共代码 |
| src/client/java | 渲染、按键、界面等客户端代码 |
| src/main/resources | 模组说明、贴图、语言文件、合成配方 |
| gradle.properties | 游戏、模组和依赖版本，以及 Gradle 参数 |
| build.gradle | 编译、依赖和打包规则 |
| run | 开发实例的设置、测试世界和日志 |
| vanilla | 本机可选的原版资料目录，未随仓库上传 |
| .tools | 本机可选的工具目录，未随仓库上传 |

工程固定使用 Minecraft 26.4、Fabric Loader 0.20.1、Fabric API 0.169.3+26.4、Loom 1.19.7 和 Gradle 9.8.0。首次联网构建完成后，如果只改了本地 Java 代码又遇到网络问题，可以在构建命令后加 --offline，使用已有的依赖缓存。

参考 [Fabric 26.4 开发说明](https://fabricmc.net/2026/12/08/264.html)、[官方示例工程](https://github.com/FabricMC/fabric-example-mod/tree/26.4) 和 [Fabric 中文打包指南](https://docs.fabricmc.net/zh_cn/develop/getting-started/building-a-mod)。
