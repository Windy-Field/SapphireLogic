# 开发指南

[第一课 · 启动与打包](GettingStarted.md) · [第二课 · 添加蓝宝石](Sapphire.md) · [第三课 · 蓝宝石块](SapphireBlock.md)

## 在 IDEA 里找代码

在 `src/main/java/dev/sapphirelogic/` 下，日常添加内容进 `content`，查看工具实现进 `tools`。两个目录都按功能分类。

| 想做的事 | 打开哪个文件 |
| --- | --- |
| 按产物查找或新增配方 | [content/recipe/Recipes.md](../src/main/java/dev/sapphirelogic/content/recipe/Recipes.md) |
| 添加方块、改硬度和亮度、设置压缩材料 | [content/block/SapphireBlocks.java](../src/main/java/dev/sapphirelogic/content/block/SapphireBlocks.java) |
| 看方块属性的可选范围 | [tools/block/BlockDefinition.java](../src/main/java/dev/sapphirelogic/tools/block/BlockDefinition.java) |
| 看世界方块与背包物品的注册过程 | [tools/block/ModBlocks.java](../src/main/java/dev/sapphirelogic/tools/block/ModBlocks.java) |
| 添加材料、改贴图或属性、调整创造栏顺序 | [content/item/SapphireItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireItems.java) |
| 查有哪些属性可以设置，数值有什么限制 | [tools/item/ItemDefinition.java](../src/main/java/dev/sapphirelogic/tools/item/ItemDefinition.java) |
| 查看游戏怎么注册物品 | [tools/item/ModItems.java](../src/main/java/dev/sapphirelogic/tools/item/ModItems.java) |
| 查模组启动时调用了哪些模块 | [SapphireLogic.java](../src/main/java/dev/sapphirelogic/SapphireLogic.java) |

[ResourceGenerator.java](../src/itemGenerator/java/dev/sapphirelogic/tools/ResourceGenerator.java) 负责模型和翻译，[BlockDataGenerator.java](../src/itemGenerator/java/dev/sapphirelogic/tools/block/BlockDataGenerator.java) 负责掉落和挖掘要求，[TagGenerator.java](../src/itemGenerator/java/dev/sapphirelogic/tools/tag/TagGenerator.java) 统一写出物品和方块标签，[RecipeGenerator.java](../src/itemGenerator/java/dev/sapphirelogic/tools/recipe/RecipeGenerator.java) 负责配方和解锁条件。它们只在构建时运行。

## 新增一个系列

在 `src/main/java/dev/sapphirelogic/content/` 下新建实现对应接口的 Java 类，Gradle 会在构建时自动登记。完整示例见[不改旧清单添加黄玉](Modules.md)。现有蓝晶系列的属性、贴图和配方仍在各自的文件中维护。

## 第二课 · 添加蓝宝石

工程已经包含第二课的示例。在 [蓝宝石讲义](Sapphire.md) 里，从原版钻石开始读，跟着注册过程找到物品栏、名称和贴图。用创造模式测试后，再尝试修改堆叠上限。第一课的启动和打包步骤仍然适用。

## 在一个地方设置物品的贴图、名称和属性

查看 [物品属性速查表](../src/main/java/dev/sapphirelogic/content/item/ItemProperties.md)，可以直接复制闪光、说明、食物、耐久和攻击等设置。

普通物品图标使用 16×16 画布，先对照同类原版物品的轮廓大小，再画细节。蓝晶粉的图案占 12×11 像素，蓝晶拉杆占 2×10，蓝宝石占 12×13，其余区域留透明。最后在创造栏里把它们和参照物并排看一遍。

1. 把 PNG 放进 `src/main/resources/assets/sapphirelogic/textures/item/`，例如 `topaz.png`。
2. 参考 [SapphireItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireItems.java) 新建 TopazItems.java。保留包名和接口，在 define 方法里写 `items.add("topaz.png", "黄玉", "Topaz");`。不要复制蓝宝石的登记语句。
3. 保存后运行 **Minecraft Client** 或执行 `.\gradlew.bat build`。进入自己选择的模组栏目，或用 `/give @s sapphirelogic:topaz 1` 验证。

不同模块按完整类名排序，模块内按 `add` 顺序排列。蓝宝石的上限由 `sapphire.stacksTo(64);` 设置。普通材料的注册、模型和翻译都会自动完成，不用再改 ModItems。详见[第二课讲义](Sapphire.md)。

## 第三课 · 蓝宝石块

打开 [SapphireBlocks.java](../src/main/java/dev/sapphirelogic/content/block/SapphireBlocks.java) 设置方块。背包堆叠用 `sapphireBlock.item.stacksTo(16);`，放置后发光用 `sapphireBlock.lightLevel(12);`。把贴图放进 `src/main/resources/assets/sapphirelogic/textures/block/`，同一个方块不用再到物品清单登记。见[第三课讲义](SapphireBlock.md)。

背包默认显示方块的立体模型。需要平面图标时，在 `src/main/resources/assets/sapphirelogic/textures/item/` 下放一张以方块 ID 命名的 PNG，例如 `sapphire_lever.png`。重新构建后，手持和背包使用这张图，放到地上仍使用原来的方块模型。

查看[方块属性速查表](../src/main/java/dev/sapphirelogic/content/block/BlockProperties.md)，可以设置弹跳、滑动、下落、活塞反应、采集等级等属性。

## 自定义工作台和熔炉配方

每个产物单独一个文件。合成蓝宝石块看 [SapphireBlockRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SapphireBlockRecipes.java)，拆回蓝宝石看 [SapphireRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SapphireRecipes.java)。两种蓝晶粉配方都在 [SapphireDustRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SapphireDustRecipes.java)。每条配方先用 `new` 创建，填好材料，最后用 `book.add(...)` 登记。详见[配方教程](../src/main/java/dev/sapphirelogic/content/recipe/Recipes.md)。

运行开发客户端后，用 `/give @s sapphirelogic:sapphire_block 1` 获取方块，或者在工作台放满九颗蓝宝石。生存模式用铁镐或更高级的镐采集。

## 三个模组独立栏

[蓝晶粉](../src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java) 用 `dust.inSection(CreativeSection.SIGNALS, 10);` 选择信号分组。方块通过 `block.item.inSection(...)` 设置。[CreativeSection](../src/main/java/dev/sapphirelogic/tools/item/CreativeSection.java) 决定组内顺序与所属栏目，[CreativeCategory](../src/main/java/dev/sapphirelogic/tools/item/CreativeCategory.java) 统一保存蓝晶电路、功能机械、自然与装饰三个栏的注册名和图标。模组物品只进入自己的栏目和搜索结果。

各版共用 [CreativeTabOrder](../src/main/java/dev/sapphirelogic/tools/item/CreativeTabOrder.java) 的排序。分组顺序固定，组内按非负序号排列，序号相同保留登记顺序。没有选组时自动放在材料组末尾。详见[物品属性速查表](../src/main/java/dev/sapphirelogic/content/item/ItemProperties.md)。

## 新增提示开关

在客户端的 [content/config](../src/client/java/dev/sapphirelogic/content/config) 目录复制 [StackLimit.java](../src/client/java/dev/sapphirelogic/content/config/StackLimit.java)，改文件名和类名，保留 `implements TooltipFeature`。修改以下三个方法。

| 方法 | 要填的内容 |
| --- | --- |
| `key()` | 唯一且稳定的英文设置名，例如 `stack_limit` |
| `defaultEnabled()` | 首次运行时是否开启 |
| `append(...)` | 开启时追加到物品上的文字 |

在 [语言文件](../src/main/resources/assets/sapphirelogic/lang) 中为新键补上中英文标题和说明，例如 `sapphirelogic.config.stack_limit` 和 `sapphirelogic.config.stack_limit.hint`。重新构建后按类名排序，每页四项，超出自动分页。复用的界面和存储工具位于 `src/client/java/dev/sapphirelogic/tools/config`，Mod Menu 的接口单独放在 `compat/modmenu`。

## 添加与红石矿同类的矿物

1. 参考 [SapphireOreBlocks.java](../src/main/java/dev/sapphirelogic/content/block/SapphireOreBlocks.java)，在原目录新增一个公开的 `GemOreModule` 子类，依次填写材料名、中英文名称、对应的粒子颜色，材料名同时用作掉落宝石的物品 ID。
2. 在 `textures/block` 下添加 `<材料名>_ore.png` 和 `deepslate_<材料名>_ore.png`。方块、物品、采集标签、掉落和矿层都由这份模块生成。需要烧炼时，在对应宝石的配方类中使用 `#sapphirelogic:<材料名>_ores`。
3. 运行 `.\gradlew.bat check build`。其中 `checkOres` 会把蓝晶矿数据分别与原版红石矿的分布和钻石矿的掉落逐项比较。验证自然生成时，使用新世界或新生成的区块。

| 要调整的行为 | 文件 |
| --- | --- |
| 硬度、采集工具、物品栏和标签 | [GemOreModule.java](../src/main/java/dev/sapphirelogic/tools/ore/GemOreModule.java) |
| 方块音效、亮度和随机刻设置 | [OreFactory.java](../src/main/java/dev/sapphirelogic/tools/ore/OreFactory.java) |
| 矿石底纹与资源包加载 | [OreSpriteSource.java](../src/client/java/dev/sapphirelogic/tools/ore/OreSpriteSource.java) 和 [OreSprite.java](../src/client/java/dev/sapphirelogic/tools/ore/OreSprite.java) |
| 敲击、右键、踩踏与粒子 | [ReactiveOreBlock.java](../src/main/java/dev/sapphirelogic/tools/ore/ReactiveOreBlock.java) |
| 生物群系选择 | [OreGeneration.java](../src/main/java/dev/sapphirelogic/tools/ore/OreGeneration.java) |
| 矿脉大小、石质与高度规则 | [OreFeatures.java](../src/itemGenerator/java/dev/sapphirelogic/tools/ore/OreFeatures.java) |
| 精准采集、时运与爆炸掉落 | [OreLoot.java](../src/itemGenerator/java/dev/sapphirelogic/tools/ore/OreLoot.java) |

## 蓝晶粉和独立接线

修改物品属性时，分别打开 [SapphireDustItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java)、[CopperWireItems.java](../src/main/java/dev/sapphirelogic/content/item/CopperWireItems.java) 或 [SapphireContactItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireContactItems.java)。改材料数量和摆法时，在[配方目录](../src/main/java/dev/sapphirelogic/content/recipe)按产物找到对应的文件。通用材料标签在 [SapphireLogicTags.java](../src/main/java/dev/sapphirelogic/content/tag/SapphireLogicTags.java) 中设置。

### 蓝晶粉的连接与碰撞

1. 在 [SapphireDustItems.java](../src/main/java/dev/sapphirelogic/content/item/SapphireDustItems.java) 里看 `dust.placeAs(new SapphireWireFactory());`。它为原有物品指定放置方式，物品和地面线路分别登记在各自的注册表，沿用同一个 ID `sapphirelogic:sapphire_dust`。
2. [WirePlatform.java](../src/main/java/dev/sapphirelogic/tools/wire/WirePlatform.java) 复用原版红石粉的支撑判定。[SapphireWireBlock.java](../src/main/java/dev/sapphirelogic/tools/wire/SapphireWireBlock.java) 负责放置、选框、旋转和镜像。裸线有选框，脚下没有碰撞。装上盖板后，脚底会升高八分之一格。
3. [WireLayout.java](../src/main/java/dev/sapphirelogic/tools/wire/WireLayout.java) 负责同类连线。试着在地面摆一个十字，拆掉一边，再沿一级台阶铺上去。拆掉支撑后粉末会脱落。

在 [SapphireDustAppearance.java](../src/main/java/dev/sapphirelogic/tools/wire/SapphireDustAppearance.java) 中调整 `OFF_COLOR` 和 `ON_COLOR` 两种颜色。`CHANCE` 控制客户端随机选中已激活线路后扬起细粉的概率。[SapphireDustTint.java](../src/client/java/dev/sapphirelogic/tools/wire/SapphireDustTint.java) 根据开关选择颜色。

### 绝缘与触电

先看 [WireLayers](../src/main/java/dev/sapphirelogic/tools/wire/WireLayers.java) 如何区分加盖、铺粉和拆线。对着同一格连续使用时，第一次装上盖板，第二次才能在上面铺蓝晶粉。已有两个接头时，[WireRoute](../src/main/java/dev/sapphirelogic/tools/wire/WireRoute.java) 把剩下的两个方向留给上层。

| 调整项 | 位置 | 复测要点 |
| --- | --- | --- |
| 盖板厚度 | [WireCover](../src/main/java/dev/sapphirelogic/tools/wire/WireCover.java) 的 `THICKNESS` 和[模型生成器](../design/wire/crossings.py)的 `COVER_HEIGHT` | 一格有 16 个模型单位。改动后运行 `python -B design/wire/crossings.py`，确认脚底、选框与上层粉线对齐 |
| 电击间隔、基础伤害、金属增伤 | [WireShock](../src/main/java/dev/sapphirelogic/tools/wire/WireShock.java) 的 `INTERVAL`、`BASE_DAMAGE` 和 `METAL_PERCENT` | 站在两格交界处只结算一次。穿皮革靴或装盖板后应当停止触电 |
| 伤害穿透 | [伤害标签](../src/main/resources/data/minecraft/tags/damage_type)和[旧版伤害来源](../versions/legacy/early/main/java/dev/sapphirelogic/tools/wire/ShockDamage.java) | 用带保护附魔的护甲和抗性提升验证实扣血量 |

下层带电时盖板能挡住电击，上层如果也铺了蓝晶粉，脚仍可能碰到它。[TraceShape](../src/main/java/dev/sapphirelogic/tools/wire/TraceShape.java) 只记录粉线实际经过的区域。检查双拐角时，分别给上下层通电，能分清是线路串接还是接触范围过宽。

### 标准红石机器的适配

[SwitchSignals.java](../src/main/java/dev/sapphirelogic/tools/wire/SwitchSignals.java) 负责六个版本的输入、输出与分色。蓝晶粉直接读取相邻设备自身朝向它的弱信号，不读取实心方块转发的信号。蓝晶粉也只对普通设备提供弱信号，保留零强充能。蓝晶端口仍由 `WirePort` 决定朝向和输出。

[名称判断](../src/main/java/dev/sapphirelogic/tools/compat/ProtectedNames.java)由配方和线路共用。判断时只看注册名中冒号后面的部分，以及模组自带的英文、简体和繁体中文名称。红石中继器和红石比较器的注册名没有 redstone，也属于红石专用器械。蓝晶端口和转换器继续按各自的接线方向工作。

普通机器只要读取相邻红石信号，通常就能直接使用。整合包可按需添加两个方块标签，不用改线路搜索。把对应的方块 ID 填进标签的 `values`，保留 `replace: false`。

| 方块标签 | 作用 |
| --- | --- |
| `sapphirelogic:switch_devices` | 给普通设备补上连接外观，放置后检查相邻电平，不能绕过红石器械的隔离规则 |
| `sapphirelogic:isolated_wires` | 让其他模组的导线与蓝晶粉隔离，优先于连接外观标签 |

26.4 和 1.21.1 使用 `data/sapphirelogic/tags/block/`，其余四版使用 `data/sapphirelogic/tags/blocks/`。文件名为 `switch_devices.json` 和 `isolated_wires.json`。修改后重载数据包并重新铺线验证。

回归检查时，把两排粉紧贴并排铺设。先只开一色，再同时打开，最后逐一关断。分别检查原版拉杆、石按钮、木按钮和两种蓝晶开关。先放红石灯再开蓝晶拉杆，或先给蓝晶粉通电再放灯，灯都应该保持熄灭。接入红蓝转换器后，灯应能正常亮灭。换成铁门、漏斗和活塞时，检查直连、断电和重新铺线。

### 蓝晶火把和原版机器配方

[蓝晶火把](../src/main/java/dev/sapphirelogic/tools/signal/SapphireTorch.java) 复用原版的亮灭延时和快速翻转保护。支撑方块上的蓝晶输入由 [TorchInputs](../src/main/java/dev/sapphirelogic/tools/signal/TorchInputs.java) 检查。测试时把火把放到石头上面和侧面，先接蓝晶粉，再把输入换成红石块。前者应当让火把熄灭，后者不能。拆除对应的支撑面，两种摆法都应掉落同一种物品。

[原版配方适配](../src/itemGenerator/java/dev/sapphirelogic/tools/recipe/CircuitRecipes.java) 在构建时读取目标版本的原版有序配方，在 `sapphirelogic` 下生成独立配方。它不会覆盖 `minecraft` 配方，也不会修改其他模组的物品标签。红石专用设备仍用原版材料，中继器和比较器也不接受蓝晶火把。26.4 的酿造配方也来自游戏数据，较早版本共用 [旧版酿造清单](../versions/legacy/src/main/java/dev/sapphirelogic/tools/recipe/SapphireBrewing.java)。

整合包作者可以在自己的配方中指定 `#sapphirelogic:alternatives/sapphire_dust` 和 `#sapphirelogic:alternatives/sapphire_torch` 来接受两种材料。配方标签只管制作，不会改变世界中的信号方向。

### 跨模组配方兼容

[匹配索引](../src/main/java/dev/sapphirelogic/tools/compat/recipe/RecipeIndex.java) 只处理普通有序、无序工作台配方。标准配方没有结果且玩家放入蓝晶材料时才会查询索引。匹配时保留形状、左右镜像、空位和数量。无序合成逐格分配，不能让一个输入格同时满足两个原料。只有唯一候选才能返回原来的配方对象。

[材料对应表](../src/main/java/dev/sapphirelogic/tools/compat/recipe/CircuitMaterials.java) 只从蓝晶粉、蓝晶火把单向匹配红石粉、红石火把。标签只含一种对应物品时也可匹配。宽泛标签、特殊配方类和专用加工配方保持原样。过滤时会检查产物的注册路径以及模组自带的简体中文、繁体中文和英文名称。整合包自定义的名称可通过排除清单补充。

要限制自动替换，在单人游戏实例或服务器的 `config/sapphirelogic-recipes.json` 中保存以下格式的 JSON，按需修改示例 ID。没有文件时默认启用，三个排除清单均为空。修改后执行 `/reload` 或重启游戏。

```json
{
  "enabled": true,
  "excludedNamespaces": ["examplemod"],
  "excludedRecipes": ["factory:crafting/motor"],
  "excludedOutputs": ["machines:controller"]
}
```

- `enabled` 设为 `false` 时关闭跨模组后备匹配。原版适配配方和显式使用材料标签的配方保持有效。
- `excludedNamespaces` 按配方或产物的命名空间排除。
- `excludedRecipes` 使用完整配方 ID，`excludedOutputs` 使用产物的完整物品 ID。
- 如果 JSON 无法解析，本轮关闭自动匹配，保留游戏已有的配方。具体错误可查游戏日志。

### 配方查看器如何复用游戏数据

在 [ViewerBook](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerBook.java) 中查看装配清单。工作站、成品和材料用的是菜单里的实际物品栈。新装配配方只要按原方式实现 `AssemblyRecipe`，就能被三个查看器发现。已有成品的备用开关编码不会增加一页。

[AlternativePages](../src/client/java/dev/sapphirelogic/tools/viewer/AlternativePages.java) 通过 [RecipePreview](../src/main/java/dev/sapphirelogic/tools/compat/recipe/RecipePreview.java) 接收合成索引筛选的候选。先检查原版对应的蓝晶配方是否存在，再检查跨模组配方。若代表性的蓝晶摆法已有直接配方，或替换后产物不唯一，就跳过该替代页。展示页本身不注册到游戏配方管理器，不会让逻辑门变成工作台产物。

- 调整显示位置时修改 [ViewerLayout](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerLayout.java)。每个查看器使用自己的槽位控件和游戏字体。
- 查看器的插件入口分别在 [JEI](../src/client/java/dev/sapphirelogic/compat/jei/SapphireJei.java)、[REI](../src/client/java/dev/sapphirelogic/compat/rei/SapphireRei.java)、[EMI](../src/client/java/dev/sapphirelogic/compat/emi/SapphireEmi.java)。没有安装对应的查看器时，不加载它的插件类。
- 26.4 使用 Fabric 的配方同步接口，五个旧版直接读取客户端配方管理器。多人游戏应让客户端和服务端使用相同的跨模组配方排除清单，服务端决定最终能否合成。
- 验证时分别用三种查看器查与门、非门、编译码器，再从蓝晶粉和蓝晶火把反查用途。查看器加载后应有十个不同装配成品，实际替代合成条数随整合包而变。

### 扩展机器与查看器

- 给已有机器加配方时，只改所属机型的 `processing` 和[加工标签](../design/resonance/machine/works.py)。`add` 指定产量和加工刻数，`addPulse` 指定亮灭时长。产物不带命名空间时默认属于谐振界，其他模组的物品必须写完整注册名
- 新机型按现有内容模块流程注册，继承 [ProcessingModule](../design/resonance/addon/main/java/dev/sapphirelogic/resonance/tools/engineering/ProcessingModule.java)。机器完成绑定后，[WorkshopViewer](../design/resonance/addon/client/java/dev/sapphirelogic/resonance/tools/viewer/WorkshopViewer.java) 会为它创建分类，构建时自动沿用方块中英文名。机器外观、方块行为和加工规则仍由各自模块维护
- 其他扩展可在自己的 Fabric 客户端环境注册 `sapphirelogic:viewer` 入口，实现 [ViewerExtension](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerExtension.java)。返回分类列表，每个分类提供唯一编号、完整工作站 ID 和一个具名读页方法。分类名使用 `emi.category.sapphirelogic.<编号>`，同一分类每页的名称必须唯一。避免在静态字段里缓存某个世界的标签成员
- [ViewerBook](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerBook.java) 保留先登记的分类。传入 [ViewerRecipe](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerRecipe.java) 的原料槽按列、行从零编号，不能重复占位。JEI、REI、EMI 的原生槽位和按钮分别由适配器创建
- Jade 只在玩家安装它时调用 [SapphireJade](../src/main/java/dev/sapphirelogic/tools/compat/jade/SapphireJade.java)。客户端的 `sapphirelogic:jade_client` 扩展可以用 [BlockReadout](../src/client/java/dev/sapphirelogic/compat/jade/BlockReadout.java) 绑定新的方块类型、独立开关名称和读数方法。读数只消费方块已经同步的状态
- 其他模组登记 Jade 提示时，编号可写成 `自己的模组ID:提示名`，并提供 `config.jade.plugin_自己的模组ID.提示名` 的中英文翻译。项目内未写命名空间时沿用 `sapphirelogic`
- [测试扩展](../src/compatTest/java/dev/sapphirelogic/resonance/check/SampleStation.java) 演示了如何提供独立工作站和配方。它特意重复提交了一页，并登记了一个重名分类和一个不存在的工作站，用来验证冲突隔离
- 修改后按[兼容性测试说明](../src/compatTest/README.md)核对单独安装、装配填料、分类数、扩展标签和实际产量
- 新增游戏内文字时同时提供中英文。装配台窄栏可按需增加 `sapphirelogic.bench.short.<成品名>`。告示牌、手记和任务提示使用[世界文本组件](../design/resonance/pipeline/world_text.py)，原版预览包没有语言资源时仍显示中文。打包检查语言键和占位符，实机用例 `world` 再按当前字体检查换行

### 如何扩展装配台填料

[ViewerTransfer](../src/client/java/dev/sapphirelogic/tools/viewer/ViewerTransfer.java) 按成品注册名查询当前工作台的配方。JEI、REI 和 EMI 各自只处理本插件的装配分类。查看器预检查和实际点击共用相同入口，只有实际点击才发送原版菜单按钮包。

[WorkbenchFill](../src/main/java/dev/sapphirelogic/tools/workbench/WorkbenchFill.java) 按目标配方计算缺口，先在副本上分配背包中的材料。服务端检查窗口、距离、玩家状态和配方编号，所有原料齐全才写回。已有成品或缺料时，不修改选择和槽位。菜单同步填料次数，客户端据此刷新拉杆并离开真值表。各版本沿用自身的物品堆叠比较规则。

新增成品仍在装配清单登记，填料逻辑不用添加门型分支。验证时分别测试背包分堆、槽内已有部分原料、材料不足、重复填料和成品未领取。再从非门换到与非门、编译码器和转换器，确认取走成品前不能切换，切回低用量配方时多余材料仍在槽内。

### 接线相关的代码

| 想修改的内容 | 文件 |
| --- | --- |
| 走向、选框和结构旋转 | [PostRoute.java](../src/main/java/dev/sapphirelogic/tools/wire/PostRoute.java)、[SignalPost.java](../src/main/java/dev/sapphirelogic/content/converter/SignalPost.java) |
| 接头材料和输入输出 | [PostMode.java](../src/main/java/dev/sapphirelogic/tools/wire/PostMode.java) |
| 放置、转弯与读数 | [PostControls.java](../src/main/java/dev/sapphirelogic/tools/wire/PostControls.java) |
| 逐格查找电源与接收端 | [PostLine.java](../src/main/java/dev/sapphirelogic/tools/wire/PostLine.java) |
| 合并同一轮的线路更新 | [WireNetwork.java](../src/main/java/dev/sapphirelogic/tools/wire/WireNetwork.java) |
| 接线柱模型、字形与箭头 | [posts.py](../design/wire/posts.py) |

改完后运行 `.\gradlew.bat check build`。启动和实机验证步骤见[第一课](GettingStarted.md)。
