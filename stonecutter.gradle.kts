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

    // names Minecraft changed: written the 1.21.1 way, swapped in for later versions
    replacements {
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // Cinematic Interactions draws scenes into its own buffers (a MultiBufferSource) from 1.21.11
            replace("MultiBufferSource buffers", "SceneBuffers buffers")
        }
    }
}
