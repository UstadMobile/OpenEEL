package org.openeel.server.routes.school.respect

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.lib.dataloadstate.DataLoadParams
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.model.Person
import org.openeel.lib.directory.resources.PersonDirectoryResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

@Suppress("FunctionName")
fun Route.PersonRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(PersonDirectoryResource.ENDPOINT_NAME) {
        call.response.header(HttpHeaders.Vary, HttpHeaders.Authorization)

        call.respondDataLoadState(
            openEelDirectory(call).personDirectoryResource.list(
                loadParams = DataLoadParams(),
                params = PersonDirectoryResource.GetListParams.fromParams(
                    call.request.queryParameters
                ),
            )
        )
    }

    post(PersonDirectoryResource.ENDPOINT_NAME) {
        val openEelDirectory = openEelDirectory(call)
        val persons: List<Person> = call.receive()
        openEelDirectory.personDirectoryResource.store(persons)
        call.respond(HttpStatusCode.NoContent)
    }

}