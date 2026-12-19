# 方块属性速查表

## 背包里的方块

打开 [SapphireBlocks.java](SapphireBlocks.java)，在 `BlockDefinition sapphireBlock = blocks.add(...)` 下方选择需要的设置。每个方块都自带一份独立的 `item`，不用再去 ItemCatalog 登记。

| 写法 | 影响范围 |
| --- | --- |
| `sapphireBlock.item.stacksTo(16);` | 背包里每格最多 16 个，不设置时为 64。也可以简写为 `sapphireBlock.stacksTo(16);`，两种写法选一种 |
| `sapphireBlock.item.fireResistant();` | 掉落物防火，与放置后的方块能否引火分开设置 |
| `sapphireBlock.item.glint(true);` | 物品图标有附魔闪光。放置后要发光用 `sapphireBlock.lightLevel(12);` |
| `sapphireBlock.item.rarity(ItemDefinition.Rarity.EPIC);` | 在背包里显示史诗品质的名称颜色 |
| `sapphireBlock.item.lore("九颗蓝宝石", "Nine rubies");` | 自动生成中英文悬停说明 |
| `sapphireBlock.item.hideTooltip();` | 隐藏悬停提示 |

更多选项见[物品属性速查表](../item/ItemProperties.md)。将示例中的 `sapphire.` 换成 `sapphireBlock.item.` 即可。方块物品右键时优先尝试放置，配置食物不会取消放置。带耐久的物品只能单个堆叠，放置时照常消耗物品。

注意两个同名方法。`sapphireBlock.unbreakable()` 限制生存模式挖掘，`sapphireBlock.item.unbreakable()` 保护背包物品的耐久，需要配合 `sapphireBlock.item.durability(...)`。

## 弹跳方块示例：
```java
// 落地时反弹，同时抵消用于计算摔落伤害的距离
sapphireBlock.bounceRestitution(1.0F);
sapphireBlock.fallDistanceReduction(1.0F);
```

## 移动和物理

| 示例 | 作用 |
| --- | --- |
| `sapphireBlock.friction(0.98F);` | 像冰一样滑。常见方块为 0.6，蓝冰为 0.989。这里允许大于 0 且不超过 1 |
| `sapphireBlock.speedFactor(0.4F);` | 改变脚下方块对水平运动的影响。1 为正常，0.4 接近灵魂沙 |
| `sapphireBlock.jumpFactor(1.5F);` | 将起跳速度乘以 1.5。跳跃高度也受重力影响 |
| `sapphireBlock.bounceRestitution(0.75F);` | 设置反弹系数，范围 0 到 1。只影响弹跳，不会像黏液块一样粘住相邻方块 |
| `sapphireBlock.fallDistanceReduction(0.5F);` | 按一半摔落距离计算伤害。范围 0 到 1 |
| `sapphireBlock.falling();` | 失去支撑后像沙子一样下落 |
| `sapphireBlock.noCollision();` | 允许实体穿过方块，方块仍能看到、选中 |
| `sapphireBlock.replaceable();` | 玩家放置其他方块时可以直接替换它 |

## 采集、破坏和活塞

| 示例 | 作用 |
| --- | --- |
| `sapphireBlock.strength(5.0F, 6.0F);` | 设置挖掘硬度和爆炸抗性 |
| `sapphireBlock.instabreak();` | 硬度变为 0，快速破坏，仍需满足采集条件 |
| `sapphireBlock.unbreakable();` | 生存模式无法正常挖掘，爆炸抗性仍由 strength 决定 |
| `sapphireBlock.requiresStonePickaxe();` | 至少需要石镐等级 |
| `sapphireBlock.requiresIronPickaxe();` | 至少需要铁镐等级 |
| `sapphireBlock.requiresDiamondPickaxe();` | 至少需要钻石镐等级 |
| `sapphireBlock.noDrops();` | 不生成自身掉落，正常挖掘也不掉东西 |
| `sapphireBlock.pistonProof();` | 活塞不能推拉 |
| `sapphireBlock.breaksWhenPushed();` | 活塞推动时破坏 |

同一项设置以最后一次调用为准。三种镐等级选一种，两个活塞行为选一种。先写 strength，再写 instabreak 或 unbreakable 才能保留原先的爆炸抗性并覆盖硬度。

## 外观、声音和环境

| 示例 | 作用 |
| --- | --- |
| `sapphireBlock.lightLevel(12);` | 发光强度，范围 0 到 15 |
| `sapphireBlock.mapColor(25);` | 原版地图上的颜色编号，28 是红色，25 是蓝色 |
| `sapphireBlock.noOcclusion();` | 不遮挡相邻方块的面。它不会让实色的 PNG 变成透明玻璃 |
| `sapphireBlock.noTerrainParticles();` | 关闭方块的地形粒子 |
| `sapphireBlock.metalSound();` | 快速选用金属音效 |
| `sapphireBlock.sound(BlockDefinition.Sound.GLASS);` | 选择方块音效组。GLASS 是玻璃音效，不改变外观 |
| `sapphireBlock.ignitedByLava();` | 允许岩浆在周围引火，仍受游戏规则影响 |
| `sapphireBlock.noMobSpawning();` | 禁止把该方块作为普通地面生成的有效表面，不影响指令召唤 |
| `sapphireBlock.noRedstoneConduction();` | 不作为红石导体传递信号 |

可选声音组有 STONE、METAL、WOOD、GLASS、GRASS、WOOL、SAND、SNOW、SLIME_BLOCK、HONEY_BLOCK、COPPER、SILENT。

SILENT 关闭方块音效。

## 合成

合成蓝宝石块看 [SapphireBlockRecipes.java](../recipe/SapphireBlockRecipes.java)，拆回蓝宝石看 [SapphireRecipes.java](../recipe/SapphireRecipes.java)。新储存方块也可以只用 `topazBlock.storageOf("topaz");` 快速生成九合一和拆解配方。两种写法选一种，详见[配方教程](../recipe/Recipes.md)。
