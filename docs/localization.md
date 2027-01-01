# 123Technology 机器提示本地化

语言资源继续写在 [`en_US.lang`](../src/main/resources/assets/123technology/lang/en_US.lang) 和 [`zh_CN.lang`](../src/main/resources/assets/123technology/lang/zh_CN.lang)。不从 Java 注释生成语言文件，也不另建翻译表。

英文选词、专名和双关见 [英文翻译与梗本地化参考](english-translation.md)。BetterQuesting 任务的导出与翻译流程见 [任务本地化](quest-i18n.md)。

## 简体中文标点

`zh_CN.lang` 的翻译值一律使用半角标点。逗号、句号、冒号、分号、问号、叹号后若同一行还有文字，加 **一个 ASCII 空格**，例如 `操作失败, 请稍后重试. 原因: 超时.`。连续标点不拆开；行尾和 `<BR>` 等换行标记前不补空格。

括号、引号和方括号用半角，紧贴内部文字；与外部正文之间留一个空格，例如 `回复长度上限 (字符)`。省略号用 `...`，数字范围用 `32-1800`，中点作为分隔符时用 ` - `。不要为调整标点而改动翻译键、`%s` 等占位符、`§` 格式码或标签。

## 颜色与格式

由 Java 组装的机器说明、物品 Tooltip、GUI 和 NEI 提示使用 [`OTHChatFormatting`](../src/main/java/com/newmaa/othtech/utils/OTHChatFormatting.java)。静态导入的常量是完整的格式字符串，可以连续相加。需要遍历时用 `OTHChatFormatting.Code.values()`。要求传入原版枚举的 API 继续传 `EnumChatFormatting`。

```java
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

// OTEMegaIsaForge.createTooltip()
tt.addMachineType(AQUA + BOLD + text("ote.tm.mifo.0"))
    .addInfo(RED + BOLD + format("ote.tm.mifo.1", DARK_RED, RED, YELLOW));
```

整行颜色或粗体写在查表调用前。句内切换样式时，把完整译文留在一个键里，译者可以按语序调整占位符的位置。上例的中文为 `ote.tm.mifo.1='我拒绝了%1$s血魔法的恩赐%2$s和%3$s蜜蜂的甜蜜'`。第一个参数是深红色，第二个切回红色，第三个改为黄色。要恢复原样式就再次传入该样式，只有需要清除格式时才用 `RESET`。

- 同一个参数可以反复引用。已有数值参数保留原编号，样式参数排在后面。有编号时整行统一使用编号。两份 lang 核对参数编号、类型和出现次数，保留单位、空格和 `<BR>`。
- `text()` 显示字面 `%`。`format()` 的译文中，字面百分号写成 `%%`，例如 `%1$s8%%%2$s` 表示两种样式之间的 `8%`。不要对格式化后的译文再次执行格式化。
- 逐字循环变色参考 [DeepSeiko](../src/main/java/com/newmaa/othtech/common/machine/OTEDeepSeiko.java) 的 `cycleColors(TOOLTIP.text("6"), RED, GOLD, YELLOW, GREEN, AQUA, LIGHT_PURPLE)`。译文只写正文，空白不占颜色序号。旧资源包若已带内联颜色，则沿用原样。
- [微观宇宙柜](../src/main/java/com/newmaa/othtech/common/machine/OTEMicrocosmCabinet.java) 使用 `rgb(0x66CCFF) + text("ote.tm.mcc.1") + RESET`。保留 `rgb()` 生成的前导重置码，裸 `§x` 位于行首会被 NEI 当作 Tooltip 处理器编号解析。原有彩虹用 `RAINBOW`，扩展码 `§h`、`§u`、`§z` 分别用 `EXTENDED_H`、`EXTENDED_U`、`EXTENDED_Z`。

### 按编号读取的提示

黑日、虚境矩阵和魔法学综合体的连续多行提示通过 [`OTHMachineTooltip`](../src/main/java/com/newmaa/othtech/utils/OTHMachineTooltip.java) 读取。普通说明从 1 开始，单独的 `---` 是分隔线，结构说明从 0 开始。保留现有编号和停止条件。黑日部件也使用 `OTHLocalization.styledLine(key)`。只有这些按编号读取且不带业务参数的行共用下表，普通 `format()` 的参数由调用点决定。

| 序号 | 样式 | 序号 | 样式 | 序号 | 样式 |
| --- | --- | --- | --- | --- | --- |
| 1 | GRAY | 5 | GOLD | 9 | ITALIC |
| 2 | AQUA | 6 | LIGHT_PURPLE | 10 | BOLD |
| 3 | GREEN | 7 | RED | 11 | UNDERLINE |
| 4 | YELLOW | 8 | DARK_GRAY | 12 | RESET |

例如 `%4$s%10$s` 对应黄色粗体。参数顺序必须稳定，新增样式只在末尾追加。没有编号占位符的行按原文读取，保留字面百分号。黑日部件的独立 `§r` 表示跳过该行，保留这个标记。

### 迁移检查

先查完整键和动态前缀，核对同一键的所有入口，包括注册名、普通页、结构页、建造提示、GUI 和 Waila。Minecraft、GT 等直接查表的名称和配方标题、直接传给框架的语言键、两种语言刻意不同的样式可保留原格式。只有所有入口都能补回样式时才移除 lang 中的对应格式码。资源包覆盖这些键时也要同步参数，避免旧版内联颜色覆盖新样式，或字面百分号导致格式错误。

保持两份 lang 的分区和键序，逐条对比迁移前后两种语言的最终文本、颜色、重置位置和占位符。物品按需翻译可参考 `ItemRegister` 的 `initLocalizedItem`，在悬停时调用传入的函数。验证语言切换时同时检查物品、NEI 和机器的两页提示。

## 机器提示

[`OTHLocalization`](../src/main/java/com/newmaa/othtech/utils/OTHLocalization.java) 提供 `text(key)`、`format(key, args...)` 和按前缀分组的 `scope(prefix)`。可以把 `Scope` 放在静态字段里；不要把 `text()` 或 `format()` 的返回值放在静态字段里：那是当前语言的译文，不是语言键。

多方块机器参考 [`OTEDeepSeiko`](../src/main/java/com/newmaa/othtech/common/machine/OTEDeepSeiko.java)：在具体机器类标注 `@IMetaTileEntity.SkipGenerateDescription`，让 GT 直接显示当前 `getDescription()` 的结果，而不是显示注册时生成的 `gt.blockmachines.*.tooltip` 文案。仍然保留 GT 的 `MultiblockTooltipBuilder`、普通/结构两页和资源重载时的缓存清理。结构建造器读取的 `getStructureDescription()` 也必须在调用时查表，不能返回类初始化时翻好的数组。单方块可参考 [`OTESpeakingStone`](../src/main/java/com/newmaa/othtech/common/machine/single/OTESpeakingStone.java)，直接实现按需翻译的 `getDescription()`。

不要额外缓存构造器或译文数组。需要带参数的提示用 `format()`；只是显示带字面 `%` 的文本则用 `text()`。已有 123 资源包覆写继续使用原来的业务键；给已迁移机器覆写 Tooltip 时，不再用 GT 自动生成的显示键。

验证时先在英文环境悬停 DeepSeiko，查看普通说明和结构说明以填充 GT 缓存；再在游戏语言菜单里切换到简体中文，回到同一个物品重新悬停。两页提示都应更新，不需要退出客户端。改资源包语言文件时使用 `F3+T`；修改源码资源后先重新构建 JAR。主机注册名、GUI 文字和物品/方块自身的提示不在机器 Tooltip 迁移范围内。
