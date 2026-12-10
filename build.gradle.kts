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
    implementation(libs.netty.handler)
    implementation(libs.checker.qual)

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
