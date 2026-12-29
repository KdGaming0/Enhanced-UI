plugins {
    // This plugin applies the correct loom variant based on the Minecraft version
    id("dev.kikugie.loom-back-compat")
    `maven-publish`
}

// Projects are `<minecraft>-<loader>`; read the `["<minecraft>"]` section of stonecutter.properties.toml
sc.properties.tags(listOf(sc.current.project.substringBeforeLast('-')))

version = "${property("mod.version")}+${sc.current.version}-fabric"
base.archivesName = property("mod.id") as String

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Only what mods using this have anyway, so neither is passed on to them
    compileOnly("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.14.5"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    withSourcesJar()
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// `publishToMavenLocal` puts it in ~/.m2 as com.github.kdgaming0:enhanced-ui-fabric:<version>+<minecraft>
publishing {
    publications.register<MavenPublication>("library") {
        groupId = property("mod.group") as String
        artifactId = "enhanced-ui-fabric"
        version = "${property("mod.version")}+${sc.current.project.substringBeforeLast('-')}"
        from(components["java"])
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.debugOptions.debugLevel = "source,lines"
    }

    test {
        useJUnitPlatform()
    }

    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
            register("loader", "deps.fabric_loader")
        }

        filesMatching("fabric.mod.json") { expand(props) }
        exclude("META-INF/neoforge.mods.toml")
    }
}

// Every mod ships this whole library, so it has to stay small. Remove or simplify something before raising this.
val maxJarSize = 150_000L
val checkJarSize by tasks.registering {
    val jarFile = tasks.jar.flatMap { it.archiveFile }
    val limit = maxJarSize
    inputs.file(jarFile)
    doLast {
        val size = jarFile.get().asFile.length()
        check(size <= limit) { "The jar is $size bytes, and the limit is $limit" }
        println("${jarFile.get().asFile.name}: $size of $limit bytes")
    }
}
tasks.check { dependsOn(checkJarSize) }

// ── Gallery ──────────────────────────────────────────────────────────────────
// A screen with every part of the library, for trying them out and for the tests in the real game. Not in the jar.
//   runGallery       opens it in a world to play with
//   runGalleryTest   clicks through it by itself, and saves pictures in build/gallery

val gallery: SourceSet = sourceSets.create("gallery") {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
}

dependencies {
    "galleryImplementation"("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    "galleryImplementation"("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    "galleryImplementation"(fabricApi.module("fabric-client-gametest-api-v1", property("deps.fabric_api") as String))
}

loom {
    mods {
        maybeCreate("enhanced_ui").sourceSet(sourceSets.main.get())
        create("enhanced_ui_gallery").sourceSet(gallery)
    }

    runs {
        register("gallery") {
            client()
            configName = "${project.name} - Gallery" // In IntelliJ, after a Gradle sync
            generateRunConfig.set(true) // Loom only does this for the root project
            appendProjectPathToDisplayName = false
            sourceSet.set("gallery")
            runDirectory.set(rootProject.file("run"))
        }
        register("galleryTest") {
            client()
            sourceSet.set("gallery")
            generateRunConfig.set(false)
            runDirectory.set(layout.buildDirectory.dir("gallery-test").get().asFile)
            systemProperties.putAll(
                mapOf(
                    "fabric.client.gametest" to "true",
                    "fabric.client.gametest.modid" to "enhanced_ui_gallery",
                    "gallery.output" to rootProject.file("build/gallery/${sc.current.project}").absolutePath,
                )
            )
        }
    }
}
