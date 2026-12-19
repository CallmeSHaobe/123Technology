# 红石音乐：Ross 主题曲与 GT 播放器设计

**当前使用 V4.1 完整版 OGG。** 双端共享的 NBS 编解码器、OTHMusic JSON、曲库和离线工具已实现。客户端实时合成、GT 单方块播放器和唱片迁移尚未上线。保留 V3 作为完整十轨的编曲基线，V4 作为全音色测试版。新曲不要求用满所有乐器。

## 1. 当前播放入口

[ClientProxy](../src/main/java/com/newmaa/othtech/ClientProxy.java) 注册 [RossTheme](../src/main/java/com/newmaa/othtech/client/RossTheme.java)，直接从类路径读取 [music/komm_susser_tod.ogg](../src/main/resources/assets/123technology/sounds/music/komm_susser_tod.ogg)。Ross123b、GeoFront 和中央教条区共用一个循环音源。跨维度时沿用该音源；离开三维度、音乐或主音量归零时释放。游戏暂停时暂停，声音系统重载后重新建立音源。

这里不走 `sounds.json` 的 `record.EVA_B`。六张旧唱片的 `record.*.ogg` 为空占位，供玩家自行配置资源包。不要为替换背景音乐而填充占位、恢复旧音乐包或重复打包整曲。当前客户端无需安装新音色或联网合成。

| 版本 | 保留用途 | 与其他版本的差别 |
| --- | --- | --- |
| V3 | 完整十轨基线 | 主唱、合唱、回声和伴奏共 7,402 个音符；V3-B 是去掉独立主唱的对照版，不能替代基线 |
| V4 | 20 音色覆盖测试 | 11,358 次采样触发，含四种铜管；用来找缺失采样和音高映射错误 |
| V4.1 | 当前游戏版 | 同一份 V3 乐谱，13 种音色，9,663 次触发；保留主唱，铜管集中在后半段，风铃收尾 |

V4.1 使用竖琴、长笛、电子琴、吉他、贝斯、底鼓、军鼓、踩镲、铁琴、铃铛、风铃、小号和长号。小号 65 次、长号 120 次。少用装饰音是编曲决定，不是播放器的音色上限。

## 2. 分轨与复现

原曲先用 BS-RoFormer Vocals Gabox 分成人声 `01_` 和伴奏 `02_`。人声再用 Karaoke RoFormer 10.1956，伴奏再用 HTDemucs4_6stems。下表是本次导出的实际编号，不要把模型标签当作其他歌曲固定的声部顺序。

| WAV 前缀 | Pymss 标签 | 本曲用途 |
| --- | --- | --- |
| `01_01_` | other | 背景合唱，结合左右声道提取和声 |
| `02_01_` | karaoke | 独立主唱，约 00:51 进入 |
| `01_02_` | vocals | 伴奏残留人声，不重复叠加 |
| `02_02_` | drums | 分析鼓点，拆成 Kick、Snare、Hat |
| `03_02_` | bass | 贝斯 |
| `04_02_` | other | 弦乐及其他旋律 |
| `05_02_` | guitar | 吉他 |
| `06_02_` | piano | 钢琴 |

分轨中间件使用 44.1 kHz、立体声、32 位浮点 WAV。按约 75.989 BPM 编排。约 05:30 后合唱识别不稳定，取此前清晰的八小节作渐弱回声。十轨音符数为 Lead 333、Choir 200、Echo 137、Piano 1,828、Bass 675、Guitar 1,600、Strings 856、Kick 506、Snare 337、Hat 930。

**本地制作工程不属于干净检出的构建依赖。** 在运行 `clean` 前，另行备份 `build/evacover/` 的脚本、采样、乐谱、事件和环境，以及 `generate/` 中的母版与分轨。不要将制作缓存或原始音频整体放入模组资源目录。

1. 已有本地工程从 `build/evacover/` 运行。`track_v3.py` 分析 `generate/musik/`，`score_v3.py` 输出 `v3/score.npy` 和十轨 MIDI。已有乐谱时跳过这两步。
2. `python render_v4.py --chamber` 使用本地 `sounds.npz`、`hq/frames.npy`、`v4/` 铜管采样及 V3 乐谱，生成 `v4/events_chamber.json` 和 V4.1 音频。不带参数会生成全音色 V4。
3. 游戏只取 `generate/EVA_B_Noteblock_V4.1_4MB.ogg`，不是 `_preview`、高码率母版或 V3-B。用同一次混音分别编码，避免对 OGG 重复有损压缩。更换时同步更新[素材声明](../src/main/resources/META-INF/licenses/ASSETS-NOTICE.txt)和[发版审计](license-compliance.md)。

当前游戏文件为 Ogg Vorbis，44,100 Hz、双声道、20,878,733 帧（7:53.441），3,739,212 字节。上限按 4,000,000 字节计算。SHA-256：`a55e44d2eba9dea86f437d67ccdcd5f1d51016acc24e77bc8ef15e2de439b092`。

## 3. NBS 与 OTHMusic v1

**NBS 是唯一原生乐谱，JSON 是可选增强和离线交换格式。** 废止 ONS 草案，不实现私有压缩或 NBT 乐谱。NBT 留给未来机器、晶片及播放状态。[共享库](../src/main/java/com/newmaa/othtech/common/music) 只用 Java 8 和 Gson，不访问音频设备、游戏类、EtFR 或网络。两种输入均产生不可变 `MusicScore`，不在服务端合成音频。

### 3.1 安装和加载

客户端和独立服务端在 Forge `preInit` 创建 `config/123Technology/music/`。把 `example.nbs` 放在该目录顶层即可登记；增强文件必须是同目录的 `example.json`。只索引文件名，不递归、不上传、不自动转换或写回。只有 JSON 时只能离线导入。新增文件后重启或显式调用 `MUSIC.index(configDir)` 重建索引。

`OTHTechnology.MUSIC.load("example")` 按需读取。NBS 损坏时记录警告并返回空；同名 JSON 缺失则直接使用 NBS。增强文件的 `nbsSha256` 是 **NBS 原文件字节** 的 SHA-256，不是文件名或 JSON 的摘要。JSON 损坏、摘要缺失或不匹配、基础元数据、时间轴、图层、乐器或音符不同，均警告并回退原谱，不做模糊绑定。编辑 NBS 后先导出新的基础 JSON，核对并重新编排 `oth`，再成对导出。不要仅手改摘要。

### 3.2 格式边界

遵循 [Open Note Block Studio 文件规范](https://noteblock.studio/nbs)，小端读 Classic v0 到 v6，写 v5 或默认 v6。v0 使用 10 个内置乐器，v1 起按文件头确定自定义起点；v1/2 从最后一个音符推导长度；v2 起有图层声像，v3 恢复长度，v4 起有循环、锁定、音符力度、声像和微调。可缺省整个图层和乐器段，不能截断其中的记录。字符串写 UTF-8，读旧谱遇到非 UTF-8 字节按 Latin-1 解释。导出保留语义，不保证旧谱字节相同。

JSON 与内部内置 ID 按 0 到 19 顺序为 `harp, bass, basedrum, snare, hat, guitar, flute, bell, chime, xylophone, iron_xylophone, cow_bell, didgeridoo, bit, banjo, pling, trumpet, trumpet_exposed, trumpet_weathered, trumpet_oxidized`。`instruments` 只列自定义乐器，内部 ID 为 `20 + 数组下标`。v5 文件中 16 起是自定义，最多 240 个；v6 从 20 开始，最多 236 个。目标版本容量不足时拒绝写出，不截断。资源仅保存相对路径和基准键，不加载采样。

完整字段见 [JSON Schema（Draft 7）](oth-music.schema.json)。使用 UTF-8 标准 JSON，不使用 SNBT、Base64 或注释。最小增强示例（独立输入，无需预填摘要）：

```json
{
  "format": "OTHMusic", "version": 1, "metadata": {"title": "Example", "author": "OTH"},
  "timeline": {"tempo": 20, "lengthTicks": 40},
  "layers": [{"id": 0, "name": "Lead"}], "instruments": [],
  "notes": [{"tick": 25, "layer": 0, "instrument": 0, "key": 41, "velocity": 75, "panning": 90}],
  "oth": {
    "durationUs": 2000000, "tuningHz": 440,
    "tracks": [{"id": "lead", "name": "Lead", "layers": [0]}],
    "events": [{"tick": 25, "layer": 0, "timeUs": 1256000, "durationUs": 395000, "gain": 0.75234, "pan": -0.1}],
    "effects": {"sustain": true, "reverb": 0.218, "compression": true}
  }
}
```

- `tempo` 是每秒乐谱 Tick 数，精确到 0.01，与游戏 TPS 无关。`lengthTicks` 为不含末端的长度。`TempoMap.timeUs(tick)` 按绝对坐标一次取整为 `long` 微秒，不累加帧间误差。NBS 写出长度受有符号短整数限制，超过 32,767 Tick 明确拒绝。`loopStart` 从 0 开始，循环开启时 `maxLoops=0` 表示不限次数。
- 图层 ID 从 0 连续递增，`(tick, layer)` 唯一。音高 `key = MIDI - 21`，`pitch` 为音分；力度和图层音量分别保留，均默认 100。声像 0 左、100 中、200 右。自定义 `key` 默认 45。编辑统计默认 0，字符串默认空，锁定与循环默认关闭。
- `oth.durationUs` 包含尾音。增强事件必须一对一引用已有坐标，未覆盖的音符沿用基础谱。`timeUs` 是绝对时间，`durationUs` 为正，`gain` 是线性增益，`pan` 从 -1 到 1。每个 Layer 最多归属一条逻辑轨，轨 ID 唯一。`tuningHz` 默认 440，`sampleMidi` 留空或按 20 个内置 ID 提供采样原始 MIDI 音高。`effects` 默认关闭，预设和效果参数只保存，不执行 DSP。
- 单文件最多 16 MiB、单字符串最多 65,536 个 UTF-8 字节、250,000 个音符、1,024 个 Layer、24 小时、32 层 JSON 嵌套。结构白名单进一步限制实际嵌套。文件大小和数量上限同时生效，大型 NBS 展开成 JSON 可能超限。Schema 之外的跨字段约束、引用、唯一性和字节数由 Java 校验。

### 3.3 离线命令

在项目根目录运行，不启动 Minecraft。PowerShell 中将整个 `-P...` 参数放进引号，以免扩展名被拆成任务名。

```powershell
.\gradlew.bat musicInfo '-Pinput=example.nbs'
.\gradlew.bat musicConvert '-Pinput=example.nbs' '-Poutput=build/music/example.json'
.\gradlew.bat musicConvert '-Pinput=plain.json' '-Poutput=build/music/plain.nbs'
.\gradlew.bat musicExportPair '-Pinput=source.json' '-Poutput=build/music/pair.nbs'
.\gradlew.bat musicValidate '-Pinput=build/music/pair.nbs'
.\gradlew.bat musicImportEvents '-Pinput=build/evacover/v4/events_chamber.json' '-Poutput=build/music/EVA_B.nbs'
.\gradlew.bat musicImportEvents '-Pinput=build/evacover/v4/events.json' '-Poutput=build/music/EVA_B_V4.nbs'
.\gradlew.bat musicCodecCheck
.\gradlew.bat musicCodecCheck '-PmusicSamples=.'
```

默认不覆盖文件，确认后加 `-Poverwrite=true`。`musicValidate` 以 NBS 为入口时同时校验同名 JSON，回退情况返回失败；以 JSON 为入口只检查独立谱面。`musicExportPair` 先编码兼容谱，再按实际字节计算摘要并验证绑定。纯 NBS 丢失增强参数时默认拒绝，显式 `-PallowLossy=true` 才使用基础网格并报告损失。`-PnbsVersion=5` 选择旧版，显式有损时 16/17 改长笛、18/19 改吉他；成对导出不允许替换音色。

`musicImportEvents` 专用于本地 V4 系列，行格式为 `[秒, 声部, 采样名, MIDI, 增益, 声像, 时长秒]`，须按起音排序。按 20 TPS 最近 Tick 分配同轨辅助 Layer，保留原始微秒、分组、采样调音和混响尾奏。一个逻辑音符可展开为多次触发。导入结果仅存本地，不放进模组资源。普通 `check` 使用原创小谱；可选 `-PmusicSamples=.` 额外核对 `generate/EVA_B_Noteblock_V3.mid` 的十轨与音符数，并对两份制作事件做成对往返。

## 4. 客户端合成与音色

音色按需解析：玩家显式指定的音色包 → 1.7.10 原生资源 → 可选 Et Futurum Requiem（EtFR）/ AssetDirector → 玩家已有的高版本资源索引 → 离线备用音色。首版不主动下载，不要求服务端安装音频组件。资源重载时释放旧缓存，记录缺失音色与替代关系，不因缺一种乐器而跳过全曲。

| 音色来源 | 本地核对结果与实现注意事项 |
| --- | --- |
| 1.7.10 | 基础采样 `harp`、`bass`、`bd`、`snare`、`hat`、`pling`。采样存在不等于原版方块可选 |
| EtFR | 本地 2.6.65 和 2.7.3 GTNH 版本注册了现代音符盒事件，资源标识为 `minecraft_1.21.10`。需要实测采样是否可读，不能仅检查模组存在 |
| 高版本缓存 | 其余经典音色为 `guitar`、`flute`、`bell`、`chime`、`xylophone`、`iron_xylophone`、`cow_bell`、`didgeridoo`、`bit`、`banjo`。注意 `chime` 对应 `icechime`，`xylophone` 对应 `xylobone`，`basedrum` 对应 `bd` |
| 26.1 铜管 | `trumpet`、`trumpet_exposed`、`trumpet_weathered`、`trumpet_oxidized`。V4.1 只用第一、第三种。缺失时可用长笛或低八度吉他代奏，不能宣称与母版一致 |

客户端按采样时钟调度，后台用有限长度的 PCM 缓冲区混音，避免按 20 TPS 逐音符发包或调用 `playSound()`。按乐器基准音移调，保留起音，长音采用相位对齐循环和淡出。先做分轨音量、声像、静音与独奏，再做共享混响和输出限幅。参考 [GameRadioOutput](../src/main/java/com/newmaa/othtech/client/radio/GameRadioOutput.java) 和 [RadioPcmCodec](../src/main/java/com/newmaa/othtech/client/radio/RadioPcmCodec.java) 的流式输出与释放，不把外部转码器作为乐谱播放前提。

## 5. GT 单方块播放器与迁移计划

1. **先验证引擎。** 用 V3 核对完整主唱和十轨时间轴；静音 Lead 应得到 V3-B 的 7,069 个逻辑音符。V4 检查 20 种采样，V4.1 对照铜管进入、回声和尾奏。保留 OGG 回退，达到试听和性能要求后再切换。
2. **接入 GTTE。** 机器负责供电、晶片槽、播放控制和权限。晶片 NBT 只存曲目 ID、内容摘要、预设及混音参数。首版提供播放、暂停、停止、定位、循环、分轨静音与独奏；再扩展红石控制、变速、音色模块和广播终端。电压等级与复音上限由实测决定。
3. **同步多人播放。** 服务端同步机器坐标、曲目及摘要、起点、暂停位置和参数变更。客户端按共同时间定位，中途进入时恢复仍在持续的音符；摘要不符时提示缺曲，不播放同名错误文件。验证断电、拆机、卸载、切维度、重登和资源重载后没有残留音源。
4. **分阶段退役唱片。** 保留旧注册名，先验证旧存档、容器和现有配方，再决定隐藏展示、停用配方及兑换空白晶片。保留玩家本地导入入口，不恢复独立音乐包。曲目、改编和采样的发布核对独立于文件格式。
5. **扩展动态配乐。** 在单一时间轴上平滑改变各轨增益，例如地表突出钢琴、GeoFront 加入低音、下潜时减弱鼓组、深处突出合唱。不要在维度切换时重复启动整首曲目，也不改世界生成或通道逻辑。

## 6. 更换主题曲后的验收

- 完整解码前后核对帧数、峰值、声道及大小；运行 `gradlew.bat processResources`，核对输出目录与源文件摘要。发版前检查最终 JAR 只有一份主题曲，不含试听、母版或分轨。
- 客户端实听 00:51 主唱、03:48 合唱与铜管、05:30 回声、07:36 尾奏和循环接缝。验证三维度往返不断曲、不叠播，离开后停止；再测暂停、音量归零与资源重载。离线解码不能替代这一步。
