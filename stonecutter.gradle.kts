import java.io.ByteArrayOutputStream
import javax.inject.Inject
import org.gradle.process.ExecOperations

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

// ── Releasing ────────────────────────────────────────────────────────────────
// `publish` uploads all versions, and then tags the commit they were made from as v<mod.version>.

interface Git {
    @get:Inject
    val exec: ExecOperations

    fun run(vararg args: String): String {
        val output = ByteArrayOutputStream()
        exec.exec {
            commandLine("git", *args)
            standardOutput = output
        }
        return output.toString().trim()
    }
}

val releaseTag = "v${property("mod.version")}"

// Runs before anything is uploaded. Waits for the tests of all versions, so that a release is never half there.
tasks.register("checkRelease") {
    dependsOn(subprojects.map { "${it.path}:check" })
    val git = objects.newInstance<Git>()
    val tag = releaseTag
    doLast {
        check(git.run("status", "--porcelain").isEmpty()) { "Commit your changes first, so that $tag is what gets released." }
        check(git.run("tag", "--list", tag).isEmpty()) { "$tag was released already. Raise mod.version in stonecutter.properties.toml." }
    }
}

// Publishes one after the other. All versions share a list there, and would overwrite each other's changes to it.
gradle.projectsEvaluated {
    subprojects.zipWithNext().forEach { (previous, next) ->
        val before = previous.tasks.withType<AbstractPublishToMaven>()
        next.tasks.withType<AbstractPublishToMaven>().configureEach { mustRunAfter(before) }
    }
}

tasks.register("publish") {
    group = "publishing"
    description = "Releases every version to maven.kdhub.dev, and tags the commit."
    dependsOn(subprojects.map { "${it.path}:publish" })
    val git = objects.newInstance<Git>()
    val tag = releaseTag
    doLast {
        git.run("tag", tag)
        git.run("push", "--quiet", "origin", tag)
        println("Released $tag")
    }
}
