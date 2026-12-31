package org.openeel.lib.directory.keycloak.ext

import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.openeel.lib.directory.keycloak.KeycloakPersonDirectoryResource
import org.openeel.lib.directory.keycloak.adapters.toPerson
import org.openeel.lib.directory.keycloak.model.KeycloakUserRepresentation
import org.openeel.lib.directory.model.Person

suspend fun KeycloakPersonDirectoryResource.toPersonWithRoles(
    user: KeycloakUserRepresentation,
): Person {

    val userId = user.id ?: error("Keycloak user ID is required")

    val roles = httpClient.get(
        URLBuilder(adminEndpoint).apply {
            appendPathSegments(
                KeycloakPersonDirectoryResource.KEYCLOAK_USERS_PATH,
                userId,
                ROLE_MAPPINGS_PATH,
                REALM_ROLE_PATH,
                COMPOSITE_PATH,
            )
        }.build()
    ) {
        bearerAuth(tokenProvider.provideToken().accessToken)
    }.body<List<JsonObject>>()

    return user.toPerson(
        roles = roles.mapNotNull { it["name"]?.jsonPrimitive?.contentOrNull },
        roleMappings = config.roleMappings,
        defaultRole = config.defaultRole,
    )
}

/**
 * Path segments for Keycloak's
 * GET /admin/realms/{realm}/users/{user-id}/role-mappings/realm/composite endpoint
 *  https://www.keycloak.org/docs-api/latest/rest-api/index.html
 */
private const val ROLE_MAPPINGS_PATH = "role-mappings"
private const val REALM_ROLE_PATH = "realm"
private const val COMPOSITE_PATH = "composite"
