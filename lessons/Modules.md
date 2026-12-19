# 不改旧清单添加黄玉

普通物品、方块、标签和配方各有一个接口。新增独立系列时，只实现需要的接口。下面的类是练习用例，正式工程没有加入黄玉。

## 1　只想加普通物品

把 `topaz.png` 放进 `src/main/resources/assets/sapphirelogic/textures/item/`，在 `dev.sapphirelogic.content.item` 下新建 `TopazItems.java`。

```java
package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemModule;

/** 黄玉系列的物品设置 */
public final class TopazItems implements ItemModule {
    /** 把黄玉加入清单，单独指定每格上限 */
    @Override
    public void define(ItemCatalog items) {
        ItemDefinition gem = items.add("topaz.png", "黄玉", "Topaz");
        gem.stacksTo(16);
    }
}
```

重启开发客户端后，可以用 `/give @s sapphirelogic:topaz 16` 验证。只需要这件物品时，做到这里就可以了。

## 2　再加一个方块

把 `topaz_block.png` 放进 `src/main/resources/assets/sapphirelogic/textures/block/`，在 `dev.sapphirelogic.content.block` 下新建 `TopazBlocks.java`。

```java
package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;

/** 黄玉系列的方块设置 */
public final class TopazBlocks implements BlockModule {
    /** 背包里每格 32 个，放置后的方块发出 11 级光照 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition block = blocks.add("topaz_block.png", "黄玉块", "Block of Topaz");
        block.item.stacksTo(32);
        block.lightLevel(11);
    }
}
```

## 3　按产物添加配方

在 `dev.sapphirelogic.content.recipe` 下新建两个文件。合成黄玉块的配方放在 `TopazBlockRecipes.java`。

```java
package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 产物为黄玉块的配方 */
public final class TopazBlockRecipes implements RecipeModule {
    /** 工作台九个格子各放一颗黄玉 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe pack = new ShapedRecipe("topaz_block", "topaz_block", 1);
        pack.row("SSS");
        pack.row("SSS");
        pack.row("SSS");
        pack.key("S", "topaz");
        book.add(pack);
    }
}
```

拆解黄玉块得到的是黄玉，所以这条配方放在 `TopazRecipes.java`。

```java
package dev.sapphirelogic.content.recipe;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 产物为黄玉的配方 */
public final class TopazRecipes implements RecipeModule {
    /** 用一个黄玉块拆回九颗黄玉 */
    @Override
    public void define(RecipeBook book) {
        ShapelessRecipe unpack = new ShapelessRecipe("topaz_from_topaz_block", "topaz", 9);
        unpack.add("topaz_block");
        book.add(unpack);
    }
}
```

以后有其他获得黄玉的配方，继续写在 `TopazRecipes.java` 中。这里已经登记了两条配方，避免再调用 `storageOf` 重复生成。

## 4　让其他模组识别黄玉

在 `dev.sapphirelogic.content.tag` 下新建 `TopazTags.java`。第二个参数填已有的注册名，如果只做了黄玉，去掉储存块那一行。

```java
package dev.sapphirelogic.content.tag;

import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 黄玉系列的跨模组材料分类 */
public final class TopazTags implements TagModule {
    /** 普通物品登记宝石分类，储存块同时登记物品和方块分类 */
    @Override
    public void define(TagCatalog tags) {
        tags.gem("topaz", "topaz");
        tags.storageBlock("topaz", "topaz_block");
    }
}
```

gem 和 storageBlock 的第一个参数决定通用分类，第二个参数指定本模组的注册名。细分类会自动复用物品和方块的中英文名称。也可以用 `tags.item("c:gems/topaz", "topaz");` 或 `tags.block(...)` 分别登记。登记标签时省略 `#`。多个模块可以向同一标签补充成员，生成器会去重并写入 `"replace": false`。同路径的手写标签文件优先，建议同一标签只用一种方式维护。通用标签需要其他模组也采用相同约定才会互通。

## 清单怎么找到新类

构建时，[ModuleIndex](../src/itemGenerator/java/dev/sapphirelogic/tools/ModuleIndex.java) 检查编译出的 `dev.sapphirelogic.content` 包及其子包，按完整类名排序，把接口实现类写进 `META-INF/services`。游戏和资源生成器用 Java 的 `ServiceLoader` 读取同一份索引。无需手写索引，也无需在原来的蓝宝石文件里增加调用。

新模块使用公开的顶层类，保留无参构造方法。只依赖在构建阶段可用的配置类，不要在模块里直接启动 Minecraft 或读取游戏世界。要给现有物品改属性，仍应编辑定义它的模块，重复登记同一个 ID 会报错。
