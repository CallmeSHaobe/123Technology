# 红石音乐：Ross 主题曲与 GT 播放器设计

**Ross 仍使用 V4.1 完整版 OGG。** 双端共享 NBS 编解码器、OTHMusic JSON 和曲库；客户端随身听与离线渲染共用 Java 8 合成核心。GT 单方块播放器和唱片迁移留待后续。保留 V3 作为完整十轨的编曲基线，V4 作为全音色测试版。新曲不要求用满所有乐器。

## 1. 当前播放入口

[ClientProxy](../../src/main/java/com/newmaa/othtech/ClientProxy.java) 注册 [RossTheme](../../src/main/java/com/newmaa/othtech/client/RossTheme.java)，直接从类路径读取 [music/komm_susser_tod.ogg](../../src/main/resources/assets/123technology/sounds/music/komm_susser_tod.ogg)。Ross123b、GeoFront 和中央教条区共用一个循环音源。跨维度时沿用该音源；离开三维度、音乐或主音量归零时释放。游戏暂停时暂停，声音系统重载后重新建立音源。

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
3. 游戏只取 `generate/EVA_B_Noteblock_V4.1_4MB.ogg`，不是 `_preview`、高码率母版或 V3-B。用同一次混音分别编码，避免对 OGG 重复有损压缩。更换时同步更新[素材声明](../../src/main/resources/META-INF/licenses/ASSETS-NOTICE.txt)和[发版审计](../license-compliance.md)。

当前游戏文件为 Ogg Vorbis，44,100 Hz、双声道、20,878,733 帧（7:53.441），3,739,212 字节。上限按 4,000,000 字节计算。SHA-256：`a55e44d2eba9dea86f437d67ccdcd5f1d51016acc24e77bc8ef15e2de439b092`。

## 3. NBS 与 OTHMusic v1

**NBS 是唯一原生乐谱，JSON 是可选增强和离线交换格式。** 废止 ONS 草案，不实现私有压缩或 NBT 乐谱。NBT 留给未来机器、晶片及播放状态。[共享库](../../src/main/java/com/newmaa/othtech/common/music) 只用 Java 8 和 Gson，不访问音频设备、游戏类、EtFR 或网络。两种输入均产生不可变 `MusicScore`，不在服务端合成音频。

### 3.1 安装和加载

客户端和独立服务端在 Forge `preInit` 创建 `config/123Technology/music/`。把 `example.nbs` 放在该目录顶层即可登记；增强文件必须是同目录的 `example.json`。只索引文件名，不递归、不上传、不自动转换或写回。只有 JSON 时只能离线导入。新增文件后可从曲库重新加载。

配置根目录与模组主配置共用 `config/123Technology/`，注意大写 `T`，资源域仍为小写 `123technology`。首次启动客户端时只补齐缺失的文件。旧目录 `config/123technology/` 在 Windows 上修正大小写；在区分大小写的文件系统上仅迁移下列三个音乐目录，目标已存在时保留两边，不合并或覆盖。独立服务端不创建个人设置。

```text
config/123Technology/
├── music/                         # NBS 与同名增强 JSON
├── music-player/
│   ├── settings.json              # 音量、背景音乐比例、复音上限、Assets 路径和联网授权
│   ├── preferences.json           # 选曲、位置、增强模式和分轨设置
│   ├── playlists.json             # 收藏、队列和播放顺序
│   └── instruments/custom/        # 用户自定义采样
└── music-cache/vanilla/26.1/      # 授权下载时按需创建
```

`OTHTechnology.MUSIC.load("example")` 按需读取。NBS 损坏时记录警告并返回空；同名 JSON 缺失则直接使用 NBS。增强文件的 `nbsSha256` 是 **NBS 原文件字节** 的 SHA-256，不是文件名或 JSON 的摘要。JSON 损坏、摘要缺失或不匹配、基础元数据、时间轴、图层、乐器或音符不同，均警告并回退原谱，不做模糊绑定。编辑 NBS 后先导出新的基础 JSON，核对并重新编排 `oth`，再成对导出。不要仅手改摘要。

### 3.2 格式边界

游戏曲库、随身听和 `musicRender` 仅在播放时将超过 100 的音符力度、图层音量及超过 200 的音符或图层声像限制到上限。每次读取只汇总警告一次，保留原始文件和摘要。曲库 `*` 表示兼容播放，`!` 表示缺失采样，两者可同时出现。截断记录、非法路径、无效引用和超出容量限制仍拒绝加载。`musicValidate`、格式转换及 JSON 仍严格校验，不静默改谱。

名为 `Tempo Changer` 且采样路径为空的自定义乐器作为控制事件保留，按 `abs(pitch) / 15` TPS 从该 Tick 起变速，零值忽略。同 Tick 以最后一个有效变速为准。曲长、起音、定位与循环共用分段时间轴；控制事件不发声、不计入音色数、不触发代奏。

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

音色按需解析：`config/123Technology/music-player/instruments/` → 当前资源包与原生资源 → 可选 Et Futurum Requiem（EtFR）/ AssetDirector 资源域 → `music-player/settings.json` 的 `assets` 指定的本地资源根目录（含 `indexes`、`objects`）→ 已验证的官方缓存 → 授权后后台补齐。无授权、断网、解码失败均可离线演奏。支持单声道与立体声 Vorbis OGG 和整数 PCM WAV，单文件最多 4 MiB、10 秒、8-96 kHz。采样不随模组分发。

自定义乐器先查 `instruments/custom/` 相对路径。`minecraft/damage/fallsmall.ogg` 这类引用也可在当前游戏资源包或玩家指定的本地 Assets 中查找 `minecraft/sounds/damage/fallsmall.ogg`，同样接受显式 `sounds/` 前缀。自定义乐器不参与联网补齐。

| 音色来源 | 本地核对结果与实现注意事项 |
| --- | --- |
| 1.7.10 | 基础采样 `harp`、`bass`、`bd`、`snare`、`hat`、`pling`。采样存在不等于原版方块可选 |
| EtFR | 本地 2.6.65 和 2.7.3 GTNH 版本注册了现代音符盒事件，资源标识为 `minecraft_1.21.10`。需要实测采样是否可读，不能仅检查模组存在 |
| 高版本缓存 | 其余经典音色为 `guitar`、`flute`、`bell`、`chime`、`xylophone`、`iron_xylophone`、`cow_bell`、`didgeridoo`、`bit`、`banjo`。注意 `chime` 对应 `icechime`，`xylophone` 对应 `xylobone`，`basedrum` 对应 `bd` |
| 26.1 铜管 | `trumpet`、`trumpet_exposed`、`trumpet_weathered`、`trumpet_oxidized`。V4.1 只用第一、第三种。缺失时可用长笛或低八度吉他代奏，不能宣称与母版一致 |

没有目标采样时，小号前两种转长笛，后两种转吉他；长笛、吉他、Bit、班卓和自定义乐器转钢琴；钟、风铃、木琴、铁木琴、牛铃转 Pling；迪吉里杜管转贝斯。按实际基准修正音高，基础采样仍缺失则用衰减正弦波。设置页列出来源及代奏，试听不需要加载整曲。

首次缺音色时先询问，拒绝后不联网。设置页可授权、撤销、重试或清理缓存（同时撤销授权）。只从 `piston-meta.mojang.com` 请求已固定 SHA-1 的 Minecraft 26.1 索引 `30.json`，仅取白名单中 20 个资源对象，固定 `resources.download.minecraft.net`，禁止重定向。索引、对象都检查长度和摘要后原子写入 `config/123Technology/music-cache/vanilla/26.1/`。撤销阻止后续请求；已发声的音符持有旧采样，新起音使用已补齐采样。服务器、乐谱及自定义乐器不能指定下载地址。

### 合成与输出

标准谱和非制作预设共用双声道峰值保护。提前混合 256 帧 (约 5.8 ms)，按相邻窗口的较大峰值平滑调整左右声道的共同增益，采样峰值上限 0.88。预读数据复用于下一块，不额外插入静音或改变曲长。V4/V4.1 增强预设保留原母带处理。零力度或零音量的标准音符不占用复音；增强事件以自身增益为准。复音被抢占时，旧音符保留最多 128 帧 (约 2.9 ms) 的淡出。定位时清空旧预读、淡出和限峰状态。

[MusicEngine](../../src/main/java/com/newmaa/othtech/client/music/engine/MusicEngine.java) 按微秒换算绝对采样帧。44,100 Hz、双声道 float、每块 1,024 帧，输出 16-bit PCM。解码预算 16 MiB，变调 LRU 48 MiB。默认 128 复音，可选 32/64/128/256，优先回收释放段的低响度音符。独立混音线程向 [GameRadioOutput](../../src/main/java/com/newmaa/othtech/client/radio/GameRadioOutput.java) 提交 PCM，3 个 2,048 帧缓冲可启动，队列最多 5 个（约 232 ms）。有限流写出末块后结束，直播仍允许暂时欠载。定位或切模式重建目标帧仍在发声的音符，不重放已排队 PCM；不恢复定位前混响历史。无需 FFmpeg。

默认按 NBS Tick、音符和 Layer 的力度与声像、微调和自定义基准演奏。匹配的增强谱可用于展示分组，但只有主动切到增强模式才使用精确事件、增益、调音及效果器。`V4`、`V4.1` 预设采用阶段匹配的循环体、各音色释放、等功率声像、干节奏与独立混响发送、0.218 混响、增益平滑与软限幅，464.4 秒后渐弱。实时版采用反馈延迟混响和因果增益跟随，区别于制作工程的离线卷积与双向平滑。普通谱不套用此渐弱或动态预设。

### 随身听

曲库、混音和音色页复用固定行控件，悬停时应根据当前行重新生成提示。验收时保持鼠标不动，滚动列表、切换排序或筛选，核对曲名、音轨及采样来源与可见行一致。

LV 装配机：钢板 2、LV 电路 1、LV 发射器 1、LV 可充电锂电池 1、音符盒 1，编程电路 18，5 秒、30 EU/t。设备不堆叠，容量 100,000 EU，LV 充电，不对外供电。正常 20 TPS 满电约 83 分 20 秒。右键开界面，潜行右键播放/暂停。

安装 Baubles Expanded 时，可将随身听放入任意已开放的饰品槽。进入「选项 → 控制 → OTH 数字音频」绑定打开随身听、播放或暂停、上一首、下一首，默认均未绑定。关闭界面后无需手持即可切歌。快捷键优先控制当前设备，否则按饰品栏、快捷栏、主背包的顺序选择。手动切歌按队列跳转，空队列使用曲库；即使在单曲循环模式下也可以切歌。

随身听使用两张 32×32 材质，待机显示音符，播放显示频谱。ModularUI2 使用客户端非暂停面板，不创建服务端容器。右侧页签依次为本地曲库、正在播放、分轨混音、音色与设置。曲库左键播放、右键只选中，心形键切换收藏；下方可将选中曲目加入或移出队列。播放页可拖动定位、切换演奏模式及循环方式。分轨每屏两列共十轨，M 静音、S 多轨独奏，增益 0-150%。静音 Lead 保留 Choir 和 Echo。曲库、分轨与音色管理均支持滚轮滚动。

`music-player/` 下 `preferences.json` 保存本地选曲、NBS 摘要对应的帧位置及混音，增强开关按 NBS 与增强 JSON 两个摘要共同记忆；`playlists.json` 存收藏、队列和播放模式。背包与饰品栏之间换槽、关闭界面及跨维度不主动结束。单人暂停时暂停音源，死亡、存入容器、丢弃、退出或失去供电时停止；重新登录不自动启动。

服务端分配设备 UUID，统一扫描饰品栏与主背包去重；拖动时只跟踪已授权的设备，不从鼠标上的物品启动新会话。饰品槽的 UUID 与电量变化通过 Baubles 同步，播放协议仅传 UUID、会话序号和操作码。缓冲完成后申请授权，开始播放后每 20 Tick 心跳；服务器检查持有关系，每 Tick 记 1 EU，按秒扣款，不足一秒在停止时结算，创造免耗电，心跳超时撤销。服务端不需要私人曲库、采样或音频设备。NBT 不存乐谱或个人偏好。

音源仅本人可听，音量为 RECORDS × 随身听音量，主音量由游戏应用。背景 MUSIC 类及 Ross 单独音源默认约 300 ms 压到 20%，约 800 ms 恢复；不写游戏配置，不影响唱片机或收音机。0% 使用近静音增益以免 1.7.10 直接销毁音源。

### 离线工具与验收

```powershell
.\gradlew.bat musicSampleInfo
.\gradlew.bat musicRender '-Pinput=build/music/EVA_B.nbs' '-Poutput=build/music/EVA_B_standard.wav'
.\gradlew.bat musicRender '-Pinput=build/music/EVA_B.nbs' '-Poutput=build/music/EVA_B_enhanced.wav' '-Penhanced=true'
.\gradlew.bat musicRender '-Pinput=build/music/EVA_B.nbs' '-Poutput=build/music/EVA_B_instrumental.wav' '-Penhanced=true' '-Pmute=Lead'
.\gradlew.bat musicRender '-Pinput=build/music/EVA_B.nbs' '-Poutput=build/music/EVA_B_lead.wav' '-Penhanced=true' '-Psolo=Lead'
.\gradlew.bat musicSynthCheck radioDecoderCheck
.\gradlew.bat musicSynthCheck '-PmusicSamples=.' '-Psamples=build/evacover/v4' "-Passets=$env:APPDATA/.minecraft/assets"
```

离线默认不联网、不覆盖、单次演奏。`-Psamples` 指定采样包，`-Passets` 指定本地资源，`-Pfloat=true` 导出浮点 WAV，`-Poverwrite=true` 显式覆盖；`-Pmute` 和 `-Psolo` 接受逗号分隔轨名。常规 `check` 不依赖制作文件。专项检查需先用一期工具生成 `build/music/EVA_B.nbs`、`EVA_B_V4.nbs` 及同名 JSON。制作和试听数据均不进入 JAR。

本地使用索引 17 和制作目录铜管：V4 全部 11,358 个事件、20 种音色、峰值 45 复音；V4.1 全部 9,663 个事件、13 种音色、10 轨、峰值 40 复音。均无代奏或回收。增强版与正式 OGG 都为 20,878,733 帧，标准 Tick 网格为 20,879,145 帧。V4.1 增强版与 OGG 的采样峰值分别为 0.855 / 0.812，全曲 RMS 为 -17.81 / -19.02 dBFS。下表为各起点后 8 秒的双声道 RMS 和单声道功率谱重心，不代表主观听感已验收。

| 时间 | 增强版 dBFS / Hz | 正式 OGG dBFS / Hz |
| --- | --- | --- |
| 00:51 | -17.21 / 319 | -18.44 / 313 |
| 03:48 | -17.09 / 436 | -18.58 / 421 |
| 05:30 | -18.33 / 508 | -19.42 / 473 |
| 07:36 | -25.56 / 574 | -27.12 / 541 |

Java 8 独立回归在 128 MiB 堆上限下跑完两份增强谱，V4.1 用时 21.25 秒，V4 用时 22.19 秒；这不是整合包增量内存测量。隔离开发客户端测试了 320×240 中英文四页绘制、资源重载、游戏 PCM 时钟；隔离服务端验证注册、装配机配方、充放电与禁止对外供电。临时单人平坦世界验证了授权、换槽、复制设备去重、暂停结算、增强定位、移出背包停播和背景增益恢复。该测试完成后客户端未自行退出，手动结束了测试进程，不算正常退出验收。真实多人连接、跨维度、死亡、播放中 F3+T、联网补齐及长时间稳定性仍需实测。

## 5. GT 单方块播放器与迁移计划

1. **先验证引擎。** 用 V3 核对完整主唱和十轨时间轴；静音 Lead 应得到 V3-B 的 7,069 个逻辑音符。V4 检查 20 种采样，V4.1 对照铜管进入、回声和尾奏。保留 OGG 回退，达到试听和性能要求后再切换。
2. **接入 GTTE。** 机器负责供电、播放控制和权限，直接选择服务端曲库，无需晶片。可选晶片只存曲目 ID、内容摘要、预设及混音参数。首版提供播放、暂停、停止、定位、循环、分轨静音与独奏；再扩展红石控制、变速、音色模块和广播终端。电压等级与复音上限由实测决定。
3. **同步多人播放。** 服务端同步机器坐标、曲目及摘要、起点、暂停位置和参数变更。客户端按共同时间定位，中途进入时恢复仍在持续的音符；摘要不符时提示缺曲，不播放同名错误文件。验证断电、拆机、卸载、切维度、重登和资源重载后没有残留音源。
4. **分阶段退役唱片。** 保留旧注册名，先验证旧存档、容器和现有配方，再决定隐藏展示、停用配方及兑换空白晶片。保留玩家本地导入入口，不恢复独立音乐包。曲目、改编和采样的发布核对独立于文件格式。
5. **扩展动态配乐。** 在单一时间轴上平滑改变各轨增益，例如地表突出钢琴、GeoFront 加入低音、下潜时减弱鼓组、深处突出合唱。不要在维度切换时重复启动整首曲目，也不改世界生成或通道逻辑。

## 6. 更换主题曲后的验收

- 完整解码前后核对帧数、峰值、声道及大小；运行 `gradlew.bat processResources`，核对输出目录与源文件摘要。发版前检查最终 JAR 只有一份主题曲，不含试听、母版或分轨。
- 客户端实听 00:51 主唱、03:48 合唱与铜管、05:30 回声、07:36 尾奏和循环接缝。验证三维度往返不断曲、不叠播，离开后停止；再测暂停、音量归零与资源重载。离线解码不能替代这一步。
