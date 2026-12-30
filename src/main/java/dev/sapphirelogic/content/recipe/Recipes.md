# 按产物查找工作台和熔炉配方

想合成什么，就打开对应的文件。原版工作台和熔炉的配方按产物分别实现 `RecipeModule`。同一个产物有多种做法时，把它们写在同一个类的 `define` 方法里，每条配方使用不同的配方名。

| 产物 | 配方文件 | 做法 |
| --- | --- | --- |
| 蓝宝石 | [SapphireRecipes.java](SapphireRecipes.java) | 蓝宝石块拆成九颗蓝宝石 |
| 蓝宝石块 | [SapphireBlockRecipes.java](SapphireBlockRecipes.java) | 九颗蓝宝石合成一块 |
| 蓝晶粉 | [SapphireDustRecipes.java](SapphireDustRecipes.java) | 蓝宝石研磨、紫水晶碎片与红石粉混合，或在熔炉和高炉中烧炼两种蓝晶矿石 |
| 精铜丝 | [CopperWireRecipes.java](CopperWireRecipes.java) | 两个铜锭横向相邻，合成四卷。背包和工作台均可制作 |
| 蓝晶触点 | [SapphireContactRecipes.java](SapphireContactRecipes.java) | 背包任意一列，上面放蓝晶粉，下面放精铜丝 |
| 蓝晶装配台 | [AssemblyBenchRecipes.java](AssemblyBenchRecipes.java) | 在原版工作台合成 |
| 蓝晶拉杆 | [SapphireLeverRecipes.java](SapphireLeverRecipes.java) | 原版拉杆和蓝晶触点无序合成 |
| 蓝晶火把 | [SapphireTorchRecipes.java](SapphireTorchRecipes.java) | 同一列上方放蓝晶粉，下方放木棍 |
| 蓝晶按钮 | [SapphireButtonRecipes.java](SapphireButtonRecipes.java) | 原版石按钮和蓝晶触点无序合成 |
| 蓝晶指示灯 | [SapphireLampRecipes.java](SapphireLampRecipes.java) | 荧石块居中，四周放蓝晶粉 |
| 四位接线柱 | [SignalPostRecipes.java](SignalPostRecipes.java) | 两份精铜丝、一个蓝晶触点和一块绝缘盖板，无序合成四根 |
| 红蓝转换器 | [SignalBridgeRecipes.java](SignalBridgeRecipes.java) | 装配台，蓝晶粉 ×2、精铜丝 ×2、蓝晶触点 ×2 |
| 蓝晶编译码器 | [SapphireCodecRecipes.java](SapphireCodecRecipes.java) | 装配台，蓝晶粉 ×4、精铜丝 ×4、蓝晶触点 ×5 |
| 蓝晶存储单元 | [MemoryCellRecipes.java](MemoryCellRecipes.java) | 装配台，蓝晶粉 ×2、精铜丝 ×3、蓝晶触点 ×4 |
| 与门 | [AndGateRecipes.java](AndGateRecipes.java) | 编码 `000` 或 `110` |
| 或门 | [OrGateRecipes.java](OrGateRecipes.java) | 编码 `010` |
| 非门 | [NotGateRecipes.java](NotGateRecipes.java) | 切换到非门模式 |
| 与非门 | [NandGateRecipes.java](NandGateRecipes.java) | 编码 `001` 或 `111` |
| 或非门 | [NorGateRecipes.java](NorGateRecipes.java) | 编码 `011` |
| 异或门 | [XorGateRecipes.java](XorGateRecipes.java) | 编码 `100` |
| 同或门 | [XnorGateRecipes.java](XnorGateRecipes.java) | 编码 `101` |

所有门都在蓝晶装配台制作，三位编码按 A、B、Y 的顺序读取，Y 为 1 时取反。[GatePlan](../../tools/logic/GatePlan.java) 统一设置蓝晶粉和精铜丝数量，每路输入和输出各消耗一个触点。触点用量与可点击插口数量分开计算，输出触点用于指示灯。装配台会按编码匹配对应的配方，不会生成原版工作台配方。

给原版工作台或熔炉加配方时，在同一目录复制一个相近的文件，修改文件名、类名、配方名、产物和原料。保留 `implements RecipeModule`，构建时会自动发现。每条配方填好材料后，用 `book.add(配方对象)` 登记一次。

## 三个参数

`new ShapedRecipe("sapphire_block", "sapphire_block", 1)` 的前两个参数碰巧同名，含义不同。

| 参数 | 用途 |
| --- | --- |
| 第一个 `"sapphire_block"` | **配方名**，会生成文件 sapphire_block.json。**每条配方必须有独立的名字** |
| 第二个 `"sapphire_block"` | **产物 ID**，必须是已注册的物品 ID，决定合成出什么。多条配方可以给出同一种产物 |
| 第三个 `1` | 每次合成的产物数量。范围为 1 到 99，建议不超过产物的堆叠上限 |

本模组的 ID 可以省略 `sapphirelogic:`。原版物品要写完整，例如 `minecraft:stick`。材料和产物使用注册 ID，不能填中文名或 PNG 路径。

## 允许其他模组提供材料

写 `"sapphire"` 只接受本模组蓝宝石，写 `"#c:gems/sapphire"` 可以接受所有加入这个标签的物品。下面的有序配方示例里，把 `torch.key("R", "sapphire");` 改成 `torch.key("R", "#c:gems/sapphire");` 即可。无序合成的 `add` 和熔炉的 `ingredient` 也能用标签。第一种原料使用标签时，配方书解锁条件会同步使用它。

产物仍要写具体的物品 ID。蓝宝石与蓝宝石块的双向配方保留精确 ID，以免玩家把其他模组的材料压缩再拆成我们的材料。登记材料标签见 [SapphireTags.java](../tag/SapphireTags.java)。

## 有序合成

下面是 [SapphireBlockRecipes.java](SapphireBlockRecipes.java) 中已有的蓝宝石块配方，不用重复登记。

```java
// 每个 row 表示工作台的一排，从上到下排列
ShapedRecipe pack = new ShapedRecipe("sapphire_block", "sapphire_block", 1);
pack.row("RRR");
pack.row("RRR");
pack.row("RRR");
pack.key("R", "sapphire");
book.add(pack);
```

想练习添加原版红石火把的配方，可以新建 `RedstoneTorchRecipes.java`。把蓝宝石放在木棍上面，合成一支原版红石火把。

```java
// 一列两行，玩家背包的 2×2 合成栏也放得下
ShapedRecipe torch = new ShapedRecipe("sapphire_redstone_torch", "minecraft:redstone_torch", 1);
torch.row("R");
torch.row("S");
torch.key("R", "sapphire");
torch.key("S", "minecraft:stick");
book.add(torch);
```

空位用半角空格，行宽必须一致，最多三行三列。例如 `"R "` 和 `" S"` 表示两个材料沿对角线摆放。每个符号都要用 key 指定材料。原版有序配方允许左右镜像。

## 无序合成

```java
// 一颗蓝宝石和一根木棍放在任意两个格子，产出四支普通火把
ShapelessRecipe torches = new ShapelessRecipe("sapphire_torches", "minecraft:torch", 4);
torches.add("sapphire");
torches.add("minecraft:stick");
book.add(torches);
```

这个练习的产物是普通火把，可以新建 `TorchRecipes.java`。`torches.add(...)` 填写原料，`book.add(torches)` 登记整条配方。要用两颗蓝宝石，可以将第一条原料改为 `torches.add("sapphire", 2);`。数字表示占几个格子，每个格子消耗一件。无序配方总共允许一至九格材料。

**上面两个火把例子请分开试。** 它们使用的材料相同，无序配方也会匹配有序配方的摆法。不同配方名无法避免原料组合冲突。

## 熔炉烧炼

下面是可选练习，正式工程没有启用这条规则。先在 SapphireRecipes.java 顶部导入 `dev.sapphirelogic.tools.recipe.cooking.SmeltingRecipe`，再把这段代码放到 `define` 方法中。

```java
// 将一个蓝宝石块烧成九颗蓝宝石，200 个游戏刻约为 10 秒
SmeltingRecipe smelt = new SmeltingRecipe("sapphire_from_smelting_block", "sapphire", 9);
smelt.ingredient("sapphire_block");
smelt.cookingTime(200);
smelt.experience(0.0F);
book.add(smelt);
```

构造方法的三个参数仍是配方名、产物 ID、数量。`ingredient` 指定原料。默认时间为 200 刻，默认经验为零。这个例子能反复压缩和拆解，给予经验会让玩家循环获取经验。

## 新增配方类型时改哪里

新增一条配方和新增一种配方类型是两件事。新增一条配方时，在内容清单里填写参数即可。增加一种设备时，变化的是原料格式、校验规则和配方书分类。

以同一个方块产物为例，工作台的分类值是 `building`，熔炉的分类值是 `blocks`。如果把分类写死在文件生成器中，每多一种设备都得再改一次生成器。

现在的调用顺序如下。

1. [RecipeBook.add](../../tools/recipe/RecipeBook.java) 接收任意 `Recipe` 子类并检查配方名。有序、无序和熔炉配方都从这里登记。
2. [RecipeBook.getAll](../../tools/recipe/RecipeBook.java) 逐条调用 `recipe.build(items)`，得到通过校验的 [RecipeData](../../tools/recipe/RecipeData.java)。每种配方自己决定如何校验和填写字段。
3. [RecipeGenerator](../../../../../../itemGenerator/java/dev/sapphirelogic/tools/recipe/RecipeGenerator.java) 只接收这批数据，统一写配方和解锁文件。

要扩展另一种单产物配方，可以参照 [SmeltingRecipe](../../tools/recipe/cooking/SmeltingRecipe.java) 继承 [SingleResultRecipe](../../tools/recipe/SingleResultRecipe.java)，分别实现 `validate`、`unlockItem`、`writeIngredients` 和 `blockCategory`。产物 ID 和数量由父类统一处理。结构不同的配方可以直接继承 [Recipe](../../tools/recipe/Recipe.java)，实现自己的 `build`。

使用原版已支持的配方格式时，生成正确的 JSON 就能交给 Minecraft 加载。如果要发明全新的匹配算法，还需在游戏中注册对应的解析和运行逻辑。

## 生成结果和手写文件

- 自动生成的配方位于 `build/generated/itemResources/data/sapphirelogic/recipe/`。这里只查看，下一次生成会覆盖这些文件。
- 配方书的解锁条件位于同级的 `advancement/recipes/`。工作台配方默认根据第一个 `key` 或 `add` 的材料解锁。
- 如果已有储存方块用 `storageOf(...)` 或 [StorageRecipes](../../tools/recipe/StorageRecipes.java) 自动生成双向配方，改成按产物分别维护时，先移除对应的自动生成调用，避免重复登记。
- 冶炼、切石、锻造等其他类型可以直接在 `src/main/resources/data/sapphirelogic/recipe/` 放对应版本的手写 JSON。手写文件优先于同路径的自动生成文件。如需对应解锁条件，可在 `src/main/resources/data/sapphirelogic/advancement/recipes/` 放手写进度文件。

## 构建失败时

先查看报错中的配方名。依次检查配方名是否重复、材料是否已经登记、每排格数是否相同、字符是否都已定义。原版及其他模组的 ID 只检查格式，仍需在游戏里验证目标物品确实存在。
