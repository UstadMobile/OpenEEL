package org.openeel.server.routes.school.respect

import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.datalayer.SchoolDataSource
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.PersonPasskeyRoute(
    schoolDataSource: (ApplicationCall) -> SchoolDataSource = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(PersonPasskeyResource.ENDPOINT_NAME) {
        val schoolDataSource = schoolDataSource(call)
        call.respondDataLoadState(
            schoolDataSource.personPasskeyResource.listAll()
        )
    }

    post(PersonPasskeyResource.ENDPOINT_NAME) {
        schoolDataSource(call).personPasskeyResource.store(call.receive())
    }

}