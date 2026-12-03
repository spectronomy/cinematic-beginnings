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
    javaVersion = if (stonecutter.eval(mcVersion, ">=26.1")) 25 else if (stonecutter.eval(mcVersion, ">=1.20.5")) 21 else 17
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
        // client mixins of some versions only: the Figura stand-in's up to 1.21.1 (no Figura later), the GUI's 3D
        // scenes' from 1.21.11 (Gui3D)
        replacementProperties.put("version_mixins", if (stonecutter.eval(mcVersion, "<1.21.11")) ", \"LivingEntityRendererMixin\", \"PlayerModelMixin\"" else ", \"GuiStateAccess\"")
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
    // gradlew :<node>:runAutotest [-Pscenes=...] [-Pfps=N] [-Pfigura] [-Pavatar=<folder>]: see CLAUDE.md. packtest: the
    // same autotest with -PpackDir=<folder> (a real modpack's game folder) as the game directory.
    fun autotest(run: dev.isxander.modstitch.base.extensions.RunConfig, dir: File) = run.apply {
        client()
        gameDirectory = layout.projectDirectory.dir(dir.path)
        runDirs[name] = dir
        jvmArgs.add(providers.gradleProperty("scenes").orElse("all").map { "-Dcinematic_beginning.autotest=$it" })
        jvmArgs.add(providers.gradleProperty("fps").orElse("1").map { "-Dcinematic_beginning.autotest.fps=$it" })
        jvmArgs.add(providers.gradleProperty("avatar").orElse(rootProject.file("tools/figura-test-avatar").absolutePath).map { "-Dcinematic_beginning.autotest.avatar=$it" })
        programArgs.addAll("--width", "1280", "--height", "720")
        // the same player on every node (NeoForge and Forge runs are "Dev"; Fabric would pick a random name), so the
        // same default skin and frames that compare across versions
        if (loader == "fabric") programArgs.addAll("--username", "Dev")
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
        // 1.21.11 renamed these
        val v1211 = stonecutter.eval(mcVersion, ">=1.21.11")
        string(v1211) { replace("ResourceLocation.fromNamespaceAndPath(", "Identifier.fromNamespaceAndPath(") }
        string(v1211) { replace("ResourceLocation", "Identifier") }
        string(v1211) { replace("net.minecraft.Util", "net.minecraft.util.Util") }
        string(v1211 && !stonecutter.eval(mcVersion, ">=26.2")) { replace("getToasts()", "getToastManager()") }
        string(v1211) { replace("setPixelRGBA(", "setPixelABGR(") }
        string(v1211) { replace("getMinBuildHeight()", "getMinY()") }
        string(v1211) { replace("EnchantTableRenderer.BOOK_LOCATION", "EnchantTableRenderer.BOOK_TEXTURE") }
        // render types: the type is in its own package, its factories in RenderTypes
        string(v1211) { replace("import net.minecraft.client.renderer.RenderType;", "import net.minecraft.client.renderer.rendertype.RenderType;") }
        val v261 = stonecutter.eval(mcVersion, ">=26.1")
        for (f in listOf("entityTranslucent", "entitySolid", "beaconBeam", "lightning"))
            string(v1211) { replace("RenderType.$f(", "net.minecraft.client.renderer.rendertype.RenderTypes.$f(") }
        // 26.1 calls the no-cull cutout plain "entityCutout"
        string(v1211 && !v261) { replace("RenderType.entityCutoutNoCull(", "net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCull(") }
        string(v261) { replace("RenderType.entityCutoutNoCull(", "net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(") }
        // 26.1 renamed these (the GUI is "extracted" now)
        string(v261) { replace("GuiGraphics", "GuiGraphicsExtractor") }
        string(v261) { replace("g.drawString(", "g.text(") }
        string(v261) { replace("g.renderOutline(", "g.outline(") }
        string(v261) { replace("import net.minecraft.client.renderer.LightTexture;", "import net.minecraft.util.LightCoordsUtil;") }
        string(v261) { replace("LightTexture.FULL_BRIGHT", "LightCoordsUtil.FULL_BRIGHT") }
        string(v261) { replace(".getTags()", ".entityTags()") }
        string(v261) { replace("getBlockRenderer().getBlockModel(state)", "getModelManager().getBlockStateModelSet().get(state)") }
        string(v261) { replace("SoundEvents.COW_AMBIENT", "SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).ambientSound().value()") }
        string(v261) { replace("PayloadTypeRegistry.playS2C()", "PayloadTypeRegistry.clientboundPlay()") }
        string(v261) { replace("PayloadTypeRegistry.playC2S()", "PayloadTypeRegistry.serverboundPlay()") }
        // and the light at a place: in LevelRenderer on 26.1, LightCoordsUtil from 26.2
        val v262 = stonecutter.eval(mcVersion, ">=26.2")
        string(v261 && !v262) { replace("LevelRenderer.getLightColor(", "LevelRenderer.getLightCoords(") }
        string(v262) { replace("LevelRenderer.getLightColor(", "net.minecraft.util.LightCoordsUtil.getLightCoords(") }
        // 26.2: no buffer source (Buffers stands in for it); screens, overlays and toasts belong to the Gui
        string(v262) { replace("net.minecraft.client.renderer.MultiBufferSource", "cinematicarrival.client.render.MultiBufferSource") }
        string(v262) { replace("mc.screen", "mc.gui.screen()") }
        string(v262) { replace("mc.setScreen(", "mc.gui.setScreen(") }
        string(v262) { replace("Minecraft.getInstance().setScreen(", "Minecraft.getInstance().gui.setScreen(") }
        string(v262) { replace("mc.getOverlay()", "mc.gui.overlay()") }
        string(v262) { replace("getToasts()", "gui.toastManager()") }
        string(v262) { replace("mc.getMainRenderTarget()", "mc.gameRenderer.mainRenderTarget()") }
        string(v262) { replace("gameRenderer.getLighting()", "gameRenderer.lighting()") }
        string(v262) { replace("Sheets.cutoutBlockSheet()", "Sheets.cutoutBlockItemSheet()") }
        // 26.3: a pose stack rotates, and the textures API moved
        val v263 = stonecutter.eval(mcVersion, ">=26.3")
        // (by receiver: ".rotate(" is also JOML's, and a replacement works both ways)
        for (stack in listOf("ps", "pose", "p3")) string(v263) { replace("$stack.mulPose(", "$stack.rotate(") }
        string(v263) { replace("com.mojang.blaze3d.textures.FilterMode", "com.mojang.renderpearl.api.textures.FilterMode") }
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
    if (providers.gradleProperty("figura").isPresent) prop("deps.figura")?.let {
        modRuntime("maven.modrinth:figura:$it")
        // a Fabric dev run does not open the libraries Figura carries inside its jar (luaj...): put them on the classpath
        if (loader == "fabric") {
            val jar = configurations.detachedConfiguration(dependencies.create("maven.modrinth:figura:$it")).apply { isTransitive = false }
            runtimeOnly(files(provider { zipTree(jar.singleFile).matching { include("META-INF/jars/luaj-*.jar", "META-INF/jars/nv-websocket-*.jar") }.files }))
        }
    }
    // -PdevMods=<coordinates,...>: more mods for a dev run, remapped like the ones above (from a repository: a local file
    // is not remapped). A Forge 1.20.1 mod is published on SRG names, and from a game folder's mods/ its mixins fail in a
    // dev run (e.g. maven.modrinth:oculus:1.20.1-1.8.0,maven.modrinth:embeddium:0.3.31+mc1.20.1 for a shader check)
    providers.gradleProperty("devMods").orNull?.split(',')?.forEach { modRuntime(it.trim()) }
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
