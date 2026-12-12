plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // the sections of stonecutter.properties.toml for this version and loader apply
    properties {
        tags(version, loader)
    }

    // //? if fabric { ... //?} and //? if neoforge { ... //?}
    constants {
        match(loader, "fabric", "neoforge")
    }
}
