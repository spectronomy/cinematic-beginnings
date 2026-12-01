// The central build: Stonecutter runs it once per node (versions/<node>/gradle.properties), Modstitch maps it onto
// Fabric Loom, NeoForge ModDevGradle or ModDevGradle Legacy (Forge) by the node's modstitch.platform.
plugins {
    id("dev.kikugie.stonecutter")
    id("dev.isxander.modstitch.base")
}

val mcVersion: String by project
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotBlank() }
val loader = when {
    modstitch.isLoom -> "fabric"
    modstitch.isModDevGradleLegacy -> "forge"
    else -> "neoforge"
}
val node = stonecutter.current.project // e.g. 1.21.1-neoforge
val theModId = "cinematic_beginning"
base.archivesName = "cinematic-beginning"

val runDirs = mutableMapOf<String, File>()
// Modstitch gives Loom an absolute run folder, which Loom puts under the project folder (on Windows): set it relative,
// once Modstitch has set its own
gradle.taskGraph.whenReady {
    if (!modstitch.isLoom) return@whenReady
    val runs = project.extensions.getByName("loom").withGroovyBuilder { getProperty("runs") } as NamedDomainObjectContainer<*>
    for ((name, dir) in runDirs) runs.findByName(name)?.withGroovyBuilder { "setRunDir"(dir.relativeTo(projectDir).path) }
}

modstitch {
    minecraftVersion = mcVersion
    javaVersion = if (stonecutter.eval(mcVersion, ">=1.20.5")) 21 else 17
    parchment { prop("parchment.version")?.let { mappingsVersion = it } }
    metadata {
        modId = theModId
        modName = "Cinematic: Beginning"
        modVersion = "${prop("mod_version")}+$node"
        modGroup = "cinematicarrival"
        modLicense = "All Rights Reserved"
        modDescription = "Your first moments in a new world, as a short film: a camera with intent, a character with your skin, and a scene that suits the place you arrive in."
        replacementProperties.put("mc_range", prop("meta.mc")!!)
        replacementProperties.put("loader_range", prop("meta.loader") ?: "")
        // the mod's own resources as a pack: 1.20.1 Forge refuses them without a pack.mcmeta
        replacementProperties.put("pack_format", if (stonecutter.eval(mcVersion, ">=1.21")) "34" else "15")
        // Forge 1.20.1 runs on SRG names: its mixins need the refmap the build writes (Fabric's are remapped in the jar)
        replacementProperties.put("refmap", if (loader == "forge") " \"refmap\": \"$theModId.refmap.json\"," else "")
    }
    loom { prop("deps.fabric_loader")?.let { fabricLoaderVersion = it } }
    moddevgradle {
        prop("deps.neoforge")?.let { neoForgeVersion = it }
        prop("deps.forge")?.let { forgeVersion = it }
        defaultRuns()
    }
    mixin {
        addMixinsToModManifest = true
        configs.register(theModId)
    }
    // gradlew :<node>:runAutotest [-Pscenes=...] [-Pfps=N] [-Pfigura] [-Pavatar=<folder>]. packtest: the
    // same autotest with -PpackDir=<folder> (a real modpack's game folder) as the game directory.
    fun autotest(run: dev.isxander.modstitch.base.extensions.RunConfig, dir: File) = run.apply {
        client()
        gameDirectory = layout.projectDirectory.dir(dir.path)
        runDirs[name] = dir
        jvmArgs.add(providers.gradleProperty("scenes").orElse("all").map { "-Dcinematic_beginning.autotest=$it" })
        jvmArgs.add(providers.gradleProperty("fps").orElse("1").map { "-Dcinematic_beginning.autotest.fps=$it" })
        jvmArgs.add(providers.gradleProperty("avatar").orElse("").map { "-Dcinematic_beginning.autotest.avatar=$it" })
        programArgs.addAll("--width", "1280", "--height", "720")
    }
    runs {
        register("autotest") { autotest(this, rootProject.file("run-autotest/$node")) }
        register("packtest") { autotest(this, rootProject.file(prop("packDir") ?: "run-pack")) }
    }
}

stonecutter {
    constants {
        put("fabric", loader == "fabric")
        put("neoforge", loader == "neoforge")
        put("forge", loader == "forge")
    }
    // 1.20.1 has the same config API under Forge's name (Forge, and Forge Config API Port on Fabric)
    // and a few vanilla calls that 1.21 renamed
    replacements {
        val old = !stonecutter.eval(mcVersion, ">=1.21")
        string(old) { replace("ModConfigSpec", "ForgeConfigSpec") }
        string(old) { replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(") }
        // 1.20 ClipContext takes an entity (vanilla's is not null-safe): the player stands in for "nobody"
        string(old) { replace("net.minecraft.world.phys.shapes.CollisionContext.empty()", "net.minecraft.client.Minecraft.getInstance().player") }
        // the terrain builder (FilmManager): render "sections" were "chunks"
        for ((new, before) in listOf("SectionRenderDispatcher" to "ChunkRenderDispatcher", "RenderSection" to "RenderChunk",
                "CompiledSection" to "CompiledChunk", "rebuildSectionAsync" to "rebuildChunkAsync", "area.sections" to "area.chunks",
                "hasRenderedAllSections" to "hasRenderedAllChunks"))
            string(old) { replace(new, before) }
    }
}

repositories {
    maven("https://maven.isxander.dev/releases") // YetAnotherConfigLib (Modstitch adds Modrinth: Figura, Forge Config API Port, ModMenu)
    mavenCentral()
}

// Forge 1.20.1: mods published on SRG names go through MDG's own remapping configurations (Modstitch's proxies skip it)
val modImpl = if (loader == "forge") "modImplementation" else "modstitchModImplementation"
val modRuntime = if (loader == "forge") "modRuntimeOnly" else "modstitchModRuntimeOnly"
dependencies {
    modImpl("dev.isxander:yet-another-config-lib:${prop("deps.yacl")}")
    prop("deps.fcap")?.let { "modstitchModImplementation"(it) }
    prop("deps.modmenu")?.let { "modstitchModImplementation"(it) }
    // Forge Config API Port carries night-config inside its jar, which a dev run does not open
    prop("deps.nightconfig")?.let { runtimeOnly("com.electronwill.night-config:core:$it"); runtimeOnly("com.electronwill.night-config:toml:$it") }
    prop("deps.fabric_api")?.let { "modstitchModImplementation"("net.fabricmc.fabric-api:fabric-api:$it") }
    if (providers.gradleProperty("figura").isPresent) prop("deps.figura")?.let { modRuntime("maven.modrinth:figura:$it") }
}

tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }

// the regression checks (src/test) run against the real classes
modstitch.onEnable { if (modstitch.isModDevGradle) modstitch.moddevgradle { configureNeoForge { addModdingDependenciesTo(sourceSets.test.get()) } } }
for ((task, main) in listOf("motionRegression" to "cinematicarrival.client.anim.MotionRegression",
        "bookSequenceRegression" to "cinematicarrival.client.render.BookSequenceRegression")) {
    val t = tasks.register<JavaExec>(task) {
        dependsOn("testClasses")
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass = main
    }
    tasks.named("check") { dependsOn(t) }
}

// the checks above are programs, not JUnit tests
tasks.named<Test>("test") { failOnNoDiscoveredTests = false }
