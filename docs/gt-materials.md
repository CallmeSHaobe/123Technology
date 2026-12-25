# GT Materials 注册与自动加工配方

本文以聚甲烷为例，说明怎样给材料生成零件、控制加工耗时与功率，并限制工作台合成。源码基线为项目使用的 GT5U `5.09.54.265`。升级 GT 后，优先复核文末列出的生成器和实际注册结果。

| 想调整的内容 | 从哪里改 | 需要留意 |
| --- | --- | --- |
| 生成哪些材料形态 | `MaterialBuilder` 的形态开关、矿辞前缀、`SubTag` | 前缀还受 GT 的生成条件和禁用表控制 |
| 随质量变化的加工时间 | `addMaterial` 与 `setDensity` | 固定耗时的浇铸等配方不随 Mass 变化 |
| 常规加工功率 | `constructMaterial()` 后调用 `setProcessingMaterialTierEU` | 仅对读取该字段的生成器生效 |
| 熔融与回收 | 熔融形态、流体温度、回收开关 | 提取器可能依据温度计算功率 |
| 禁止手工制作零件 | 配方加载完成时按工作台产物过滤 | 检查只能手工制作的零件，补齐机器路线 |
| 某条手写配方的条件 | 该配方的 `.duration(...)` 和 `.eut(...)` | 材料的加工参数不会自动改写手写配方 |

## 1. 注册材料和形态

[OTHTechnology](../src/main/java/com/newmaa/othtech/OTHTechnology.java) 调用 [OTHMaterials.install()](../src/main/java/com/newmaa/othtech/common/materials/OTHMaterials.java)，将 `registerAll` 挂入 `GregTechAPI.sBeforeGTPreload`。新增材料时按以下顺序接入。

1. 在对应材料类中创建 `MaterialRegistrar`。构建器放在工厂回调内，等 GT 初始化材料时再访问其他 `Materials`。
2. 在 `OTHMaterials` 增加静态字段和 `assign` 分支，在 `registerAll()` 末尾追加注册。保持注册名、`setName` 和赋值键一致。
3. [MaterialRegistrar](../src/main/java/com/newmaa/othtech/common/materials/MaterialRegistrar.java) 在 `onMaterialsInit()` 中构建材料，由 [MaterialIds.next()](../src/main/java/com/newmaa/othtech/common/materials/MaterialIds.java) 从 999 向下分配空闲 ID。保留已有顺序。可选模组会改变占用情况，配方应引用材料对象，避免硬编码某次运行的 ID。涉及 TST 时参阅[互斥注册手册](tst-compatibility.md)。
4. 按[本地化说明](localization.md)同步维护中英文名称。聚甲烷使用 `Material.polymethane`、`fluid.molten.polymethane` 和 `fluid.molten.polymethane.name`。流体注册名为 `molten.polymethane`。贴图和渲染见 [GT 材料渲染](assets/gt-material-render-effects.md)。

[HyperologyMaterials](../src/main/java/com/newmaa/othtech/common/materials/HyperologyMaterials.java) 提供两种实例。

- **仅生成粉末**。锑化亚锑和三锑化二锑在 [BWMaterials](../src/main/java/com/newmaa/othtech/common/materials/BWMaterials.java) 中通过 BartWorks 的 `GenerationFeatures.onlyDust()` 注册。修改这两种材料时从 `Werkstoff` 定义入手。
- **生成整套加工件**。聚甲烷启用 `addDustItems()`、`addMetalItems()`、`addGearItems()`、`addToolHeadItems()`，并显式加入 `round` 和 `cellMolten`。当前 GT 的 `wireFine` 要求 `METAL`，三至五重板要求 `MULTI_PLATE`。熔融路线使用 `SMELTING_TO_FLUID` 和熔点。`cellMolten` 是熔融单元前缀，`addFluid()` 用于普通流体。

配方中优先使用 GT 已提供的访问器。其他零件按矿辞前缀取出。

```java
Materials polymer = OTHMaterials.Polymethane;
ItemStack plate = polymer.getPlates(1);
ItemStack gear = GTOreDictUnificator.get(OrePrefixes.gearGt, polymer, 1);
FluidStack molten = polymer.getMolten(144); // 一个锭的材料量
```

## 2. 质量和加工时间

`Materials.getMass()` 按以下优先级计算。

1. 设置了 `setElement(...)` 时直接返回元素质量。
2. 未指定元素且组成列表为空时返回 `Element.Tc.getMass()`，当前为 98。这两个分支都不会使用密度。
3. 有组成时，按各组分的质量和用量计算加权平均，再按密度缩放。令 `M` 为 GT 的一个标准材料单位，正数按 Java 整数除法截断。

```text
density = (M × densityMultiplier) / densityDivider
Mass    = (density × Σ(组分用量 × 组分 Mass)) / (Σ组分用量 × M)
```

聚甲烷的关键参数如下，省略其余形态设置。

```java
.addMaterial(Materials.Carbon, 1)
.addMaterial(Materials.Hydrogen, 4)
.setDensity(6_250, 1)
// ...
.constructMaterial()
.setProcessingMaterialTierEU(250)
```

碳和氢的质量分别为 12 和 1，结果为 `(12 + 4 × 1) × 6250 / 5 = 20000`。计算时保留分子到最后，提前把 `16 / 5` 截成 3 会算错。同比放大所有组分用量不会改变加权平均值。

`setChemicalFormula("(CH₄)ₙ")` 控制显示，GT 不会解析该字符串来推断组分。`setTool(耐久, 等级, 速度)` 控制工具属性。修改组成或极端密度时，还要复核分解、回收和整型溢出风险。

## 3. 加工功率和配方生成器

`GTUtility.calculateRecipeEU(material, defaultEUt)` 在材料加工功率为 0 时返回生成器默认值，否则直接返回材料设定值。参数单位是 EU/t，传入 `250` 会得到 250 EU/t。若希望使用标准配方功率，可传 `TierEU.RECIPE_HV` 等常量。

下表为聚甲烷的**基础配方**，按每秒 20 tick 换算，未计入机器超频。实测指隔离客户端加载后读取的配方表。推算指按本版本生成器计算的值。

| 加工 | 时间规则 | 基础耗时 | EU/t | 依据 |
| --- | --- | ---: | ---: | --- |
| 卷板机，锭压单板，电路 1 | `max(Mass, 1)` tick | 1000 s | 250 | 实测，`ProcessingIngot` |
| 卷板机，两个锭压双层板，电路 2 | `max(2 × Mass, 1)` tick | 2000 s | 250 | 推算，`ProcessingIngot` |
| 流体固化，144 L 浇铸锭或板 | 固定 32 tick | 1.6 s | 250 | 推算，`ProcessingIngot`、`ProcessingPlate` |
| 流体固化，144 L 浇铸小齿轮 | 固定 16 tick | 0.8 s | 250 | 推算，`ProcessingGear` |
| 流体固化，576 L 浇铸大齿轮 | 固定 128 tick | 6.4 s | 250 | 推算，`ProcessingGear` |
| 组装机，框架 / 转子 | 分别为 64 / 20000 tick | 3.2 / 1000 s | 250 | 实测 |

**流体提取有独立规则。** `GTRecipeRegistrator` 的熔融回收分支按材料量计算 `max(1, 24 × 材料量 / M)` tick。功率先取 `max(8, floor(sqrt(2 × T)))`，再按所在电压档的 `VP` 修正。这里的 `T` 取自熔融目标流体的实际温度。当前聚甲烷为 400,000,000 K，单板提取按该分支推算为 24 tick、28,284 EU/t。调整熔点时要检查机器是否仍能处理回收配方。

**平衡时同时检查替代路线。** 提高 Mass 可以显著延长卷板时间，但固定耗时的浇铸仍很快。当前 [RecipesHyperology](../src/main/java/com/newmaa/othtech/recipe/RecipesHyperology.java) 中两条甲烷聚合均需鉲粉催化剂，每批消耗 2304 L 甲烷，基础耗时 8 秒。HV 共用配方用电路 2 产出 12 个聚甲烷锭。EV [大型专属配方](hyperology.md#大型专属反应)用电路 1 直接产出 2304 L 熔融聚甲烷，相当于 16 锭。基础功率由 `GTValues.VP[tier.voltageTier]` 指定。

## 4. 禁止工作台制作部件，保留机器加工

`NO_RECIPES` 会影响自动配方，`NO_WORKING` 和 `NO_SMASHING` 也会改变机器路线或零件生成条件。`ProcessingGear` 对部分手工配方检查 `getProcessingMaterialTierEU() < TierEU.IV`。这里的 `TierEU.IV` 为 8192，`TierEU.RECIPE_IV` 为 7680。其他生成器可能采用不同条件，单靠提高功率无法统一禁止手工合成。

项目在 `FMLLoadCompleteEvent` 阶段经 [RecipeLoader](../src/main/java/com/newmaa/othtech/recipe/RecipeLoader.java) 执行 `RecipesHyperology.loadRecipes()`，由其调用私有方法 `registerPolymethaneProcessing()`。聚甲烷的制备与用途见[超理学反应表](hyperology.md#特色反应)。GT 的部分手工配方带有 `NOT_REMOVABLE` 标记，常规 `GTModHandler.removeRecipeByOutput()` 会跳过它们。因此这里直接过滤 `CraftingManager` 的配方列表。

- 只检查 `IRecipe.getRecipeOutput()`。通过 `GTOreDictUnificator.getAssociation()` 同时识别材料和前缀，当前只处理聚甲烷。使用聚甲烷部件组装其他成品的配方仍可保留。
- 豁免 `dust`、`dustSmall`、`dustTiny`、`ingot`、`nugget`。豁免只保留已存在的配方。新增前缀默认也会被过滤，扩展材料形态时要检查这个范围。
- 无固定输出、缺少 GT 关联或在过滤后注册的配方不会命中。排查遗漏时应检查最终工作台配方列表及加载时序。

三个原先依赖手工合成的工具头改由组装机制作，每次 10 秒、250 EU/t。

| 产物 | 组装机输入 |
| --- | --- |
| 圆锯片 | 聚甲烷板 ×4，4 号编程电路（不消耗） |
| 链锯头 | 聚甲烷板 ×2，钢板 ×4，钢环 ×2 |
| 扳手头 | 聚甲烷板 ×4，钢环 ×1，钢螺丝 ×2 |

圆锯片的四张板也能在扳手头输入中找到，所以额外使用电路区分。给其他材料加限制前，先找出只靠工作台获得的零件，再补齐机器配方并检查输入冲突。

## 5. 验收与排查

1. 编译并打包，在[隔离 GTNH 客户端](../README.md#调试完整-gtnh-客户端)加载完成后，读取 `getMass()`、`getProcessingMaterialTierEU()`、`getMolten(144)` 和流体温度。聚甲烷预期为 20000、250、`molten.polymethane` 和 400,000,000 K。
2. 缺零件时检查 `OrePrefixes.doGenerateItem()` 的形态开关、禁用表和条件，再查矿辞及机器配方输出。矿辞别名可能指向同一物品，例如 `gear` 和 `gearGt`，不能用矿辞条目数代替物品数。
3. 检查卷板机、组装机、流体提取机和流体固化机。确认一张板与 144 L 熔融聚甲烷能双向转换，三个工具头按实际输入都能匹配目标产物。区分 NEI 基础参数和指定机器后的超频参数。
4. 遍历最终工作台输出，确认没有被禁部件，检查基础粉末换算、其他材料和使用聚甲烷作原料的成品配方。材料注册顺序或可选依赖变化时，分别在对应环境验证。

### GT5U 源码定位

项目通过 [dependencies.gradle](../dependencies.gradle) 引入 `GT5-Unofficial`。打开对应版本的 sources JAR，按类名和方法查找。

| 路径 | 重点 |
| --- | --- |
| `gregtech/api/enums/` | `MaterialBuilder`、`Materials.getMass()`、`Element`、`OrePrefixes.doGenerateItem()`、`SubTag` |
| `gregtech/api/util/` | `GTUtility.calculateRecipeEU()`、`GTRecipeRegistrator`、`GTModHandler.RecipeBits` |
| `gregtech/loaders/oreprocessing/` | `ProcessingIngot`、`ProcessingPlate`、`ProcessingGear`、`ProcessingShaping`、`ProcessingToolHead` |
