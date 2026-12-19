# 123Technology 机器提示本地化

语言资源继续写在 [`en_US.lang`](../src/main/resources/assets/123technology/lang/en_US.lang) 和 [`zh_CN.lang`](../src/main/resources/assets/123technology/lang/zh_CN.lang)。不从 Java 注释生成语言文件，也不另建翻译表。

英文选词、专名和双关见 [英文翻译与梗本地化参考](english-translation.md)。BetterQuesting 任务的导出与翻译流程见 [任务本地化](quest-i18n.md)。

## 简体中文标点

`zh_CN.lang` 的翻译值一律使用半角标点。逗号、句号、冒号、分号、问号、叹号后若同一行还有文字，加 **一个 ASCII 空格**，例如 `操作失败, 请稍后重试. 原因: 超时.`。连续标点不拆开；行尾和 `<BR>` 等换行标记前不补空格。

括号、引号和方括号用半角，紧贴内部文字；与外部正文之间留一个空格，例如 `回复长度上限 (字符)`。省略号用 `...`，数字范围用 `32-1800`，中点作为分隔符时用 ` - `。不要为调整标点而改动翻译键、`%s` 等占位符、`§` 格式码或标签。

## 机器提示

[`OTHLocalization`](../src/main/java/com/newmaa/othtech/utils/OTHLocalization.java) 提供 `text(key)`、`format(key, args...)` 和按前缀分组的 `scope(prefix)`。可以把 `Scope` 放在静态字段里；不要把 `text()` 或 `format()` 的返回值放在静态字段里：那是当前语言的译文，不是语言键。

多方块机器参考 [`OTEDeepSeiko`](../src/main/java/com/newmaa/othtech/common/machine/OTEDeepSeiko.java)：在具体机器类标注 `@IMetaTileEntity.SkipGenerateDescription`，让 GT 直接显示当前 `getDescription()` 的结果，而不是显示注册时生成的 `gt.blockmachines.*.tooltip` 文案。仍然保留 GT 的 `MultiblockTooltipBuilder`、普通/结构两页和资源重载时的缓存清理。结构建造器读取的 `getStructureDescription()` 也必须在调用时查表，不能返回类初始化时翻好的数组。单方块可参考 [`OTESpeakingStone`](../src/main/java/com/newmaa/othtech/common/machine/single/OTESpeakingStone.java)，直接实现按需翻译的 `getDescription()`。

不要额外缓存构造器或译文数组。需要带参数的提示用 `format()`；只是显示带字面 `%` 的文本则用 `text()`。已有 123 资源包覆写继续使用原来的业务键；给已迁移机器覆写 Tooltip 时，不再用 GT 自动生成的显示键。

验证时先在英文环境悬停 DeepSeiko，查看普通说明和结构说明以填充 GT 缓存；再在游戏语言菜单里切换到简体中文，回到同一个物品重新悬停。两页提示都应更新，不需要退出客户端。改资源包语言文件时使用 `F3+T`；修改源码资源后先重新构建 JAR。主机注册名、GUI 文字和物品/方块自身的提示不在机器 Tooltip 迁移范围内。
