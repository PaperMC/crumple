plugins {
    `java-library`
    `maven-publish`
    checkstyle
    alias(libs.plugins.spotless)
}

group = "io.papermc.crumple"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    api(libs.netty.buffer)
    compileOnlyApi(libs.checker.qual)

    testImplementation(libs.junit)
}

testing.suites.named<JvmTestSuite>("test") {
    useJUnitJupiter()
    targets.all {
        testTask.configure {
            reports.junitXml.required = true
        }
    }
}

checkstyle {
    configFile = file("config/checkstyle/checkstyle.xml")
    maxErrors = 0
    maxWarnings = 0
    toolVersion = libs.checkstyle.get().version.toString()
}

spotless {
    java {
        removeUnusedImports()
    }
}

// Every native library Crumple.load() tries, per platform directory in src/main/resources.
val nativeLibraries = mapOf(
    "linux_x86_64" to listOf(
        "crumple-compress.so",
        "crumple-compress-musl.so",
        "crumple-cipher-ossl30x.so",
        "crumple-cipher-ossl11x.so",
        "crumple-cipher-ossl30x-musl.so",
    ),
    "linux_aarch64" to listOf(
        "crumple-compress.so",
        "crumple-compress-musl.so",
        "crumple-cipher-ossl30x.so",
        "crumple-cipher-ossl11x.so",
        "crumple-cipher-ossl30x-musl.so",
    ),
    "macos_arm64" to listOf(
        "crumple-compress.dylib",
        "crumple-cipher.dylib",
    ),
)

// -Pcrumple.requireNatives=<platform>,<platform>... or =all: the jar fails to build unless every library of those
// platforms is present, and no unknown native library is. Without the property, a jar with only the host's (or no)
// natives builds as before. Publishing to the PaperMC repositories requires =all.
val requiredNatives: List<String> = providers.gradleProperty("crumple.requireNatives").orNull?.let { value ->
    val platforms = if (value == "all") nativeLibraries.keys.toList() else value.split(',').map(String::trim)
    val unknown = platforms - nativeLibraries.keys
    if (unknown.isNotEmpty()) {
        throw GradleException("Unknown platform(s) in crumple.requireNatives: $unknown; known: ${nativeLibraries.keys}")
    }
    platforms
} ?: emptyList()

val checkNatives by tasks.registering {
    description = "Fails if a native library required by -Pcrumple.requireNatives is missing."
    val resources = layout.projectDirectory.dir("src/main/resources").asFile
    val required = requiredNatives
    val known = nativeLibraries
    inputs.property("required", required)
    inputs.files(fileTree(resources) { include("**/*.so", "**/*.dylib", "**/*.dll") })
    onlyIf { required.isNotEmpty() }
    doLast {
        val missing = required.flatMap { platform -> known.getValue(platform).map { "$platform/$it" } }
            .filterNot { resources.resolve(it).isFile }
        val knownPaths = known.flatMap { (platform, libraries) -> libraries.map { "$platform/$it" } }.toSet()
        val unexpected = resources.walk()
            .filter { it.isFile && it.extension in setOf("so", "dylib", "dll") }
            .map { it.relativeTo(resources).invariantSeparatorsPath }
            .filterNot { it in knownPaths }
            .toList()
        if (missing.isNotEmpty() || unexpected.isNotEmpty()) {
            throw GradleException(
                "Native libraries in src/main/resources don't match crumple.requireNatives=$required:" +
                    (if (missing.isNotEmpty()) "\n  missing: $missing" else "") +
                    (if (unexpected.isNotEmpty()) "\n  not loaded by Crumple (update nativeLibraries?): $unexpected" else ""),
            )
        }
    }
}

tasks.jar {
    dependsOn(checkNatives)
}

// VerifyNatives: loads the packaged jar on a target platform and checks the expected natives load and work.
val nativeTest by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + configurations.compileClasspath.get()
}

val nativeTestJar by tasks.registering(Jar::class) {
    archiveBaseName = "crumple-native-test"
    from(nativeTest.output)
}

// The jar as published, its runtime dependencies and VerifyNatives, for build-support/verify-natives.sh.
val nativeTestBundle by tasks.registering(Sync::class) {
    from(tasks.jar, nativeTestJar, configurations.runtimeClasspath)
    into(layout.buildDirectory.dir("native-test-bundle"))
}

publishing {
    repositories {
        maven {
            // papermc/ci's publish-maven action provides the credentials for exactly these two repository names.
            val snapshot = version.toString().endsWith("-SNAPSHOT")
            name = if (snapshot) "paperSnapshots" else "paperReleases"
            url = uri("https://artifactory.papermc.io/artifactory/" + if (snapshot) "snapshots/" else "releases/")
            credentials(PasswordCredentials::class)
        }
    }
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            pom {
                name = "crumple"
                description = "Native implementations of Minecraft protocol compression and encryption, with pure Java fallbacks"
                url = "https://github.com/PaperMC/crumple"
                licenses {
                    license {
                        name = "GNU General Public License v3.0 or later"
                        url = "https://www.gnu.org/licenses/gpl-3.0.html"
                    }
                }
                scm {
                    url = "https://github.com/PaperMC/crumple"
                    connection = "scm:git:https://github.com/PaperMC/crumple.git"
                    developerConnection = "scm:git:https://github.com/PaperMC/crumple.git"
                }
            }
        }
    }
}

tasks.withType<PublishToMavenRepository>().configureEach {
    val allPlatforms = requiredNatives.toSet() == nativeLibraries.keys
    doFirst {
        if (!allPlatforms) {
            throw GradleException("Publishing to ${repository.name} needs -Pcrumple.requireNatives=all, so the jar ships every native library")
        }
    }
}
