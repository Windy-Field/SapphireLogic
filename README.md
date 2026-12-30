# 蓝晶逻辑 · SapphireLogic

[English · Installation, circuits and mod compatibility](docs/Compatibility.en.md)

**[下载 1.19.0](https://github.com/Windy-Field/SapphireLogic/releases/tag/v1.19.0)**　[按游戏版本选安装包](#安装与版本) · [玩家指南](docs/Playing.md) · [谐振界](design/resonance/README.md) · [更新记录](docs/Versions.md)

基础版能挖蓝宝石、搭电路、给纸带打孔

组合版包含全部基础电路，还能去回声谷开水闸、建磨坊，或给云上的计算机改程序

蓝晶粉只传递 0 和 1，你可以沿山坡铺线、用接线柱把四路信号一起引出去，让两套电路并排运转

想把结果交给红石机关时，用转换器接通两边

| 蓝晶电路 · 两个开关控制一盏灯 | 谐振界 · 水轮带动河边的磨坊 |
| :---: | :---: |
| [![两侧蓝晶线沿台阶接入与门](docs/screenshots/wiring.png)](docs/screenshots/wiring.png) | [![回声谷大水轮、木构磨坊与石桥](docs/screenshots/works/water-mill.jpg)](docs/screenshots/works/water-mill.jpg) |

## 从一颗蓝宝石开始

用铁镐或更好的镐挖一块蓝晶矿石或深层蓝晶矿石，通常能得到 **1 颗蓝宝石**，时运的增产规则和钻石矿一样

留整颗可以做蓝宝石块，放进背包合成栏能磨出 **4 份蓝晶粉**，磨成粉后不能还原

一颗蓝宝石和一本书可以合成《蓝晶逻辑手册》，位置不限，手持手册右键翻开

基础版有 23 页，组合版有 49 页

点「暂停」就能停在当前步骤，拖动模型可以换个角度看接线

| 蓝晶矿石与深层蓝晶矿石 | 手册里的延时器 |
| :---: | :---: |
| [![中间是两种蓝晶矿石，两侧是红石矿石](docs/screenshots/ores.png)](docs/screenshots/ores.png) | [![手册演示一段延时 14 刻的线路](docs/screenshots/handbook/delay.png)](docs/screenshots/handbook/delay.png) |

四条蓝晶线可以经编译码器接入一排[四位接线柱](docs/Playing.md#四位接线柱)，柱身上有 8、4、2、1 四个数字，亮着的加起来就是读数

只传一路时，手持粉末点一端一次作输入，另一端两次作输出

两条线要在平地上交叉，可以先给下层蓝晶粉装好[绝缘盖板](docs/Playing.md#交叉接线)，再在盖板上铺一份蓝晶粉或红石粉，两条线也能在同一格里分别拐弯

碰到通电的蓝晶粉会立刻触电，持续接触时每 10 游戏刻再受一次伤

自己走线时穿上皮革靴，常走的地方用皮革和玻璃板做几块[绝缘盖板](docs/Playing.md#触电和绝缘)，盖住路面上的粉线

## 先做一个会眨眼的时钟

在原版工作台用 **1 个紫水晶碎片、2 卷精铜丝、1 份蓝晶粉和 3 块石头** 做出紫晶振荡器

蓝色触点接蓝晶粉，另一头放一盏指示灯，空手潜行右键启动，默认每秒闪一次

| 紫晶振荡器 | 蓝晶装配台 |
| :---: | :---: |
| [![桥头紫水晶台上的振荡器和蓝色触点](docs/screenshots/oscillator.jpg)](docs/screenshots/oscillator.jpg) | [![蓝晶装配台上的逻辑门原理图和真值表入口](docs/screenshots/assembly.png)](docs/screenshots/assembly.png) |
| 空手右键调速，八档周期覆盖 2 到 160 游戏刻 | 拨动开关选择七种逻辑门，打开真值表查看每组输入的结果 |

把两个蓝晶拉杆分别接到与门左右两侧，从正面接出指示灯，两个拉杆都打开才亮

换成异或门，恰好只有一个拉杆打开才亮

| 两条线路在同一格交叉 | 把红石强度拆成四位 |
| :---: | :---: |
| [![蓝晶粉从绝缘盖板上方通过](docs/screenshots/crossing.png)](docs/screenshots/crossing.png) | [![编译码器用十六进制 D 表示红石强度 13](docs/screenshots/codec.png)](docs/screenshots/codec.png) |
| 上层通电时，下层仍然熄灭，两层线路各自传递信号 | 顶面用十六进制显示 D，亮起的三面权值相加，8 + 4 + 1 = 13 |

蓝晶和红石各有自己的电源与线路，普通机关可以直接接收蓝晶信号，红石灯等红石专用器械要经过红蓝转换器

装了 JEI、REI 或 EMI，还能查看[替代材料](docs/screenshots/alternatives.png)，在装配台上[一键填料](docs/screenshots/auto-fill.png)　[查看兼容范围](docs/Playing.md#在查看器里查配方)

## 让四盏灯记住一个数

两版都有**蓝晶存储单元**，在装配台用 2 份蓝晶粉、3 卷精铜丝和 4 个蓝晶触点做一块

朝同一方向并排放四块，空手潜行右键点每道接缝旁的铜触点，接好后，最左边接时钟，最右边接复位，各位的前后端单独走线

![四位寄存器，蓝色晶体和上排灯保存着 1101，下方四个拉杆已改为 0010](docs/screenshots/memory/hold.png)

下面的拉杆已经从 `1101` 改成了 `0010`，灯还记得上一次的值

关掉左边的时钟拉杆再打开，四盏灯才会一起更新　[查看装配台原理图、接线和复位方法](docs/Playing.md#蓝晶存储单元)

## 看懂一块正在工作的电路

装了 [Jade](https://modrinth.com/mod/jade) 后，把准星对准一位寄存器，就能读出 Q、时钟和这块板在整排中的位置

看振荡器可以读周期和频率，看编译码器可以对照强度和四位二进制

| 看寄存器保存的值 | 看谐振器需要的节拍 |
| :---: | :---: |
| ![Jade 读出 Q 和 CLK](docs/screenshots/compat/jade.png) | ![JEI 显示三种谐振配方](docs/screenshots/compat/resonator.png) |

组合版还可以用 JEI、REI 或 EMI 查询磨坊和晶体谐振器的加工方式，Tech Reborn 的蓝宝石可以加工，Energized Power 的铜线可以绕制线圈　[查看联动范围和安装说明](docs/Compatibility.md)

## 把一段节奏装进口袋

把[蓝晶延时器](docs/Playing.md#蓝晶延时器)接在两段蓝晶线之间，空手右键增加一刻，潜行右键减少一刻

顶面的数字从 1 到 20，接通和断开都会推迟这么多游戏刻，要让两盏灯先后亮起，可以只在其中一条支路接上延时器

两版都能用[蓝晶读带机](design/resonance/machine/README.md)，放一张纸，点亮第 1、2、4 拍，按「播放」，正面的指示灯就会按 `1101 0000` 循环闪烁

把纸带交给朋友，换一台机器也能放出同样的节奏

| 蓝晶读带机 · 每拍可选 5、10、20 或 40 游戏刻 |
| :---: |
| [![蓝晶读带机首拍输出 1，速度为 20 刻](docs/screenshots/tape-reader.png)](docs/screenshots/tape-reader.png) |

## 用一张纸带制作透镜

在 26.4 组合版里，把读带机正面的蓝晶粉接到晶体谐振器的左侧或右侧，放一块玻璃板，循环播放 `1101 1101`，每拍 10 刻

留意纸带末尾和开头连起来的三个孔，晶体亮三拍、暗一拍，连续对上三个周期就能取出谐振透镜

第一次试可以更简单，投入紫水晶碎片，接一台默认 20 刻的紫晶振荡器，潜行空手右键开机

取出的晶片能[一次做两台振荡器](design/resonance/machine/Waterworks.md#晶体谐振器)

![烟熏炉旁，紫晶振荡器通过一格蓝晶粉带动晶体谐振器](docs/screenshots/works/resonator.png)

## 让水轮带着两个磨坊转

在 26.4 的谐振界里，先找一条河，用水闸拦住水流，把水轮轴接到磨坊

开闸后，一份小麦能磨出一份面粉，送进熔炉或烟熏炉就能烤出一块面包

| 开闸看水轮 | 给远处的磨坊送电 |
| :---: | :---: |
| [![水道、升降塔和两间露天工位](docs/screenshots/works/waterworks.jpg)](docs/screenshots/works/waterworks.jpg) | [![发电机铜线圈绕着晶芯转动，旁边的蓝晶灯亮起](docs/screenshots/works/dynamo.jpg)](docs/screenshots/works/dynamo.jpg) |
| 高塔外侧有可搭乘的吊篮，四个角还能接蓝晶线选楼层 | 手持电池右键发电机，再把电带到另一边的电动机 |

发电机背后的铜口可以接 **Tech Reborn** 和 **Energized Power** 的铜缆，正面的蓝晶线负责告诉你机器有没有转

想自己搭一套，看看[水工坊搭建图和接线说明](design/resonance/machine/Waterworks.md)

## 从主世界的四根石柱出发

在 **26.4 组合版**的平原、林地或热带草原上，留意露出树冠的紫晶柱顶

顺着石阶下去，祭坛中间空了一格，翻开守坛人的铜匣，里面有一枚**门芯碎片**，还有一本《缺失的第四拍》

| 自然生成的共鸣遗迹 | 四束光在门芯上方汇聚 |
| :---: | :---: |
| [![藏在林间的四柱遗迹](docs/screenshots/altar/sanctum.png)](docs/screenshots/altar/sanctum.png) | [![入夜后四束蓝光点亮中心的门芯](docs/screenshots/altar/charged.png)](docs/screenshots/altar/charged.png) |

在工作台把碎片做成**共鸣门芯**，嵌入凹槽，再把一台**紫晶振荡器**装在旁边的磨制深板岩上，站上门芯，等四次共鸣，就能抵达回声谷　[查看配方与摆法](docs/Playing.md#共鸣祭坛)

## 去回声谷赶集

石桥西侧有座已经修好的小祭坛，站到中央就能回到自己的主世界入口附近

入口失效时，优先回到主世界的个人重生点，再尝试世界出生点

这里的太阳走得快一倍，一个昼夜只有 12,000 游戏刻，电路仍按正常游戏刻运行

天亮后去东岸看农夫收割补种，傍晚在桥头听钟，夜里睡一觉就能等到下一次日出

| 东岸田庄 | 五位商人 |
| :---: | :---: |
| [![东岸田庄的作物、灌溉渠和沿街摊位](docs/screenshots/farm.jpg)](docs/screenshots/farm.jpg) | [![麦田边的磨坊师、校钟师、农夫、渔夫和织工](docs/screenshots/market.jpg)](docs/screenshots/market.jpg) |
| 顺着田埂找到堆肥桶，再向河边走就是渔夫的木桶 | 用 18 份小麦找磨坊师换一颗蓝宝石，或拿 8 个紫水晶碎片去找校钟师 |

一颗蓝宝石手工能磨成四份蓝晶粉，交给机械磨坊能得到六份

打算买读带机的话，记得先留五颗，粉末无法还原成宝石

| 白天，跟着铃声走 | 入夜，听清第二声钟 |
| :---: | :---: |
| [![在白莲浅滩等鱼的苇尾獭](docs/screenshots/otter.jpg)](docs/screenshots/otter.jpg) | [![拍摄场中的铜钟守卫和振翅的鸣晶蝠](docs/screenshots/sentries.jpg)](docs/screenshots/sentries.jpg) |
| 铃角羊见怪会摇铃<br>在水边给苇尾獭喂条生鱼，它会送回一件小礼物 | 鸣晶蝠发声后横移躲开<br>铜钟守卫举锤时退开，冒电火花时和队友分散 |

| 暮铃林 | 琥珀苇泽 | 风蚀台地 |
| :---: | :---: | :---: |
| ![花丛边的暮铃雀](docs/screenshots/works/bellfinch.jpg) | ![湖岸的芦背龟](docs/screenshots/works/reedback.jpg) | ![山脊边展翅的掠风隼](docs/screenshots/works/gale-kite.jpg) |
| 留一株没开的暮铃花，等暮铃雀来访 | 带把刷子，能从龟背上刷下琥珀芦 | 夜里看见掠风隼展翅发亮，赶紧向侧面躲 |

## 走远一点，再听一次钟声

桥头始终是你的落脚点，往外探索新区块，能再遇到完整的村庄、潮汐站和演算庭

每个村子有自己的农田和商人，每座潮汐站也有一份独立的回信

| 沿河找水车 | 穿过云层找断环 |
| :---: | :---: |
| [![新区域自然生成的磨坊、石桥、鹿舍和田庄](docs/screenshots/village.png)](docs/screenshots/village.png) | [![完整潮汐站，三座桥从断环通向南闸、西馆和东台](docs/screenshots/station.png)](docs/screenshots/station.png) |
| 野外村庄会避开陡坡和浮岛阴影，石桥西头也有回程祭坛 | 读懂三座分馆的线索，接通中央断环，听听右手边的动静 |

在蓝晶草甸可以进驿站歇脚，到了风蚀台地，顺着两段楼梯就能登上风向台

抬头看看云间，红白气囊下是浮空栈台，两道铜拱之间悬着蓝色晶体，独立小浮岛上有五分之一的机会找到补给　[查看地标位置与定位命令](design/resonance/README.md#沿途地标)

## 引电锻场与钟庭

| 引电锻场 | 骑士踏上带电的裸线 |
| :---: | :---: |
| [![执双齿枪和塔盾的铜甲骑士](docs/screenshots/copper-knight.png)](design/resonance/README.md#引电锻场) | [![铜甲骑士受到电击](docs/screenshots/forge-shock.jpg)](docs/screenshots/forge-shock.jpg) |

**引电锻场**的铜甲骑士只怕触电，每电两次就能打掉一段血条

非和平难度下，在机柜前的凿纹铜块上补一份蓝晶粉，再按这座机柜右边的蓝钮就能开战

新锻场的地板下能看到三套独立的蓝晶计时器，每次供电最多 10 秒，换柜前看一眼柜顶的铜灯

三座机柜每轮各用一次，站在入口向里看，边柜能接通近处的菱形，中柜能接通近处的两片回纹

敲掉几块绝缘盖板，穿好皮革靴，站到通电的裸线上等骑士瞄准，橙线出现后往旁边跑，它就会踏上你刚才站的那段线

| 钟庭 | 巨像醒来后 |
| :---: | :---: |
| [![钟庭双塔和钟摆巨像](docs/screenshots/clock-court.png)](design/resonance/README.md#钟庭) | [![巨像挥锤，顶部的血条分为四段](docs/screenshots/clock-battle.jpg)](docs/screenshots/clock-battle.jpg) |

**钟庭**里有一尊 200 点生命的钟摆巨像，非和平难度下，手持紫水晶碎片右键巨像就能唤醒它，碎片还会留在手里

每拍 32 刻，半血后从下一轮起加快到每拍 24 刻，大钟每走一格，它就要出一招

赶在落锤前按下亮台金座上的按钮，存储单元会替你挡住这一击，第四拍再打回巨像身上

巨像的血条分成四段，每过一条刻线，钟盘外圈就会出现 4～6 只发条兵

近战每 20 刻合计最多造成 15 点伤害，机关回击的 18 点另算　[查看钟庭与存储台的用法](design/resonance/README.md#钟庭)

## 演算庭

在谐振界找到双塔和大算盘，沿看台两侧的梯子下楼，就能看到一组蓝晶按钮和两排灯屏

在创造测试世界里也可以用 `/function sapphirelogic:resonance/computer` 直接到达教学站

按 **C** 清零，等按钮弹起，再依次按 **1、2、+、3、4、=**，上排显示算式，下排显示 **46**

两边各能输 0 到 99 的整数，除法和开方会保留余数，正弦、余弦接收 0° 到 90° 的整数角度

| 十进制按键 | 蓝晶灯屏 |
| :---: | :---: |
| ![用数字键和运算键输入算式](docs/screenshots/number-pad.png) | ![蓝晶指示灯显示正弦和小数结果](docs/screenshots/sine.png) |

做除法时，冒号左边是商，右边是余数

例如 `17 ÷ 5` 显示 `03 : 02`，5 比 6 小，所以 `5 ÷ 6` 的商是 0，余数是 5

| 手册里的 17 ÷ 5 | 演算庭里的 05 ÷ 6 |
| :---: | :---: |
| [![手册显示商 3 余 2](docs/screenshots/handbook/division.png)](docs/screenshots/handbook/division.png) | [![下排灯屏显示 00 : 05](docs/screenshots/division.png)](docs/screenshots/division.png) |

下层的计算从最后一次有效输入开始，以每秒 20 游戏刻计，连按时乘除法最长约 4 秒，输入后停一会儿再按等号，等待时间还会缩短

新版线路只出现在新生成的演算庭和新版试玩存档里

上层保留了四行程序和单步按钮，两台机器都可以沿着蓝晶粉查线、拆开和改接

| 上层四位主板 | 第四步，停机 |
| :---: | :---: |
| [![双塔、算盘、两侧回廊和中央电路板](docs/screenshots/arithmetic-court.png)](docs/screenshots/arithmetic-court.png) | [![数码屏显示 13，顶部星形停机灯亮起](docs/screenshots/display.jpg)](docs/screenshots/display.jpg) |
| 215 个逻辑门，5,023 格线路，其中 40 格上下分层 | 关掉自动杆，复位后按四次单步，依次得到 05、11、15、13 |

改一改左手边的 24 个拉杆，就能让它执行另一段程序，试着从 15 加到 16，看看哪盏灯先告诉你结果装不下了　[操作与接线图说明](design/resonance/computer/README.md)

## 安装与版本

**蓝晶逻辑 1.19.0 · Fabric**　请选择对应游戏版本，下载下面的一份 JAR

两个版别共用模组 ID，不能同时安装

| Minecraft Java 版 | Java | 基础版 | 组合版 |
| --- | --- | --- | --- |
| 26.4 | 25 | [基础版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B26.4.jar) | [组合版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-combined-1.19.0%2B26.4.jar) |
| 1.21.1 | 21 | [基础版 1.21.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.21.1.jar) | — |
| 1.20.1 | 17 | [基础版 1.20.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.20.1.jar) | — |
| 1.19.4 | 17 | [基础版 1.19.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.4.jar) | — |
| 1.19.2 | 17 | [基础版 1.19.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.2.jar) | — |
| 1.18.2 | 17 | [基础版 1.18.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.18.2.jar) | — |

先安装 [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更高版本和对应的 [Fabric API](https://modrinth.com/mod/fabric-api/versions)，再把选好的 JAR 放进 `mods`，多人游戏请让客户端和服务器使用同一版　[各版本测试环境](versions/README.md)

| 安装包 | Minecraft Java 版 | 包含内容 |
| --- | --- | --- |
| **基础版 · basic** | 26.4、1.21.1、1.20.1、1.19.4、1.19.2、1.18.2 | 蓝晶逻辑手册、蓝晶矿石、供电与布线、绝缘盖板、四位接线柱、七种逻辑门、装配台、转换器、编译码器、存储单元、振荡器、可调延时器、读带机和纸带 |
| **组合版 · combined** | 26.4 | 全部基础版内容，以及谐振界、聚落与遗迹、生物与交易、机械、发电和能源联动 |

| 蓝晶电路 | 功能机械 | 自然与装饰 |
| :---: | :---: | :---: |
| [![开关、延时器、读带机和门电路](docs/screenshots/editions/circuits.png)](docs/screenshots/editions/circuits.png) | [![手册、装配台和机械](docs/screenshots/editions/machines.png)](docs/screenshots/editions/machines.png) | [![蓝晶矿、植物、小麦粉和十九种刷怪蛋](docs/screenshots/editions/nature.png)](docs/screenshots/editions/nature.png) |

图中为 26.4 组合版

两版都只使用这三个独立栏，原版搜索照常可用，基础版 29 项、组合版 48 项常规物品均有[生存获取途径](docs/Playing.md#生存获取路线)，组合版另有 19 种仅供创造使用的刷怪蛋

**升级前先备份存档**

旧的信号接线端子和飞线已移除，依赖它们的电路需要用[四位接线柱](docs/Playing.md#四位接线柱)逐格重接

移出旧主包和单独的谐振界包，再放入新包

玩过谐振界的存档请继续用组合版，无需另装维度数据包，新建筑出现在开启结构生成的谐振界新区块　[查看定位命令](design/resonance/README.md#沿着河谷继续走)

[仓库许可证](LICENSE) · [双版本构建与发布](versions/README.md) · [谐振界构建与实机验证](design/resonance/verification/README.md) · [信号测试](src/signalTest/README.md) · [整合包战利品扩展](design/resonance/treasure/README.md)

游戏截图来自独立测试存档

电路示例使用实际的方块和信号，商人合影、生物近照与战斗演示安排了站位
