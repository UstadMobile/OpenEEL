rootProject.name = "OpenEEL"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()

        mavenLocal()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven("https://devserver3.ustadmobile.com/maven2/")
    }
}

include(":app-android")
include(":lib-appui-compose")
include(":app-server")
include(":lib-shared")
include(":lib-shared-se")
include(":app-cli")
include(":lib-datalayer")
include(":lib-datalayer-http-client")
include(":lib-datalayer-repository")
include(":lib-datalayer-db")
include(":lib-xapi-roomdb")
include(":lib-util")
include(":lib-primarykeygen")
include(":lib-credentials")

include(":lib-test")
include(":lib-test-resources")
include(":lib-xapi-nanohttpd")
include(":lib-xapi-ipc-shared")
include(":lib-xapi-ipc-server")
include(":lib-xapi-ipc-client")
include(":lib-ipc-messagebridge")

include(":lib-http-ipc-shared")
include(":lib-http-ipc-client")
include(":lib-http-ipc-server")
include(":lib-datalayer-http-server")
include(":lib-directory")
include(":lib-directory-keycloak")
include(":lib-directory-openeel-http-client")
include(":lib-xapi-permission-manager")
