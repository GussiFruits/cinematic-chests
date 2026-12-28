plugins {
    // applies the right Fabric Loom for the Minecraft version
    id("dev.kikugie.loom-back-compat")
}

val mc = sc.current.version
fun prop(key: String) = sc.properties[key]

version = prop("mod.version")
// cinematicchests-fabric-<minecraft>-<version>.jar
base.archivesName = "${prop("mod.id")}-fabric-$mc"

val requiredJava = if (sc.current.parsed >= "26.1") JavaVersion.VERSION_25 else JavaVersion.VERSION_21
val obfuscated = sc.current.parsed < "26.1"
val cinematicJar = rootProject.file("libs/cinematic-interactions-fabric-$mc-${prop("deps.cinematic")}.jar")

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    // Forge Config API Port
    maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/") { name = "Fuzs" }
    // dev-time test mods only
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    // Sable Companion: compiled against only; Sable carries it
    strictMaven("https://maven.ryanhcode.dev/releases", "ryanhcode", "dev.ryanhcode.sable-companion")
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    // Mojang's names on obfuscated versions
    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")
    modImplementation("fuzs.forgeconfigapiport:forgeconfigapiport-fabric:${prop("deps.forge_config_api_port")}")
    // @Nullable (javax.annotation), as on NeoForge
    compileOnly("com.google.code.findbugs:jsr305:3.0.2")

    // Cinematic Interactions: compiled against, and loaded in the dev runs. Never bundled.
    // Only when its jar is in libs/: a build of other versions (CI downloads only the ones it builds) still configures this one.
    if (cinematicJar.exists()) {
        modCompileOnly(files(cinematicJar))
        modLocalRuntime(files(cinematicJar))
    }

    // Sable Companion (MIT): where blocks on Sable's ships are shown. Compiled against only, never bundled: Sable carries it,
    // and without Sable it isn't touched (compat/SubLevels).
    sc.properties.getOrNull("deps.sable_companion")?.let { modCompileOnly("dev.ryanhcode.sable-companion:sable-companion-fabric-$mc:$it") }

    // Modded storage to test against: dev runs only. -Pbare leaves them all out.
    if (!project.hasProperty("bare")) {
        fun test(slug: String, key: String) = sc.properties.getOrNull(key)?.let { modLocalRuntime("maven.modrinth:$slug:$it") }
        test("macaws-furniture", "test.macaws_furniture")
        test("lootr", "test.lootr")
        test("cloth-config", "test.cloth_config")
        test("the-graveyard-fabric", "test.graveyard")
        test("geckolib", "test.geckolib")
        test("villagerstradingplus", "test.villagers_trading_plus")
        test("farmers-delight-refabricated", "test.farmers_delight")
        // Inventory Profiles Next: sorts storage from the scenes (Fabric has neither Inventory Sorter nor Quark)
        test("inventory-profiles-next", "test.ipn")
        test("libipn", "test.libipn")
        sc.properties.getOrNull("test.fabric_kotlin")?.let { modLocalRuntime("net.fabricmc:fabric-language-kotlin:$it") }
    }
}

loom {
    if (obfuscated) {
        mixin {
            // the mixins need a refmap where the game is obfuscated
            useLegacyMixinAp = true
            defaultRefmapName = "${prop("mod.id")}.refmap.json"
        }
    }
    runConfigs.all {
        // each version's own game folder, beside NeoForge's run/
        runDir = if (mc == "1.21.1") "../../run-fabric" else "../../run-fabric-$mc"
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
            "version" to prop("mod.version"),
            "mod_license" to prop("mod.license"),
            "minecraft_version" to prop("mod.mc_compat_fabric"),
            "fabric_loader_min" to prop("deps.fabric_loader_min"),
            "forge_config_api_port_version" to prop("deps.forge_config_api_port"),
            "cinematic_range" to prop("deps.cinematic_range_fabric"),
        )
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
        // the other loader's files
        exclude("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "pack.mcmeta", "cinematicchests.forge.mixins.json")
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
}
