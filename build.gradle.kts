import java.io.File

plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

// Gradle shortens long Windows classpaths using a manifest JAR, which hides RFB plugins.
// Modern Java supports argument files: preserve the full classpath for plugin discovery.
tasks.withType<JavaExec>().configureEach {
    if (name.matches(Regex("run(Client|Server)(17|21|25)"))) {
        doFirst {
            val launchTask = this as JavaExec
            val argumentFile = temporaryDir.resolve("minecraft-classpath.args")
            val fullClasspath = launchTask.classpath.asPath.replace("\\", "\\\\").replace("\"", "\\\"")
            argumentFile.writeText("-classpath\n\"$fullClasspath\"\n")
            launchTask.classpath = launchTask.classpath.filter { false }
            launchTask.jvmArgs("@${argumentFile.absolutePath}")
        }
    }
}

// Download a pinned client/runtime independently of any local launcher profile.
apply(from = "gradle/full-gtnh-client.gradle")
val fullGtnhRun = layout.projectDirectory.dir("run/gtnh-official-client")
val fullGtnhLaunch = layout.buildDirectory.file("gtnh-official-cache/launch.json")
val fullGtnhJar = tasks.named("reobfJar")
tasks.register<JavaExec>("runFullGtnhClient") {
    group = "minecraft"
    description = "Run the packaged mod in the automatically provisioned GTNH Java 8 client (supports --debug-jvm)."
    dependsOn("prepareFullGtnhClient", fullGtnhJar)
    val artifacts = files(fullGtnhJar)
    val gameDirectory = fullGtnhRun
    val launchFile = fullGtnhLaunch
    val runtimeJars = objects.fileCollection()
    classpath = runtimeJars
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
    mainClass.set("net.minecraft.launchwrapper.Launch")
    debugOptions { host.set("127.0.0.1") }
    maxHeapSize = "7G"
    jvmArgs("-XX:+UseG1GC", "-Dfile.encoding=UTF-8")
    doFirst {
        val destination = gameDirectory.asFile
        val launch = groovy.json.JsonSlurper().parse(launchFile.get().asFile) as Map<*, *>
        val artifact = artifacts.files.single { it.isFile && it.extension == "jar" }
        artifact.copyTo(destination.resolve("mods/OTHTechnology-full-debug.jar"), overwrite = true)
        runtimeJars.setFrom((launch["classpath"] as List<*>).map { File(it as String) })
        classpath = runtimeJars
        workingDir(destination)
        jvmArgs("-Djava.library.path=${launch["natives"]}", "-Dlog4j.configurationFile=${launch["logging"]}")
        args("--username", "NewMaa", "--version", "GT New Horizons 2.9.0", "--gameDir", destination.absolutePath,
            "--assetsDir", launch["assets"] as String, "--assetIndex", launch["assetIndex"] as String, "--uuid",
            "c3287a02-2fce-4a2d-bbf7-032f20e0547c", "--accessToken", "0", "--userProperties", "{}",
            "--userType", "legacy", "--tweakClass", "cpw.mods.fml.common.launcher.FMLTweaker")
        logger.lifecycle("Launching provisioned GTNH client in $destination")
    }
}

// These checks have main methods rather than JUnit tests. Keep them out of the test
// source set and execute them explicitly as part of check, with Java 8 API checking.
val regressionSources = sourceSets.create("regression")
dependencies {
    add(regressionSources.implementationConfigurationName, "com.google.code.gson:gson:2.2.4")
    add(regressionSources.implementationConfigurationName, "com.paulscode:soundsystem:20120107")
    add(regressionSources.implementationConfigurationName, "com.paulscode:codecjorbis:20101023")
}
val compileRegression = tasks.named<JavaCompile>(regressionSources.compileJavaTaskName) {
    source("src/main/java/com/newmaa/othtech/common/ModConfigDirectory.java")
    source(fileTree("src/main/java/com/newmaa/othtech/api/music") { include("**/*.java") })
    source(fileTree("src/main/java/com/newmaa/othtech/common/music") { include("**/*.java") })
    source(fileTree("src/main/java/com/newmaa/othtech/client/music") {
        include("engine/**", "dsp/**", "sample/**", "portable/MusicPreferences.java", "portable/MusicPlaylist.java")
        include("resource/ScoreManifest.java", "resource/ScoreCache.java", "session/**")
    })
    source("src/main/java/com/newmaa/othtech/common/machine/machineclass/blacksun/BlackSunMath.java")
    source("src/main/java/com/newmaa/othtech/common/machine/single/WarpGeneratorCycle.java")
    source("src/main/java/com/newmaa/othtech/common/machine/single/WarpTaintArea.java")
    source("src/regression/warp/WarpGeneratorCheck.java")
    source("src/main/java/com/newmaa/othtech/client/effects/BlackSunAnimation.java")
    source("src/main/java/com/newmaa/othtech/client/StartupShaderReload.java")
    source("src/main/java/com/newmaa/othtech/common/dimensions/antimonia/farlands/AntimoniaFarLands.java")
    source("src/main/java/com/newmaa/othtech/common/dimensions/structure/ross123b/RossTerrain.java")
    source("src/main/java/com/newmaa/othtech/common/dimensions/dogma/CentralDogmaTransit.java")
    source("src/main/java/com/newmaa/othtech/common/dimensions/geofront/NorthTransit.java")
    source("src/main/java/com/newmaa/othtech/common/entity/droneclass/FlightDynamics.java")
    source("src/main/java/com/newmaa/othtech/common/entity/ayanamiclass/AyanamiAction.java")
    source("src/main/java/com/newmaa/othtech/common/entity/ayanamiclass/AyanamiBlink.java")
    source("src/main/java/com/newmaa/othtech/common/entity/ayanamiclass/AyanamiIdlePose.java")
    source("src/main/java/com/newmaa/othtech/common/entity/ayanamiclass/AyanamiFollow.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiChatApi.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiDialogueText.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiPersona.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiEventLinePrompt.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiInputEdit.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiKeyVault.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiReasoning.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiResponses.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiDeepSeekSearch.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiSceneMemory.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiSearchContext.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiSearchRouter.java")
    source("src/main/java/com/newmaa/othtech/common/dialogue/AyanamiWebSearch.java")
    source("src/main/java/com/newmaa/othtech/common/render/eva/AyanamiModel.java")
    source("src/main/java/com/newmaa/othtech/common/render/eva/AyanamiPose.java")
    source("src/main/java/com/newmaa/othtech/common/render/eva/AyanamiWalk.java")
    source("src/main/java/com/newmaa/othtech/common/render/eva/AyanamiRecovery.java")
    source("src/main/java/com/newmaa/othtech/common/entity/ayanamiclass/AyanamiBounds.java")
    source("src/main/java/com/newmaa/othtech/common/machine/machineclass/DeepSeikoMath.java")
    source("src/main/java/com/newmaa/othtech/common/machine/machineclass/AntimonyFieldGenerator.java")
    source("src/main/java/com/newmaa/othtech/common/machine/machineclass/WirelessAntimonyField.java")
    source("src/main/java/com/newmaa/othtech/common/recipemap/AssemblyItemAllocation.java")
    source("src/main/java/com/newmaa/othtech/utils/ShapeLoader.java")
    source("src/main/java/com/newmaa/othtech/common/machine/single/SpeakingStonePreset.java")
    source(fileTree("src/main/java/com/newmaa/othtech/client/radio") {
        exclude("FfmpegRadioDecoder.java", "GameRadioOutput.java")
    })
    options.release.set(8)
}
val flightDynamicsCheck = tasks.register<JavaExec>("flightDynamicsCheck") {
    group = "verification"
    description = "Run the standalone fixed-wing flight regression."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.entity.FlightDynamicsCheck")
}
val shapeLoaderCheck = tasks.register<JavaExec>("shapeLoaderCheck") {
    group = "verification"
    description = "Verify compressed structures, whitespace, cache isolation and invalid resources."
    dependsOn(compileRegression)
    val fixtures = layout.buildDirectory.dir("shape-loader-check-fixtures")
    val structures = layout.projectDirectory.dir("src/main/resources/assets/123technology/structures/ote")
    classpath = regressionSources.runtimeClasspath + files("src/main/resources", fixtures)
    mainClass.set("com.newmaa.othtech.utils.ShapeLoaderCheck")
    args(fixtures.get().asFile.absolutePath, structures.asFile.absolutePath)
    // Create the classpath directory before Java starts so its URL is treated as a directory.
    doFirst {
        fixtures.get().asFile.mkdirs()
    }
}
val radioDecoderCheck = tasks.register<JavaExec>("radioDecoderCheck") {
    group = "verification"
    description = "Verify the built-in radio playlist parser and MPEG-TS AAC extraction offline."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.client.radio.RadioDecoderCheck")
}
val angelicaStartupCheck = tasks.register<JavaExec>("angelicaStartupCheck") {
    group = "verification"
    description = "Check the once-per-client shader reload against a simulated Iris lifecycle."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.client.StartupShaderReloadCheck")
}
val ayanamiRigCheck = tasks.register<JavaExec>("ayanamiRigCheck") {
    group = "verification"
    description = "Verify Ayanami bindings and animation keyframe sampling offline."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath + files("src/main/resources")
    mainClass.set("com.newmaa.othtech.common.render.AyanamiRigCheck")
}
// This desktop-only main() is not a JUnit test. Keep it out of test discovery and headless builds.
val vboSources = sourceSets.create("vboCheck") {
    val main = sourceSets.main.get()
    // GTNH's runtime may substitute LWJGL 3; Pbuffer belongs to the LWJGL 2 compile API.
    compileClasspath = main.output + main.compileClasspath.filter {
        it.name.startsWith("lwjgl-") || it.name.startsWith("log4j-") || it.name.startsWith("gson-")
    }
    runtimeClasspath = output + compileClasspath
}
tasks.named<JavaCompile>(vboSources.compileJavaTaskName) {
    options.release.set(8)
}
tasks.register<JavaExec>("ayanamiVboCheck") {
    group = "verification"
    description = "Compare Ayanami resident and client-array draws in an offscreen LWJGL 2 context."
    val natives = tasks.named("extractNatives2")
    dependsOn(natives, vboSources.classesTaskName)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
    classpath = vboSources.runtimeClasspath
    systemProperty("java.library.path", natives.get().outputs.files.singleFile.absolutePath)
    mainClass.set("com.newmaa.othtech.common.render.eva.AyanamiVboCheck")
}
tasks.register<JavaExec>("ayanamiPortraitGlCheck") {
    group = "verification"
    description = "Render the Ayanami model and verify blink visibility."
    val natives = tasks.named("extractNatives2")
    dependsOn(natives, vboSources.classesTaskName)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
    classpath = vboSources.runtimeClasspath
    systemProperty("java.library.path", natives.get().outputs.files.singleFile.absolutePath)
    mainClass.set("com.newmaa.othtech.common.render.eva.AyanamiPortraitGlCheck")
    args(layout.buildDirectory.file("reports/ayanami/Ayanami-game.png").get().asFile.absolutePath)
}
val ayanamiDialogueCheck = tasks.register<JavaExec>("ayanamiDialogueCheck") {
    group = "verification"
    description = "Verify Ayanami dialogue against a loopback provider and test the animation allowlist."
    dependsOn(compileRegression, tasks.named("processResources"))
    classpath = regressionSources.runtimeClasspath + files(tasks.named("processResources").map { it.outputs.files })
    mainClass.set("com.newmaa.othtech.common.dialogue.AyanamiChatApiCheck")
}
val ayanamiKeyVaultCheck = tasks.register<JavaExec>("ayanamiKeyVaultCheck") {
    group = "verification"
    description = "Verify authenticated encryption and per-endpoint isolation for Ayanami API keys."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.dialogue.AyanamiKeyVaultCheck")
}
val deepSeikoDurationCheck = tasks.register<JavaExec>("deepSeikoDurationCheck") {
    group = "verification"
    description = "Verify DeepSeiko BEC timing before and after the ultimate upgrade."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.DeepSeikoDurationCheck")
}
val antimonyFieldGeneratorCheck = tasks.register<JavaExec>("antimonyFieldGeneratorCheck") {
    group = "verification"
    description = "Check antimony field costs, ignition, polarity and stored energy."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGeneratorCheck")
}
val wirelessAntimonyFieldCheck = tasks.register<JavaExec>("wirelessAntimonyFieldCheck") {
    group = "verification"
    description = "Check wireless field channels, polarity, signal strength and expiry."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyFieldCheck")
}
val assemblyItemAllocationCheck = tasks.register<JavaExec>("assemblyItemAllocationCheck") {
    group = "verification"
    description = "Verify quantities and shared inventory for DeepSeiko assembly alternatives."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.recipemap.AssemblyItemAllocationCheck")
}
val blackSunCheck = tasks.register<JavaExec>("blackSunCheck") {
    group = "verification"
    description = "Verify Black Sun mass, life, wireless energy, breeding and polarization boundaries."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.machine.machineclass.blacksun.BlackSunCheck")
}
val warpGeneratorCheck = tasks.register<JavaExec>("warpGeneratorCheck") {
    group = "verification"
    description = "Check Warp selection, generator cycles, overload and taint coverage."
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.machine.single.WarpGeneratorCheck")
}
// Only this forked JVM shadows the GT parent. Keep the fixture outside all mod source sets.
val blackSunNbtClasspath = sourceSets.main.get().let { it.output.classesDirs + it.compileClasspath }
// Run the star geometry check with StructureLib and the same blueprints shipped in the jar.
val compileHyperologyStarCheck = tasks.register<JavaCompile>("compileHyperologyStarCheck") {
    source("src/regression/hyperology/HyperologyStarCheck.java")
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("hyperologyStarCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val hyperologyStarCheck = tasks.register<JavaExec>("hyperologyStarCheck") {
    group = "verification"
    description = "Verify island layouts, tower materials, prepayment, particles, log0 transfer and field recovery."
    classpath = files(compileHyperologyStarCheck, tasks.named("processResources")) + blackSunNbtClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyStarCheck")
}
val compileHyperologyRegistryCheck = tasks.register<JavaCompile>("compileHyperologyRegistryCheck") {
    source("src/regression/hyperology/HyperologyRegistryCheck.java")
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("hyperologyRegistryCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
if (providers.gradleProperty("checkHyperologyRegistry").orNull.toBoolean()) {
    tasks.withType<JavaExec>().configureEach {
        if (name.matches(Regex("run(Client|Server)(17|21|25)?"))) {
            classpath(files(compileHyperologyRegistryCheck.flatMap { it.destinationDirectory }))
            // Angelica's client render mixins cannot initialize on the dedicated test server.
            if (name.startsWith("runServer")) classpath = classpath.filter { !it.name.startsWith("Angelica-") }
        }
    }
}
// The cursor check uses real StructureLib elements and the packaged generator blueprint.
val compileCreativeBuildCursorCheck = tasks.register<JavaCompile>("compileCreativeBuildCursorCheck") {
    source("src/regression/creative/CreativeBuildCursorCheck.java")
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("creativeBuildCursorCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val creativeBuildCursorCheck = tasks.register<JavaExec>("creativeBuildCursorCheck") {
    group = "verification"
    description = "Verify creative placement order and retries in four orientations for the generator, core and towers."
    classpath = files(compileCreativeBuildCursorCheck, tasks.named("processResources")) + blackSunNbtClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.CreativeBuildCursorCheck")
}
val compileBureauCheck = tasks.register<JavaCompile>("compileBureauCheck") {
    source(fileTree("src/regression/bureau") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("bureauCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val bureauCheck = tasks.register<JavaExec>("bureauCheck") {
    group = "verification"
    description = "Verify the environmental bureau's structure, pollution accounting, evidence and inspection rewards."
    classpath = files(compileBureauCheck) + blackSunNbtClasspath + files("src/main/resources")
    mainClass.set("com.newmaa.othtech.common.machine.bureau.BureauCheck")
}
val compileIceShopCheck = tasks.register<JavaCompile>("compileIceShopCheck") {
    source(fileTree("src/regression/icecream") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("iceShopCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val iceShopCheck = tasks.register<JavaExec>("iceShopCheck") {
    group = "verification"
    description = "Verify ice cream orders, faults, upgrades, inspections and controller transfers."
    classpath = files(compileIceShopCheck) + blackSunNbtClasspath + files("src/main/resources")
    mainClass.set("com.newmaa.othtech.common.machine.icecream.IceShopCheck")
}
val compileMintCheck = tasks.register<JavaCompile>("compileMintCheck") {
    source(fileTree("src/regression/mint") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("mintCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val mintCheck = tasks.register<JavaExec>("mintCheck") {
    group = "verification"
    description = "Verify mint recipes, bank construction and GT gold transactions under bureau inspection."
    classpath = files(compileMintCheck) + blackSunNbtClasspath + files("src/main/resources")
    mainClass.set("com.newmaa.othtech.common.machine.mint.MintCheck")
}
val compileNuclearBlastCheck = tasks.register<JavaCompile>("compileNuclearBlastCheck") {
    source("src/regression/nuclear/NuclearBlastCheck.java")
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("nuclearBlastCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val nuclearBlastCheck = tasks.register<JavaExec>("nuclearBlastCheck") {
    group = "verification"
    description = "Check nuclear fuel recovery, blast attenuation and the six battery subtypes without starting Forge."
    classpath = files(compileNuclearBlastCheck) + blackSunNbtClasspath
    mainClass.set("com.newmaa.othtech.common.item.itemMisc.NuclearBlastCheck")
}
val compileEndOfReincarnationCheck = tasks.register<JavaCompile>("compileEndOfReincarnationCheck") {
    source(fileTree("src/regression/voidnexus") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("endOfReincarnationCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val endOfReincarnationCheck = tasks.register<JavaExec>("endOfReincarnationCheck") {
    group = "verification"
    description = "Check the final matrix contract and the free manifestation batch without starting Forge."
    classpath = files(compileEndOfReincarnationCheck) + blackSunNbtClasspath
    mainClass.set("EndOfReincarnationCheck")
}
val compileMicrocosmCheck = tasks.register<JavaCompile>("compileMicrocosmCheck") {
    source(fileTree("src/regression/microcosm") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("microcosmCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val microcosmCheck = tasks.register<JavaExec>("microcosmCheck") {
    group = "verification"
    description = "Check eight-column fluid accounting, interrupted transfers and the Microcosm animation clock."
    classpath = files(compileMicrocosmCheck) + blackSunNbtClasspath
    mainClass.set("com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmCheck")
}
val compileBlackSunNbtCheck = tasks.register<JavaCompile>("compileBlackSunNbtCheck") {
    source(fileTree("src/regression/blacksun/nbt") { include("**/*.java") })
    // This fixture is plain Java 8. Do not discover Jabel without the main compiler's plugin dependencies.
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("blackSunNbtCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
tasks.register<JavaExec>("blackSunNbtCheck") {
    group = "verification"
    description = "Round-trip legacy Black Sun NBT with an isolated replacement for the GT superclass."
    classpath = files(compileBlackSunNbtCheck) + blackSunNbtClasspath
    mainClass.set("BlackSunNbtCheck")
}
val compileSolarBlockCheck = tasks.register<JavaCompile>("compileSolarBlockCheck") {
    source(fileTree("src/regression/blacksun/blocks") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("solarBlockCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
val solarBlockCheck = tasks.register<JavaExec>("solarBlockCheck") {
    group = "verification"
    description = "Check Solar Core block variants, cluster drops, light models and corona gate recovery."
    classpath = files(compileSolarBlockCheck) + blackSunNbtClasspath + files("src/main/resources")
    mainClass.set("com.newmaa.othtech.common.dimensions.corona.SolarBlockCheck")
}
// A live GT registry only exists inside Forge. Keep the opt-in assertion mod out of every release artifact.
val compileSolarRegistryCheck = tasks.register<JavaCompile>("compileSolarRegistryCheck") {
    source(fileTree("src/regression/blacksun/forge") { include("**/*.java") })
    classpath = blackSunNbtClasspath.filter { !it.name.contains("jabel") }
    destinationDirectory.set(layout.buildDirectory.dir("solarRegistryCheck/classes"))
    options.annotationProcessorPath = files()
    options.release.set(8)
}
if (providers.gradleProperty("checkSolarRegistry").orNull.toBoolean()) {
    tasks.withType<JavaExec>().configureEach {
        if (name.matches(Regex("run(Client|Server)(17|21|25)?"))) classpath(files(compileSolarRegistryCheck))
    }
}
val antimoniaFarLandsCheck = tasks.register<JavaExec>("antimoniaFarLandsCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.dimensions.antimonia.farlands.AntimoniaFarLandsCheck")
    args(layout.buildDirectory.file("reports/antimonia/sections.png").get().asFile.absolutePath)
}
val rossTerrainCheck = tasks.register<JavaExec>("rossTerrainCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.dimensions.structure.ross123b.RossTerrainCheck")
    args(layout.buildDirectory.file("reports/ross123b/terrain.png").get().asFile.absolutePath)
}
val northTransitCheck = tasks.register<JavaExec>("northTransitCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.dimensions.geofront.NorthTransitCheck")
}
val dogmaTransitCheck = tasks.register<JavaExec>("dogmaTransitCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransitCheck")
}
val musicApiCheck = tasks.register<JavaExec>("musicApiCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.client.music.MusicApiCheck")
    listOf("samples", "assets", "musicSamples").forEach { key ->
        providers.gradleProperty(key).orNull?.let { systemProperty(key, it) }
    }
}
val musicCodecCheck = tasks.register<JavaExec>("musicCodecCheck") {
    group = "verification"
    dependsOn(compileRegression)
    classpath = regressionSources.runtimeClasspath
    mainClass.set("com.newmaa.othtech.common.music.MusicCodecCheck")
    args(providers.gradleProperty("musicSamples").orElse("").get())
}
listOf("musicInfo", "musicConvert", "musicExportPair", "musicValidate", "musicImportEvents").forEach { command ->
    tasks.register<JavaExec>(command) {
        group = "music"
        dependsOn(compileRegression)
        classpath = regressionSources.runtimeClasspath
        mainClass.set("com.newmaa.othtech.common.music.MusicCli")
        args(command, providers.gradleProperty("input").orElse("").get(), providers.gradleProperty("output").orElse("").get(),
            providers.gradleProperty("overwrite").orElse("false").get(), providers.gradleProperty("allowLossy").orElse("false").get(),
            providers.gradleProperty("nbsVersion").orElse("6").get())
    }
}
listOf("musicRender", "musicSampleInfo", "musicSynthCheck").forEach { command ->
    tasks.register<JavaExec>(command) {
        group = if (command == "musicSynthCheck") "verification" else "music"
        dependsOn(compileRegression)
        classpath = regressionSources.runtimeClasspath
        mainClass.set("com.newmaa.othtech.client.music.MusicRender")
        args(command)
        listOf("input", "output", "overwrite", "enhanced", "mute", "solo", "float", "samples", "assets", "musicSamples", "polyphony").forEach { key ->
            providers.gradleProperty(key).orNull?.let { systemProperty(key, it) }
        }
    }
}
tasks.named("check") {
    dependsOn("musicSynthCheck")
    dependsOn(musicCodecCheck, musicApiCheck)
    dependsOn(blackSunCheck, microcosmCheck)
    dependsOn(antimonyFieldGeneratorCheck, wirelessAntimonyFieldCheck, creativeBuildCursorCheck, hyperologyStarCheck)
    dependsOn(nuclearBlastCheck, warpGeneratorCheck, endOfReincarnationCheck, bureauCheck)
    dependsOn(iceShopCheck, mintCheck)
    dependsOn(solarBlockCheck)
    dependsOn(compileSolarRegistryCheck, compileHyperologyRegistryCheck)
    dependsOn(northTransitCheck, dogmaTransitCheck, rossTerrainCheck, antimoniaFarLandsCheck, flightDynamicsCheck, shapeLoaderCheck, radioDecoderCheck, ayanamiRigCheck, ayanamiDialogueCheck,
        ayanamiKeyVaultCheck, deepSeikoDurationCheck, assemblyItemAllocationCheck, angelicaStartupCheck)
}

// Keep the GPL text in sync with the repository and ship the same notices in source archives.
tasks.named<ProcessResources>("processResources") {
    from("LICENSE") {
        into("META-INF/licenses")
        rename { "GPL-3.0.txt" }
    }
}
tasks.named<Jar>("sourcesJar") {
    from(tasks.named("processResources")) {
        include("META-INF/licenses/**", "assets/123technology/scores.json", "assets/123technology/scores/**")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}

// Isolate only the Java 8 AAC decoder; do not install JAAD's global Java Sound providers.
val radioAac = configurations.create("radioAac") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies {
    add(radioAac.name, "de.sfuhrm:jaad:0.8.7")
}
val radioAacJar = tasks.register<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("radioAacJar") {
    archiveFileName.set("oth-radio-aac.jar")
    destinationDirectory.set(layout.buildDirectory.dir("radio-codec"))
    configurations.set(listOf(radioAac))
    include("net/sourceforge/jaad/aac/**")
    relocate("net.sourceforge.jaad.aac", "com.newmaa.othtech.internal.radio.aac")
}
val radioCodec = files(radioAacJar.flatMap { it.archiveFile }).builtBy(radioAacJar)
dependencies {
    implementation(radioCodec)
    add(regressionSources.implementationConfigurationName, radioCodec)
}

interface RadioArchiveAccess {
    @get:javax.inject.Inject
    val archives: org.gradle.api.file.ArchiveOperations
}

val radioArchives = objects.newInstance<RadioArchiveAccess>().archives
tasks.named<Jar>("jar") {
    val archives = radioArchives
    dependsOn(radioAacJar)
    from(radioAacJar.flatMap { it.archiveFile }.map { file -> archives.zipTree(file) }) {
        include("com/newmaa/othtech/internal/radio/aac/**")
    }
    doFirst {
        manifest.attributes["MixinConfigs"] = "mixins.123technology.json"
    }
}
