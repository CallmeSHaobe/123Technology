# 123Technology 英文翻译与梗本地化参考

目标是让不认识原梗的玩家也能操作机器，让认识原梗的玩家读得出笑点。本文解释选词，不是另一份语言表。实际文案只维护在 [zh_CN.lang](../src/main/resources/assets/123technology/lang/zh_CN.lang) 和 [en_US.lang](../src/main/resources/assets/123technology/lang/en_US.lang)。语言键、标点、代码接入和热切换见 [本地化说明](localization.md)。

## 先看这句话用在哪里

1. 用完整语言键查中英文，再找调用处。确认它是物品名、机器说明、结构提示、按钮还是报错。内部注册名是查找线索，不一定是显示名，例如 `item.itemLeekBox.name` 是食品。
2. 先译玩家需要的信息。名称要能在 NEI 中搜到；结构提示要说清位置、数量和替换条件；报错要让玩家知道缺什么。涉及电压、并行、概率、耗时或容量时，对照实现，尤其分清“每轮”和“每并行”。若原文与实现冲突，先核实，不要只在一种语言里改规则。
3. 再处理笑点。物品名尽量简短，包袱放在 Tooltip 里。按钮、警告和报错不靠读懂梗才能操作。未确认的群内称呼、数字出处或人物关系，保留原文线索，不补编背景。

## 需要保持的写法

- **滚木 / 棍木：`log0`；超理学：`Hyperology`。** `log0` 同时借用原木 `log` 和无定义的 `log(0)`。保留小写和数字零，不改成 `Log O`、`log(0)` 或 `Rolling Log`。可观测态与不可观测态分别用 `Observable` 和 `Unobservable`。材料、熔融流体和锻炉说明都要接得上这个梗。
- **铱锇钐、NeI、锑星。** 材料名沿用 `Iridiosamarium`，元素写法保留 `IrOsSm`。合金 `NeI` 和查配方的 `NEI` 大小写不同。行星名用 `Antimonia`，元素符号用 `Sb`，不要把行星译成恒星。
- **OneLastMachine。** 作者确认是 EVA 梗，保留原名，不能据此推断这是最后一台机器或项目停更宣言。
- **恩情。** 物品名用 `The General's Favor (Enqing)`，数量、输入限制和报错保留可搜索的 `Enqing`。不要在英文里擅自点出中文刻意省略的人名。`for.bees.species.enqing` 是恩情蜂的物种名，不用于机器报错。太阳工厂停机和异星渔场缺恩情时都保留“恩情不足而憋憋”的梗。
- **韭菜盒子、塔斯汀、铑钯。** 食品用 `Chive Pocket`，不是容器 `Leek Box`。汉堡保留 `TST` 和 `Tastien`。化工厂可用 `Lao Ba's Secret Sauce` 表现“老八秘制”，同时保留 `Rh-Pd`；普通铑钯材料和结构方块仍用对应的技术名称。
- **社群称呼是专名。** 老登用 `Laodeng`，群体用 `Laodengs`，包括直接称呼玩家时。例：`Yes, you, Laodeng.`、`Laodengs Only`。单数所有格用 `Laodeng's`，复数所有格用 `Laodengs'`。不要换成 `old-timer`、`veteran` 或 `Old Master`。普通的“老玩家”不受此限。
- **同系列称呼。** 小登、中登、新登、旧登分别用 `Xiaodeng`、`Zhongdeng`、`Xindeng`、`Jiudeng`，复数同样加 `s`。遇到“小中老登”这类省略写法，英文展开各个称呼，保留排比。
- **憋憋。** 作为专名或口头禅时保留 `Biebie`，不要机械替换成 `LOL`。报错优先写清停机原因。
- **人物与署名。** 玩家 ID 保留原拼写和大小写，如 `NewMaa`。蓝狗是 NewMaa 的形象，红狗和黄狗是群友，实体名沿用 `Blue Dog`、`Red Dog`、`Yellow Dog`，不替换为玩家 ID。固定品牌署名按 [Vibe 开发约定](vibe.md) 处理。

## 怎么保留笑点

- `ote.tm.bbpf.1`：`Nothing here but log0.` 让锻炉和材料共用一个词。不要在游戏里追加数学解释。
- `GT5U.gui.text.recipe_result.noEnqing`：`Out of the General's Favor! Not enough Enqing.` 前半句玩“失宠”的双关，后半句明确指出缺少的物品。空间不足时优先保留后半句。
- `ote.tm.fz.5`：巨凛冰借用排位段子的口吻。用 `rank`、`hardstuck` 表现卡段位，仍要保留上有 TST 冰箱、下有 GT 原版冷冻机的比较。不要把玩笑写成实际的机器等级限制。
- `ote.tm.s9in1.1` 到 `ote.tm.s9in1.7`：整段一起读。先像传说一样讲述，再承认是刚编的故事。保留 `DreamMasterXXL` 和 `+2 parallels`，不要把故事里的数字当成机器默认并行。

## 提交前检查

- 按大小写核对两种语言的键和重复次数。未编号的占位符保持类型和顺序。`%1$s` 等编号参数可以随英文语序移动，保留编号、类型和次数，确保变色和恢复样式仍包住对应词组。按[颜色与格式](localization.md#颜色与格式)核对 `%%`、保留的 `§` 格式码、`<BR>`、单位和公式。只改英文措辞时，不必重写中文文件。
- 同时查旧译名、关键词和相关键，覆盖物品、材料、流体、蜜蜂、配方、WAILA、GUI 和报错中实际出现的地方。别对同音词或缩写做全局替换。
- 实机检查长名称、按钮宽度和 Tooltip 换行，切换语言后复查普通页与结构页。未做实机验证时，在交付说明里注明。
