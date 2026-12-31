import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}


//As per: https://developer.android.com/studio/publish/app-signing.html#kts
// Create a variable called keystorePropertiesFile, and initialize it to your
// keystore.properties file, in the rootProject folder.
val keystorePropertiesFile = System.getenv("KEYSTORE")?.let {
    File(it)
} ?: rootProject.file("keystore.properties")

// Initialize a new Properties() object called keystoreProperties.
val keystoreProperties = Properties()

// Load your keystore.properties file into the keystoreProperties object.
keystoreProperties.takeIf { keystorePropertiesFile.exists() }
    ?.load(FileInputStream(keystorePropertiesFile))

val acraProperties = Properties()
val acraPropertiesFile = System.getenv("ACRA")?.let {
    File(it)
} ?: rootProject.file("acra.properties")

acraProperties.takeIf { acraPropertiesFile.exists() }
    ?.load(FileInputStream(acraPropertiesFile))

val ACRA_PROP_NAMES = listOf("uri", "basicAuthLogin", "basicAuthPassword")

// The applist list - see main README
val defaultAppList = System.getenv("DEFAULT_APPLIST") ?: "https://respect.directory/respect-ds/base.json"

// The list of learning space hosts - see main README
val defaultHostList = System.getenv("DEFAULT_HOSTLIST")
    ?: "http://10.0.2.2:8098/static-resources/hosts.json"
// The IP address country lookup server endpoint
val geolocationApiEndpoint = System.getenv("GEOLOCATION_API_ENDPOINT") ?: "https://geoip.ustadmobile.com/"

// https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html#configure-the-build-script-for-the-android-app

kotlin {
    target {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
}


android {
    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        println("Keystore exists: ${keystorePropertiesFile.exists()}")
        //See https://developer.android.com/build/building-cmdline#gradle_signing
        if(keystorePropertiesFile.exists()) {
            create("release") {
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
            }
        }
    }

    namespace = "org.openeel.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.openeel.app"
        // AppAuth uses this scheme to receive the authorization redirect.
        manifestPlaceholders["appAuthRedirectScheme"] = "org.openeel.oauth"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 134
        versionName = project.version.toString()

        for(propName in ACRA_PROP_NAMES) {
            buildConfigField(
                type = "String",
                name = "ACRA_${propName.uppercase()}",
                value = "\"${acraProperties.getProperty(propName) ?: ""}\"   "
            )
        }

        buildConfigField(
            type = "String",
            name = "DEFAULT_APP_LIST",
            value = "\"$defaultAppList\""
        )
        buildConfigField(
            type = "String",
            name = "DEFAULT_HOST_LIST",
            value = "\"$defaultHostList\""
        )
        buildConfigField(
            type = "String",
            name = "GEOLOCATION_API_ENDPOINT",
            value = "\"$geolocationApiEndpoint\""
        )
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true

            if(keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }


            proguardFiles(
                // Default file with automatically generated optimization rules.
                getDefaultProguardFile("proguard-android-optimize.txt"),
                project.file("proguard-rules.pro")
            )

        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(projects.libCredentials)
    implementation(libs.openeel.thriftyhttp.cache)

    implementation(projects.libAppuiCompose)
    implementation(projects.libSharedSe)
    implementation(projects.libXapiIpcServer)
    implementation(projects.libDatalayerRepository)
    implementation(libs.openeel.xapi.http.client)
    implementation(libs.openeel.xapi.repository)
    implementation(libs.openeel.webpub.resource.http)
    implementation(projects.libDirectoryKeycloak)
    implementation(projects.libDirectoryOpeneelHttpClient)
    implementation(projects.libPrimarykeygen)
    implementation(projects.libHttpIpcServer)
    implementation(projects.libHttpIpcClient)

    implementation(libs.multiplatformsettings)

    //noinspection LoginCredentials - we know we need to provide Google Play credentials
    implementation(libs.androidx.credentials)
    //noinspection LoginCredentials - we know we need to provide Google Play credentials
    implementation(libs.androidx.credentials.play.service.auth)
    implementation(compose.preview)
    implementation(compose.components.resources)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.okhttp)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.json)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.compose.material3.window.size.clazz)
    implementation(projects.libDatalayerDb)
    implementation(libs.openeel.xapi.roomdb)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.androidx.webkit)
    implementation(libs.appauth)
    implementation(libs.material)
    implementation(libs.coil3.coil.svg)
    implementation(libs.acra.http)
    implementation(libs.acra.core)
    implementation(libs.libphonenumber.android)
    implementation(libs.accompanist.permissions)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil3.coil.compose)
    implementation(libs.napier)

    implementation(compose.material3)
}
