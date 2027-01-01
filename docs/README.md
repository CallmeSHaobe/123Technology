# 123Technology 开发文档

从[仓库约定](../AGENTS.md)确认本次修改的必读项。下面按任务列入口；标为方案或快照的资料不作为当前实现依据。

| 要做什么 | 从哪里开始 |
| --- | --- |
| 核查 Mixin 注入与精简方案 | [Mixin 必要性核查](mixin-audit.md) |
| 新建或修改机器 | [Vibe 开发约定](vibe.md) · [OTE 模板](../src/main/java/com/newmaa/othtech/common/machine/_OTEMachinePattern.java) · [DeepSeiko](machines/deepseiko.md) · [黑日系列](machines/blacksun.md) |
| 大型冰淇淋机 | [开店、维修、自动营业和回归测试](machines/ice-cream.md) |
| 大型假币铸造厂 | [银行材料、办照、开模、铸币和三机联测](machines/counterfeit-mint.md) |
| 超理学机器、配方与材料 | [超理学总览](hyperology.md) · [机械方块](hyperology.md#机械方块) · [大型超理学反应器](hyperology.md#大型超理学反应器) · [锑场设置](hyperology.md#锑场设置与运行) · [特大锑场发生器](hyperology.md#特大锑场发生器) · [RP 粒子与概率干涉仓](hyperology.md#rp-粒子与概率干涉仓) · [上帝机搭建与操作](hyperology.md#超理学上帝机) · [中枢与八座副塔设计总览](machines/hyperology-god-machine.md) · [大明天工开物神机设计稿](machines/hyperology-ming-engine.md) · [双环设计稿](hyperology.md#早期双环设计稿) · [旧版动画预览](machines/antimony-field.html) |
| 注册 GT 材料、调整零件耗时与功率、限制手工合成 | [GT Materials 注册与自动加工配方](gt-materials.md) |
| 调整配方与可选依赖 | [TST 互斥注册、结构方块与双环境验收](tst-compatibility.md) · [历史配方溯源表](archive/gt-recipe-audit.md) |
| 改名称、提示或任务 | [OTE 机器 Tooltip 风格](ote-tooltip-style.md) · [本地化](localization.md) · [英文专名与梗](english-translation.md) · [任务书](quest-i18n.md) |
| 预览 GuideNH 双语指南和展柜结构 | [GuideNH 本地预览](guidenh/README.md) |
| 改地形、建筑或通道 | [三维度布局与验收路线](ross123b/ross123b-three-worlds.md) · [传送与旧档安全](ross123b-central-dogma.md) |
| 改角色、对话或模型 | [绫波丽玩法、配置与隐私](ayanami/ayanami-animation.md) · [当前模型与渲染检查](ayanami/ayanami-winefox.md) |
| 制作贴图或音乐 | [像素画](assets/pixel-art.md) · [Angelica 连接纹理](assets/angelica-ctm.md) · [GT 材料渲染](assets/gt-material-render-effects.md) · [音乐工具与格式](music/redstone-music.md) · [JSON Schema](music/oth-music.schema.json) |
| 接入乐谱背景音乐 | [OTH Music API、资源包和播放生命周期](music/music-api.md) |
| 构建和发布 | [调试客户端](../README.md#调试完整-gtnh-客户端) · [构建与验收](vibe.md#windows-构建验收与-pr) · [许可证和发版检查](license-compliance.md) |

## Ross123b 专题

- **施工与实测**：[NERV 本部与 CD-01](ross123b/ross123b-nerv-interior.md) · [格纳库](ross123b/ross123b-hangar.md) · [主井与深层](ross123b/ross123b-deep-dogma.md) · [GT 机位](ross123b/ross123b-gt-retrofit.md) · [分区选材](ross123b/ross123b-chisel.md)。
- **考察与选型**：[EVA-X 参考与配对图](ross123b/ross123b-eva-x.md) · [StructureLib 评估](ross123b/ross123b-structurelib.md) · [NBT 建筑评估](ross123b/ross123b-nbt-structures.md)。提案不等于已接入生成器。

## 历史设计（已搁置）

- [OTH 数字音乐制谱工作站、独立音乐工作室与共享曲库设计备忘录](archive/oth-music-studio-design.md)：未实施，仅留存方案与体积评估，不属于当前开发路线。

## 维护约定

现行规则只维护一处，其他页面链接到该处。迁移包名或资源时同步检查文档入口、相对链接和示例命令。历史基线保留在 [archive](archive/gt-recipe-audit.md)，不要用旧行号推断当前配方。根目录的 [Ayanami](Ayanami.bbmodel) 与 [Asuka](Asuka.bbmodel) 是原始模型，区别于游戏加载的资源。
