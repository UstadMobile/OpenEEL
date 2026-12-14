package org.openeel.shared.domain.account

import io.ktor.http.Url
import kotlinx.serialization.Serializable
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.datalayer.respect.model.DirectoryConfig
import org.openeel.shared.util.di.UserAccountScopeId

/**
 * Represents a single OpenEEL account.
 *
 * The Account Manager can provide a Koin Scope for a given account.
 *
 * @property userGuid the string guid for this user as per Person.guid .
 * @property schoolUrl will be
 *            OpenEel built-in directory: openeel server base url (e.g. before respect/ext etc)
 *            External xAPI server using oAUTH/OpenID: the xAPI Url
 *            Google drive: Google Drive share base folder/params
 *
 *            A URL that is consistent that points to the given list of students/teachers/classes etc
 *
 *            It may or may not be possible to auto detect DirectoryConfig and XapiConfig based on
 *            the URL.
 * @property directoryConfig configuration for the [org.openeel.lib.directory.OpenEelDirectory] for
 *           this account.
 * @property xapiConfig configuration for the [org.openeel.lib.xapi.resources.XapiResource].
 */
@Serializable
data class UserAccount(
    val userGuid: String,
    val schoolUrl: Url,
    val directoryConfig: DirectoryConfig,
    val xapiConfig: XapiConfig,
) {

    /**
     * The ScopeId to use for dependency injection - always the userSourcedId@realmUrl
     */
    val scopeId: String
        get() = UserAccountScopeId(
            schoolUrl = schoolUrl,
            accountPrincipalId = AuthenticatedUserPrincipalId(userGuid),
        ).scopeId

}
