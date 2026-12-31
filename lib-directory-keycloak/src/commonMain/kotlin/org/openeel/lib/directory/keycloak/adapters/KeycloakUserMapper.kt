package org.openeel.lib.directory.keycloak.adapters

import org.openeel.datalayer.respect.model.KeycloakDirectoryConfig
import org.openeel.lib.directory.keycloak.model.KeycloakUserRepresentation
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.model.PersonGenderEnum
import org.openeel.lib.directory.model.PersonRole
import org.openeel.lib.directory.model.PersonRoleEnum

fun KeycloakUserRepresentation.toPerson(
    roles: List<String> = realmRoles.orEmpty(),
    roleMappings: Map<PersonRoleEnum, List<String>> = KeycloakDirectoryConfig.DEFAULT_ROLE_MAPPINGS,
    defaultRole: PersonRoleEnum = PersonRoleEnum.STUDENT,
): Person {
    val keycloakId = requireNotNull(id?.takeIf(String::isNotBlank)) {
        "Keycloak user ID is required to map a Person"
    }
    val personRoles = roles.mapNotNull { roleName ->
        PersonRoleEnum.entries.firstOrNull { personRole ->
            roleName in roleMappings[personRole].orEmpty()
        }
    }.distinct().ifEmpty {
        listOf(defaultRole)
    }.mapIndexed { index, role ->
        PersonRole(isPrimaryRole = index == 0, roleEnum = role)
    }

    return Person(
        guid = keycloakId,
        username = username,
        givenName = firstName?.takeIf(String::isNotBlank) ?: username.orEmpty(),
        familyName = lastName.orEmpty(),
        email = email,
        userActive = enabled ?: true,
        gender = PersonGenderEnum.UNSPECIFIED,
        roles = personRoles,
    )
}
