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

    // //? if fabric { ... //?}, //? if neoforge { ... //?} and //? if forge { ... //?} (Forge: 1.20.1 only)
    constants {
        match(loader, "fabric", "neoforge", "forge")
    }

    // names Minecraft changed: written the 1.21.1 way, swapped in for later versions
    replacements {
        // before item components (1.20.5): items carry tags
        string(current.parsed < "1.20.5") {
            replace("ItemStack.isSameItemSameComponents(", "ItemStack.isSameItemSameTags(")
        }
        // Forge 1.20.1 has the config API NeoForge took over, under its old name
        string(loader == "forge") {
            replace("net.neoforged.neoforge.common.ModConfigSpec", "net.minecraftforge.common.ForgeConfigSpec")
            replace("ModConfigSpec", "ForgeConfigSpec")
        }
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // Cinematic Interactions draws scenes into its own buffers (a MultiBufferSource) from 1.21.11
            replace("MultiBufferSource buffers", "SceneBuffers buffers")
        }
        string(current.parsed >= "26.1") {
            // the GUI is "extracted" from 26.1, and a few classes were renamed
            replace("client.gui.GuiGraphics;", "client.gui.GuiGraphicsExtractor;")
            replace("(GuiGraphics graphics", "(GuiGraphicsExtractor graphics")
            replace("graphics.drawString(", "graphics.text(")
            replace("world.inventory.ClickType;", "world.inventory.ContainerInput;")
            replace("ClickType.THROW", "ContainerInput.THROW")
            replace("handleInventoryMouseClick(", "handleContainerInput(")
            replace("import net.minecraft.client.renderer.LightTexture;", "import net.minecraft.util.LightCoordsUtil;")
            replace("LightTexture.pack(", "LightCoordsUtil.pack(")
            replace("stack.getTags()", "stack.typeHolder().tags()")
            // Fabric API's key binding helper became the key mapping helper
            replace("api.client.keybinding.v1.KeyBindingHelper;", "api.client.keymapping.v1.KeyMappingHelper;")
            replace("KeyBindingHelper::registerKeyBinding", "KeyMappingHelper::registerKeyMapping")
            replace("KeyBindingHelper.getBoundKeyOf(", "KeyMappingHelper.getBoundKeyOf(")
            // Fabric API's payload registries are named by direction and phase
            replace("PayloadTypeRegistry.playS2C()", "PayloadTypeRegistry.clientboundPlay()")
            replace("PayloadTypeRegistry.playC2S()", "PayloadTypeRegistry.serverboundPlay()")
        }
        string(current.parsed >= "26.2") {
            // the action bar moved into the HUD
            replace("gui.setOverlayMessage(", "gui.hud.setOverlayMessage(")
        }
        string(current.parsed >= "26.3") {
            // keyboard keys are no longer GLFW key symbols, and the render pipeline moved to RenderPearl
            replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
            replace("com.mojang.blaze3d.pipeline.RenderPipeline", "com.mojang.renderpearl.api.pipeline.RenderPipeline")
            replace("com.mojang.blaze3d.pipeline.DepthStencilState", "com.mojang.renderpearl.api.pipeline.DepthStencilState")
            replace("com.mojang.blaze3d.platform.CompareOp", "com.mojang.renderpearl.api.pipeline.CompareOp")
        }
    }
}
