import java.util.zip.ZipFile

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

// Published as com.github.kdgaming0:enhanced-ui-neoforge:<version>+<minecraft>
//   publishToMavenLocal   puts it in ~/.m2, to try a version that is not finished
//   publish               releases it and tags the commit, see stonecutter.gradle.kts. Raise mod.version first.
//                         The login is kdhubUsername and kdhubPassword in ~/.gradle/gradle.properties
publishing {
    publications.register<MavenPublication>("library") {
        groupId = property("mod.group") as String
        artifactId = "enhanced-ui-neoforge"
        version = "${property("mod.version")}+${sc.current.project.substringBeforeLast('-')}"
        from(components["java"])
    }
    repositories.maven("https://maven.kdhub.dev/releases") {
        name = "kdhub"
        credentials(PasswordCredentials::class)
    }
}

// Never releases something that does not pass the tests
tasks.withType<PublishToMavenRepository>().configureEach { dependsOn(":checkRelease") }

tasks {
    withType<JavaCompile>().configureEach {
        options.debugOptions.debugLevel = "source,lines"
    }

    test {
        useJUnitPlatform()
    }

    // The GPL has to come with every copy. The name says whose it is, since mods can have one too.
    jar {
        val licenseName = "LICENSE_${base.archivesName.get()}"
        from(rootProject.file("LICENSE")) { rename { licenseName } }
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
// The license text does not count, since it has to be in there.
val maxJarSize = 150_000L
val checkJarSize by tasks.registering {
    val jarFile = tasks.jar.flatMap { it.archiveFile }
    val limit = maxJarSize
    inputs.file(jarFile)
    doLast {
        val license = ZipFile(jarFile.get().asFile).use { jar ->
            jar.entries().asSequence().filter { it.name.startsWith("LICENSE") }.sumOf { it.compressedSize }
        }
        val size = jarFile.get().asFile.length() - license
        check(size <= limit) { "The jar is $size bytes, and the limit is $limit" }
        println("${jarFile.get().asFile.name}: $size of $limit bytes")
    }
}
tasks.check { dependsOn(checkJarSize) }
