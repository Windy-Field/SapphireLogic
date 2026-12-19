# 第三课 · 从蓝宝石到蓝宝石块

**先试着放一块。** 运行 SapphireLogic - Client，进入允许命令的创造模式世界。输入 `/give @s sapphirelogic:sapphire_block 1`，手持蓝宝石块右键地面。也可以按 E，在「建筑方块」栏的钻石块后面找到它。

## 改方块属性

打开 [SapphireBlocks.java](../src/main/java/dev/sapphirelogic/content/block/SapphireBlocks.java)，找到蓝宝石块的配置。以下代码已经写好，每种方块只调用一次 add。

```java
// 用同一张图覆盖六个面，背包里也显示立方体
BlockDefinition sapphireBlock = blocks.add("sapphire_block.png", "蓝宝石块", "Block of Sapphire");
sapphireBlock.strength(5.0F, 6.0F);
sapphireBlock.mapColor(25);
sapphireBlock.metalSound();
sapphireBlock.requiresIronPickaxe();
sapphireBlock.createWith(new SapphireSource.Factory());
sapphireBlock.lightLevel(7);
```

| 这一行 | 为什么写 |
| --- | --- |
| `add(...)` | 必填。读取 [sapphire_block.png](../src/main/resources/assets/sapphirelogic/textures/block/sapphire_block.png)，文件名决定方块和方块物品的 ID |
| `strength(5.0F, 6.0F)` | 第一个值是挖掘硬度，第二个值是爆炸抗性。省略时用 1.5 和 6 |
| `mapColor(25)` | 在游戏地图上显示蓝色。外观由贴图决定 |
| `metalSound()` | 放置、破坏和踩上去时使用金属音效 |
| `requiresIronPickaxe()` | 需要铁镐或更高级的合适镐才能采集。石镐能挖掉它，但拿不到掉落物 |
| `createWith(new SapphireSource.Factory())` | 使用恒定电源行为，给附近的蓝晶元件输出 1 |
| `lightLevel(7)` | 蓝宝石块本身发出 7 级光照。亮度和电源开关彼此独立 |

**动手练习**　把 `sapphireBlock.lightLevel(7);` 中的 7 改成 12，保存、重启游戏，在暗处放一个新方块。把 12 改成 15 再试一次。其他方法见[方块属性速查表](../src/main/java/dev/sapphirelogic/content/block/BlockProperties.md)。

## 为什么要注册两次

在你本机的 26.4 原版源码中，先找 `Blocks.java` 第 1457 行的 `Block DIAMOND_BLOCK`，再找 `Items.java` 第 277 行的 `Item DIAMOND_BLOCK`。

- 世界里的 **Block** 负责碰撞、挖掘、声音和亮度。
- 背包里的 **BlockItem** 持有对应的 Block，玩家右键时由它把方块放进世界。

[ModBlocks.java](../src/main/java/dev/sapphirelogic/tools/block/ModBlocks.java) 会把这两步一起完成。它们使用同一个名字 `sapphirelogic:sapphire_block`，分别属于方块和物品注册表。不要在 ItemCatalog 里再写一次 sapphire_block。

## 用组合分开两种属性

在模组的配置代码里，`BlockDefinition` 持有一个 `ItemDefinition` 对象，字段名叫 `item`。例如下面两行都可以放在蓝宝石块的声明下方。

```java
// 背包中一格最多放 16 个
sapphireBlock.item.stacksTo(16);

// 放进世界后发出亮度为 12 的光
sapphireBlock.lightLevel(12);
```

默认没有启用这两行。要测试堆叠，启用第一行，重启开发客户端，在空背包中执行 `/give @s sapphirelogic:sapphire_block 32`，应得到两组。普通蓝宝石的堆叠数量由 SapphireItems 单独决定。

## 合成和采集

合成蓝宝石块看 [SapphireBlockRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SapphireBlockRecipes.java)，拆回蓝宝石看 [SapphireRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SapphireRecipes.java)。修改方式见[配方教程](../src/main/java/dev/sapphirelogic/content/recipe/Recipes.md)。已经在这里定义过的配方不要再用 `storageOf` 重复生成。

1. 用 `/give @s sapphirelogic:sapphire 9` 拿到九颗蓝宝石。打开工作台，九个格子各放一颗，取出一个蓝宝石块。
2. 把方块放进任意一个合成格，可以拆回九颗蓝宝石。背包的 2×2 合成栏也可以拆。
3. 在测试世界放两个方块，切换到生存模式，分别用石镐和铁镐采集。创造模式破坏方块通常没有掉落物。

## 再添加一个方块

准备一张铺满画布的 16×16 PNG，放入 `src/main/resources/assets/sapphirelogic/textures/block/`，然后在新的方块模块中写一行 `blocks.add("topaz_block.png", "黄玉块", "Block of Topaz");`。这就能得到一个六面同图的实心方块。若要调用 `storageOf("topaz")`，先在对应物品模块中添加黄玉。

模型、方块状态和翻译自动生成到 `build/generated/itemResources/assets/`。掉落表、挖掘标签和配方在同级的 `data/`。这些文件会在构建时重新生成，不要直接编辑。
