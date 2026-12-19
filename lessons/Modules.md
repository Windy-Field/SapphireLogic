# 不改旧清单添加蓝宝石

普通物品、方块、标签和配方各有一个接口。新增独立系列时，只实现需要的接口。下面四个类是练习用例，正式工程没有加入蓝宝石。

## 1　只想加普通物品

把 `sapphire.png` 放进 `src/main/resources/assets/rubylogic/textures/item/`，在 `dev.rubylogic.content.item` 下新建 `SapphireItems.java`。

```java
package dev.rubylogic.content.item;

import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.item.ItemDefinition;
import dev.rubylogic.tools.item.ItemModule;

/** 蓝宝石系列的物品设置 */
public final class SapphireItems implements ItemModule {
    /** 把蓝宝石加入清单，单独指定每格上限 */
    @Override
    public void define(ItemCatalog items) {
        ItemDefinition gem = items.add("sapphire.png", "蓝宝石", "Sapphire");
        gem.stacksTo(16);
    }
}
```

重启开发客户端后，可以用 `/give @s rubylogic:sapphire 16` 验证。只需要这件物品时，做到这里就可以了。

## 2　再加一个方块

把 `sapphire_block.png` 放进 `src/main/resources/assets/rubylogic/textures/block/`，在 `dev.rubylogic.content.block` 下新建 `SapphireBlocks.java`。

```java
package dev.rubylogic.content.block;

import dev.rubylogic.tools.block.BlockCatalog;
import dev.rubylogic.tools.block.BlockDefinition;
import dev.rubylogic.tools.block.BlockModule;

/** 蓝宝石系列的方块设置 */
public final class SapphireBlocks implements BlockModule {
    /** 背包里每格 32 个，放置后的方块发出 11 级光照 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition block = blocks.add("sapphire_block.png", "蓝宝石块", "Block of Sapphire");
        block.item.stacksTo(32);
        block.lightLevel(11);
    }
}
```

## 3　添加配方

在 `dev.rubylogic.content.recipe` 下新建 `SapphireRecipes.java`。

```java
package dev.rubylogic.content.recipe;

import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeModule;

/** 蓝宝石系列的工作台配方 */
public final class SapphireRecipes implements RecipeModule {
    /** 第一个参数是储存方块，第二个参数是单颗材料 */
    @Override
    public void define(RecipeBook book) {
        book.storage("sapphire_block", "sapphire");
    }
}
```

这个快捷方法会生成九合一和拆回九份。原版 26.4 的 `VanillaRecipeProvider.java` 第 572 行也用类似的 `nineBlockStorageRecipes` 生成钻石块配方。不要同时在方块上再调用 `storageOf`。

## 4　让其他模组识别蓝宝石

在 `dev.rubylogic.content.tag` 下新建 `SapphireTags.java`。第二个参数填已有的注册名，如果只做了蓝宝石，去掉储存块那一行。

```java
package dev.rubylogic.content.tag;

import dev.rubylogic.tools.tag.TagCatalog;
import dev.rubylogic.tools.tag.TagModule;

/** 蓝宝石系列的跨模组材料分类 */
public final class SapphireTags implements TagModule {
    /** 普通物品登记宝石分类，储存块同时登记物品和方块分类 */
    @Override
    public void define(TagCatalog tags) {
        tags.gem("sapphire", "sapphire");
        tags.storageBlock("sapphire", "sapphire_block");
    }
}
```

gem 和 storageBlock 的第一个参数决定通用分类，第二个参数指定本模组的注册名。细分类会自动复用物品和方块的中英文名称。也可以用 `tags.item("c:gems/sapphire", "sapphire");` 或 `tags.block(...)` 分别登记。登记标签时省略 `#`。多个模块可以向同一标签补充成员，生成器会去重并写入 `"replace": false`。同路径的手写标签文件优先，建议同一标签只用一种方式维护。通用标签需要其他模组也采用相同约定才会互通。

## 清单怎么找到新类

构建时，[ModuleIndex](../src/itemGenerator/java/dev/rubylogic/tools/ModuleIndex.java) 检查编译出的 `dev.rubylogic.content` 包及其子包，按完整类名排序，把接口实现类写进 `META-INF/services`。游戏和资源生成器用 Java 的 `ServiceLoader` 读取同一份索引。无需手写索引，也无需在原来的红晶文件里增加调用。

新模块使用公开的顶层类，保留无参构造方法。只依赖在构建阶段可用的配置类，不要在模块里直接启动 Minecraft 或读取游戏世界。要给现有物品改属性，仍应编辑定义它的模块，重复登记同一个 ID 会报错。
