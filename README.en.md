<h1 align="center"> 123Technology</h1>
<p align="center">
  <img src="docs/assets/IrOsSm_logo.svg" alt="123Technology Logo" width="128" height="128">
</p>
<h3 align="center">GTNH</h3>

[Chinese Version Readme | 中文 README](README.md)

## About the Mod

[GitHub Releases](../../releases) include the deliberately garbled Chinese translation pack. Record audio is no longer distributed as a music pack. Players can supply their own tracks through a resource pack.

The project code is licensed under [GPLv3](LICENSE). Development, release and source JARs include the license texts and [third-party and asset notices](src/main/resources/META-INF/licenses/OTHT-NOTICE.txt) under `META-INF/licenses/`.
See the [developer documentation](docs/README.md) and [license inventory and release checklist](docs/license-compliance.md) (both in Chinese).

123Technology adds new content to GTNH, including memes and in-jokes. It can run without the optional add-ons listed below.

Ideas and suggestions are welcome. Please report bugs in Issues.

Some features draw inspiration from Twist Space Technology and other mods.

Keep the language files up to date, or tooltips may display incorrectly.

[GTNH Chinese localization repository](https://github.com/Kiwi233/Translation-of-GTNH).

Explosions for 123Technology's TecTech machines can be controlled in the config file.

To avoid bugs caused by the mod's name, the mod file is usually named OTHTechnology. Do not rename it; bugs caused by renaming are not supported.

The ModID remains `123technology`.

123Technology integrates with both TwistSpaceTechnology and ScienceNotLeisure.

Includes some AI-generated content.

### Optional integration: GT Not Leisure (GTNL)

With [GTNL](https://github.com/GTNotLeisure/GT-Not-Leisure) installed, the Mini Steam Nine-in-One accepts any one of four hatches in its original steam input slot: the standard Steam Input Hatch, the Large Steam Input Hatch, the Pipeless Steam Hatch, or the Pipeless Jetstream Hatch. Breel Steam Input and Output Buses work as item buses; wireless steam vents cannot supply steam. The machine draws from the hatch's buffer using GTNL's steam-type multipliers.

The standard hatch still works without GTNL. For development, run `./gradlew runClient25 -PwithGtnl=true` (use `gradlew.bat` on Windows) to load the integration dependencies. This flag does not change the published dependencies.

## Thanks to the Contributors

Art assets:

JulianChum, ABKQPO, LyeeR, 商陆, Tmeex, HuimaoX, NSO_VOID

Code support:

EOHBUFFER: Safari_Xiu

NHU: Keriils TC_traveler

BOXplusplus(?): luomolhx

kevenzh HuimaoX czqwq

0g123451 Lokisiuds

Translation:

English: Strata-su & czqwq

Thanks to everyone who helped.

***
### GTNH Compatibility
***

Versions 1.3.0 and earlier support only GTNH 2.6.1. GTNH 2.6.0 may run, but is not guaranteed to be bug-free.

Version 1.3.0+ supports GTNH 2.7.0 or 2.7.2.

Version 2.1.1_GTNH2.8.0 supports the GTNH 2.8.0 beta. It runs, but may still have bugs.

Version 2.1.6+ supports all GTNH 2.8.x versions.

Version 2.1.9+ supports GTNH 2.9.0.

~~Suggested mod: https://github.com/RetroForge/SkinPort~~

***
### Debugging with the Full GTNH Client
***

No existing GTNH installation or launcher is required. On the first run, Gradle downloads and verifies the **official GTNH 2.9.0 Java 8 client (Windows x64)**, TST 0.8.0, Forge, and the Minecraft 1.7.10 libraries and assets. The pack itself is about 700 MiB. The first run requires an internet connection, and the task uses Gradle's Java 8 toolchain.

```powershell
.\gradlew.bat runFullGtnhClient
.\gradlew.bat runFullGtnhClient --debug-jvm
```

You can also set up `runFullGtnhClient --debug-jvm` as a Gradle run configuration in your IDE and attach a **Remote JVM Debug** configuration to `127.0.0.1:5005`. The client waits for the debugger before starting. It runs the release JAR built from the current checkout, so set breakpoints in the current project sources.

Run `./gradlew prepareFullGtnhClient` to download and prepare the client without launching it. Downloads are cached in `build/gtnh-official-cache/`, and the client runs in `run/gtnh-official-client/`. Neither task reads or writes your existing `.minecraft` directory. On first setup, the debug instance enables TST's `activateMegaSpaceStation`. Later launches refresh the 123Technology JAR while preserving the instance's configuration and saves. The client uses a local test identity for single-player debugging, not for joining servers that require online authentication.

The task starts an interactive client and does not automatically run space station assertions. Exit the game to end the task. `gradlew clean` clears the download cache but leaves the debug client, its configuration, and test saves intact. Missing downloads will be fetched the next time you run the task online.

***
### Models
***

Original Rei Ayanami model: [Blockbench source file](docs/Ayanami.bbmodel).

Author: NewMaa 2025-1-17

Original Asuka model: [Blockbench source file](docs/Asuka.bbmodel).

Author: HuimaoX 2025-2-4

Positron Cannon, drone, and Spear of Longinus models.

Author: NSO_VOID, November 2026
***
