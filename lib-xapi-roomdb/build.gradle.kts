plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
}

kotlin {
    android {
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        namespace = "${rootProject.group}.xapi.roomdb"
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    jvm()

    compilerOptions {
        jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
        optIn.add("kotlin.time.ExperimentalTime")
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.libDatalayer)
            api(libs.openeel.xapi.core)
            api(libs.androidx.room.runtime)
            api(libs.kotlinx.date.time)
            api(libs.ktor.client.core)
            implementation(projects.libPrimarykeygen)
            implementation(projects.libUtil)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.napier)
        }

        androidMain.dependencies {
            api(libs.androidx.room.ktx)
        }

        jvmTest.dependencies {
            implementation(libs.openeel.xapi.test)
            implementation(libs.androidx.sqlite.bundled)
            implementation(projects.libTestResources)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspJvm", libs.androidx.room.compiler)
    add("kspAndroid", libs.androidx.room.compiler)
}