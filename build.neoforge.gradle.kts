import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev") version "2.0.148"
}

val mc = sc.current.version
fun prop(key: String) = sc.properties[key]
fun propOrNull(key: String) = sc.properties.getOrNull(key)

version = prop("mod.version")
// cinematicchests-neoforge-1.21.1-<version>.jar
base.archivesName = "${prop("mod.id")}-neoforge-$mc"

val requiredJava = if (sc.current.parsed >= "26.1") JavaVersion.VERSION_25 else JavaVersion.VERSION_21
val cinematicJar = rootProject.file("libs/cinematic-interactions-neoforge-$mc-${prop("deps.cinematic")}.jar")

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    // dev-time test mods only
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    strictMaven("https://www.cursemaven.com", "CurseForge", "curse.maven")
    // Sable Companion: compiled against only; Sable carries it
    strictMaven("https://maven.ryanhcode.dev/releases", "ryanhcode", "dev.ryanhcode.sable-companion")
}

neoForge {
    version = prop("deps.neoforge")

    parchment {
        mappingsVersion = prop("deps.parchment_mappings")
        minecraftVersion = prop("deps.parchment_minecraft")
    }

    runs {
        register("client") {
            client()
            // the dev-run game folders stay at the top of the repository
            gameDirectory = rootProject.file("run")
        }
        // a second player for multiplayer tests: own game folder, own name (join the dev server at localhost)
        register("client2") {
            client()
            gameDirectory = rootProject.file("run-client2")
            programArguments.addAll("--username", "Player2")
        }
        register("server") {
            server()
            gameDirectory = rootProject.file("run")
            programArgument("--nogui")
        }
        configureEach {
            logLevel = org.slf4j.event.Level.INFO
        }
    }

    mods {
        register(prop("mod.id")) {
            sourceSet(sourceSets.main.get())
        }
    }
}

val localRuntime: Configuration by configurations.creating
configurations.runtimeClasspath { extendsFrom(localRuntime) }

dependencies {
    // Cinematic Interactions: compiled against, and loaded in the dev runs. Never bundled.
    compileOnly(files(cinematicJar))
    localRuntime(files(cinematicJar))

    // Sable Companion (MIT): where blocks on Sable's ships are shown. Compiled against only, never bundled: Sable carries it,
    // and without Sable it isn't touched (compat/SubLevels).
    propOrNull("deps.sable_companion")?.let { compileOnly("dev.ryanhcode.sable-companion:sable-companion-common-$mc:$it") }

    // The Sophisticated support compiles against Sophisticated Core; it is only loaded when that mod is installed, so the
    // published jar works without it (an optional dependency).
    propOrNull("deps.sophisticated_core")?.let { compileOnly("maven.modrinth:sophisticated-core:$it") }
    propOrNull("deps.sophisticated_backpacks")?.let { compileOnly("maven.modrinth:sophisticated-backpacks:$it") }

    // Modded storage to test against: dev runs only, never a dependency of the published jar. -Pbare leaves them all out.
    // -PnoInventorySorter leaves Inventory Sorter out (to test sorting through Quark); -Pipn sorts through Inventory Profiles
    // Next instead (it leaves Inventory Sorter and Quark out, which come first).
    if (!project.hasProperty("bare") && mc == "1.21.1") {
        val ipn = project.hasProperty("ipn")
        localRuntime("maven.modrinth:woodworks:${prop("test.woodworks")}")
        localRuntime("maven.modrinth:blueprint:${prop("test.blueprint")}")
        localRuntime("maven.modrinth:sophisticated-storage:${prop("deps.sophisticated_storage")}")
        localRuntime("maven.modrinth:sophisticated-core:${prop("deps.sophisticated_core")}")
        localRuntime("maven.modrinth:sophisticated-backpacks:${prop("deps.sophisticated_backpacks")}")
        // -Psodium: Sodium, which builds chunks itself (the backpack flap hides the shut bag there too)
        if (project.hasProperty("sodium")) localRuntime("maven.modrinth:sodium:${prop("test.sodium")}")
        // -Psable: Create: Aeronautics on Sable, whose ships are moving sub-levels (their blocks kept far out in the world)
        if (project.hasProperty("sable")) {
            localRuntime("maven.modrinth:create:${prop("test.create")}")
            localRuntime("maven.modrinth:sable:${prop("test.sable")}")
            localRuntime("maven.modrinth:create-aeronautics:${prop("test.create_aeronautics")}")
            // Cinematic Sable (CurseForge only): CI scenes on Sable ships. Loaded when its jar is in libs/ (never committed).
            rootProject.file("libs").listFiles { f -> f.name.startsWith("cinematic_sable_compat-") && f.name.endsWith(".jar") }
                ?.forEach { localRuntime(files(it)) }
        }
        // -Ptravelers: Traveler's Backpack, for the add-on built on our container and lid files
        if (project.hasProperty("travelers")) localRuntime("maven.modrinth:travelersbackpack:${prop("test.travelers_backpack")}")
        // Macaw's Furniture: item models bigger than a block, for checking items still fit their slots
        localRuntime("maven.modrinth:macaws-furniture:${prop("test.macaws_furniture")}")
        if (!project.hasProperty("noInventorySorter") && !ipn) {
            localRuntime("curse.maven:inventory-sorter-240633:${prop("test.inventory_sorter_file")}")
        }
        if (!ipn) {
            localRuntime("maven.modrinth:quark:${prop("test.quark")}")
            localRuntime("maven.modrinth:zeta:${prop("test.zeta")}")
        } else {
            localRuntime("maven.modrinth:inventory-profiles-next:${prop("test.ipn")}")
            localRuntime("maven.modrinth:libipn:${prop("test.libipn")}")
            localRuntime("maven.modrinth:kotlin-for-forge:${prop("test.kotlin_for_forge")}")
        }
        localRuntime("maven.modrinth:lootr:${prop("test.lootr")}")
        localRuntime("maven.modrinth:farmers-delight:${prop("test.farmers_delight")}")
        localRuntime("maven.modrinth:the-graveyard-fabric:${prop("test.graveyard")}")
        localRuntime("maven.modrinth:geckolib:${prop("test.geckolib")}")
        // Mebahel's Draugr chest: a GeckoLib chest whose half-open lid hangs over where a chest's slots lie
        localRuntime("maven.modrinth:JGgAstX9:${prop("test.draugr")}")
        localRuntime("maven.modrinth:7PmL8Hql:${prop("test.mebahels_api")}")
        localRuntime("maven.modrinth:HZwC68Ys:${prop("test.mebahels_core")}")
        localRuntime("maven.modrinth:villagerstradingplus:${prop("test.villagers_trading_plus")}")
    }
}

java {
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
    toolchain.languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
}

tasks {
    processResources {
        val props = mapOf(
            "mod_id" to prop("mod.id"),
            "mod_name" to prop("mod.name"),
            "mod_version" to prop("mod.version"),
            "mod_license" to prop("mod.license"),
            "loader_version_range" to "[1,)",
            "neo_version_range" to prop("deps.neoforge_range"),
            "minecraft_version_range" to prop("mod.mc_compat_neoforge"),
            "cinematic_version_range" to prop("deps.cinematic_range_neoforge"),
            "sophisticated_core_range" to (propOrNull("deps.sophisticated_core_range") ?: "[0,)"),
        )
        inputs.properties(props)
        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        // the other loader's files
        exclude("fabric.mod.json", "cinematicchests.fabric.mixins.json", "META-INF/mods.toml", "pack.mcmeta")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
}
