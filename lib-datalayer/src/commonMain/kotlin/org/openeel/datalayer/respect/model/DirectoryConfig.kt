package org.openeel.datalayer.respect.model

import io.ktor.http.Url
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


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
): DirectoryConfig

/**
 * endpoint is realm = https://respect.com/realms/school1
 */
@Serializable
@SerialName("keycloak")
data class KeycloakDirectoryConfig(
    override val directoryType: DirectoryConfigTypeEnum = DirectoryConfigTypeEnum.KEYCLOAK,
    val endpoint: Url,
) : DirectoryConfig
