plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
}

kotlin {
    compilerOptions {
        jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
    }

    android {
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        namespace = "${rootProject.group}.libdirectory.openeel.http"
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            api(projects.libDirectory)
            api(projects.libDatalayer)
            implementation(projects.libDatalayerHttpClient)
            implementation(projects.libUtil)
            api(libs.ktor.client.core)
            implementation(libs.napier)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}