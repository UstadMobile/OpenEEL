package org.openeel.datalayer.respect.model

import io.ktor.http.Url
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


/**
 * Configuration for the [org.openeel.lib.directory.OpenEelDirectory] to use. The configuration
 * should contain sufficient information for the implementation to instantiate an instance of
 * [org.openeel.lib.directory.OpenEelDirectory].
 */
@Serializable
sealed interface DirectoryConfig {

    val directoryType: DirectoryConfigTypeEnum

}

@Serializable
enum class DirectoryConfigTypeEnum {

    @SerialName("openeel")
    OPENEEL,

    @SerialName("keycloak")
    KEYCLOAK,

}

@Serializable
data class OpenEELDirectoryConfig(
    override val directoryType: DirectoryConfigTypeEnum = DirectoryConfigTypeEnum.OPENEEL,
    val apiUrl: Url,
    val rpId: String?,
): DirectoryConfig

/**
 * endpoint is realm = https://respect.com/realms/school1
 */
@Serializable
@SerialName("keycloak")
data class KeycloakDirectoryConfig(
    override val directoryType: DirectoryConfigTypeEnum = DirectoryConfigTypeEnum.KEYCLOAK,
    val endpoint: Url,
    val apiUrl: Url,
) : DirectoryConfig
