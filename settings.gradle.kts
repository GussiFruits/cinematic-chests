pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
    }
}

plugins {
    // One source tree, one build per Minecraft version and loader; version- and loader-specific code is marked with //? comments
    id("dev.kikugie.stonecutter") version "0.10.1"
    // Applies the right Fabric Loom for each Minecraft version (remapping before 26.1, none after)
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // versions/<minecraft>-<loader>, each built by build.<loader>.gradle.kts
        fun target(minecraft: String, vararg loaders: String) {
            for (loader in loaders) version("$minecraft-$loader", minecraft).buildscript("build.$loader.gradle.kts")
        }

        target("1.20.1", "forge")
        target("1.21.1", "neoforge", "fabric")
        target("1.21.11", "fabric")
        target("26.1.1", "fabric")
        target("26.1.2", "fabric")
        target("26.2", "fabric")
        target("26.3", "fabric")
        // the version the committed source is written for (the others are switched to with "Set active project to ...")
        vcsVersion = "1.21.1-neoforge"
    }
}

rootProject.name = "cinematicchests"
