plugins {
    id("dev.kikugie.stonecutter")
    id("net.neoforged.moddev") version "2.0.151" apply false
}

stonecutter active "26.4-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    // `//? if fabric` / `//? if neoforge`, from the project name (`26.4-fabric`)
    constants.match(node.metadata.project.substringAfterLast('-'), "fabric", "neoforge")

    replacements.string(eval(node.metadata.version, ">=26.2")) {
        replace("minecraft.setScreen(", "minecraft.gui.setScreen(")
        replace("minecraft.screen;", "minecraft.gui.screen();") // Only the gallery
    }

    replacements.string(eval(node.metadata.version, ">=26.4")) {
        replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.gui.GuiPipeline")
        replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
    }

    replacements.regex(eval(node.metadata.version, ">=26.4")) {
        replace(
            """SimpleSoundInstance\.forUI\(([^,]+),\s*([^,)]+)\)""",
            "SimpleSoundInstance.forUI($1, $2, 0.25f)",
            """SimpleSoundInstance\.forUI\(([^,]+),\s*([^,]+),\s*0\.25f\)""",
            "SimpleSoundInstance.forUI($1, $2)"
        )
    }
}
