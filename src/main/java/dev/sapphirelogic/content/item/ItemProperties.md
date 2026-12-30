# 物品属性速查表

示例代码：
```java
// 让蓝宝石闪光，再添加一行随游戏语言切换的说明
sapphire.glint(true);
sapphire.lore("来自深层岩洞", "Found in deep caves");
```

## 三个模组独立栏

模组物品只进入「蓝晶电路」「功能机械」「自然与装饰」中的一个栏目，创造栏搜索照常可用。分类不影响配方、标签或使用效果。

在物品或方块自己的定义中选一个分组。省略设置时，物品放到材料组末尾。首次使用需导入 `dev.sapphirelogic.tools.item.CreativeSection`。

```java
// 蓝晶粉放在信号组前面，给以后要插入的器件留出序号
dust.inSection(CreativeSection.SIGNALS, 10);

// 蓝宝石块可以供电，放在蓝晶火把前面
sapphireBlock.item.inSection(CreativeSection.SIGNALS, 15);

// 同组没有写序号的物品按登记顺序追加在最后
contact.inSection(CreativeSection.MATERIALS);
```

[分组顺序](../../tools/item/CreativeSection.java) 由[所属栏目](../../tools/item/CreativeCategory.java)分别管理。每件物品只选一个分组。组内数字越小越靠前，序号相同保留登记顺序。

| 独立栏 | 从前到后的分组 |
| --- | --- |
| 蓝晶电路 | 信号 `SIGNALS`、节拍与纸带 `TIMING`、逻辑门 `GATES`、存储与连接 `CONNECTIONS`、零件 `MATERIALS` |
| 功能机械 | 手册和机器 `MACHINES` |
| 自然与装饰 | 矿物 `MINERALS`、晶体材料 `PROCESSING`、植物和粮食 `PLANTS`、遗迹 `RELICS`。组合版的刷怪蛋随生物注册，统一排在末尾 |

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
