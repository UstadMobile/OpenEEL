package org.openeel.server.routes.school.respect

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.datalayer.SchoolDataSource
import org.openeel.lib.directory.resources.PersonPasswordDataSource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.PersonPasswordRoute(
    schoolDataSource: (ApplicationCall) -> SchoolDataSource = { call ->
        call.getUserAccountScope().get()
    },
) {

    get(PersonPasswordDataSource.ENDPOINT_NAME) {
        call.respondDataLoadState(
            schoolDataSource(call).personPasswordDataSource.listAll(
                PersonPasswordDataSource.GetListParams.fromParams(
                    call.request.queryParameters
                )
            )
        )
    }

    post(PersonPasswordDataSource.ENDPOINT_NAME) {
        schoolDataSource(call).personPasswordDataSource.store(call.receive())
        call.respond(HttpStatusCode.NoContent)
    }

}