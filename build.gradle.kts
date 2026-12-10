plugins {
    `java-library`
    checkstyle
    alias(libs.plugins.spotless)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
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
