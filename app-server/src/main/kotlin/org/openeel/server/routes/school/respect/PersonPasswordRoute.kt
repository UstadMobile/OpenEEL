package org.openeel.server.routes.school.respect

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.PersonPasswordResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.PersonPasswordRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {

    get(PersonPasswordResource.ENDPOINT_NAME) {
        call.respondDataLoadState(
            requireNotNull(openEelDirectory(call).personPasswordResource).listAll(
                PersonPasswordResource.GetListParams.fromParams(
                    call.request.queryParameters
                )
            )
        )
    }

    post(PersonPasswordResource.ENDPOINT_NAME) {
        requireNotNull(openEelDirectory(call).personPasswordResource).store(call.receive())
        call.respond(HttpStatusCode.NoContent)
    }

}