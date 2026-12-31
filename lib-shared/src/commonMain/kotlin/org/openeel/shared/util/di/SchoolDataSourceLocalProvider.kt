package org.openeel.shared.util.di

import io.ktor.http.Url
import org.openeel.datalayer.AuthenticatedUserPrincipalId
import org.openeel.lib.directory.OpenEelDirectoryLocal

fun interface OpenEelDirectoryLocalProvider {

    operator fun invoke(
        schoolUrl: Url,
        user: AuthenticatedUserPrincipalId,
    ): OpenEelDirectoryLocal

}
