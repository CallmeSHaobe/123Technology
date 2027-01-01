# Mixin 必要性核查

本次核查没有发现可以无条件删除、同时保持现有功能的注入。建议先合并两组同点回调，再评估能否把锑星旧物品迁移交给 Postea。前两项可把 45 个类减至 43 个，替换迁移钩子后可减至 42 个。类数不等于运行开销。

## 范围和证据

以下数量仅描述原审计快照。后续接入见[超理学概率干涉](#超理学概率干涉)和[环保局排污取证](#环保局排污取证)。

- [主配置](../src/main/resources/mixins.123technology.json) 声明 11 个通用类和 7 个客户端类。[延迟加载器](../src/main/java/com/newmaa/othtech/utils/LateMixins.java) 最多再选 27 个。[延迟配置](../src/main/resources/mixins.123technology.late.json) 的空数组由加载器动态补充，须保留。45 个[源文件](../src/main/java/com/newmaa/othtech/mixin/)均有唯一注册入口。具体启用数量随物理端和模组列表变化。
- 对本地编译输出读取 @Mixin 及方法注解，按目标类展开，用 ASM 对照开发环境字节码。样本包括 Forge 1.7.10、GT5U 5.09.54.265、Galacticraft 3.4.35、CropsNH 2.0.140、BlockRenderer6343 1.4.25、Et Futurum 2.7.3，另补入可选 TST 0.8.0。48 个类与目标的组合中，64 项方法选择器均命中，14 项指定调用目标的检查均找到调用。MCP/SRG 备选名按同一组计数。
- 这只能排除明显的目标缺失。未启动完整客户端或专服，未验证混淆环境、其他变换器执行顺序、每个处理器签名、Shadow、Invoker 或所有分支的实际触发。以下是保留当前玩法和存档语义的建议。

## 优先精简

| Mixin | 核查结果与做法 |
| --- | --- |
| PositronCannonArmsMixin、LonginusThrowPoseMixin | 同为 ModelBiped.setRotationAngles 尾部回调，重复读取玩家、手持物和左右臂。合成一次分派。阳电子炮持有即生效，朗基努斯之枪仅使用时生效，保留蓄力插值。 |
| BlackSunPreviewMaterialsMixin、VoidNexusPreviewMaterialsMixin | 同为 BRUtil.getIngredients 返回回调。合并控制器查询，分别处理材料。只有黑日分支要求当前渲染层包含控制器，不能把该判断提前到公共部分。验证材料栏、分层和样板导出。 |
| GTOrePrefixOTHMixin | 11 组分支只有两种规则。盐酸、空气、石头、黑花岗岩、红花岗岩、玄武岩、钢、青铜、黄铜、木炭共用 9 个前缀，氯仅 ore 和 rawOre。可提取材料判断与前缀判断，避免在 GT 枚举初始化期间缓存尚未就绪的对象。保留未命中时的原逻辑。GT 的 mGeneratedItems 仍受禁用列表和 mCondition 限制，无法直接等价替换。 |
| LegacyMetaItemStackMixin | 锑星草、土、沙和微型宇宙控制方块共用 [LegacyMetaBlocks](../src/main/java/com/newmaa/othtech/common/blocks/LegacyMetaBlocks.java)。保留隐藏的旧注册名，以便重启后仍能识别未加载区块和库存中的数字 ID。`ItemStack.readFromNBT` 返回时只替换旧物品和 Damage，保留数量及附加标签。区块加载时单独转换已放置的方块。上帝锑冠仍用 Meta 0，由 FML 直接映射。[任务币印模](machines/counterfeit-mint.md#从独立印模-id-升级)共用一个物品和 14 个元数据，旧编号由 Forge 保留，币种映射按世界保存。相同读档钩子只在物品未解析且旧编号匹配时补回对应印模，兼容 EndlessIDs 的 `idExt`。若改用 Postea，需先验证多次重启后延迟加载的区块、玩家背包和嵌套物品。 |

[加载器](../src/main/java/com/newmaa/othtech/utils/LateMixins.java) 可在 getMixins 内只取一次物理端，复用客户端判断，保持可选模组条件。主配置和延迟配置的时序不同，不能仅因文件少而把二者合并。

## 维度、世界生成和配方

| Mixin | 保留原因或后续检查 |
| --- | --- |
| GTDimDefOTHMixin | DimensionDef 以私有静态映射查维度，DimensionHelper.register 负责另一张表。三个维度可统一用 putIfAbsent，保留太阳核心禁用默认鸿蒙之眼配方的设置。 |
| GTStoneTypeOTHMixin | StoneType.contains 只认内部 StoneBuilder 注册的岩石。锑石需匹配 blockAntimonias 和 meta 0，避免草、土、沙进入月岩判定。 |
| GTOreLayerHelperOTHMixin | GT5OreLayerHelper.init 仅遍历 OreMixes.VALUES，再生成不可变索引。自定义矿脉另行注册。可考虑只重算新增矿脉涉及的维度，先比较各维度权重、NEI 和异星渔场。 |
| ItemDimensionDisplayRendererOTHMixin | 保留通用加载。GT 的 BlockDimensionDisplay 构造时也调用 getPrefix，EyeOfHarmonyRecipeStorage 会读取缓存的火箭等级。Aa 固定为 4，R3 读取配置，Sc 固定为 10。锑星实际登陆等级可配置，改 Aa 前应确认配方平衡是否也要跟随。 |
| EtFuturumUndergroundMixin | 分别拦截常规与延迟世界生成，避免 GeoFront 和中央教条区被额外装饰。 |
| AntimoniaMapMixin | 同步星图轨道时间和补画概览黑月，两个不同渲染时机。 |
| RossRainSplashMixin | 锑罗斯专属雨滴颜色。若明确放弃这一视觉效果可独立移除。 |
| MixinCropLoader | CropsNH.postInit 先注册作物，再连续注册突变、方面和 GT 配方。OTH 排在 CropsNH 后面，直接移至自身 postInit 会错过这段顺序。 |
| CircuitComponentOTHMixin | 在 GT 快照 values() 前扩展 NAC 枚举。对上游字段和构造器敏感，升级 GT 时优先回归元数据冲突和组件查找。 |
| CircuitComponentFakeItemOTHMixin | 补充上述组件的客户端图标，枚举扩展本身不提供对应图标。 |
| NACBoardProcessorOTHMixin | 槽液准入、配方校验、杂质处理缺一会改变加工规则。可评估把 HashSet.contains 的 Redirect 改为可组合包装，保留原判断。 |

## 环保局排污取证

两个钩子均由 [LateMixins](../src/main/java/com/newmaa/othtech/utils/LateMixins.java) 加载。它们保留 GT 原调用，只在服务端比较调用前后的实际污染量。过滤至零、清污与环保局自己的分摊都不产生排污证据。

| Mixin | 取证位置和检查要点 |
| --- | --- |
| [BureauMufflerMixin](../src/main/java/com/newmaa/othtech/mixin/BureauMufflerMixin.java) | 包装 `MTEMultiBlockBase.polluteEnvironment` 的两处消声仓调用。单仓和分流都按实际排污口取证，保留主控与消声仓的对应关系。升级 GT 时重新核对这两处调用。 |
| [BureauDirectPollutionMixin](../src/main/java/com/newmaa/othtech/mixin/BureauDirectPollutionMixin.java) | 包装带 `IGregTechTileEntity` 的 `Pollution.addPollution` 重载。直接排污的机器以自身为排污口，跳过仓室，避免重复记录。 |

[取证记录](../src/main/java/com/newmaa/othtech/common/machine/bureau/BureauEvidence.java)只随已加载的区块保留，时限为 600 tick。核对[六档辖区](tst-compatibility.md#环保局升级)的边界、主控和排污口跨区、区块卸载与原位更换设备。强制督察拆除外部消声仓前还要通过方块破坏事件检查。

## 超理学概率干涉

GT5U 5.09.54.265 的六个定向注入共用[仓位接口](../src/main/java/com/newmaa/othtech/common/machine/machineclass/hyperology/RPPort.java)。升级 GT 时需同时检查结构字符、抽签调用及完工回调。保留 GT 全局概率算法和共享配方。

| Mixin | 注入点与复查项 |
| --- | --- |
| RPStructureMixin | 仅扩展鸿蒙之眼 H、量子操纵者底部 H 和一、二、三、五、六级净水单元的 H、A、B、B、H。保留原始机壳与仓室。检查搭建提示、重复仓拒绝和重检后移除。只有干涉仓向 Waila 提供概率，主机保留原生提示。检查鸿蒙和 QFT 开工锁定、净水实时预估、反复查看不动账、停机或拆仓后不再显示。 |
| RPQFTLogicMixin | 核对 `MTEQuantumForceTransformer$3` 仍为 QFT 的匿名加工逻辑。读取原机电路编号，在并行与超频检查通过后修改本次概率数组的一项。物品、熔化物品、流体共用一次结算，仍用原机的两个产物回调抽签。 |
| RPQFTMixin | 开工锁定，存档保留本批概率、待入账数和原队伍。核对 ME 拒绝、断电和等离子体不足。后者会清空产物并强制进度到顶，仍会调用完工回调。 |
| RPEyeMixin | 在 `processRecipe` 传给原生并行抽签的参数上干涉。成功并行和支出在开工时锁定，收入随批次存档，正常完工才入账。检查单并行保底、失败时空返还、停机、星阵与 BlackSunEyeMixin 的成功产物认证。 |
| RPWaterMixin | 只有带仓且经过扣料的周期才允许在 `endCycle` 的最终抽签时存取。调试、硬性失败和未接入的单元沿用原判。GT 抽签用小于等于，干涉时下移一个万分点以精确覆盖目标数量的签。 |
| RPWaterFailureMixin | 五级读取 `ruinedCycle`，六级读取 `removedTooEarly`。工艺报废时预估和结算都跳过干涉。有效配方允许从 0% 提升或从 100% 降低，按实际并行计费。 |

## 太阳核心与黑日

| Mixin | 保留原因或后续检查 |
| --- | --- |
| SolarWaterMixin | 在区块写入前拒绝直接放水。仅依靠地狱维度标记覆盖不了机器直接写入。 |
| SolarGravityMixin | 生物和掉落物走不同的 GC 方法，玩家另有下降速度限制。单一维度重力参数不能覆盖两者。 |
| SolarOwnerMixin | 为非 GT 太阳能设备保存所有者和零头。写入侧会经过通用 TileEntity，建议测量后再缩小范围。 |
| SolarCoverMixin、SolarCoverStorageMixin | 前者处理绑定和注能，后者保存管道上的安装者。不能直接删存储逻辑。CoverLegacyData 默认保存整数，改用封面自身 NBT 必须兼容旧整数和管道上的 UUID。 |
| SolarGeneratorMixin | GT 发电机独立调用 increaseStoredEnergyUnits，不经太阳能覆盖板。它和 SolarCoverMixin 的 Redirect 可分别评估 WrapOperation，保持原调用次数与结算条件。 |
| SolarDysonMixin | TST 发射端和接收端需兼顾阻止新启动与停止已运行任务，接收端还要继续释放预留点数。 |
| SolarOreAdapterMixin、SolarOreBlockMixin | GT 的支持判断、编码、解码和注册、创造栏是不同路径。GTBlockOre 会在支持判断后枚举岩种，不能只留 supports。开发字节码的 getSubBlocks 有两次目标调用。 |
| SolarFermiumMixin | GT++ 镄走独立适配器，需区分天然与放置矿并处理时运。 |
| SolarVoidMinerMixin | 在虚空采矿权重入表前限制掉落，不覆盖鸿蒙之眼的独立矿池。 |
| SolarEyeStorageMixin、SolarEyeStoneMixin | 前者过滤 DD 并在 NEI 发布前加入 Sc，后者替换 Sc 的岩粉。GT 默认 getStoneDustType 对未知键返回占位物。 |
| SolarIntegratedOreMixin | 两版综合矿处理厂分别持有私有纯净矿集合，均需保留凝晶筛分中间物。 |
| SolarOreProcessingMixin | TST 独立扫描矿物，跳过其默认生成后再注册适配流程。只在装有 TST 时加载。 |
| SolarMoteLockMixin、SolarMoteNeiMixin | 分别处理锁定配方扣料和 NEI 重叠槽位。仅调整显示不能替代扣料校验。 |
| BlackSunProductionMixin、BlackSunEyeMixin | GT 常规批量输出与鸿蒙之眼直写 AE 走不同调用。回归成功、失败、罐装机和重复计数。 |
| BlackSunFluidTooltipMixin | 注入 gregtech.common.items.ItemFluidDisplay。现有物品提示事件处理的是 codechicken.nei.item.ItemFluidDisplay，类名相同但类型不同。 |

## 其余客户端与移动逻辑

| Mixin | 保留原因或后续检查 |
| --- | --- |
| BlackSunStructureScanMixin、VoidNexusStructureScanMixin | 同在 GTConstructableScan.run，但前者包裹 getStacksForElement，后者包裹 estimateTierFromConstructable 的两个调用。合文件不会减少注入点，保留独立职责。 |
| VoidNexusResearchPaginationMixin | 根据当前字体和翻译分页，静态分段不能保证不同语言的行宽。 |
| VoidNexusSkyMixin | 在指定雾效阶段渲染。开发字节码有 5 次 setupFog，当前 ordinal = 1，升级渲染组件时要验证实际阶段。 |
| IC2ChaosLocaleMixin | 只为可选 zh_XS 资源包覆盖 IC2 的语言表。若不再支持该资源包可移除，不能根据仓库未捆绑资源包推断功能已废弃。 |
| MusicDuckingMixin | 对音乐分类的归一化音量施加动态衰减，删除会失去压低背景音乐效果。 |
| PoweredElytraMovementMixin、PoweredElytraTextureMixin | 前者限定移动范围并在阻力计算后助推，后者替换翅膀纹理。移动钩子覆盖 EntityLivingBase，改挂点前应验证 Et Futurum 的变换顺序、客户端与服务端轨迹及耗电。 |
