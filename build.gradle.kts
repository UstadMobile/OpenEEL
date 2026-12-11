plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.android.lint) apply false
}

tasks.register("clean", Delete::class) {
    this.delete(project.layout.buildDirectory)
}

System.getenv("GIT_TAG_NAME")?.also {
    version = it
}

allprojects {
    repositories {
        mavenLocal()
        maven("https://devserver3.ustadmobile.com/maven2/")
        mavenCentral()
        google()
        gradlePluginPortal()
    }
}

subprojects {
    group = rootProject.group
    version = rootProject.version
}
