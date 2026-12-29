plugins { kotlin("multiplatform") }

kotlin {
    jvm { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    iosArm64()
    iosSimulatorArm64()
    sourceSets { jvmTest.dependencies { implementation(kotlin("test")) } }
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
