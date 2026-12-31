package org.openeel.shared.domain.xapi.xapinanohttpd

import io.ktor.http.Url
import io.ktor.util.decodeBase64String
import org.koin.core.component.KoinComponent
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.xapi.XapiResourceFactory
import org.openeel.lib.xapi.roomdb.XapiDatabase
import org.openeel.lib.xapi.exceptions.XapiException
import org.openeel.lib.xapi.resources.XapiResource
import org.openeel.shared.util.di.UserAccountScopeId
import org.openeel.shared.util.di.SchoolDirectoryEntryScopeId

/**
 * [XapiResourceFactory] used to provide XapiResource for the XapiNanoHttpd server and
 * XapiIpcService for compatible apps (which use basic authorization).
 */
class ExternalAppsXapiResourceFactory: XapiResourceFactory, KoinComponent {

    override suspend fun getXapiResource(
        endpoint: Url,
        authentication: String?,
    ): XapiResource {
        if(authentication == null)
            throw XapiException(403, "No authorization header provided")

        val (basicAuthUser, basicAuthPass) = authentication.substringAfter("Basic")
            .trim()
            .decodeBase64String()
            .split(":", limit = 2).let {
                Pair(it.first(), it.last())
            }

        val schoolScope = SchoolDirectoryEntryScopeId(schoolUrl = endpoint , accountPrincipalId = null)
        val xapiDb: XapiDatabase = getKoin().getScope(schoolScope.scopeId).get()

        val xapiSession = xapiDb.getXapiSessionEntityDao().findByUidAsync(uid = basicAuthUser.toLong())
            ?: throw XapiException(403, "Invalid session")

        if(xapiSession.xseAuth != basicAuthPass)
            throw XapiException(403, "Invalid session")

        val accountScope = UserAccountScopeId(
            schoolUrl = endpoint,
            accountPrincipalId = AuthenticatedUserPrincipalId(xapiSession.xseAccountPersonUid),
        )

        return getKoin().getScope(accountScope.scopeId).get()
    }

}