# 基础版与组合版

两个版别来自同一份源代码。默认工作区是 26.4 组合版。两版都使用蓝晶电路、功能机械、自然与装饰三个独立的创造栏。基础版保留四位接线柱和完整的蓝晶电路、采矿和制粉、装配台、振荡器、可调延时器、读带机与纸带。组合版还包含谐振界、机器、生物、地标和能源联动。

## 文件怎样组成

- [版本表](versions.json) 列出要交付的游戏版本。两版共用根目录 `gradle.properties` 的 `version`。
- [构建任务](../gradle/editions.gradle) 先让 Loom 编译共用电路。[安装包生成器](assemble.py) 保留其清单和客户端标记，写入版别信息。组合版通过 Fabric 的[内嵌 JAR 声明](https://docs.fabricmc.net/develop/loader/fabric-mod-json)加载谐振界和能源库。
- 两版都用 `sapphirelogic`。读带机和纸带继续使用 `sapphirelogic_resonance:tape_reader` 和 `sapphirelogic_resonance:punched_tape`，以便旧世界读出程序。两个安装包不能同时放在同一个实例里。
- 读带机的[电路逻辑](../src/main/java/dev/sapphirelogic/content/machine)和[资源](../design/reader/resources.py)不依赖谐振界。旧版本只在需要时替换注册、界面和存档接口。
- [包内检查](inspect_jar.py)会读取实际安装包，验证两种矿石、制粉、机器菜单、物品模型和维度边界。两个版别的共用文件逐一比较内容，不能混用不同批次的电路。只有完整通过[清单检查](distribution.py)的同批成品才能同步到 `build/releases`。

## 先在本地预演

[通用资源检查](archive_checks.py)核对中英文键、占位符和配方字段。[线路检查](wire_checks.py)核对盖板厚度、上层贴合、拆线、掉落与各版伤害标签。[基础装置检查](basic_checks.py)逐项核对物品、世界模型、掉落、门电路和装配台的服务清单。这些检查直接读取两种安装包的成品。

在项目根目录运行 `.\gradlew.bat prepareRelease`。它同时执行 `buildAll` 和[发布流程测试](check_release.py)。模拟检查覆盖缺少版别、重复文件、上传未完成、文件大小错误和同名内容损坏。预演不操作远程仓库。

| 目录 | 文件 |
| --- | --- |
| `build/releases/basic` | 六个基础版 JAR，按游戏版本选择 |
| `build/releases/combined` | 26.4 组合版 JAR |
| `build/editions/release` | 按版别分目录的整合压缩包、本地说明 `Notes.md` 与校验清单 `SHA256SUMS` |

发布预演读取 `packaging/notes/<版本号>.md`。图文在仓库中用相对路径，生成 `Notes.md` 时会指向该版本的 Git 标签。没有单独文稿的版本沿用完整安装指南。压缩包中的 `Install.md` 始终包含中英文安装与接线说明。安装包和压缩包都附带仓库的 `LICENSE` 原文。

## 正式发布

每个版本只发一条 GitHub Release，基础版和组合版一起公开。先提交并推送本次源码，确认 GitHub CLI 已登录，然后运行 `.\gradlew.bat publishRelease`。

[发布脚本](release.py) 先重建并检查全套文件，确认目标提交存在，再通过 [GitHub CLI](https://cli.github.com/manual/gh_release_create) 上传到草稿。脚本核对附件名称、数量、状态、大小，再下载逐个比较。只有全部吻合，才执行一次公开操作。

任一步骤报错时，请在 GitHub 查看对应草稿和附件。脚本不会覆盖同名发布或删除已有标签。切勿只上传其中一版。
