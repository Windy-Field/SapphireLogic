# 自定义工作台和熔炉配方

红晶配方在 [RubyRecipes.java](RubyRecipes.java) 的 `define` 方法中。新增独立系列可以另建实现 `RecipeModule` 的类。`book.shaped(...)` 和 `book.shapeless(...)` 会自动登记配方。自己用 `new` 创建的配方需要调用一次 `book.add(...)`。

## 三个参数

`book.shaped("ruby_block", "ruby_block", 1)` 的前两个参数碰巧同名，含义不同。

| 参数 | 用途 |
| --- | --- |
| 第一个 `"ruby_block"` | **配方名**，会生成文件 ruby_block.json。**每条配方必须有独立的名字** |
| 第二个 `"ruby_block"` | **产物 ID**，必须是已注册的物品 ID，决定合成出什么。多条配方可以给出同一种产物 |
| 第三个 `1` | 每次合成的产物数量。范围为 1 到 99，建议不超过产物的堆叠上限 |

本模组的 ID 可以省略 `rubylogic:`。原版物品要写完整，例如 `minecraft:stick`。材料和产物使用注册 ID，不能填中文名或 PNG 路径。

## 允许其他模组提供材料

写 `"ruby"` 只接受本模组红晶，写 `"#c:gems/ruby"` 可以接受所有加入这个标签的物品。下面的有序配方示例里，把 `torch.key("R", "ruby");` 改成 `torch.key("R", "#c:gems/ruby");` 即可。无序合成的 `add` 和熔炉的 `ingredient` 也能用标签。第一种原料使用标签时，配方书解锁条件会同步使用它。

产物仍要写具体的物品 ID。红晶与红晶块的双向配方保留精确 ID，以免玩家把其他模组的材料压缩再拆成我们的材料。登记材料标签见 [RubyTags.java](../tag/RubyTags.java)。

## 有序合成

下面是文件中已有的红晶块配方，不用再复制一遍。

```java
// 每个 row 表示工作台的一排，从上到下排列
ShapedRecipe pack = book.shaped("ruby_block", "ruby_block", 1);
pack.row("RRR");
pack.row("RRR");
pack.row("RRR");
pack.key("R", "ruby");
```

想自己写一条配方，可以试试下面的例子。把红晶放在木棍上面，合成一支原版红石火把。

```java
// 一列两行，玩家背包的 2×2 合成栏也放得下
ShapedRecipe torch = book.shaped("ruby_redstone_torch", "minecraft:redstone_torch", 1);
torch.row("R");
torch.row("S");
torch.key("R", "ruby");
torch.key("S", "minecraft:stick");
```

空位用半角空格，行宽必须一致，最多三行三列。例如 `"R "` 和 `" S"` 表示两个材料沿对角线摆放。每个符号都要用 key 指定材料。原版有序配方允许左右镜像。

## 无序合成

```java
// 一颗红晶和一根木棍放在任意两个格子，产出四支普通火把
ShapelessRecipe torches = book.shapeless("ruby_torches", "minecraft:torch", 4);
torches.add("ruby");
torches.add("minecraft:stick");
```

这个示例已在 RubyRecipes 中注释。要用两颗红晶，可以将第一条 add 改为 `torches.add("ruby", 2);`。数字表示占几个格子，每个格子消耗一件。无序配方总共允许一至九格材料。

**上面两个火把例子请分开试。** 它们使用的材料相同，无序配方也会匹配有序配方的摆法。不同配方名无法避免原料组合冲突。

## 熔炉烧炼

下面是可选练习，正式工程没有启用这条规则。先在 RubyRecipes.java 顶部导入 `dev.rubylogic.tools.recipe.cooking.SmeltingRecipe`，再把这段代码放到 `define` 方法中。

```java
// 将一个红晶块烧成九颗红晶，200 个游戏刻约为 10 秒
SmeltingRecipe smelt = new SmeltingRecipe("ruby_from_smelting_block", "ruby", 9);
smelt.ingredient("ruby_block");
smelt.cookingTime(200);
smelt.experience(0.0F);
book.add(smelt);
```

构造方法的三个参数仍是配方名、产物 ID、数量。`ingredient` 指定原料。默认时间为 200 刻，默认经验为零。这个例子能反复压缩和拆解，给予经验会让玩家循环获取经验。

## 为什么增加熔炉配方类型不用改配方书

新增一条配方和新增一种配方类型是两件事。新增一条配方时，在内容清单里填写参数即可。增加一种设备时，变化的是原料格式、校验规则和配方书分类。

以同一个方块产物为例，工作台的分类值是 `building`，熔炉的分类值是 `blocks`。如果把分类写死在文件生成器中，每多一种设备都得再改一次生成器。

现在的调用顺序如下。

1. [RecipeBook.add](../../tools/recipe/RecipeBook.java) 接收任意 `Recipe` 子类并检查配方名。已有的工作台快捷方法也会走这一步，调用后不要再次登记。
2. [RecipeBook.getAll](../../tools/recipe/RecipeBook.java) 逐条调用 `recipe.build(items)`，得到通过校验的 [RecipeData](../../tools/recipe/RecipeData.java)。以前该方法直接返回配方对象，现在返回文件生成所需的数据。
3. [RecipeGenerator](../../../../../../itemGenerator/java/dev/rubylogic/tools/recipe/RecipeGenerator.java) 只接收这批数据，统一写配方和解锁文件。

要扩展另一种单产物配方，可以参照 [SmeltingRecipe](../../tools/recipe/cooking/SmeltingRecipe.java) 继承 [SingleResultRecipe](../../tools/recipe/SingleResultRecipe.java)，分别实现 `validate`、`unlockItem`、`writeIngredients` 和 `blockCategory`。产物 ID 和数量由父类统一处理。结构不同的配方可以直接继承 [Recipe](../../tools/recipe/Recipe.java)，实现自己的 `build`。

使用原版已支持的配方格式时，生成正确的 JSON 就能交给 Minecraft 加载。如果要发明全新的匹配算法，还需在游戏中注册对应的解析和运行逻辑。

## 生成结果和手写文件

- 自动生成的配方位于 `build/generated/itemResources/data/rubylogic/recipe/`。这里只查看，下一次生成会覆盖这些文件。
- 配方书的解锁条件位于同级的 `advancement/recipes/`。默认根据第一个 key 或 add 的材料解锁。
- 新的储存方块如果只需要标准九合一和拆回九份，也可以在 [RubyBlocks.java](../block/RubyBlocks.java) 调用 `storageOf("材料名")`。同一方块不要再重复登记这一对配方。
- 冶炼、切石、锻造等其他类型可以直接在 `src/main/resources/data/rubylogic/recipe/` 放对应版本的手写 JSON。手写文件优先于同路径的自动生成文件。如需对应解锁条件，可在 `src/main/resources/data/rubylogic/advancement/recipes/` 放手写进度文件。

## 构建失败时

先查看报错中的配方名。依次检查配方名是否重复、材料是否已经登记、每排格数是否相同、字符是否都已定义。原版及其他模组的 ID 只检查格式，仍需在游戏里验证目标物品确实存在。
