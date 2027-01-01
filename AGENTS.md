# 123Technology

按任务查阅[开发文档索引](docs/README.md)。归档中的审计数字、行号和旧版方案不代表当前实现。

修改 TST 兼容、替代物注册或依赖外部配方的结构方块前，先读 [TST 互斥注册与结构方块审计手册](docs/tst-compatibility.md)。安装 TST 时只使用其原生内容，不注册 OTH 替代物或补方；新增结构依赖时核对无 TST 环境的实际产出路径并更新手册。

新建或修改 OTE 多方块机器前，先读 [Vibe 开发约定](docs/vibe.md)。其中列出标准机器模板、功能注释分块、传统语言键格式和兼容要求。

新增或修改任何语言文件、物品名称、机器名称、Tooltip、GUI 文案或聊天提示等本地化内容前，先读 [本地化说明](docs/localization.md)。`zh_CN.lang` 与 `en_US.lang` 的语言键必须同步维护。`zh_CN.lang` 的翻译值一律使用半角标点，禁止引入全角标点和全角空格。逗号、句号、冒号、分号、问号、叹号后若同一行还有正文，加一个 ASCII 空格；连续标点不拆开，行尾和 `<BR>` 前不补空格。调整标点时保留语言键、占位符、`§` 格式码、数学符号和换行标签。

新增或校对英文译文、项目专名或梗文案前，还要读 [英文翻译与梗本地化参考](docs/english-translation.md)。保留社群专名和约定写法，如老登 `Laodeng`（复数 `Laodengs`）、`Biebie`、`log0`、`Hyperology`。梗可以意译，但不能改动机器条件、数值或报错含义；未确认的出处不要写成设定。

**本地化样式**遵循[颜色与格式](docs/localization.md#颜色与格式)。由 Java 组装的提示使用 `OTHChatFormatting` 字符串常量，整行样式用 `+` 拼接，句内变色用 `OTHLocalization.format` 和两种语言对应的 `%1$s` 等占位符，避免在译文和 Java 重复写 `§`。RGB 用 `rgb(0xRRGGBB)`，禁止让 NEI 提示以裸 `§x` 开头。移动样式前核对全部读取路径，包括动态键、结构页和 GUI。保留框架直读、语言特有样式和有控制含义的格式码。迁移后对比两种语言的实际输出，检查百分号、重置和换行。

**语言文件分区**（[zh_CN.lang](src/main/resources/assets/123technology/lang/zh_CN.lang) 和 [en_US.lang](src/main/resources/assets/123technology/lang/en_US.lang)）

- 两份文件使用相同的大区、分区标题和语言键顺序。大区用 `### Hyperology ###`，机器或功能用 `#LHR`、`#XLAFG` 这样的短标题。区块之间空一行，短标题紧接内容。说明和历史注释随相关条目保留。
- 加键先按机器代号或功能查找已有分区，在两种语言的相同位置插入。新机器在所属系列或 `### Machines ###` 下独立开区。不要插进其他机器的段落、堆到文件末尾或按全文件字母排序。
- 机器专用内容按名称、Tooltip、搭建说明、GUI 与聊天、配方与报错归组，可参考 `#SWC`。同组数字后缀按数值排列，保留原编号和缺号。大型功能可拆成相邻的小区。旧版集中维护的名称、配方和 Waila 继续放在 `#Machine_Name`、`#Machine_Addition`、`#Machine_Waila`。
- 修改后逐项比较两份文件的键序，检查缺键、重复键及改动行的占位符和格式码。只做分区整理时，逐行原样移动 `key=value`，保留译文中的空格、`§`、`<BR>` 和其他标记。

新建或修改 Ross123b 废墟城市、GeoFront、NERV 总部、中央教条区或跨维度下潜通道前，先读[三维度总设计](docs/ross123b/ross123b-three-worlds.md)和[通道与旧档安全约定](docs/ross123b-central-dogma.md)。保留原生世界高度，不自动改写旧区块；跨维度入口必须限定在指定通道内，并保留安全返回路径。
