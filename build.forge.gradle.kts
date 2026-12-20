import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev.legacyforge") version "2.0.148"
}

val mc = sc.current.version
fun prop(key: String) = sc.properties[key]
fun propOrNull(key: String) = sc.properties.getOrNull(key)

version = prop("mod.version")
// cinematicchests-forge-1.20.1-<version>.jar
base.archivesName = "${prop("mod.id")}-forge-$mc"

val requiredJava = JavaVersion.VERSION_17
val cinematicJar = "cinematic-interactions-forge-$mc"

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    // Cinematic Interactions is only on CurseForge: its jar sits in libs/, served as "local:<name>:<version>", because the
    // remapping mod configurations below take coordinates, not plain files
    exclusiveContent {
        forRepository { flatDir { dirs(rootProject.file("libs")) } }
        filter { includeGroup("local") }
    }
    // Sophisticated Core (compiled against) and the dev-time test mods
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    strictMaven("https://www.cursemaven.com", "CurseForge", "curse.maven")
}

legacyForge {
    version = "$mc-${prop("deps.forge")}"

    parchment {
        mappingsVersion = prop("deps.parchment_mappings")
        minecraftVersion = prop("deps.parchment_minecraft")
    }

    runs {
        register("client") {
            client()
            // the dev-run game folders stay at the top of the repository (worlds there can't be opened by 1.21.1)
            gameDirectory = rootProject.file("run-forge")
        }
        // a second player for multiplayer tests: own game folder, own name (join the dev server at localhost)
        register("client2") {
            client()
            gameDirectory = rootProject.file("run-forge-client2")
            programArguments.addAll("--username", "Player2")
        }
        register("server") {
            server()
            gameDirectory = rootProject.file("run-forge-server")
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

mixin {
    add(sourceSets.main.get(), "${prop("mod.id")}.refmap.json")
    config("${prop("mod.id")}.mixins.json")
    config("${prop("mod.id")}.forge.mixins.json")
}

dependencies {
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")

    // Cinematic Interactions: compiled against, and loaded in the dev runs. Never bundled.
    modCompileOnly("local:$cinematicJar:${prop("deps.cinematic")}")
    modRuntimeOnly("local:$cinematicJar:${prop("deps.cinematic")}")

    // The Sophisticated support compiles against Sophisticated Core; it is only loaded when that mod is installed, so the
    // published jar works without it (an optional dependency).
    modCompileOnly("maven.modrinth:sophisticated-core:${prop("deps.sophisticated_core")}")
    modCompileOnly("maven.modrinth:sophisticated-backpacks:${prop("deps.sophisticated_backpacks")}")

    // Modded storage to test against: dev runs only, never a dependency of the published jar. -Pbare leaves them all out.
    // -PnoInventorySorter leaves Inventory Sorter out, to test sorting through Quark.
    if (!project.hasProperty("bare")) {
        modRuntimeOnly("maven.modrinth:woodworks:${prop("test.woodworks")}")
        modRuntimeOnly("maven.modrinth:blueprint:${prop("test.blueprint")}")
        modRuntimeOnly("maven.modrinth:sophisticated-storage:${prop("deps.sophisticated_storage")}")
        modRuntimeOnly("maven.modrinth:sophisticated-core:${prop("deps.sophisticated_core")}")
        modRuntimeOnly("maven.modrinth:sophisticated-backpacks:${prop("deps.sophisticated_backpacks")}")
        modRuntimeOnly("maven.modrinth:macaws-furniture:${prop("test.macaws_furniture")}")
        // -Pembeddium: Embeddium, which builds chunks itself (the backpack flap hides the shut bag there too)
        if (project.hasProperty("embeddium")) modRuntimeOnly("maven.modrinth:embeddium:${prop("test.embeddium")}")
        if (!project.hasProperty("noInventorySorter")) {
            modRuntimeOnly("curse.maven:inventory-sorter-240633:${prop("test.inventory_sorter_file")}")
        }
        modRuntimeOnly("maven.modrinth:lootr:${prop("test.lootr")}")
        modRuntimeOnly("maven.modrinth:quark:${prop("test.quark")}")
        modRuntimeOnly("maven.modrinth:zeta:${prop("test.zeta")}")
        modRuntimeOnly("maven.modrinth:farmers-delight:${prop("test.farmers_delight")}")
        // The Graveyard (coffins and sarcophagi, built in), with what it needs
        modRuntimeOnly("maven.modrinth:U1jdQuSf:${prop("test.graveyard")}")
        modRuntimeOnly("maven.modrinth:geckolib:${prop("test.geckolib")}")
        // Mebahel's Draugr chest: a GeckoLib chest whose half-open lid hangs over where a chest's slots lie
        modRuntimeOnly("maven.modrinth:JGgAstX9:${prop("test.draugr")}")
        modRuntimeOnly("maven.modrinth:7PmL8Hql:${prop("test.mebahels_api")}")
        modRuntimeOnly("maven.modrinth:HZwC68Ys:${prop("test.mebahels_core")}")
        modRuntimeOnly("maven.modrinth:villagerstradingplus:${prop("test.villagers_trading_plus")}")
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
            "loader_version_range" to "[47,)",
            "forge_range" to prop("deps.forge_range"),
            "minecraft_version_range" to prop("mod.mc_compat_forge"),
            "cinematic_version_range" to prop("deps.cinematic_range_forge"),
            "sophisticated_core_range" to prop("deps.sophisticated_core_range"),
        )
        inputs.properties(props)
        filesMatching("META-INF/mods.toml") { expand(props) }
        // Java 17, and the refmap the mixin annotation processor writes (Forge runs on SRG names)
        val modId = prop("mod.id")
        val refmapLine = "\"JAVA_17\",\n  \"refmap\": \"$modId.refmap.json\","
        filesMatching(listOf("$modId.mixins.json", "$modId.forge.mixins.json")) {
            filter { line -> line.replace("\"JAVA_21\",", refmapLine) }
        }
        // the other loaders' files
        exclude("META-INF/neoforge.mods.toml", "fabric.mod.json", "cinematicchests.fabric.mixins.json")
    }

    // Forge 1.20.1 finds a mod's mixins through its jar manifest (not mods.toml)
    named<Jar>("jar") {
        manifest.attributes("MixinConfigs" to "${prop("mod.id")}.mixins.json,${prop("mod.id")}.forge.mixins.json")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
}
