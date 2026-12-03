pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.isxander.dev/releases")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.9.6"
}

// One source tree, built for each Minecraft version and loader (Stonecutter nodes: versions/<node>/gradle.properties).
stonecutter {
    kotlinController = true
    centralScript = "build.gradle.kts"
    create(rootProject) {
        version("1.21.1-neoforge", "1.21.1")
        version("1.21.1-fabric", "1.21.1")
        version("1.20.1-forge", "1.20.1")
        version("1.20.1-fabric", "1.20.1")
        version("1.21.11-fabric", "1.21.11")
        version("26.1.2-fabric", "26.1.2")
        version("26.2-fabric", "26.2")
        version("26.3-fabric", "26.3")
        vcsVersion = "1.21.1-neoforge"
    }
}
rootProject.name = "cinematic-beginning"
