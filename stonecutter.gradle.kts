plugins {
    base
    id("dev.kikugie.stonecutter")
    id("dev.isxander.modstitch.base") version "0.8.5" apply false
    // a newer Loom than Modstitch's own: Fabric API for 26.x needs it (the newest that still runs on Gradle 9.4)
    id("fabric-loom") version "1.16.3" apply false
}
stonecutter active "1.21.1-neoforge"
