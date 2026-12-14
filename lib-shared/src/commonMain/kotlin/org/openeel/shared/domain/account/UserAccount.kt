package org.openeel.shared.domain.account

import io.ktor.http.Url
import kotlinx.serialization.Serializable
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.respect.model.DirectoryConfig
import org.openeel.datalayer.respect.model.SchoolDirectoryEntry
import org.openeel.lib.directory.model.Person
import org.openeel.shared.util.di.UserAccountScopeId

/**
 * Represents a single Respect account
 *
 * The Account Manager can provide a Koin Scope for a given account.
 *
 * @property userGuid the guid for this user as per Person.guid .
 */
@Serializable
data class UserAccount(
    val userGuid: String,
    val authorityUrl: Url = Url("http://authority.example.org/"),
    val directoryConfig: DirectoryConfig,
    val xapiConfig: XapiConfig,

    @Deprecated("Should be based on directory config")
    val school: SchoolDirectoryEntry,

    @Deprecated("Should never have existed")
    val externalPerson: Person? = null,
) {

    /**
     * The ScopeId to use for dependency injection - always the userSourcedId@realmUrl
     */
    val scopeId: String
        get() = UserAccountScopeId(
            school.self,
            AuthenticatedUserPrincipalId(userGuid),
        ).scopeId

}
