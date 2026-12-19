# 物品属性速查表

示例代码：
```java
// 让蓝宝石闪光，再添加一行随游戏语言切换的说明
sapphire.glint(true);
sapphire.lore("来自深层岩洞", "Found in deep caves");
```

## 创造栏类型与前后位置

在 `items.add(...)` 后面写，每个栏一行。首次使用时导入 `dev.sapphirelogic.tools.item.ItemTab`，在 IDEA 中输入 `ItemTab.` 即可选择类别。

| 方法 | 效果 |
| --- | --- |
| `dust.inTab(ItemTab.REDSTONE_BLOCKS);` | 追加到红石方块栏末尾 |
| `dust.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone");` | 排在原版红石粉后面 |
| `dust.beforeItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_torch");` | 排在原版红石火把前面 |
| `contact.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:tripwire_hook");` | 排在原版绊线钩后面 |

同一栏选一种写法即可，重复设置以最后一行为准。不同栏的位置互不影响。参照物要写完整物品 ID，找不到时追加到末尾。多件物品选同一位置时保留登记顺序，避免互相引用。

| [ItemTab](../../tools/item/ItemTab.java) 类型 | 栏目 | 类型 | 栏目 |
| --- | --- | --- | --- |
| `BUILDING_BLOCKS` | 建筑方块 | `COLORED_BLOCKS` | 染色方块 |
| `NATURAL_BLOCKS` | 自然方块 | `FUNCTIONAL_BLOCKS` | 功能方块 |
| `REDSTONE_BLOCKS` | 红石方块 | `TOOLS_AND_UTILITIES` | 工具与实用物品 |
| `COMBAT` | 战斗用品 | `FOOD_AND_DRINKS` | 食物与饮品 |
| `INGREDIENTS` | 原材料 | `SPAWN_EGGS` | 刷怪蛋 |

完全省略创造栏设置时，普通材料默认跟在原材料栏的钻石后面，方块物品默认跟在建筑方块栏的钻石块后面。只要写了任一条设置，物品就只出现在你明确选择的栏里。即使是原材料栏和建筑方块栏，显式调用 `inTab` 也会排在栏尾。

### 在两个创造栏显示同一物品

[SapphireItems.java](SapphireItems.java) 和 [SapphireBlocks.java](../block/SapphireBlocks.java) 共用同一套方法。方块通过 `item` 设置背包中的展示位置。

```java
// 蓝宝石在两个栏里分别跟在钻石和红石矿石后面
sapphire.afterItem(ItemTab.INGREDIENTS, "minecraft:diamond");
sapphire.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_ore");

// 蓝宝石块在两个栏里分别跟在钻石块和红石块后面
sapphireBlock.item.afterItem(ItemTab.BUILDING_BLOCKS, "minecraft:diamond_block");
sapphireBlock.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_block");
```

每件物品只注册一次，搜索结果中也只出现一次。选择创造栏不会改变物品的用途、标签或配方。

## 外观与背包

| 示例 | 效果 |
| --- | --- |
| `sapphire.stacksTo(16);` | 每格最多 16 个。可填 1 到 99，不填时普通材料每格 64 个 |
| `sapphire.fireResistant();` | 掉在地上的物品防火、防岩浆，玩家不会因此获得抗火效果 |
| `sapphire.rarity(ItemDefinition.Rarity.EPIC);` | 设置稀有度。COMMON、UNCOMMON、RARE、EPIC 分别对应白、黄、水蓝、浅紫 |
| `sapphire.glint(true);` | 显示附魔闪光，不附加真实附魔。填 false 强制关闭，省略则由游戏决定 |
| `sapphire.lore("仅用于合成");` | 在名称下追加一行说明，重复调用可写多行，最多 256 行 |
| `sapphire.lore("深海宝石", "Ocean gem");` | 一行说明的中英文版本。第一段是中文，第二段是英文 |
| `sapphire.hideTooltip();` | 隐藏整个悬停提示，包括名称和说明。要看说明时请去掉这一行 |

## 食物和饮料

| 示例 | 效果 |
| --- | --- |
| `sapphire.food(4, 0.3F);` | 吃完恢复 4 点饥饿值，也就是两个完整鸡腿图标。第二个参数是饱和度系数，理论增加 4 × 0.3 × 2 = 2.4 点饱和度，实际受饥饿值上限约束 |
| `sapphire.alwaysEdible();` | 搭配 food，吃饱后仍能食用 |
| `sapphire.drink();` | 使用喝水的动作和声音。单独用可以喝但不充饥，搭配 food 可以恢复饥饿值 |
| `sapphire.consumeSeconds(0.8F);` | 吃完或喝完需要 0.8 秒，搭配 food 或 drink。填 0 表示瞬间完成 |
| `sapphire.useCooldown(2.0F);` | 使用成功后冷却 2 秒，最少 0.05 秒。单独设置冷却不会给材料添加右键动作 |
| `sapphire.villagerFood(4);` | 每份计入 4 点村民食物储备。它不负责玩家进食，也不保证村民主动捡起物品 |

下面四行可以把蓝宝石变成能在饱腹时喝下的饮品。

```java
// 喝完恢复饥饿值，用时 0.8 秒
sapphire.food(4, 0.3F);
sapphire.drink();
sapphire.alwaysEdible();
sapphire.consumeSeconds(0.8F);
```

## 耐久、附魔与主手战斗

| 示例 | 效果 |
| --- | --- |
| `sapphire.durability(200);` | 最大耐久度 200，每格只能放 1 个。先删掉原来的 `sapphire.stacksTo(16);`。普通材料不会仅凭这一行自动获得挖掘或攻击耗损逻辑 |
| `sapphire.unbreakable();` | 搭配 durability，阻止耐久消耗。掉进岩浆能否保留由 fireResistant 控制 |
| `sapphire.enchantable(15);` | 附魔能力值设为 15，具体可用附魔仍受物品标签和游戏规则限制 |
| `sapphire.repairCost(2);` | 初始铁砧额外费用为 2 级，实际总价还取决于操作内容 |
| `sapphire.attackDamageBonus(5);` | 拿在主手时增加 5 点攻击伤害。普通玩家基础伤害为 1 时，合计 6 点 |
| `sapphire.attackSpeedBonus(-2.4);` | 拿在主手时降低 2.4 点攻速。基础攻速为 4 时，合计每秒 1.6 次 |

攻击方法的参数都是加减值。下面两项可以同时使用，切换到其他物品后，这两项主手加成也会随之移除。

```java
// 增加单次伤害，降低攻击速度
sapphire.attackDamageBonus(5);
sapphire.attackSpeedBonus(-2.4);
```
