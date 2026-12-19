# 任务书 i18n

BetterQuesting 不直接显示 quest json 里的 `name:8` / `desc:8`，而是先查 lang key，命中就用翻译：

- `betterquesting.quest.<B64>.name` / `.desc`
- `betterquesting.questline.<B64>.name` / `.desc`

`<B64>` = `UuidConverter.encodeUuidStripPadding(uuid)`：UUID 16 字节 Base64URL，去掉 `=`。
文本会过 `I18n.format`，所以 `%` 写成 `%%`、换行写成 `%n`；`Locale` 只在第一个 `=` 处切分，值里可以有 `=`。

- 原文在[任务 JSON](../src/main/resources/assets/123technology/quest/DefaultQuests/)。改动后按[本地化约定](localization.md)同步两份 lang 的键、占位符和换行，中文标点以语言文件规范为准。
- 对照导出的模板检查缺键、重复键和未转义的 `%`，再切换中英文核对任务名与描述。只有两种语言都要回落到 JSON 时才成对删除键。
- 新任务：`/bq_admin default export_lang` 会生成已转义的 `template.lang`，复制进 lang 文件翻译即可。
