# 第二课 · 从钻石到蓝宝石

如果只想加普通材料，直接看第 3 节。要了解注册过程，可以将 `src/main/java/dev/sapphirelogic/tools/item/ModItems.java` 和原版 `Items.java` 并排打开。

**本课目标**　注册 `sapphirelogic:sapphire`，给它一张贴图和两个语言版本，再把它放进模组的「自然与装饰」栏。最后修改它的堆叠上限，验证自己的改动。

## 1　先看钻石

原版源码没有随仓库上传。可在 IDEA 的外部库中按类名查找，或使用你本机的 `vanilla/client/net/minecraft` 目录。用 Ctrl + F 搜索表中的文字，行号仅供参考。

| 文件与行号 | 搜索内容 | 观察重点 |
| --- | --- | --- |
| `world/item/Items.java` 第 1603 行 | `Item DIAMOND =` | 钻石的类型是普通 Item。trimMaterial 额外指定它可以用作盔甲纹饰材料 |
| `references/ItemIds.java` 第 61、479 行 | `DIAMOND =` 和 `create(final String name)` | 默认命名空间 minecraft 加上 diamond，得到 minecraft:diamond |
| `world/item/Items.java` 第 3054、3078 行 | `properties.setId(id)` | 两参数版本转到三参数版本。先给属性设置键，再创建物品，最后写入物品注册表 |
| `world/item/CreativeModeTabs.java` 第 1403 行 | `ingredients.accept(Items.DIAMOND)` | 游戏在这里决定钻石在「原材料」栏中的位置 |

**读懂一处简写**　原版使用 `Item::new` 把构造方法交给注册函数。读到后面的 `itemFactory.apply(...)` 时，可以理解成「用刚准备好的属性创建物品」。我们的代码直接写出创建过程。原版的 `registerItem` 是私有方法，所以模组自己调用公开的注册接口。

## 2　沿着模组入口读一遍

依次打开 [SapphireLogic.java](../src/main/java/dev/sapphirelogic/SapphireLogic.java) 和 [ModItems.java](../src/main/java/dev/sapphirelogic/tools/item/ModItems.java)。

### 哪些写法可以沿用？

| 代码里的标记 | 对应位置 | 再加一种普通材料时怎么做 |
| --- | --- | --- |
| 【接口固定】 | `onInitialize()`、`modifyOutput(FabricCreativeModeTabOutput output)` | 这两个方法实现 Fabric 接口。保持方法名、参数类型和返回类型不变，方法体可以改 |
| 【可复用】 | 两个 `registerItem` 重载和 `initialize()` | 注册逻辑共用，同一栏的事件只需注册一次 |
| 【蓝宝石示例】 | [SapphireItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireItems.java) | 每种材料写一次 `add`，要改的属性紧跟在它下面 |

例如创建独立的黄玉模块后，在 `define` 方法里写 `items.add("topaz.png");`。程序会自动注册黄玉。未指定分组时，它在「蓝晶电路」的材料组末尾。宝石类物品可以像蓝宝石一样选择 `CreativeSection.MINERALS`，归入「自然与装饰」。

### 名称、贴图和属性写在一起

查看[物品属性速查表](../src/main/java/dev/sapphirelogic/content/item/ItemProperties.md)了解每个方法的参数和使用限制。

普通材料一行 `items.add("topaz.png", "黄玉", "Topaz");` 就够了。若要单独设置属性，改用下面这组写法，同一个物品只登记一次。

```java
// 把 add 返回的这份设置取名为 topaz，后面几行只影响黄玉
ItemDefinition topaz = items.add("topaz.png", "黄玉", "Topaz");
topaz.stacksTo(32);
topaz.fireResistant();
topaz.rarity(ItemDefinition.Rarity.EPIC);
```

上面的黄玉每组 32 个、掉落后防火，名字为浅紫色。按需保留属性行。稀有度可以选 COMMON、UNCOMMON、RARE、EPIC。若需要耐久度，可以用 `topaz.durability(200);` 替换堆叠设置，有耐久的物品每格只能放一个。

蓝宝石和黄玉的写法相同。`ItemDefinition sapphire = items.add("sapphire.png", "蓝宝石", "Sapphire");` 中的 `sapphire` 是局部变量，方便下一行用 `sapphire.stacksTo(64);` 设置数量。`add` 已经把这份设置存进清单，所以离开 define 方法后游戏仍然能读取它。

### 运行时的调用顺序

1. Fabric 调用 `SapphireLogic.onInitialize()`，创建物品和方块共用的 `CreativeTabOrder`。
2. `ModItems.initialize(tabs)` 加载所有物品模块，按登记顺序读取每份物品设置。
3. 普通物品调用单参数的 `registerItem`，指定过属性的物品会先创建自己的 `Item.Properties`，再调用双参数版本。能铺设的材料使用 `registerPlaceable`。
4. `Registry.register` 将物品写进游戏注册表。蓝宝石的 ID 仍是 `sapphirelogic:sapphire`。
5. `tabs.add(definition, item)` 记录创造栏类型和位置。方块物品也会走这一步。
6. `tabs.register()` 按栏目生成各自的物品清单，蓝晶逻辑的物品只进入模组栏目。

先想一想，为什么注册只做一次，而创造栏里的排列可以重复构建？因为注册表决定游戏里有哪些物品，创造栏只负责把已有物品展示给玩家。

## 3　只放贴图并登记一次

先把贴图放在 `src/main/resources/assets/sapphirelogic/textures/item/` 下。然后打开 [SapphireItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireItems.java)，参照它创建 `TopazItems.java`，在新类的 `define(ItemCatalog items)` 里选一种写法。

- `items.add("topaz.png");` 只填贴图路径，两种语言都显示 Topaz。
- `items.add("topaz.png", "黄玉");` 指定中文名，英文名自动生成。
- `items.add("topaz.png", "黄玉", "Topaz");` 自己填写两种语言的名称。

上面的例子假设黄玉和蓝宝石在同一目录。如果另建了 gems 子目录，就写 `items.add("gems/topaz.png", "黄玉");`。路径只用小写英文字母、数字、下划线、短横线和目录分隔符，扩展名为 `.png`。

**文件名决定 ID。** 上面的写法都对应 `sapphirelogic:topaz`，只能选择其中一种。不同子目录中的文件名也要唯一。发布后尽量保持文件名不变，以免旧存档无法识别物品。更改显示名只需改 `add` 的第二、第三个参数。

保存后重启开发客户端。要只生成资源，可在项目根目录执行 `.\gradlew.bat generateItemResources`。这个任务也会在启动或打包时自动执行。程序会在 `build/generated/itemResources/assets/sapphirelogic/` 下生成这些文件，重新构建可能覆盖它们。

| 文件 | 作用 |
| --- | --- |
| `lang/zh_cn.json`、`lang/en_us.json` | 保存中英文翻译 |
| `items/sapphire.json` | 指向 `sapphirelogic:item/sapphire` 模型 |
| `models/item/sapphire.json` | 指定平面物品模型及其贴图 |

[蓝宝石贴图](../src/main/resources/assets/sapphirelogic/textures/item/sapphire.png) 仍然在源码目录。需要特殊模型时，可以在 `src/main/resources/assets/sapphirelogic/` 下手写同路径的 JSON。生成器会优先采用手写的模型、显示定义及已有翻译键。

模型和贴图都写作 `sapphirelogic:item/sapphire`，为什么能找到两个文件？读取模型时游戏会补上 models 目录和 .json，读取贴图时则补上 textures 目录和 .png。

## 4　亲手验证

1. 保存代码，在 IDEA 顶部选择 **SapphireLogic - Client**，点击绿色运行按钮。若之前的测试游戏仍开着，先退出再启动。
2. 选择单人游戏，新建一个创造模式测试世界，允许使用命令。英文界面对应 Singleplayer、Create New World、Creative 和 Allow Commands。
3. 按 E，打开带蓝宝石图标的「自然与装饰」栏。两种蓝晶矿石后面就是蓝宝石。英文界面可搜索 Sapphire。
4. 清空背包里的其他蓝宝石，留出至少四个空格。关掉背包，按 T，输入 `/give @s sapphirelogic:sapphire 64` 并回车。预期得到一组 64 个。

生存模式可以用铁镐采集蓝晶矿石获得蓝宝石。时运按钻石矿规则增产，精准采集保留矿石。

## 5　轮到你来改

**挑战一，改名字。** 将 SapphireItems.java 中的「蓝宝石」改成「赤焰宝石」，保留 sapphire.png。保存并重新启动游戏，切换到简体中文查看物品名称。试着解释为什么 /give 的命令仍然有效。

**挑战二，改堆叠数量。** 在 SapphireItems.java 中把 `sapphire.stacksTo(64);` 改成 `sapphire.stacksTo(32);`。重启后清空原来的蓝宝石，再执行同一条 /give 命令。预期看到两组，每组 32 个。做完练习后可以改回 64。

## 排查问题

- **提示未知物品**　检查启动的是开发客户端，并确认命令里使用 sapphirelogic:sapphire。检查 SapphireLogic 是否调用了 ModItems.initialize(tabs)。
- **指令可用，创造栏找不到**　检查物品的 `inSection` 设置和 SapphireLogic 中的 `tabs.register()`。蓝宝石在「自然与装饰」的矿物组。
- **显示 item.sapphirelogic.sapphire**　检查游戏语言和翻译键。
- **显示紫黑方块**　依次检查 items、models/item 和 textures/item，打开 run/logs/latest.log 搜索 sapphirelogic 或 sapphire。

本课对应 Minecraft 26.4 和 Fabric API 0.169.3+26.4。交叉阅读可参照 [Fabric 中文物品教程](https://docs.fabricmc.net/zh_cn/develop/items/first-item)。若网页的版本与本机不同，请以工程依赖和本地源码为准。
