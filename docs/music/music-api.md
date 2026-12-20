# OTH Music API：背景乐播放

一期提供一个客户端背景乐槽位。GT 机器空间声音、随身听和公共广播不占用这个槽位。调用方不需要创建合成线程或逐音符调用游戏声音系统。

## 第三方接入

依赖 `123technology` 的 Mod 在客户端初始化完成后、进入世界时从客户端主线程调用。公共类型在 `com.newmaa.othtech.api.music`。独立服务端和非客户端线程的静态播放入口返回 `STOPPED` 空句柄，不发包。实例控制也在客户端主线程执行。

```java
private static final OTHScoreResource INTRO = OTHScoreResource.of("example:region/intro");
private MusicHandle music;

void enter() {
    music = OTHMusic.playBackground(INTRO);
}

void leave() {
    if (music != null) music.stop(1500);
}
```

要覆盖资源包的播放策略，首次请求时改用：

```java
music = OTHMusic.play(MusicRequest.builder(INTRO)
    .mode(PerformanceMode.ENHANCED_PREFERRED)
    .loop(LoopMode.FOREVER)
    .startUs(0).volume(0.85F).fadeIn(1000).build());
music.setTrackGain("Lead", 0.75F);
music.setTrackMuted("Echo", true);
```

同资源重复请求返回原句柄，不重播或重设参数。新曲在后台加载、预缓冲，准备好后旧曲按其 `fadeOutMs` 退出。新曲准备失败保留旧曲。仅停止自己的音乐请使用句柄；`OTHMusic.stopBackground(ms)` 同时取消等待接管的曲目。`OTHMusic.isPlaying(id)` 只统计正在播放或渐出的实例。

## 资源包

在 `assets/example/scores.json` 中指定默认值。键相对于当前资源域的 `scores/`，不带扩展名。不同包的同名定义由高优先级包整体覆盖；未定义的 ID 使用引擎默认值。资源 ID 不能包含目录穿越、绝对路径、空路径段或 URL。

```json
{
  "region/intro": {
    "source": "auto", "mode": "enhanced_preferred", "loop": "forever",
    "volume": 1.0, "fadeInMs": 1000, "fadeOutMs": 1500
  }
}
```

`example:region/intro` 对应 `assets/example/scores/region/intro.nbs` 和 `intro.json`。不查找私人曲库、服务器投稿或唱片资源。优先级为显式请求、清单、引擎默认值。默认值：`auto`、`standard`、`score`、音量 1、淡入淡出 0 ms。

| 选项 | 行为 |
| --- | --- |
| `source: auto` | 有 NBS 时以它为准，配对 JSON 必须通过 SHA-256 和基础谱面校验，失配则忽略。NBS 损坏时失败；仅在无 NBS 时独立解码完整 JSON。 |
| `source: nbs` / `json` | 只读取指定文件。JSON 必须包含基础谱，不支持只写 `oth`。 |
| `mode: standard` | 使用基础谱。即使有逻辑轨分组，也不启用增强效果。 |
| `enhanced_preferred` / `enhanced_required` | 优先增强或要求增强；后者在没有合法增强时失败。 |
| `loop: none` / `score` / `forever` | 单次、遵循谱面、无限循环。后两者使用有效循环点，否则从零开始。`score` 遵循 `loop` 开关及 `maxLoops`，0 表示无限。 |

独立 `intro.json` 示例（不需要摘要）：

```json
{
  "format":"OTHMusic", "version":1, "metadata":{"title":"Intro"},
  "timeline":{"tempo":20,"lengthTicks":40},
  "layers":[{"id":0,"name":"Bell","volume":100,"panning":100}], "instruments":[],
  "notes":[{"tick":0,"layer":0,"instrument":7,"key":45,"velocity":80,"panning":100}],
  "oth":{"durationUs":2000000,"tracks":[{"id":"lead","name":"Bell","layers":[0]}],
         "events":[{"tick":0,"layer":0,"timeUs":0,"durationUs":400000,"gain":0.6,"pan":0}]}
}
```

用 `./gradlew.bat musicExportPair '-Pinput=intro.json' '-Poutput=build/music/intro.nbs'` 生成配对资源。修改 NBS 后需重新配对。完整字段见 [Schema](oth-music.schema.json)，限制和采样优先级见[红石音乐说明](redstone-music.md)。私人曲库仍只索引 NBS。

## 实例与线程

- `getState()`：`LOADING`、`BUFFERING`、`PLAYING`、`PAUSED`、`FADING_OUT`、`STOPPED` 或 `FAILED`。最后两种是终态。失败不在每个 Tick 重试。`isEnhanced()` 返回实际演奏模式。
- `getPositionUs()`、`getDurationUs()` 和 `seekUs(us)` 以微秒计，内部定位到最近采样帧。时长为单轮时长。定位清空旧 PCM、恢复持续音符，不重放已排队数据或定位前混响。`pause()`、`resume()` 保留位置。
- `setVolume(gain)` 和 `fadeTo(gain, ms)` 控制实例倍率，叠加初始音量、淡入淡出、MUSIC 和背景压低系数。`stop()` 立即停止，`stop(ms)` 渐出。
- `setTrackGain(id, gain)` / `setTrackMuted(id, muted)` 按区分大小写的逻辑 ID 操作，未分组的 Layer 使用 `layer:0` 等标识。增益限制在 0～1.5，轨道变化按混音块平滑。
- 主线程读取有界资源快照，后台解码、解析本地采样并演奏。每代缓存至多 8 首、合计 100,000 个音符。F3+T 丢弃旧代并恢复进度。非正常音源丢失时从听众位置重建，短时间内连续失败则释放槽位。缺失音色离线代奏，不因进入维度发起下载。

## 验收

运行 `./gradlew.bat musicApiCheck musicCodecCheck musicSynthCheck radioDecoderCheck`。普通回归无需私人制作工程。完整双循环渲染另运行：

```powershell
.\gradlew.bat musicApiCheck '-PmusicSamples=.' '-Psamples=build/evacover/v4' "-Passets=$env:APPDATA/.minecraft/assets"
```

Ross 使用 [双谱资源](../../src/main/resources/assets/123technology/scores/ross) 及 [播放清单](../../src/main/resources/assets/123technology/scores.json)。地表、GeoFront 和中央教条区共享时间轴，十条逻辑轨均为 100%。离开时渐出 1.5 秒，切维度时允许世界暂时为空最多 40 个客户端 Tick，断线清理。原版游戏音乐和 Galacticraft 太空音乐只在主题曲接管时互斥。试听及发版条件见[主题曲验收](redstone-music.md#6-更换主题曲后的验收)。

### 一期验证记录

- 完整采样离线连续两轮，每轮 20,878,733 帧、9,663 次触发，峰值 40 复音，无代奏或抢占。峰值 0.8549，RMS -17.81 dBFS。与原录音的分段对照见[还原记录](redstone-music.md)。离线测试不测游戏中的声音设备或欠载。
- 隔离开发客户端的单人临时世界验证了三维度共用同一句柄、音乐音量归零冻结进度、恢复、定位至 00:51、资源重载、离开停止和重新进入。切维度时游戏可能清掉流式音源，连续 4 次更新找不到音源后从最后的听众位置恢复，10 秒内最多恢复 3 次。
- 正式包、开发包、源码包均核对双谱和 9 份许可及声明。双谱压缩数据共 220,025 字节，原 OGG 为 3,652,402 字节。对照录音仅保留在本地制作目录，不进入 JAR。人工试听和长时游戏播放检查仍需单独完成；公开发布另需确认授权。

### 后续范围

后续先实现 GT 空间音频和短谱 PCM 缓存，再接入标准 OTE 的消声、停机策略并用抽象圣殿验证完整周期。随身听及 MV 播放器统一会话、动态分轨、维度混音和程序化乐谱不属于本期 API。
