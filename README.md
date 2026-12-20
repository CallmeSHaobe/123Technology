<h1 align="center"> 123Technology</h1>
<p align="center">
  <img src="docs/assets/IrOsSm_logo.svg" alt="123Technology Logo" width="128" height="128">
</p>
<h3 align="center">GTNH</h3>

[英文readme | English Version Readme here](README.en.md)
***
## 关于此Mod
***
Release 提供谷歌生草语言包，不再附带独立唱片音乐包。模组仅保留《攻击战》唱片，直接使用内置的 `Enqing.ogg`。

项目代码采用 [GPLv3](LICENSE)。开发包、正式包和源码包中的 `META-INF/licenses/` 收录许可证全文及[第三方来源与素材说明](src/main/resources/META-INF/licenses/OTHT-NOTICE.txt)。
维护者请参阅[开发文档索引](docs/README.md)和[许可证、第三方来源与发版检查](docs/license-compliance.md)。

添加了一些额外内容有关GTNH的 , 含有梗内容 . 可单Mod运行 .

欢迎老登们提出新想法 憋憋.

若注意到了某些bug , 请报告到Issues里 .

一些参考来自Twist Space Technology 等其他私货模组 .

千万记得更新lang文件 , 否则tooltip会有很大错误 .

汉化lang仓库 : https://github.com/Kiwi233/Translation-of-GTNH .

有关于123Technology的TT机器爆炸 , 可在配置文件内控制 .

为规避mod命名导致的一些奇怪bug , mod的文件名通常是OTHTechnology .

切勿改动. 若因此出现bug概不负责 .

ModID 仍为123technology .

与 TwistSpaceTechnology 和 ScienceNotLeisure 有联动内容 .

包含部分AI生成内容 .

### 可选联动：GT Not Leisure（GTNL）

安装 [GTNL](https://github.com/GTNotLeisure/GT-Not-Leisure) 后，迷你蒸汽九合一可在原蒸汽输入位使用大型蒸汽输入仓、Pipeless Steam Hatch 或 Pipeless Jetstream Hatch，三者与原蒸汽仓四选一。Breel 蒸汽输入／输出总线可作为物品总线；无线排汽仓不能供汽。机器按 GTNL 的蒸汽种类倍率消耗仓内蒸汽。

不安装 GTNL 也可使用原蒸汽仓。开发时可用 `./gradlew runClient25 -PwithGtnl=true`（Windows 用 `gradlew.bat`）加载联动依赖；该开关不改变发布依赖。
***
## 感谢这些老登们
***
美术资源 ：

JulianChum  ABKQPO  LyeeR 商陆 Tmeex HuimaoX NSO_VOID

代码支持 ：

EOHBUFFER : Safari_Xiu

NHU : Keriils TC_traveler

BOXplusplus(?) luomolhx

kevenzh HuimaoX czqwq

0g123451 Lokisiuds

英文翻译 :

Strata-su & czqwq

感谢老登登们。
***
### 关于GTNH
***

1.3.0及其以下版本只支持GTNH2.6.1 , GTNH2.6.0可以运行但不保证无bug

1.3.0+支持GTNH2.7.0 or GTNH2.7.2

2.1.1_GTNH2.8.0支持GTNH2.8.0beta , 不能保证完全没有Bug,但是能跑

2.1.6+版本支持28x全部版本

2.1.9+支持GTNH290.

~~建议添加Mod：https://github.com/RetroForge/SkinPort~~
***

### 调试完整 GTNH 客户端

***
不需要预装 GTNH 或启动器。首次运行时，Gradle 会自动下载并校验 **GTNH 2.9.0 官方 Java 8 客户端（Windows x64）**、TST 0.8.0、Forge 和 Minecraft 1.7.10 游戏库及资源。整合包本身约 700 MiB，首次运行需要联网；任务使用 Gradle 的 Java 8 工具链。

```powershell
.\gradlew.bat runFullGtnhClient
.\gradlew.bat runFullGtnhClient --debug-jvm
```

也可以在 IDE 的 Gradle 运行配置中填写 `runFullGtnhClient --debug-jvm`，再用 **Remote JVM Debug** 连接 `127.0.0.1:5005`。客户端会等调试器连接后才开始启动。调试的是本次构建的正式 JAR，请用当前项目源码设置断点。

也可以先运行 `./gradlew prepareFullGtnhClient` 单独下载，不启动游戏。下载缓存位于 `build/gtnh-official-cache/`，运行目录位于 `run/gtnh-official-client/`，都不读写原来的 `.minecraft`。首次创建时会在调试实例中打开 TST 的 `activateMegaSpaceStation`；后续启动会刷新 123Technology JAR、保留调试实例里的配置和存档。客户端使用本地测试身份，适用于单人调试，不用于登录需要正版认证的服务器。

任务会启动可交互的客户端，不会自动跑空间站断言；退出游戏即可结束任务。执行 `gradlew clean` 会清除下载缓存，但不会删除调试客户端、配置或测试存档；下次联网运行时会按需补齐缓存。
***

### 关于模型

***
原绫波丽模型 : BlockBench bbmodel文件存于docs\

作者 : NewMaa 2025-1-17

原明日香模型 : BlockBench bbmodel文件存于docs\

作者 : HuimaoX 2025-2-4

阳电子炮模型 ; 无人机模型 ; 朗基努斯之枪模型

作者 : NSO_VOID 2026-11
***
