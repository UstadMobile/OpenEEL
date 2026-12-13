package org.openeel.server.routes.school.respect

import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.header
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.SchoolPermissionGrantResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.SchoolPermissionGrantRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(SchoolPermissionGrantResource.ENDPOINT_NAME){
        call.response.header(HttpHeaders.Vary, HttpHeaders.Authorization)
        call.respondDataLoadState(
            requireNotNull(openEelDirectory(call).schoolPermissionGrantResource).list(
                loadParams = DataLoadParams(),
                params = SchoolPermissionGrantResource.GetListParams.fromParams(
                    call.request.queryParameters
                )
            )
        )
    }
}