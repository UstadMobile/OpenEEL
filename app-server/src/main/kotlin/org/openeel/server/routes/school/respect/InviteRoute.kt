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
import org.openeel.lib.directory.resources.InviteResource
import org.openeel.lib.directory.model.Invite2
import org.openeel.server.util.ext.offsetLimitPagingLoadParams
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.server.util.ext.respondOffsetLimitPaging

@Suppress("FunctionName")
fun Route.InviteRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(InviteResource.ENDPOINT_NAME) {
        call.response.header(HttpHeaders.Vary, HttpHeaders.Authorization)
        call.respondOffsetLimitPaging(
            params = call.request.queryParameters.offsetLimitPagingLoadParams(),
            pagingSource = requireNotNull(openEelDirectory(call).inviteResource).listAsPagingSource(
                loadParams = DataLoadParams(),
                params = InviteResource.GetListParams.fromParams(
                    call.request.queryParameters
                )
            ).invoke()
        )
    }

    post(InviteResource.ENDPOINT_NAME) {
        val openEelDirectory = openEelDirectory(call)
        val invites: List<Invite2> = call.receive()
        requireNotNull(openEelDirectory.inviteResource).store(invites)
        call.respond(HttpStatusCode.NoContent)
    }
}
