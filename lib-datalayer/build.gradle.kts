

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
}

kotlin {
    compilerOptions {
        jvmToolchain(libs.versions.jvm.toolchain.get().toInt())

        optIn.add("kotlin.time.ExperimentalTime")
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    android {
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        namespace = "${rootProject.group}.datalayer"
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.openeel.dataloadstate)
            api(libs.openeel.thriftyhttp.ihttp.core)
            api(libs.openeel.thriftyhttp.xxhash)
            api(projects.libCredentials)
            api(libs.openeel.opds.model)
            api(libs.openeel.webpub.resources)
            api(libs.openeel.xapi.core)
            api(libs.openeel.common.serializers)
            api(projects.libUtil)
            api(projects.libDirectory)

            implementation(libs.kotlinx.serialization.json)
            api(libs.uri.kmp)
            api(libs.kotlinx.date.time)
            api(libs.ktor.client.core)
            api(libs.androidx.paging.common)
            implementation(libs.atomicfu)
            implementation(libs.napier)
            implementation(libs.urlencoder)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }

        jvmMain.dependencies {

        }

        androidMain.dependencies {
            implementation(libs.androidx.work.runtime.ktx)
            implementation(libs.koin.android)
        }

        jvmTest.dependencies {
            implementation(projects.libDatalayerDb)
            implementation(projects.libTestResources)
            implementation(libs.openeel.xapi.test)
            implementation(libs.junit)
            implementation(libs.mockito.kotlin)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
