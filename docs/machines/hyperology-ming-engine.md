# 大明天工开物神机 Mk.I 试做型

**123 永乐大典牌复制机** · [超理学](../hyperology.md) UEV 独立多方块 · [提案 #241](https://github.com/CallmeSHaobe/123Technology/issues/241) · 设计稿，尚未实装

> 考其名于永乐大典, 求其法于天工开物.
>
> 凡有其名而无其法者, 准予追认, 不准开工.

**神机取名于宋应星的《天工开物》。** [《天工开物》](https://www.chnmuseum.cn/zp/zpml/gjwxbt/202203/t20220301_254061.shtml)初刊于崇祯十年（1637），以图文讲述农工技艺。[《永乐大典》](https://www.nlc.cn/pcab/xctg/bd/20190320_176916.shtml)则是永乐六年（1408）修成的类书，按韵编排，汇录群书。两书相隔 229 年。下文的“工部增补本”和古籍中的格雷配方都是游戏虚构。

**工部按《天工开物》造物，翰林院凭《永乐大典》考据。** 天井里悬着《天工开物》工部增补本，翻开可见器械图、用料和工序。两翼的《永乐大典》供查名物、搜佚文、比对旧方。“永乐大典牌”是这台复制机的老字号。

工部照增补本制硝基苯五千升，支领硝酸五千升。户部从旧账里翻出同样一釜，领料却只三千升。两部相持不下，遂请翰林院查阅《永乐大典》。

**翰林院调取了 Git 提交记录。**

![文渊阁正面构想。天井悬《天工开物》工部增补本，两翼藏《永乐大典》，台基内设罗丹线圈。](hyperology-ming-engine.png)

**工部补图第一百二十四 · 文渊阁正面拟制图。** 据[国家图书馆展览资料](https://www.nlc.cn/pcab/ztzl/csb/2021/202211/P020221130456490928784.pdf)，《天工开物》附图 123 幅。本图由 123Technology 续绘。

> 自此图以下, 皆须接电.

[三种工艺](#神机三用) · [硝基苯案](#工部第一案-硝基苯制法) · [主机与供场](#文渊阁与地下机房) · [收录新佚方](#翰林院收书则例) · [机上题辞](#机上题辞)

## 神机三用

上帝机的[原子构造模块](hyperology-god-machine.md#一号与二号塔如何重构元素)用质子、中子、电子重构元素。大明神机让玩家选择**按哪一版工艺生产**。同一种产物可以在原机器里照新方做，也可以在文渊阁里调出旧方，按旧账交料。两条产线可以并存。

| 工艺 | 玩家交给神机什么 | 取回什么 |
| --- | --- | --- |
| 复原 | 扫描样品，将数据球收入文渊阁，按方供应 UU 物质 | GT 复制机原有产物。原方每份耗多少 UU，神机照付多少 |
| 辑佚 | 以实物考证一门工艺，此后每批交足原料、UU 物质和电力 | 省去若干中间加工的指定产品 |
| 正本 | 选定有版本出处的旧方，供应该版所列物料及神机另列的费用 | GTNH 曾经能够制造、后来改方或失传的产物，连同该版副产物 |

### 复原 · 文渊阁掌书

一座藏书阁集中保管数据球。选中馆藏即可反复调用，球留在阁内。原有扫描和复制沿用 GT 的样品要求。合金、化合物和特殊材料可以增收，须逐条核定 UU 价格、场强和耗时。装入一件物品不会自动生成它的复制配方。

### 辑佚 · 工部补图

> 须先得其物一件, 方可考知大明早已有之.

以一枚合金齿轮为例。翰林院查《永乐大典》，考定其名。工部据样补绘一页《天工开物》齿轮图，左页画从炉料到成齿的工序，右页开列每枚用料。玩家调出此图，交足各组分金属、UU 物质和电费，神机便依图完成混粉、冶炼、冷却与成形。第二枚齿轮仍须再交一份料。炉渣和余料也要逐项核算。

首批可从合金、板杆齿轮、多层电路基板、化合物与量产机壳中选题。基板保留基材、金属与蚀刻液，机壳保留昂贵核心件。需要上一级工厂才能做出的关键材料，仍由那座工厂供应。

**试以 UMV 机械臂呈验。** 《永乐大典》查有其名，《天工开物》缺了图样。退回原件，另颁《大明原创技术证明》一纸，既不作配方凭据，也无任何工业用途。

> 经考证, 此物确系大明首创.
>
> 惟遍检天工开物, 未见其制.

### 正本 · 工部照旧开炉

正本专收能查到原始记录的旧配方。在 NEI 翻到《永乐大典》校记，比较旧方、改方及出处。选定一版，《天工开物》工部增补本就按该版列出整张工单。神机只运行单独收录的版本，常规机器继续使用整合包原配方。旧时的材料用量、今日的物品映射、神机另收的工费分开列，免得后人把 UU 物质也考证到上游源码里去。

## 工部第一案 硝基苯制法

> 户部奏, 西洋所传之法, 每釜浮支硝酸二千升.
>
> 工部覆, 若依旧制, 则有违物质守恒定律.
>
> **朱批: 此律何年颁行?**
>
> *法不溯及既往.*

GTNH 玩家在 [#10650](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack/issues/10650) 中报告了 2.2.0.0 的化工厂配方。GT++ 于 **2022 年 7 月 5 日**合并 [PR #223](https://github.com/GTNH-Museum/GTplusplus/pull/223)。对这一釜硝基苯，当次修订只多收了 2,000 L 硝酸。后来连硫酸账也改了。

| 每釜用度 | 永乐原本 [修订前](https://github.com/GTNH-Museum/GTplusplus/blob/01a7da7eac14f697c91501fc63920d3e7cdfe689/src/main/java/gtPlusPlus/core/item/chemistry/GenericChem.java#L931-L953) | 西洋改本 [合并后](https://github.com/GTNH-Museum/GTplusplus/blob/bb5461632e7778d74cc51b8fc2bec26fca95a25b/src/main/java/gtPlusPlus/core/item/chemistry/GenericChem.java#L927-L950) | 今本 [GT5U 5.09.54.265](https://github.com/GTNewHorizons/GT5-Unofficial/blob/5.09.54.265/src/main/java/gtPlusPlus/core/item/chemistry/RecipeLoaderGenericChem.java#L387-L400) |
| --- | ---: | ---: | ---: |
| 投入苯 | 5,000 L | 5,000 L | 5,000 L |
| 投入硫酸 | 3,000 L | 3,000 L | 1,000 L |
| **投入硝酸** | **3,000 L** | **5,000 L** | **5,000 L** |
| 投入蒸馏水 | 10,000 L | 10,000 L | 10,000 L |
| 产出硝基苯 | 5,000 L | 5,000 L | 5,000 L |
| 副产稀硫酸 | 3,000 L | 3,000 L | 无 |
| 电路档位 | [12](https://github.com/GTNH-Museum/GTplusplus/blob/01a7da7eac14f697c91501fc63920d3e7cdfe689/src/main/java/gtPlusPlus/core/item/chemistry/GenericChem.java#L1138-L1140) | 12 | 12 |
| 基础耗时 | 30 秒 | 30 秒 | 30 秒 |
| 原机功率 | 500 EU/t | 500 EU/t | 480 EU/t |

**工部试算。** 作坊开足 256 并行，一批出硝基苯 1,280,000 L。比今本省硝酸 512,000 L，多领硫酸 512,000 L，还得给 768,000 L 稀硫酸留出路。厂里若缺硫酸，工部尚书大可以继续用今本。

**拟收录整张旧方。** 领旧额的硝酸，就连旧额的硫酸和稀硫酸一起领。上表为游戏源码校勘，神机的供场、电费和 UU 附加量另定。入册前还要把稀硫酸回收、硝基苯发电与维场消耗合在一起试算。

## 文渊阁与地下机房

地上作重檐藏书阁，白石台基、朱柱、金瓦。编修时，两翼《永乐大典》依次亮起，铌场将考定的条目送入天井。若有可用工艺，悬空的《天工开物》便翻到对应图页。开炉时，锑场托起图中的零件，依次装配成形。御印落下，输出总线交货。台基之下安放罗丹线圈、工业聚能锅和电子流发生器。

| 项目 | 设计取值 |
| --- | --- |
| 主机 | UEV 装配线，研究站研究一本原版书。拟用 UEV 与 UIV 电路、成组 UHV 扫描仪和复制机、数据球、数据访问仓及电黄金 |
| 编修与生产 | 编修用 51,000 Bn 铌场，生产用 51,000 Bs 锑场，按当前工序取一极 |
| 藏书阁 | 暂按 256 个数据球。卷目与配方绑定，换卷只影响下一批 |
| 生产能力 | 暂按基础 256 并行，满配目标 16,384 并行，无损超频。实际并行受供电、物料和输出空间限制 |
| 建筑 | 暂拟宽 33、深 33、高 29 格。正门置主机，两翼设藏书仓，台基层接能源、物品、流体和无线锑场铁锅端子 |

**一台特大锑场发生器足以起步。** 先开负场编修，再切正场生产。若要省去切换，可用两台分供两极，或由上帝机的发功模块分别外发。断场暂停，恢复后续做同一批，不重扣原料。

现行[无线网络](../../src/main/java/com/newmaa/othtech/common/machine/machineclass/WirelessAntimonyField.java)每极最多传 114,514，同队同频道只取同极最大值。[上帝机内部](../hyperology.md#供电与场强)的 51,000,000 不能直接传到阁内。拟让可接收范围内的场强决定基础并行，再以线圈和藏书阁扩建提高上限。各档倍率、最终尺寸和主机用料留待试算。

## 翰林院收书则例

**每收一方，留一页校记。** NEI 默认翻开《天工开物》图页，给玩家看本机实际投入、产出、场强和工费。切到《永乐大典》校记，才见底本、异文与朱批。以后补卷按下表逐项填写。

| 栏目 | 记载内容 |
| --- | --- |
| 卷名与底本 | 产物、原机器、整合包或模组版本、改动前后的源码链接、关联 Issue 或 PR |
| 异文 | 哪一项改了多少，连同电路、催化剂、概率、副产物、耗时和功率一并核对 |
| 今译 | 失效的旧物品如何映射到现行物品，哪些条件保留，神机另收多少 UU 与电力 |
| 复核 | 按相同产量比较新旧总成本，检查拆解回收、发电及副产物循环，确认不会跳过关键进度 |
| 朱批 | 取一处真实改动写一句批语。找不到版本证据的自拟工艺归入辑佚 |

同一方不得兼取历代最省的投入、最高的产量和最有利的副产物。盛装物品的容器、带库存或特殊数据的设备、多方块控制器与卷册本身均不开放通用复制。

## 机上题辞

### 普通页 · 御前奏对

中文用文言，英文仿早期现代英语，采用现代拼写。两种语言都把御批留到奏疏末尾。英文可在问句的逗号后换行。

| 文言 | Early Modern English |
| --- | --- |
| **大明御製之器 - 天工開物神機** | **An Imperial Marvel of the Great Ming - The Heavenly Works Engine** |
| 昨有泰西人獻奇器一具, | Yesterday a man out of the West presented a curious engine at Court. |
| 自言古未之有. | "Never," quoth he, "hath the world seen its like." |
| 臣等奉敕考之, | At Your Majesty's command we searched the books. |
| 其名見於永樂大典, | In the *Yongle Dadian* we found its name, |
| 其制詳於天工開物, | and in the *Tiangong Kaiwu* the very draught thereof. |
| 蓋國朝舊物也. | 'Tis an ancient device of our own realm. |
| 上覽其圖, 良久, 曰, | His Majesty looked long upon the draught. At length he spake. |
| **既係舊圖, 何以墨跡未乾?** | **"If this draught be so ancient, how comes it that the ink is yet wet?"** |
| 稽古以明其理, 開物以成其用. | We seek the art in books of old and put it to the proof. |
| 凡古之所能造者, 今皆可復之. | What men of old could fashion, we may fashion anew. |

两种语言共用题词与落款。

> *Nihil novi sub sole.*
>
> 123Technology - Hyperology - GreatMingHeavenlyWorksDivineEngineMkIPrototype

### 搭建提示与 Shift 页

搭建提示先列仓位，末尾以淡紫色接臣下的答话，金色另记次日之事。烘炉只见于批注，结构清单不计入。

| 文言 | Early Modern English |
| --- | --- |
| 臣等惶恐, 頓首頓首. | We tremble, Sire, and bow twice to the ground. |
| **翌日, 工部增置烘爐一座.** | **On the morrow the Board of Works ordered a drying oven.** |

Shift 页依次列出尺寸、分层用料、主机位置与仓位，最后一行仿刻本题记。作者另用超理学专用方法 `addHyperologyAuthor` 署名 NewMaa。

> 宋應星著, NewMaa 增補, 西洋諸夷抄.
>
> Written by Song Yingxing. Enlarged by NewMaa. Copied throughout the West.

### 运行批注

状态栏保留直白的原因，批注另起一行。

| 状态 | 文言 | Early Modern English |
| --- | --- | --- |
| 电力不足 | 戶部未嘗撥款. | The Board of Revenue hath not paid a penny. |
| 原料不足 | 巧婦難為無米之炊. | The finest cook can boil no rice where there is none. |
| 缺少数据球 | 此卷已佚. | This volume is lost. |
| 配方不存在 | 遍考群籍, 未見其制. | We have searched the books and found no such design. |
| 禁止复制 | 此乃國之重器, 非奉詔不得擅造. | None may make its like save by Imperial warrant. |
| 首次编纂完成 | 經考, 果為我朝舊物. | As we supposed, 'tis an ancient work of our own. |
| 输出仓已满 | 府庫充盈, 天下大治. | The storehouses are full. All is well under Heaven. |

### 永乐大典残卷二百四十一

将神机自身呈送编修，历时 241 tick，原件奉还。所得残卷只供收藏。打开[原提案](https://github.com/CallmeSHaobe/123Technology/issues/241)，亦可核对全文。

> **永乐大典卷之二百四十一 · 天工开物神机**
>
> TODO
>
> *原文仅存西洋文字四字, 其义未详.*
