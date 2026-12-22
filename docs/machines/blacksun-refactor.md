# 黑日重构：存档兼容与验收

[现行代码索引](blacksun.md)说明四台机器的分工。以下记录 2026-12-18 相对 `8276010` 的迁移结果，并非本次构建报告。早期六阶段实施方案见 `git show 3171ca3:docs/blacksun-refactor.md`。

以下兼容标识记录当时的机器重构。后续太阳核心方块和五级凝晶改为新存档方案，`blackSunComponents` 只保留 2 和 11，详见[现行方块注册和采矿限制](blacksun.md#太阳核心与日冕之门)。

## 当时保留的兼容标识

- 保留 [MachineLoader](../../src/main/java/com/newmaa/othtech/common/machine/MachineLoader.java) 中的 23600–23603 与对应内部注册名。`Layout` 的 0 至 3 仍供结构凭证、翻译、预览和渲染使用。
- `oth.blackSun.process` 及其 `controls`、`remaining`、`retry`、`paused`、`batchPower`、`batchParallel`、`lastBatch`、`lastFlows`、`pending`、`reserved`、`effects`、`tier` 和各机专有键。`batchPower` 继续存有符号十进制字符串，不缩成 `long`。
- `oth.blackSun.verifiedFrame`、`oth.blackSun.verifiedPorts`、`oth.blackSun.serviceBinding` 仅属于世界中的机器。掉落控制器可携带档位和加工状态，不携带成形凭证；NEI 虚拟世界不写入真实机器的掉落状态。
- `oth_black_sun_team_v1` 和团队首产位、`blackSunComponents` 的 meta、流体注册名与结构资源路径。首产记录不随控制器交易转移。四台主机语言键已单独迁移到[传统 OTE 短代号](blacksun.md#机器提示与贴图)。

## 单独跟踪的问题

| 证据 | 结论与处理 |
| --- | --- |
| 已用编译后的 `SiphonLoad` 复算 | 仅订购 1,000 L/s 元始物质，电力和仓容充足时，两档都是普通和强化各需 1 并行、产量及 EU 相同。开启强化且有足量极化液时，`preferBoost` 平局选强化，控制器仍请求 10 / 40 L。先记录现状，是否改为平局优先纯电另行决定。 |
| 源码与语言资源对照 | 第四阶段已补正中文 `ote.tm.sdmsa.4` 的“每个团队”。专用状态能显示缺料等原因，GT 通用结果仍只区分成功与 `NONE`。 |
| 独立服务端日志 | `RecipesBlackSun` 加载期间 GT 记录 `EUt > Practical Voltage`，例如 134,217,728 对 125,829,120 EU/t。加载器继续执行到 `BlackSunPreview` 并完成启动。未逐条核实配方可用性；本轮不改配方电压或平衡。 |
| 待实测 | `BlackSunFrame` 每 100 tick 错峰强制复查。增殖器和 MAX 湮灭核心分别为 42,263 和 42,645 个结构单元（含控制器）。先测服务端耗时；结构规模本身不能证明 TPS 下降，也不能据此移除复查。 |

## 可重复的离线检查

在仓库根目录执行：

```powershell
.\gradlew.bat --offline blackSunCheck blackSunNbtCheck compileJava reobfJar
python src/regression/blacksun/verify_structures.py
```

评估基线通过编译、原有数学和动画回归及仓库内结构检查。重构后重复检查，并新增以下覆盖：

- `blackSunCheck`：20 / 100 tick 周期首、中、末及边界暂停恢复，失败重试与停机维护，缺少付款标志时的旧倒计时，虹吸小订单强化平局。检查对象是生产代码中的 `CycleClock` 与计算类，未模拟仓室或电网。
- [blackSunNbtCheck](../../src/regression/blacksun/nbt/BlackSunNbtCheck.java)：在单独 JVM 用测试父类替代需要 Forge 启动环境的 `OTHMultiMachineBase`，加载实际编译的黑日基类、四台 OTE、IO 和 Minecraft NBT。用合成的旧全量标签执行读取、写出、再加载，核对本机键、九位控制值、缺字段默认值、有符号大功率、预扣与积压、结构凭证不随掉落物转移及部分指令边界。测试父类仅在该任务的类路径生效，不加入模组源码集。
- 扩展 `blackSunNbtCheck`：16 组升级路径覆盖分片缺失、未完整加载、核心移除和同位替换；检查候选档位不提前写回、动态列表和大数反序列化、长度不一致及截断快照回退。
- `verify_structures.py`：检查仓库内七份结构资源、升级关系、中英文提示编号连续性和公共按钮键。未传 `--workspace`，未与外部 GTStructure 工程逐格比较。

## 第六阶段集成记录

2026-12-18，在 `build` 下用独立工作目录和临时 Forge 测试模组运行开发环境 `runClient` 与 `runServer`，未加载玩家存档。以下为当次运行记录，不是上述 Gradle 回归任务自动覆盖的场景。

| 检查 | 结果与边界 |
| --- | --- |
| 客户端 | GT 注册表 23600 至 23603 对应正确，结构定义和蓝图可加载，七种流体图标非空。用合成状态调用四个业务页的绘制入口；英文切换简体中文并重载资源后，普通说明与建造提示均变化。未模拟玩家操作完整窗口。 |
| 独立服务端 | 新世界正常启动、保存和停服。用 GT 创建真实控制器实例，读取含冗余字段的合成旧标签，核对已付剩余 9 tick、保存与再加载后的档位和蓝图。未在世界中搭建完整机器。 |
| 普通仓和无线账目 | 直接连接 GT 仓室实例，单个空仓不能同时容纳两种流体；输入 1,000 L 扣 400 L，扣 2,000 EU，待交付 100 L 经存读和两次刷新只交付一次。 |
| 预扣和积压 | 预扣 100 L 抵用 150 L 请求，实际再抽 50 L。8,000 L 待交付遇到仅余 7,900 L 的普通仓，读档后只补交 100 L 到 ME 输出缓存；另测 3,000,000,001 L 分段交付，重复刷新不多发。未接入在线 AE 网络。 |
| 团队占用 | 两个不同 UUID 加入同一 GT 团队。在同一世界不同坐标，第一台虹吸机结算订单后，第二台返回 `occupied`。不等同于两个在线玩家同时操作。 |
| 发布包 | 含公共基类、四个页面、七份结构、终端贴图、七套流体贴图与动画及双语资源；不含旧调度类、旧加工类、测试父类替身或探针。 |

**剩余验收**：用真实旧世界副本逐台续跑下一批并对账；在线 ME 同网争用、实际玩家并发；整机成形、破损、区块卸载和非破坏式建造；NEI 虚拟世界掉落、完整 GUI 输入和 WAILA / 特效同步。
