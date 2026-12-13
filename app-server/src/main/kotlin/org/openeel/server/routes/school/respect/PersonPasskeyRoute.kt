package org.openeel.server.routes.school.respect

import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.openeel.lib.directory.OpenEelDirectory
import org.openeel.lib.directory.resources.PersonPasskeyResource
import org.openeel.server.util.ext.getUserAccountScope
import org.openeel.lib.dataloadstate.ktorserver.respondDataLoadState

fun Route.PersonPasskeyRoute(
    openEelDirectory: (ApplicationCall) -> OpenEelDirectory = { call ->
        call.getUserAccountScope().get()
    },
) {
    get(PersonPasskeyResource.ENDPOINT_NAME) {
        val openEelDirectory = openEelDirectory(call)
        call.respondDataLoadState(
            requireNotNull(openEelDirectory.personPasskeyResource).listAll()
        )
    }

    post(PersonPasskeyResource.ENDPOINT_NAME) {
        requireNotNull(openEelDirectory(call).personPasskeyResource).store(call.receive())
    }

}