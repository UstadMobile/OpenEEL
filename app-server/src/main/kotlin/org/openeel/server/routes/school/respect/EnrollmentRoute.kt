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
import org.openeel.lib.directory.resources.EnrollmentDirectoryResource
import org.openeel.datalayer.school.domain.GetPermissionLastModifiedUseCase
import org.openeel.server.util.ext.offsetLimitPagingLoadParams
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.server.util.ext.respondOffsetLimitPaging

fun Route.EnrollmentRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
    getPermissionLastModifiedUseCase: (ApplicationCall) -> GetPermissionLastModifiedUseCase = { call ->
        call.getUserAccountScope().get()
    }
) {
    get(EnrollmentDirectoryResource.ENDPOINT_NAME) {
        call.response.header(HttpHeaders.Vary, HttpHeaders.Authorization)
        call.respondOffsetLimitPaging(
            params = call.request.queryParameters.offsetLimitPagingLoadParams(),
            pagingSource = openEelDirectory(call).enrollmentDirectoryResource.listAsPagingSource(
                loadParams = DataLoadParams(),
                listParams = EnrollmentDirectoryResource.GetListParams.fromParams(call.request.queryParameters)
            ).invoke(),
            getPermissionLastModifiedUseCase = getPermissionLastModifiedUseCase(call),
        )
    }

    post(EnrollmentDirectoryResource.ENDPOINT_NAME) {
        openEelDirectory(call).enrollmentDirectoryResource.store(
            list = call.receive()
        )
        call.respond(HttpStatusCode.NoContent)
    }
}