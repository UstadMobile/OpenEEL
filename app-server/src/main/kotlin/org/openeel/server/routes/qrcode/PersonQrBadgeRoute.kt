package org.openeel.server.routes.qrcode

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.PersonQrBadgeResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.PersonQrBadgeRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(PersonQrBadgeResource.ENDPOINT_NAME) {
        call.respondDataLoadState(
            requireNotNull(openEelDirectory(call).personQrBadgeResource).listAll(
                loadParams = DataLoadParams(),
                listParams = PersonQrBadgeResource.GetListParams.fromParams(
                    call.request.queryParameters
                )
            )
        )
    }

    post(PersonQrBadgeResource.ENDPOINT_NAME) {
        requireNotNull(openEelDirectory(call).personQrBadgeResource).store(call.receive())
        call.respond(HttpStatusCode.NoContent)
    }
}