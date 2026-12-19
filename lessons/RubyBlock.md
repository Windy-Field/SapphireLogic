# 第三课 · 从红晶到红晶块

**先试着放一块。** 运行 RubyLogic - Client，进入允许命令的创造模式世界。输入 `/give @s rubylogic:ruby_block 1`，手持红晶块右键地面。也可以按 E，在「建筑方块」栏的钻石块后面找到它。

## 改方块属性

打开 [RubyBlocks.java](../src/main/java/dev/rubylogic/content/block/RubyBlocks.java)，找到红晶块的配置。以下代码已经写好，每种方块只调用一次 add。

```java
// 用同一张图覆盖六个面，背包里也显示立方体
BlockDefinition rubyBlock = blocks.add("ruby_block.png", "红晶块", "Ruby Crystal Block");
rubyBlock.strength(5.0F, 6.0F);
rubyBlock.mapColor(28);
rubyBlock.metalSound();
rubyBlock.requiresIronPickaxe();
```

| 这一行 | 为什么写 |
| --- | --- |
| `add(...)` | 必填。读取 [ruby_block.png](../src/main/resources/assets/rubylogic/textures/block/ruby_block.png)，文件名决定方块和方块物品的 ID |
| `strength(5.0F, 6.0F)` | 第一个值是挖掘硬度，第二个值是爆炸抗性。省略时用 1.5 和 6 |
| `mapColor(28)` | 在游戏地图上显示红色。外观由贴图决定 |
| `metalSound()` | 放置、破坏和踩上去时使用金属音效 |
| `requiresIronPickaxe()` | 需要铁镐或更高级的合适镐才能采集。石镐能挖掉它，但拿不到掉落物 |
| `lightLevel(12)` | 选填。亮度 0 到 15，默认 0。红晶块目前不发光 |

**动手练习**　把 `// rubyBlock.lightLevel(12);` 前面的两个斜杠去掉，保存、重启游戏，在暗处放一个新方块。把 12 改成 15 再试一次。其他方法见[方块属性速查表](../src/main/java/dev/rubylogic/content/block/BlockProperties.md)。

## 为什么要注册两次

在你本机的 26.4 原版源码中，先找 `Blocks.java` 第 1457 行的 `Block DIAMOND_BLOCK`，再找 `Items.java` 第 277 行的 `Item DIAMOND_BLOCK`。

- 世界里的 **Block** 负责碰撞、挖掘、声音和亮度。
- 背包里的 **BlockItem** 持有对应的 Block，玩家右键时由它把方块放进世界。

[ModBlocks.java](../src/main/java/dev/rubylogic/tools/block/ModBlocks.java) 会把这两步一起完成。它们使用同一个名字 `rubylogic:ruby_block`，分别属于方块和物品注册表。不要在 ItemCatalog 里再写一次 ruby_block。

## 用组合分开两种属性

在模组的配置代码里，`BlockDefinition` 持有一个 `ItemDefinition` 对象，字段名叫 `item`。例如下面两行都可以放在红晶块的声明下方。

```java
// 背包中一格最多放 16 个
rubyBlock.item.stacksTo(16);

// 放进世界后发出亮度为 12 的光
rubyBlock.lightLevel(12);
```

默认没有启用这两行。要测试堆叠，启用第一行，重启开发客户端，在空背包中执行 `/give @s rubylogic:ruby_block 32`，应得到两组。普通红晶的堆叠数量由 RubyItems 单独决定。

## 合成和采集

红晶块的两条规则都在 [RubyRecipes.java](../src/main/java/dev/rubylogic/content/recipe/RubyRecipes.java)。修改方式见[配方教程](../src/main/java/dev/rubylogic/content/recipe/Recipes.md)。已经在这里定义过的配方不要再用 `storageOf` 重复生成。

1. 用 `/give @s rubylogic:ruby 9` 拿到九颗红晶。打开工作台，九个格子各放一颗，取出一个红晶块。
2. 把方块放进任意一个合成格，可以拆回九颗红晶。背包的 2×2 合成栏也可以拆。
3. 在测试世界放两个方块，切换到生存模式，分别用石镐和铁镐采集。创造模式破坏方块通常没有掉落物。

## 再添加一个方块

准备一张铺满画布的 16×16 PNG，放入 `src/main/resources/assets/rubylogic/textures/block/`，然后在新的方块模块中写一行 `blocks.add("sapphire_block.png", "蓝宝石块", "Block of Sapphire");`。这就能得到一个六面同图的实心方块。若要调用 `storageOf("sapphire")`，先在对应物品模块中添加蓝宝石。

模型、方块状态和翻译自动生成到 `build/generated/itemResources/assets/`。掉落表、挖掘标签和配方在同级的 `data/`。这些文件会在构建时重新生成，不要直接编辑。
