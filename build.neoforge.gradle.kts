plugins {
    id("net.neoforged.moddev")
    `maven-publish`
}

// Projects are `<minecraft>-<loader>`; read the `["<minecraft>"]` section of stonecutter.properties.toml
sc.properties.tags(listOf(sc.current.project.substringBeforeLast('-')))

version = "${property("mod.version")}+${sc.current.version}-neoforge"
base.archivesName = property("mod.id") as String

neoForge {
    version = property("deps.neoforge") as String

    mods {
        register(property("mod.id") as String) {
            sourceSet(sourceSets.main.get())
        }
    }

    addModdingDependenciesTo(sourceSets.test.get()) // Minecraft's classes, which tests do not get by default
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

// `publishToMavenLocal` puts it in ~/.m2 as com.github.kdgaming0:enhanced-ui-neoforge:<version>+<minecraft>
publishing {
    publications.register<MavenPublication>("library") {
        groupId = property("mod.group") as String
        artifactId = "enhanced-ui-neoforge"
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
            register("minecraft", "mod.mc_range")
            register("loader", "deps.neoforge")
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        exclude("fabric.mod.json")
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
