// A data-only add-on: no code, so one jar serves NeoForge, Forge and Fabric alike (each reads its own metadata file).
plugins {
    base
}

version = providers.gradleProperty("mod_version").get()

val addonJar = tasks.register<Jar>("addonJar") {
    archiveBaseName.set("cinematicchests-unpacked")
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    from("src")
    from("LICENSE")
    inputs.property("version", project.version)
    filesMatching(listOf("fabric.mod.json", "META-INF/*.toml")) {
        expand("version" to project.version)
    }
}

tasks.named("assemble") {
    dependsOn(addonJar)
}
