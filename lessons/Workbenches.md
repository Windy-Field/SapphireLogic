# 从蓝晶装配台扩展新工作台

## 改现有设备

- 修改工作台本身的制作配方，打开 [AssemblyBenchRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/AssemblyBenchRecipes.java)。
- 修改底板统一用量，打开 [GatePlan.java](../src/main/java/dev/sapphirelogic/tools/logic/GatePlan.java)。所有门都用两份蓝晶粉和一卷精铜丝。每个输入和输出各需一个触点。
- 修改与门的运算，打开 [AndGate.java](../src/main/java/dev/sapphirelogic/content/logic/AndGate.java)。工作台预览和地上的与门共用这个类。
- 查看世界方块和界面的关联，打开 [AssemblyBenchBlocks.java](../src/main/java/dev/sapphirelogic/content/block/AssemblyBenchBlocks.java) 和 [AssemblyView.java](../src/client/java/dev/sapphirelogic/content/workbench/AssemblyView.java)。

## 增加一种双输入门

1. 复制 `content/logic/OrGate.java`，实现左右输入的运算。
2. 复制 `content/recipe/OrGateRecipes.java`，换成新 ID 和运算类，第三个参数填未占用的三位 A、B、Y 编码。当前可用的备用编码为 `110` 和 `111`。再复制 `content/block/OrGateBlocks.java`，填写中英文名和新配方。新类放在各自原来的包中。
3. 以新 ID 命名三张 PNG，分别放在 `textures/block`、`textures/item`、`textures/gui/workbench`。现有逻辑门前两张为 64×64，最后一张为 40×40。背包图标的图案宽 48 像素，显示时仍占原来 16 格中的 12 格。
4. 重新构建。服务索引自动发现新的 `GateModule`，资源生成器负责四个方向及亮灭模型。装配台按三个拉杆的当前位置识别新门。

## 在现有装配台加一页

新增普通装配成品时，参考 [SignalBridgeRecipes.java](../src/main/java/dev/sapphirelogic/content/recipe/SignalBridgeRecipes.java)。新增实现 `AssemblyRecipe` 的公开顶层类，为成品返回一张 `WorkbenchPlan`，按蓝晶粉、精铜丝、蓝晶触点的固定顺序填写数量。加入中英文 `sapphirelogic.bench.<成品 ID>` 说明和 `sapphirelogic.bench.<成品 ID>.hint` 操作提示。构建生成服务索引，选门页保持原位，其余配方按完整类名排序。

转换器的方向与更新逻辑在 `tools.converter.ConverterBlock`。不同设备在 `content.converter` 下分别定义红石端、蓝晶端和换算方式。模型生成器在独立的 `src/itemGenerator` 中，新增生成器通过该目录的 `META-INF/services` 登记。

## 增加另一台设备

1. 在 `content.block` 新建公开的 `BlockModule` 类，给方块使用独立的 ID 和贴图。复用 `createWith(new WorkbenchFactory(...))` 连接设备的注册名和装配清单。
2. 在 `content.recipe` 按产物定义装配清单。当前通用布局支持一至三个不同的原料，每次产出一个成品。工作台本身的获取方式另用 `RecipeModule` 定义。
3. 在客户端 `content.workbench` 新建公开的 `WorkbenchView` 实现。让 `id()` 返回同一方块的注册名。构建时会自动生成服务索引，不用修改模组入口。
4. 逻辑门装配台可以直接复用 [GateScreen.java](../src/client/java/dev/sapphirelogic/tools/workbench/GateScreen.java)，界面从当前配方读取运算和符号贴图。其他交互可以继承 [WorkbenchScreen.java](../src/client/java/dev/sapphirelogic/tools/workbench/WorkbenchScreen.java)，只实现工作区控件和预览绘制。
5. 客户端只负责预览并发送按钮编号。[WorkbenchMenu.java](../src/main/java/dev/sapphirelogic/tools/workbench/WorkbenchMenu.java) 会在服务端检查距离、方块、材料和成品槽。需要用电、加工时间、不同的原料槽布局或永久存料的机器，需要另外实现这些行为。

## 资源包

工作台的标题、按钮、材料名称、数字和说明由 Minecraft 当前字体绘制。更换字体不需要重画背景。界面文本在 `assets/sapphirelogic/lang/zh_cn.json` 和 `en_us.json` 中。

界面图片位于 `assets/sapphirelogic/textures/gui/workbench/`，覆盖同路径即可替换。建议保持原图的宽高比例，背景图不含文字。

| 文件名 | 用途 | 基础像素尺寸 |
| --- | --- | --- |
| `workbench.png` | 工作台外框、点阵板和背包底图 | 212 × 212 |
| `and_gate.png` 等 | 逻辑门符号 | 40 × 40 |
| `switch_on.png` 和 `switch_off.png` | 两种拉杆状态 | 18 × 18 |
| `lamp_on.png` 和 `lamp_off.png` | 输出灯 | 18 × 18 |

电路图从左向右读。与门呈 D 形，或门有弧形输入边，异或门在输入侧再加一条弧线。输出端的小空心圆表示取反。非门是带取反圆圈的三角形。方块顶面的符号朝向正前方的输出指示灯。双输入门只为 A、B 提供可选插口，非门两端都直接接粉。

## 验证

运行 `.\gradlew.bat check build`。其中 `checkWorkbenches` 会验证八种拉杆编码、六种双输入门的实际输出、非门、材料顺序、数量和单槽布局。开发环境下可输入 `/give @s sapphirelogic:assembly_bench` 取得工作台。
