# 第二课 · 从钻石到红晶

如果只想加普通材料，直接看第 3 节。要了解注册过程，可以将 `src/main/java/dev/rubylogic/tools/item/ModItems.java` 和原版 `Items.java` 并排打开。

**本课目标**　注册 `rubylogic:ruby`，给它一张贴图和两个语言版本，再把它放到创造模式的「原材料」栏里。最后，亲手改变它的堆叠上限，验证自己的修改。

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

依次打开 [RubyLogic.java](../src/main/java/dev/rubylogic/RubyLogic.java) 和 [ModItems.java](../src/main/java/dev/rubylogic/tools/item/ModItems.java)。

### 哪些写法可以沿用？

| 代码里的标记 | 对应位置 | 再加一种普通材料时怎么做 |
| --- | --- | --- |
| 【接口固定】 | `onInitialize()`、`modifyOutput(FabricCreativeModeTabOutput output)` | 这两个方法实现 Fabric 接口。保持方法名、参数类型和返回类型不变，方法体可以改 |
| 【可复用】 | 两个 `registerItem` 重载和 `initialize()` | 注册逻辑共用，同一栏的事件只需注册一次 |
| 【红晶示例】 | [RubyItems.java](../src/main/java/dev/rubylogic/content/item/RubyItems.java) | 每种材料写一次 `add`，要改的属性紧跟在它下面 |

例如创建独立的蓝宝石模块后，在它的 define 方法里写 `items.add("sapphire.png");`。程序会自动注册蓝宝石，并把它插入「原材料」栏。

### 名称、贴图和属性写在一起

查看[物品属性速查表](../src/main/java/dev/rubylogic/content/item/ItemProperties.md)了解每个方法的参数和使用限制。

普通材料一行 `items.add("sapphire.png", "蓝宝石", "Sapphire");` 就够了。若要单独设置属性，改用下面这组写法，同一个物品只登记一次。

```java
// 把 add 返回的这份设置取名为 sapphire，后面几行只影响蓝宝石
ItemDefinition sapphire = items.add("sapphire.png", "蓝宝石", "Sapphire");
sapphire.stacksTo(32);
sapphire.fireResistant();
sapphire.rarity(ItemDefinition.Rarity.EPIC);
```

上面的蓝宝石每组 32 个、掉落后防火，名字为浅紫色。按需保留属性行。稀有度可以选 COMMON、UNCOMMON、RARE、EPIC。若需要耐久度，可以用 `sapphire.durability(200);` 替换堆叠设置，有耐久的物品每格只能放一个。

红晶和蓝宝石的写法相同。`ItemDefinition ruby = items.add("ruby.png", "红晶", "Ruby Crystal");` 中的 `ruby` 是局部变量，方便下一行用 `ruby.stacksTo(64);` 设置数量。`add` 已经把这份设置存进清单，所以离开 define 方法后游戏仍然能读取它。

### 运行时的调用顺序

1. Fabric 调用 `RubyLogic.onInitialize()`，创建物品和方块共用的 `CreativeTabOrder`。
2. `ModItems.initialize(tabs)` 加载所有物品模块，按登记顺序读取每份物品设置。
3. 普通物品调用单参数的 `registerItem`，指定过属性的物品会先创建自己的 `Item.Properties`，再调用双参数版本。能铺设的材料使用 `registerPlaceable`。
4. `Registry.register` 将物品写进游戏注册表。红晶的 ID 仍是 `rubylogic:ruby`。
5. `tabs.add(definition, item)` 记录创造栏类型和位置。方块物品也会走这一步。
6. `tabs.register()` 监听创造栏事件。游戏刷新各个栏时再按顺序插入已有的物品。

先想一想，为什么注册只做一次，而创造栏里的排列可以重复构建？因为注册表决定游戏里有哪些物品，创造栏只负责把已有物品展示给玩家。

## 3　只放贴图并登记一次

先把贴图放在 `src/main/resources/assets/rubylogic/textures/item/` 下。然后打开 [RubyItems.java](../src/main/java/dev/rubylogic/content/item/RubyItems.java)，参照它创建 `SapphireItems.java`，在新类的 `define(ItemCatalog items)` 里选一种写法。

- `items.add("sapphire.png");` 只填贴图路径，两种语言都显示 Sapphire。
- `items.add("sapphire.png", "蓝宝石");` 指定中文名，英文名自动生成。
- `items.add("sapphire.png", "蓝宝石", "Sapphire");` 自己填写两种语言的名称。

上面的例子假设蓝宝石和红晶在同一目录。如果另建了 gems 子目录，就写 `items.add("gems/sapphire.png", "蓝宝石");`。路径只用小写英文字母、数字、下划线、短横线和目录分隔符，扩展名为 `.png`。

**文件名决定 ID。** 上面的写法都对应 `rubylogic:sapphire`，只能选择其中一种。不同子目录中的文件名也要唯一。发布后尽量保持文件名不变，以免旧存档无法识别物品。更改显示名只需改 `add` 的第二、第三个参数。

保存后重启开发客户端。要只生成资源，可在项目根目录执行 `.\gradlew.bat generateItemResources`。这个任务也会在启动或打包时自动执行。程序会在 `build/generated/itemResources/assets/rubylogic/` 下生成这些文件，重新构建可能覆盖它们。

| 文件 | 作用 |
| --- | --- |
| `lang/zh_cn.json`、`lang/en_us.json` | 保存中英文翻译 |
| `items/ruby.json` | 指向 `rubylogic:item/ruby` 模型 |
| `models/item/ruby.json` | 指定平面物品模型及其贴图 |

[红晶贴图](../src/main/resources/assets/rubylogic/textures/item/ruby.png) 仍然在源码目录。需要特殊模型时，可以在 `src/main/resources/assets/rubylogic/` 下手写同路径的 JSON。生成器会优先采用手写的模型、显示定义及已有翻译键。

模型和贴图都写作 `rubylogic:item/ruby`，为什么能找到两个文件？读取模型时游戏会补上 models 目录和 .json，读取贴图时则补上 textures 目录和 .png。

## 4　亲手验证

1. 保存代码，在 IDEA 顶部选择 **RubyLogic - Client**，点击绿色运行按钮。若之前的测试游戏仍开着，先退出再启动。
2. 选择单人游戏，新建一个创造模式测试世界，允许使用命令。英文界面对应 Singleplayer、Create New World、Creative 和 Allow Commands。
3. 按 E，打开带铁锭图标的「原材料」栏。找到钻石，右边应当是红晶。英文界面可以搜索 Ruby。
4. 清空背包里的其他红晶，留出至少四个空格。关掉背包，按 T，输入 `/give @s rubylogic:ruby 64` 并回车。预期得到一组 64 个。

你可以通过创造栏或命令拿到它。本课还没有加入矿石、合成配方、自然掉落或盔甲纹饰功能。

## 5　轮到你来改

**挑战一，改名字。** 将 RubyItems.java 中的「红晶」改成「赤焰宝石」，保留 ruby.png。保存并重新启动游戏，切换到简体中文查看物品名称。试着解释为什么 /give 的命令仍然有效。

**挑战二，改堆叠数量。** 在 RubyItems.java 中把 `ruby.stacksTo(64);` 改成 `ruby.stacksTo(32);`。重启后清空原来的红晶，再执行同一条 /give 命令。预期看到两组，每组 32 个。做完练习后可以改回 64。

## 排查问题

- **提示未知物品**　检查启动的是开发客户端，并确认命令里使用 rubylogic:ruby。检查 RubyLogic 是否调用了 ModItems.initialize(tabs)。
- **指令可用，创造栏找不到**　检查物品的 `inTab`、`beforeItem` 或 `afterItem` 设置和 RubyLogic 中的 `tabs.register()`。红晶可在「原材料」和「红石方块」栏找到。
- **显示 item.rubylogic.ruby**　检查游戏语言和翻译键。
- **显示紫黑方块**　依次检查 items、models/item 和 textures/item，打开 run/logs/latest.log 搜索 rubylogic 或 ruby。

本课对应 Minecraft 26.4 和 Fabric API 0.169.3+26.4。交叉阅读可参照 [Fabric 中文物品教程](https://docs.fabricmc.net/zh_cn/develop/items/first-item)。若网页的版本与本机不同，请以工程依赖和本地源码为准。
