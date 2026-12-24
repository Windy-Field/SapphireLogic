# SapphireLogic · 蓝晶逻辑

从一颗蓝宝石开始，合成电路零件，铺设独立的蓝晶线路。

## 快速开始

准备 JDK 25，将 `JAVA_HOME` 指向 JDK 根目录。在仓库根目录执行以下命令，首次构建需要联网下载依赖。

| 操作 | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| 检查并打包 | `.\gradlew.bat check build` | `./gradlew check build` |
| 启动开发客户端 | `.\gradlew.bat runClient` | `./gradlew runClient` |

生成的模组在 `build/libs/sapphirelogic-0.1.0+26.4.jar`。在普通游戏实例中安装对应版本的 Fabric Loader 和 Fabric API，再将模组放进 `mods` 目录。Mod Menu 可选。

## 新命名空间

- 模组 ID 为 `sapphirelogic`，Java 根包为 `dev.sapphirelogic`。命令示例为 `/give @s sapphirelogic:sapphire_dust 16`。
- 本版直接使用新 ID，没有旧物品、方块或配方的映射，也不会复制旧配置。请使用新世界测试。用已有世界测试前先备份，直接在原存档上保存可能丢失旧物品和方块。
- 使用 IDEA 时重新加载 Gradle，运行 **SapphireLogic - Client**。资源包和数据包应使用新命名空间。

## Mod Menu 和物品提示

1. 在 IDEA 的 Gradle 面板重新加载工程，再运行 **SapphireLogic - Client**。开发客户端会自动加载 Mod Menu，避免在 `run/mods` 里再放一份。
2. 在主菜单点「模组」，搜索 **蓝晶逻辑** 或 **SapphireLogic**，选中后点击配置按钮。进入世界后也可以输入 `/sapphirelogic config`，这个入口无需安装 Mod Menu。
3. 打开「通用标签」并保存，把鼠标移到蓝宝石上，就能看到 `#c:gems/sapphire`。四项额外提示默认全部关闭，物品名称和自定义说明仍然保留。
4. 「恢复默认」只改当前页面的草稿，点「保存」才生效。「取消」或 Esc 会放弃本次改动。设置存放在游戏目录下的 `config/sapphirelogic-client.json`，开发时在 `run/config/`。

按 `F3 + H` 控制原版高级提示里的物品 ID 和组件数量。硬度、爆炸抗性、亮度和堆叠上限由模组自己的开关控制。如果旧版已经保存了开启状态，在 `/sapphirelogic config` 中关闭「方块属性」和「堆叠上限」并保存即可。

这些开关只改变本机物品提示，服务器上的配方、挖掘条件和堆叠数量保持原样。发布包不内置 Mod Menu，玩家可自行选装。开发时可以用 `.\gradlew.bat runClient -PwithModMenu=false` 测试无菜单环境。

### 新增提示开关

在客户端的 [content/config](src/client/java/dev/sapphirelogic/content/config) 目录复制 [StackLimit.java](src/client/java/dev/sapphirelogic/content/config/StackLimit.java)，改文件名和类名，保留 `implements TooltipFeature`。修改以下三个方法。

| 方法 | 要填的内容 |
| --- | --- |
| `key()` | 唯一且稳定的英文设置名，例如 `stack_limit` |
| `defaultEnabled()` | 首次运行时是否开启 |
| `append(...)` | 开启时追加到物品上的文字 |

在 [语言文件](src/main/resources/assets/sapphirelogic/lang) 中为新键补上中英文标题和说明，例如 `sapphirelogic.config.stack_limit` 和 `sapphirelogic.config.stack_limit.hint`。重新构建后按类名排序，每页四项，超出自动分页。复用的界面和存储工具位于 `src/client/java/dev/sapphirelogic/tools/config`，Mod Menu 的接口单独放在 `compat/modmenu`。

## 创造栏的类型与位置

每个栏写一行。用 `inTab(栏)` 放到栏尾，或用 `beforeItem(栏, 物品ID)`、`afterItem(栏, 物品ID)` 指定位置。例如 [SapphireDustItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java) 的 `dust.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone");` 把蓝晶粉排在红石粉后面。多栏示例见[物品属性速查表](src/main/java/dev/sapphirelogic/content/item/ItemProperties.md)。

注册表负责保存物品 ID。[CreativeTabOrder.java](src/main/java/dev/sapphirelogic/tools/item/CreativeTabOrder.java) 单独对创造栏排序。默认先按模块完整类名排序，再按每个模块调用 `items.add(...)` 的顺序排列。显式指定位置时，以指定位置为准。

## 蓝晶装配台

可以在创造模式「红石方块」或「功能方块」栏找到装配台，也可以在原版工作台按下图合成。

| 左 | 中 | 右 |
| --- | --- | --- |
| 空 | 蓝晶粉 | 空 |
| 精铜丝 | 工作台 | 精铜丝 |
| 石头 | 红石粉 | 石头 |

1. 右键打开装配台，默认给出与门。双输入门从上到下放蓝晶粉 ×2、精铜丝 ×1、蓝晶触点 ×3。用 Shift 点击背包材料可以自动放入。点击左上角的书本查看已有数量和需求量。点击右上角「真值表」查看当前成品的输入输出，点击「返回」恢复原来的拉杆位置。四位编译码器的表分四页，查表时左右箭头只翻表格，不切换成品。
2. 上方的 A 和下方的 B 一起选择门型，右侧 Y 决定是否取反。右侧指示灯显示 Y 的编码位。只看拉杆当前位置，操作顺序不会影响成品。例如默认是与门，直接拨动 Y 就选中与非门。
3. 单输入请点「切换到非门」。它只要两个触点，另两种材料用量不变。A 和 Y 自动保持相反。点「切回双输入」会恢复先前的三个拉杆位置。
4. 确认右侧的成品名后点「装配」。每次制作一个，取走成品后才能换门。关闭时会退回原料和未领取的成品，背包放不下的物品会掉在地上。重新打开从与门开始。

| A | B | Y = 0 | Y = 1 |
| --- | --- | --- | --- |
| 0 | 0 | 与门 AND | 与非门 NAND |
| 0 | 1 | 或门 OR | 或非门 NOR |
| 1 | 0 | 异或门 XOR | 同或门 XNOR |
| 1 | 1 | 与门 AND（备用编码） | 与非门 NAND（备用编码） |

所有门占一格，底板为 14×14×2 像素，前方的扁平指示灯显示输出状态。沿放置时玩家面朝的方向看，正前方是输出，左侧是 A，右侧是 B。非门只从后方输入。可以连接蓝晶粉、蓝晶电源和正对输入的其他门。信号变化后延迟一个游戏刻更新。装配台里的拉杆只控制正在编辑的成品。

[工作台扩展说明](lessons/Workbenches.md) 介绍了怎样修改用量、更换美术资源和添加新设备。

## 插口接线

蓝晶粉有两种用法。点普通支撑面会逐格铺粉，和以前一样自动连接。拿接线粉末或剪刀对准器件触点时，准星旁会出现端口名、方向、位宽和信号值。蓝宝石块的顶面仍能接线，但不显示白框和端口信息。移到插口以外，右键仍然操作原来的器件，例如打开装配台或切换转换方向。

1. 一位线拿蓝晶粉，四位线拿红石粉，右键第一个触点。可以先选输入，也可以先选输出。
2. 移动准星检查预览线。准星处的浅绿色表示可以接线，红色表示不能连接。点第二个端口完成接线。生存模式每根消耗一份对应的粉末，最长 32 格。潜行右键空气可以取消。
3. 手持剪刀，对准悬空线或贴地线的中段，看到红色高亮后右键，只剪断选中的一条。剪输入端也只断开这一条，剪输出端会拆掉该输出的全部分支。剪线、换材料或反转方向时，每条断开的线都掉落一份原来的粉末，创造模式也一样。直接拆掉设备仍只返还实际消耗的材料。
4. 地面、台阶侧壁、器件和接点沿用资源包里的红石粉线段与结点贴图，只有悬空段使用带铜箍的细绞线。蓝色表示一位，金色表示四位。可在资源包中用 `assets/sapphirelogic/textures/block/suspended_braid.png` 替换绞线贴图，左半是随信号染色的线芯，右半是铜箍。
5. 一根线只传递两个端点之间的信号。中间即使贴地、穿过其他线或跨过空隙，也不会自动合并。接线的输入忽略旁边的粉末，剪掉线后恢复原来的感应。输出可分接多路，每个输入只接一路。

线路可以跨过空隙，也可以沿连续台阶每次爬一格。遇到两格或更高的直墙时，两边都不能接线。接线失败会保留已选的端口，不消耗粉末。已经接好的线被墙挡住后会暂时断电，拆墙或改成台阶后自动恢复。

| 器件 | 可选位置 |
| --- | --- |
| 与、或、与非、或非、异或、同或门 | 左 A、右 B 可独立接线，也能直接铺粉。正面 Y 只显示亮灭，向前输出 |
| 非门 | 没有接线插口。后方输入，前方输出，直接铺粉或连接相邻器件 |
| 蓝晶拉杆、按钮 | 朝外表面中央的输出点，点击边缘仍可操作 |
| 蓝宝石块、蓝晶指示灯 | 顶面中央，分别为输出与输入 |
| 红蓝转换器 | 蓝端接单比特，红端可以接四位总线 |
| 信号接线端子 | 中央插口，潜行右键在红石和蓝晶间切换，普通右键切换收发方向 |
| 蓝晶编译码器 | 不设插口。沿用四侧蓝晶、底部红石和顶部显示屏 |

**小实验**　放两个蓝晶拉杆和一个与门。用蓝晶粉分别点击第一个拉杆的输出和与门 A，再接第二个拉杆和 B。在与门正前方铺一格蓝晶粉，紧接着放蓝晶灯。拨动两个拉杆时点底座边缘，或空手操作。两路都打开时灯才亮。

**已有连线**　原来接在 Y 或非门上的线仍能传输信号。想改用地面粉末时，先用剪刀右键原来的触点剪掉旧线，再沿对应方向铺粉。剪输出会一并移除该输出的全部分支。

**远距离红石**　在普通合成格放一份红石粉、一卷精铜丝、一颗金粒，做成一个信号接线端子。放两个端子，默认从红石读入，右键第二个端子外壳改为向红石输出。手持红石粉，依次右键两个中央触点。四边和底面均可接收或输出红石，多路输入时取最强的一路。总线上信号不衰减。例如输入 13，接收端紧邻的第一格红石粉也是 13，再向外铺才开始衰减。

**蓝晶接线**　空手或拿粉末潜行右键两个端子，切换到蓝晶模式。四边的触点变成蓝色，原来的收发方向保持不变。手持蓝晶粉依次右键两端中央。四边和安装底面都能收发信号，墙装时也保留原来的朝外连接。多路输入时，任意一路通电即可。蓝晶端子也能与拉杆、逻辑门输入等一位触点互接。

**看箭头接线**　四个箭头朝中心时，端子收集周围信号送入线缆。箭头朝外时，端子把线缆信号送到周围和底面。四边共用一个信号。把接收端贴到编码模式的蓝晶编译码器侧面，就能直接驱动该位。例如只接通标有 1 的一面，编译码器底部的红石粉就是 1。反过来，译码时用发线端贴住该位即可读出信号。

## 红石与蓝晶互转

在蓝晶装配台点标题旁的左右箭头选择设备。原料按左侧从上到下的顺序放入，取走成品再翻页。

| 装配成品 | 蓝晶粉 | 精铜丝 | 蓝晶触点 |
| --- | ---: | ---: | ---: |
| 红蓝转换器 `signal_bridge` | 2 | 2 | 2 |
| 蓝晶编译码器 `sapphire_codec` | 4 | 4 | 5 |

两者放置后默认译码，红石输入、蓝晶输出。空手右键切换成编码，蓝晶输入、红石输出。切换时先关闭原输出，一个游戏刻后读取新输入。两种粉末仍然独立。

**单比特**　薄板的蓝端指向放置时玩家面朝的方向，红端在背后。红端接收 1～15 时蓝端输出 1。反向时蓝端的 1 转成红石强度 15，断电输出 0。侧面不接线。

**四位**　编译码器占一格，底面是唯一的红石接口。顶面蓝色箭头向外表示译码，橙红色箭头向内表示编码。中央用一个十六进制数字显示强度，A～F 对应 10～15。侧面灯条显示对应位，端口随放置方向旋转。

| 放置时面朝北 | 北（前） | 西（左） | 南（后） | 东（右） |
| --- | ---: | ---: | ---: | ---: |
| 位权 | 8 | 4 | 2 | 1 |
| 红石强度 13 | 1 | 1 | 0 | 1 |

**试接 13**　先在下层从红石块连续铺三格红石粉，再把编译码器放在第三格粉的正上方。可以借旁边的方块侧面放置。四侧各放一盏蓝晶指示灯，8、4、1 亮，顶面显示 D。反向测试时拆掉原来的红石电源，保留底部粉末，把 8、4、1 三面换成蓝宝石块，空手右键切到编码，底部第一格粉末应为 13。引出更远的红石线仍会按原版规则衰减。

## 蓝晶电路的基础材料

在创造模式的「红石方块」栏中，每件模组物品都紧跟下表里的原版物品。

| 原版物品 | 紧随其后的模组物品 | 其他创造栏的位置 |
| --- | --- | --- |
| 红石粉 | 蓝晶粉 | |
| 红石块 | 蓝宝石块 | 建筑方块栏，钻石块之后 |
| 中继器 | 七种标准逻辑门 | |
| 比较器 | 红蓝转换器、蓝晶编译码器、信号接线端子 | |
| 拉杆 | 蓝晶拉杆 | |
| 石按钮 | 蓝晶按钮 | |
| 绊线钩 | 蓝晶触点 | |
| 线 | 精铜丝 | |
| 合成器 | 蓝晶装配台 | 功能方块栏，工作台之后 |
| 红石灯 | 蓝晶指示灯 | |
| 红石矿石 | 蓝宝石 | 原材料栏，钻石之后 |

蓝晶粉可以右键铺在地上，精铜丝用于合成蓝晶触点。非门用两个触点，双输入门用三个。

| 产物 | 合成摆法 |
| --- | --- |
| 蓝晶粉 ×4 | 一颗蓝宝石放在任意一格 |
| 蓝晶粉 ×2 | 紫水晶碎片和红石粉各一份，任意摆放 |
| 精铜丝 ×6 | 使用 3×3 工作台，中心放蓝晶粉，上下左右各放一块铜锭 |
| 蓝晶触点 ×1 | 蓝晶粉在上，精铜丝在同一列的下方 |

修改物品属性时，分别打开 [SapphireDustItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java)、[CopperWireItems.java](src/main/java/dev/sapphirelogic/content/item/CopperWireItems.java) 或 [SapphireContactItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireContactItems.java)。改材料数量和摆法时，在[配方目录](src/main/java/dev/sapphirelogic/content/recipe)按产物找到对应的文件。通用材料标签在 [SapphireLogicTags.java](src/main/java/dev/sapphirelogic/content/tag/SapphireLogicTags.java) 中设置。

### 蓝晶粉如何复用原版红石线

1. 在 [SapphireDustItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java) 里看 `dust.placeAs(new SapphireWireFactory());`。它为原有物品指定放置方式，物品和地面线路分别登记在各自的注册表，沿用同一个 ID `sapphirelogic:sapphire_dust`。
2. [SapphireWireBlock.java](src/main/java/dev/sapphirelogic/tools/wire/SapphireWireBlock.java) 使用 `Blocks.REDSTONE_WIRE` 判断底面能否支撑粉末。计算选框、旋转和镜像时，把四个连接方向临时交给原版红石线计算，世界里的线路仍然属于本模组。
3. [WireLayout.java](src/main/java/dev/sapphirelogic/tools/wire/WireLayout.java) 负责同类连线。试着在地面摆一个十字，拆掉一边，再沿一级台阶铺上去。拆掉支撑后粉末会脱落。

### 蓝晶线只有 0 和 1

[蓝晶线方块](src/main/java/dev/sapphirelogic/tools/wire/SapphireWireBlock.java) 用 `powered` 保存一位逻辑值。新铺的蓝晶线默认为 0。连接方向和开关分开保存，改变朝向时保留原来的开关。

| 值 | 方块状态 | 外观 |
| --- | --- | --- |
| 0 | `powered=false` | 深靛蓝，亮度为 0，不产生粒子 |
| 1 | `powered=true` | 亮蓝色，自发光并提供 7 级方块光照，偶尔扬起蓝色细粉 |

### 怎样点亮第一条蓝晶线

在平地上依次摆放蓝晶拉杆、几格蓝晶粉和一盏蓝晶指示灯，元件之间不要留空格。右键拉杆切换亮灭。把拉杆换成蓝宝石块就能保持常亮，换成蓝晶按钮则会发出短脉冲。

| 元件 | 制作方法 | 效果 |
| --- | --- | --- |
| 蓝宝石块 `sapphire_block` | 九颗蓝宝石铺满工作台 | 复用已有方块，六面持续输出 1 |
| 蓝晶拉杆 `sapphire_lever` | 一个原版拉杆和一个蓝晶触点，无序 | 右键开关，可装在地面、墙壁或天花板 |
| 蓝晶按钮 `sapphire_button` | 一个原版石按钮和一个蓝晶触点，无序 | 接通 20 个游戏刻，按正常游戏速度约一秒 |
| 蓝晶指示灯 `sapphire_lamp` | 工作台中心放荧石块，上下左右各放一份蓝晶粉 | 任意面收到 1 即亮，照明等级 15，断电后延迟 4 个游戏刻熄灭 |

要测试与门，让两个蓝晶拉杆分别沿独立的蓝晶线接到左右触点，再从正前方沿地面铺蓝晶粉到蓝晶指示灯。不要让两条输入线碰在一起，否则它们会合并，只要任意一个开关打开，两侧就都能读到 1。

蓝晶粉只在已加载的区块内传递信号，拉杆变化会立即更新整段粉线，没有逐格延时或距离衰减。逻辑门和指示灯保留自身延时。灯不会充当电源。跨颜色转换信号请使用红蓝转换器或编译码器。存档里原有的蓝宝石块会自动成为电源，手动写入粉末的 `powered` 值会在重算时被真实供电状态覆盖。

在 [SapphireDustAppearance.java](src/main/java/dev/sapphirelogic/tools/wire/SapphireDustAppearance.java) 中调整 `OFF_COLOR` 和 `ON_COLOR` 两种颜色。`CHANCE` 控制客户端随机选中已激活线路后扬起细粉的概率。[SapphireDustTint.java](src/client/java/dev/sapphirelogic/tools/wire/SapphireDustTint.java) 根据开关选择颜色。

## 新增一个系列

在 `src/main/java/dev/sapphirelogic/content/` 下新建实现对应接口的 Java 类，Gradle 会在构建时自动登记。完整示例见[不改旧清单添加黄玉](lessons/Modules.md)。现有蓝晶系列的属性、贴图和配方仍在各自的文件中维护。

## 第三课 · 蓝宝石块

打开 [SapphireBlocks.java](src/main/java/dev/sapphirelogic/content/block/SapphireBlocks.java) 设置方块。背包堆叠用 `sapphireBlock.item.stacksTo(16);`，放置后发光用 `sapphireBlock.lightLevel(12);`。把贴图放进 `src/main/resources/assets/sapphirelogic/textures/block/`，同一个方块不用再到物品清单登记。见[第三课讲义](lessons/SapphireBlock.md)。

背包默认显示方块的立体模型。需要平面图标时，在 `src/main/resources/assets/sapphirelogic/textures/item/` 下放一张以方块 ID 命名的 PNG，例如 `sapphire_lever.png`。重新构建后，手持和背包使用这张图，放到地上仍使用原来的方块模型。

查看[方块属性速查表](src/main/java/dev/sapphirelogic/content/block/BlockProperties.md)，可以设置弹跳、滑动、下落、活塞反应、采集等级等属性。

## 自定义工作台和熔炉配方

每个产物单独一个文件。合成蓝宝石块看 [SapphireBlockRecipes.java](src/main/java/dev/sapphirelogic/content/recipe/SapphireBlockRecipes.java)，拆回蓝宝石看 [SapphireRecipes.java](src/main/java/dev/sapphirelogic/content/recipe/SapphireRecipes.java)。两种蓝晶粉配方都在 [SapphireDustRecipes.java](src/main/java/dev/sapphirelogic/content/recipe/SapphireDustRecipes.java)。每条配方先用 `new` 创建，填好材料，最后用 `book.add(...)` 登记。详见[配方教程](src/main/java/dev/sapphirelogic/content/recipe/Recipes.md)。

运行开发客户端后，用 `/give @s sapphirelogic:sapphire_block 1` 获取方块，或者在工作台放满九颗蓝宝石。生存模式用铁镐或更高级的镐采集。

## 在一个地方设置物品的贴图、名称和属性

查看 [物品属性速查表](src/main/java/dev/sapphirelogic/content/item/ItemProperties.md)，可以直接复制闪光、说明、食物、耐久和攻击等设置。

普通物品图标使用 16×16 画布，先对照同类原版物品的轮廓大小，再画细节。蓝晶粉的图案占 12×11 像素，蓝晶拉杆占 2×10，蓝宝石占 12×13，其余区域留透明。最后在创造栏里把它们和参照物并排看一遍。

1. 把 PNG 放进 `src/main/resources/assets/sapphirelogic/textures/item/`，例如 `topaz.png`。
2. 参考 [SapphireItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireItems.java) 新建 TopazItems.java。保留包名和接口，在 define 方法里写 `items.add("topaz.png", "黄玉", "Topaz");`。不要复制蓝宝石的登记语句。
3. 保存后重新运行 **SapphireLogic - Client** 或执行 `.\gradlew.bat build`。进入创造模式「原材料」栏，或用 `/give @s sapphirelogic:topaz 1` 验证。

不同模块按完整类名排序，模块内按 `add` 顺序排列。蓝宝石的上限由 `sapphire.stacksTo(64);` 设置。普通材料的注册、模型和翻译都会自动完成，不用再改 ModItems。详见[第二课讲义](lessons/Sapphire.md)。

## 在 IDEA 里找代码

在 `src/main/java/dev/sapphirelogic/` 下，日常添加内容进 `content`，查看工具实现进 `tools`。两个目录都按功能分类。

| 想做的事 | 打开哪个文件 |
| --- | --- |
| 按产物查找或新增配方 | [content/recipe/Recipes.md](src/main/java/dev/sapphirelogic/content/recipe/Recipes.md) |
| 添加方块、改硬度和亮度、设置压缩材料 | [content/block/SapphireBlocks.java](src/main/java/dev/sapphirelogic/content/block/SapphireBlocks.java) |
| 看方块属性的可选范围 | [tools/block/BlockDefinition.java](src/main/java/dev/sapphirelogic/tools/block/BlockDefinition.java) |
| 看世界方块与背包物品的注册过程 | [tools/block/ModBlocks.java](src/main/java/dev/sapphirelogic/tools/block/ModBlocks.java) |
| 添加材料、改贴图或属性、调整创造栏顺序 | [content/item/SapphireItems.java](src/main/java/dev/sapphirelogic/content/item/SapphireItems.java) |
| 查有哪些属性可以设置，数值有什么限制 | [tools/item/ItemDefinition.java](src/main/java/dev/sapphirelogic/tools/item/ItemDefinition.java) |
| 查看游戏怎么注册物品 | [tools/item/ModItems.java](src/main/java/dev/sapphirelogic/tools/item/ModItems.java) |
| 查模组启动时调用了哪些模块 | [SapphireLogic.java](src/main/java/dev/sapphirelogic/SapphireLogic.java) |

[ResourceGenerator.java](src/itemGenerator/java/dev/sapphirelogic/tools/ResourceGenerator.java) 负责模型和翻译，[BlockDataGenerator.java](src/itemGenerator/java/dev/sapphirelogic/tools/block/BlockDataGenerator.java) 负责掉落和挖掘要求，[TagGenerator.java](src/itemGenerator/java/dev/sapphirelogic/tools/tag/TagGenerator.java) 统一写出物品和方块标签，[RecipeGenerator.java](src/itemGenerator/java/dev/sapphirelogic/tools/recipe/RecipeGenerator.java) 负责配方和解锁条件。它们只在构建时运行。

## 第二课 · 添加蓝宝石

工程已经包含第二课的示例。在 [蓝宝石讲义](lessons/Sapphire.md) 里，从原版钻石开始读，跟着注册过程找到物品栏、名称和贴图。用创造模式测试后，再尝试修改堆叠上限。第一课的启动和打包步骤仍然适用。

## 第一课 · 让自己的模组跑起来

今天只做一件事，亲自改一条日志，再让 Minecraft 把它打印出来。完成后，你就走通了编辑、编译、加载和验证这四步。

### 1　打开工程

在 IntelliJ IDEA 中选择「文件 → 打开」，选中包含 `settings.gradle` 的仓库根目录。看到 Gradle 导入提示时，选用项目自带的 Gradle Wrapper。等右下角的同步任务结束。若仅以普通文件夹打开，右键根目录的 build.gradle，选择「关联 Gradle 项目」或「导入 Gradle 项目」。

在「文件 → 项目结构 → 项目 → SDK」中选择 JDK 25，并将「设置 → 构建、执行、部署 → 构建工具 → Gradle → Gradle JVM」设为同一个 JDK。Windows 用户也可以把 JDK 25 放进项目下的 `.tools/jdk-25`，`gradlew.bat` 会优先使用它。

### 2　认识两个文件

先打开 [fabric.mod.json](src/main/resources/fabric.mod.json)。在 entrypoints 的 main 下找到 dev.sapphirelogic.SapphireLogic。Fabric 通过这个名字找到我们的类。

再打开 [SapphireLogic.java](src/main/java/dev/sapphirelogic/SapphireLogic.java)。类名后面的 implements ModInitializer 表示这个类遵守 Fabric 的初始化接口。游戏加载模组时会调用 onInitialize 方法。里面的 LOGGER.info 会把双引号中的文字写到控制台和日志文件中。

### 3　运行与验证

如果上一次测试的游戏还在运行，先正常退出那个窗口。以下两种方法选一种即可。

- 在 IDEA 顶部选择「SapphireLogic - Client」并点击绿色运行按钮。也可以在右侧 Gradle 面板中展开 Tasks → fabric → runClient，双击运行。
- 在项目根目录打开 PowerShell，运行下面这一行命令。

```powershell
.\gradlew.bat runClient
```

进入主菜单后，在 IDEA 运行窗口或 本地日志 `run/logs/latest.log` 搜索 SapphireLogic loaded!。这是我们自己的模组打印的文字。在游戏聊天框里看不到它。客户端运行时，Gradle 会持续等待，正常退出游戏后任务才结束。

第一次练习：把 SapphireLogic loaded! 改成 Hello Minecraft!，保留双引号和行末的分号。按 Ctrl + S，重新启动开发客户端。在最新日志中找到 Hello Minecraft! 即完成练习。

开发实例使用单独的 run 目录。使用单人模式就能测试。在线账号服务可能返回 401，开发启动不会自动登录你的正式账号。客户端专用代码和资源还没有添加时，也可能看到关于 build/classes/java/client 和 build/resources/client 目录不存在的警告。

### 4　生成自己的模组文件

在项目根目录打开 PowerShell 并执行下面的命令。

```powershell
.\gradlew.bat build
```

看到 BUILD SUCCESSFUL 后，在 build\libs 里找 sapphirelogic-0.1.0+26.4.jar。带 -sources 的是源码包。调试时工程会自动加载模组，不要把生成的 JAR 再复制进 run\mods。正式游戏里测试时，选用 26.4 的 Fabric 实例，并在其 mods 目录放入模组和兼容的 Fabric API。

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
