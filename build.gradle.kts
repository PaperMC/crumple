plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(libs.guava)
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
