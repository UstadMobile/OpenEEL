package org.openeel.shared.util.di

import io.ktor.http.Url
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.xapi.resources.XapiResource

fun interface XapiResourceForUserProvider {

    operator fun invoke(
        schoolUrl: Url,
        user: AuthenticatedUserPrincipalId,
    ): XapiResource

}